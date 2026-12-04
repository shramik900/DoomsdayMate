package com.doomsdaymate.nativeapp.knowledge

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.Instant

class KnowledgeAuditorTest {
    private val now = Instant.parse("2026-12-04T00:00:00Z")
    private fun claim(ids: Set<String>) = KnowledgeClaim(
        id = "hero.skill.damage", subject = "Example hero", predicate = "skill damage",
        value = "example value", gameVersion = "1.63.0", language = "en",
        sourceIds = ids, publishedAt = now, checkedAt = now, status = ClaimStatus.UNREVIEWED
    )
    private fun source(id: String, group: String, type: SourceType) = KnowledgeSource(
        id = id, title = id, url = "https://example.org/$id", publisher = id,
        language = "en", sourceType = type, publishedAt = now, accessedAt = now,
        evidenceGroup = group
    )

    @Test fun oneSourceIsNotVerified() {
        val result = KnowledgeAuditor.assess(
            claim(setOf("a")), listOf(source("a", "publisher-a", SourceType.OFFICIAL)), emptyList()
        )
        assertEquals(ClaimStatus.PARTIALLY_CONFIRMED, result.status)
        assertFalse(KnowledgeAuditor.canAnswerAsFact(result.status))
    }

    @Test fun independentPrimaryAndCorroboratingSourceCanVerify() {
        val result = KnowledgeAuditor.assess(
            claim(setOf("a", "b")),
            listOf(
                source("a", "official-release", SourceType.OFFICIAL),
                source("b", "independent-wiki", SourceType.DATABASE)
            ), emptyList()
        )
        assertEquals(ClaimStatus.VERIFIED, result.status)
        assertTrue(KnowledgeAuditor.canAnswerAsFact(result.status))
    }

    @Test fun mirrorDoesNotCountAsIndependentEvidence() {
        val result = KnowledgeAuditor.assess(
            claim(setOf("a", "b")),
            listOf(
                source("a", "same-original-post", SourceType.OFFICIAL),
                source("b", "same-original-post", SourceType.COMMUNITY)
            ), emptyList()
        )
        assertEquals(ClaimStatus.PARTIALLY_CONFIRMED, result.status)
    }

    @Test fun openConflictAlwaysBlocksVerification() {
        val conflict = ClaimConflict("conflict-1", setOf("hero.skill.damage", "other.claim"),
            "Sources report different values")
        val result = KnowledgeAuditor.assess(
            claim(setOf("a", "b")),
            listOf(
                source("a", "official-release", SourceType.OFFICIAL),
                source("b", "independent-wiki", SourceType.DATABASE)
            ), listOf(conflict)
        )
        assertEquals(ClaimStatus.DISPUTED, result.status)
        assertFalse(KnowledgeAuditor.canAnswerAsFact(result.status))
    }
}
