package com.doomsdaymate.nativeapp.knowledge

import java.time.Instant

/** Source-backed fact. Claims are never considered verified merely because they were imported. */
data class KnowledgeClaim(
    val id: String,
    val subject: String,
    val predicate: String,
    val value: String,
    val gameVersion: String,
    val language: String,
    val sourceIds: Set<String>,
    val publishedAt: Instant?,
    val checkedAt: Instant,
    val status: ClaimStatus,
    val notes: String = ""
) {
    init {
        require(id.isNotBlank() && subject.isNotBlank() && predicate.isNotBlank() && value.isNotBlank())
        require(gameVersion.isNotBlank() && language.isNotBlank())
        require(sourceIds.isNotEmpty()) { "A claim must reference at least one source" }
    }
}

data class KnowledgeSource(
    val id: String,
    val title: String,
    val url: String,
    val publisher: String,
    val language: String,
    val sourceType: SourceType,
    val publishedAt: Instant?,
    val accessedAt: Instant,
    /** Stable publisher/content identity used to avoid counting mirrors as independent evidence. */
    val evidenceGroup: String
) {
    init {
        require(id.isNotBlank() && title.isNotBlank() && publisher.isNotBlank())
        require(url.startsWith("https://") || url.startsWith("http://"))
        require(language.isNotBlank() && evidenceGroup.isNotBlank())
    }
}

enum class SourceType { OFFICIAL, DATABASE, COMMUNITY, VIDEO, EXPERIMENT, OTHER }
enum class ClaimStatus { UNREVIEWED, PARTIALLY_CONFIRMED, VERIFIED, DISPUTED, OUTDATED, REJECTED }
enum class ConflictStatus { OPEN, RESOLVED }

data class ClaimConflict(
    val id: String,
    val claimIds: Set<String>,
    val explanation: String,
    val status: ConflictStatus = ConflictStatus.OPEN,
    val resolution: String? = null,
    val resolvedAt: Instant? = null
) {
    init {
        require(id.isNotBlank() && claimIds.size >= 2 && explanation.isNotBlank())
        require(status != ConflictStatus.RESOLVED || (!resolution.isNullOrBlank() && resolvedAt != null))
    }
}

data class ClaimAssessment(
    val status: ClaimStatus,
    val independentEvidenceGroups: Int,
    val hasPrimarySource: Boolean,
    val openConflictIds: Set<String>,
    val explanation: String
)
