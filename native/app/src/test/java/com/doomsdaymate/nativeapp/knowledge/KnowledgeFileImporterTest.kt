package com.doomsdaymate.nativeapp.knowledge

import org.junit.Assert.*
import org.junit.Test
import java.io.ByteArrayInputStream
import java.nio.charset.StandardCharsets
import java.time.Instant

class KnowledgeFileImporterTest {
    private val source = KnowledgeSource(
        "source-1", "Official guide", "https://example.org/guide", "Publisher", "en",
        SourceType.OFFICIAL, null, Instant.parse("2026-12-04T00:00:00Z"), "publisher-guide"
    )

    @Test fun jsonImportForcesUnreviewedAndLinksPackageSource() {
        val pkg = KnowledgeFileImporter.parseJson(
            """{"schemaVersion":1,"source":{"id":"official","title":"Guide","url":"https://example.org","publisher":"Publisher","language":"en","sourceType":"OFFICIAL","accessedAt":"2026-12-04T00:00:00Z","evidenceGroup":"official-guide"},"sourceVersion":"1.2","claims":[{"id":"a","subject":"Hero","predicate":"power","value":"10","gameVersion":"1.2","language":"en","checkedAt":"2026-12-04T00:00:00Z","notes":""}]}"""
        )
        assertEquals(ClaimStatus.UNREVIEWED, pkg.claims.single().status)
        assertEquals(setOf("official"), pkg.claims.single().sourceIds)
        assertEquals(64, pkg.contentFingerprint.length)
    }

    @Test(expected = IllegalArgumentException::class)
    fun jsonRejectsHttpSource() {
        KnowledgeFileImporter.parseJson(
            """{"schemaVersion":1,"source":{"id":"x","title":"Guide","url":"http://example.org","publisher":"P","language":"en","sourceType":"OFFICIAL","accessedAt":"2026-12-04T00:00:00Z","evidenceGroup":"g"},"sourceVersion":"1","claims":[{"id":"a","subject":"S","predicate":"P","value":"V","gameVersion":"1","language":"en","checkedAt":"2026-12-04T00:00:00Z"}]}"""
        )
    }

    @Test(expected = IllegalArgumentException::class)
    fun jsonRejectsDuplicateClaimIds() {
        val base = """{"schemaVersion":1,"source":{"id":"x","title":"Guide","url":"https://example.org","publisher":"P","language":"en","sourceType":"OFFICIAL","accessedAt":"2026-12-04T00:00:00Z","evidenceGroup":"g"},"sourceVersion":"1","claims":[{"id":"a","subject":"S","predicate":"P","value":"V","gameVersion":"1","language":"en","checkedAt":"2026-12-04T00:00:00Z"},{"id":"a","subject":"S","predicate":"P","value":"V","gameVersion":"1","language":"en","checkedAt":"2026-12-04T00:00:00Z"}]}"""
        KnowledgeFileImporter.parseJson(base)
    }

    @Test fun csvSupportsQuotedCommasAndForcesUnreviewed() {
        val csv = "id,subject,predicate,value,gameVersion,language,publishedAt,checkedAt,notes\n" +
            "claim-1,\"Hero, Alpha\",power,10,1.2,en,,2026-12-04T00:00:00Z,\"note, with comma\"\n"
        val pkg = KnowledgeFileImporter.parseCsv(csv, source, "csv-v1")
        assertEquals("Hero, Alpha", pkg.claims.single().subject)
        assertEquals("note, with comma", pkg.claims.single().notes)
        assertEquals(ClaimStatus.UNREVIEWED, pkg.claims.single().status)
    }

    @Test(expected = IllegalArgumentException::class)
    fun readLimitedRejectsOversizedFile() {
        KnowledgeFileImporter.readLimited(ByteArrayInputStream(ByteArray(KnowledgeFileImporter.MAX_FILE_BYTES + 1)))
    }
    @Test fun csvSourceIdentityIsStableForRepeatedImports() {
        val first = KnowledgeFileImporter.csvSourceIdFor("https://example.org/data.csv", "Publisher")
        val repeated = KnowledgeFileImporter.csvSourceIdFor("https://example.org/data.csv", "Publisher")
        val otherPublisher = KnowledgeFileImporter.csvSourceIdFor("https://example.org/data.csv", "Another publisher")
        assertEquals(first, repeated)
        assertNotEquals(first, otherPublisher)
    }

    @Test(expected = IllegalArgumentException::class)
    fun csvRejectsCharactersAfterClosingQuote() {
        val csv = "id,subject,predicate,value,gameVersion,language,publishedAt,checkedAt,notes\n" +
            "claim-1,\\"Hero\\"oops,power,10,1.2,en,,2026-12-04T00:00:00Z,note\n"
        KnowledgeFileImporter.parseCsv(csv, source, "csv-v1")
    }

}
