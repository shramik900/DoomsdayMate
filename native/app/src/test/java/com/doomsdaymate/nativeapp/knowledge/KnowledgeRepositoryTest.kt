package com.doomsdaymate.nativeapp.knowledge

import androidx.room.Room
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.*
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import java.time.Instant

@RunWith(RobolectricTestRunner::class)
class KnowledgeRepositoryTest {
    private lateinit var database: KnowledgeDatabase
    private lateinit var repository: KnowledgeRepository
    private val now = Instant.parse("2026-12-04T00:00:00Z")

    @Before fun setUp() {
        database = Room.inMemoryDatabaseBuilder(
            RuntimeEnvironment.getApplication(), KnowledgeDatabase::class.java
        ).allowMainThreadQueries().build()
        repository = KnowledgeRepository(database)
    }

    @After fun tearDown() { database.close() }

    private fun source() = KnowledgeSource(
        "source-a", "Official guide", "https://example.org/guide", "Publisher", "en",
        SourceType.OFFICIAL, now, now, "publisher-guide"
    )

    private fun claim(status: ClaimStatus = ClaimStatus.VERIFIED) = KnowledgeClaim(
        "claim-a", "Hero", "damage", "100", "1.2.0", "en", setOf("source-a"),
        now, now, status, "imported note"
    )

    private fun packageFor(version: String, status: ClaimStatus = ClaimStatus.VERIFIED) =
        KnowledgeImportPackage(source(), version, "a".repeat(64), listOf(claim(status)))

    @Test fun importIsAtomicAndImportedClaimsAreAlwaysUnreviewed() = runBlocking {
        val result = repository.importPackage(packageFor("source-v1"))
        assertTrue(result is KnowledgeImportResult.Imported)
        val stored = repository.claimHistory("claim-a").single()
        assertEquals(ClaimStatus.UNREVIEWED.name, stored.status)
        assertEquals(2, repository.auditHistory().size) // source + claim audit events
        assertEquals(1, repository.importHistory().size)
    }

    @Test fun sameSourceVersionIsIdempotent() = runBlocking {
        assertTrue(repository.importPackage(packageFor("source-v1")) is KnowledgeImportResult.Imported)
        assertEquals(KnowledgeImportResult.AlreadyImported, repository.importPackage(packageFor("source-v1")))
        assertEquals(1, repository.claimHistory("claim-a").size)
        assertEquals(1, repository.importHistory().size)
    }


    @Test fun sameSourceVersionWithDifferentContentIsRejected() = runBlocking {
        repository.importPackage(packageFor("source-v1"))
        try {
            repository.importPackage(packageFor("source-v1").copy(contentFingerprint = "b".repeat(64)))
            fail("Expected source-version collision to be rejected")
        } catch (_: IllegalStateException) { }
        assertEquals(1, repository.claimHistory("claim-a").size)
        assertEquals(1, repository.importHistory().size)
    }


    @Test fun importingAnExistingConflictIdIsRejected() = runBlocking {
        val first = KnowledgeImportPackage(
            source(), "source-v1", "c".repeat(64),
            listOf(claim(), claim().copy(id = "claim-b", subject = "Other hero")),
            listOf(ClaimConflict("conflict-a", setOf("claim-a", "claim-b"), "Conflicting example values"))
        )
        repository.importPackage(first)
        try {
            repository.importPackage(first.copy(sourceVersion = "source-v2", contentFingerprint = "d".repeat(64)))
            fail("Expected reused conflict ID to be rejected")
        } catch (_: IllegalStateException) { }
        assertEquals(1, repository.importHistory().size)
    }

    @Test fun laterImportAndStatusReviewPreserveEveryRevision() = runBlocking {
        repository.importPackage(packageFor("source-v1"))
        repository.importPackage(packageFor("source-v2"))
        assertTrue(repository.reviseClaimStatus("claim-a", ClaimStatus.PARTIALLY_CONFIRMED, "Needs second source"))
        val history = repository.claimHistory("claim-a")
        assertEquals(listOf(3, 2, 1), history.map { it.revision })
        assertEquals(ClaimStatus.PARTIALLY_CONFIRMED.name, history.first().status)
        assertEquals(ClaimStatus.UNREVIEWED.name, history.last().status)
        assertTrue(repository.auditHistory().size >= 5)
    }

    @Test fun missingSourceReferenceFailsBeforeWritingAnything() = runBlocking {
        val invalid = claim().copy(sourceIds = setOf("missing"))
        val packageWithInvalidClaim = KnowledgeImportPackage(source(), "v1", "b".repeat(64), listOf(invalid))
        try {
            repository.importPackage(packageWithInvalidClaim)
            fail("Expected validation failure")
        } catch (_: IllegalArgumentException) { }
        assertTrue(repository.importHistory().isEmpty())
        assertTrue(repository.claimHistory("claim-a").isEmpty())
    }
}
