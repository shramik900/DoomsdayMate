package com.doomsdaymate.nativeapp.knowledge

/**
 * Conservative assessment policy. It does not invent facts or silently resolve conflicts.
 * "VERIFIED" requires either a primary source plus independent corroboration, or a
 * reproducible in-game experiment plus independent corroboration.
 */
object KnowledgeAuditor {
    fun assess(
        claim: KnowledgeClaim,
        sources: Collection<KnowledgeSource>,
        conflicts: Collection<ClaimConflict>
    ): ClaimAssessment {
        val linked = sources.filter { it.id in claim.sourceIds }
        val groups = linked.map { it.evidenceGroup }.toSet()
        val primary = linked.any { it.sourceType == SourceType.OFFICIAL || it.sourceType == SourceType.EXPERIMENT }
        val openConflicts = conflicts.filter {
            it.status == ConflictStatus.OPEN && claim.id in it.claimIds
        }.map { it.id }.toSet()

        val status = when {
            openConflicts.isNotEmpty() -> ClaimStatus.DISPUTED
            linked.isEmpty() -> ClaimStatus.UNREVIEWED
            groups.size >= 2 && primary -> ClaimStatus.VERIFIED
            else -> ClaimStatus.PARTIALLY_CONFIRMED
        }
        val explanation = when (status) {
            ClaimStatus.DISPUTED -> "Есть открытое противоречие; нельзя выдавать утверждение как установленный факт."
            ClaimStatus.VERIFIED -> "Есть первичный источник и независимое подтверждение."
            ClaimStatus.PARTIALLY_CONFIRMED -> "Доказательств недостаточно для статуса VERIFIED."
            else -> "Нет доступных источников для проверки."
        }
        return ClaimAssessment(status, groups.size, primary, openConflicts, explanation)
    }

    /** Safe answer policy: disputed, outdated and unreviewed claims are not factual answers. */
    fun canAnswerAsFact(status: ClaimStatus): Boolean = status == ClaimStatus.VERIFIED
}
