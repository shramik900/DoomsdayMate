package com.doomsdaymate.nativeapp.survivors

/**
 * Manual, evidence-neutral planner. Game-specific survivor bonuses are never
 * inferred: synergy rules and weights must be entered from verified screens.
 */
data class SurvivorProfile(
    val id: String,
    val name: String,
    val role: String = "",
    val stats: Map<String, Double> = emptyMap(),
    val tags: Set<String> = emptySet()
) {
    init {
        require(id.isNotBlank())
        require(name.isNotBlank())
        require(stats.values.all { it.isFinite() && it >= 0.0 })
    }
}

data class SurvivorSynergyRule(
    val id: String,
    val memberIds: Set<String>,
    val label: String,
    val bonus: Double,
    val verified: Boolean = false
) {
    init {
        require(id.isNotBlank())
        require(memberIds.size >= 2)
        require(label.isNotBlank())
        require(bonus.isFinite() && bonus >= 0.0)
    }
}

data class SurvivorPlanResult(
    val members: List<SurvivorProfile>,
    val statTotals: Map<String, Double>,
    val appliedSynergies: List<SurvivorSynergyRule>,
    val synergyBonus: Double,
    val weightedScore: Double,
    val warnings: List<String>
)

object SurvivorPlanner {
    fun evaluate(
        candidates: List<SurvivorProfile>,
        selectedIds: Set<String>,
        statWeights: Map<String, Double>,
        synergyRules: List<SurvivorSynergyRule>,
        includeUnverifiedSynergies: Boolean = false
    ): SurvivorPlanResult {
        require(statWeights.values.all { it.isFinite() && it >= 0.0 })
        val duplicateIds = candidates.groupBy { it.id }.filterValues { it.size > 1 }.keys
        require(duplicateIds.isEmpty()) { "Duplicate survivor IDs: ${duplicateIds.joinToString()}" }
        val byId = candidates.associateBy { it.id }
        val members = selectedIds.mapNotNull(byId::get)
        val missing = selectedIds - byId.keys
        val totals = members.flatMap { it.stats.keys }.toSet().associateWith { key ->
            members.sumOf { it.stats[key] ?: 0.0 }
        }
        val applied = synergyRules.filter { rule ->
            (includeUnverifiedSynergies || rule.verified) && rule.memberIds.all(selectedIds::contains)
        }
        val bonus = applied.sumOf { it.bonus }
        val weighted = statWeights.entries.sumOf { (key, weight) ->
            (totals[key] ?: 0.0) * weight
        } + bonus
        val warnings = buildList {
            if (missing.isNotEmpty()) add("Не найдены участники: ${missing.joinToString()}")
            if (members.any { it.stats.isEmpty() }) add("У некоторых выживших нет введённых характеристик.")
            if (synergyRules.any { !it.verified && it.memberIds.all(selectedIds::contains) }) {
                add("Есть неподтверждённые связи; они не включены в расчёт.")
            }
            if (statWeights.isEmpty()) add("Веса характеристик не заданы: итоговый балл учитывает только подтверждённые бонусы связей.")
        }
        return SurvivorPlanResult(members, totals, applied, bonus, weighted, warnings)
    }

    /** Compare two manually assembled teams using the same weights and rules. */
    fun compare(
        left: SurvivorPlanResult,
        right: SurvivorPlanResult
    ): Map<String, Double> {
        val keys = left.statTotals.keys intersect right.statTotals.keys
        return keys.associateWith { key -> right.statTotals.getValue(key) - left.statTotals.getValue(key) }
    }
}

/** A named, locally persisted snapshot of a manually selected survivor team. */
data class SavedSurvivorTeam(
    val id: String,
    val name: String,
    val memberIds: Set<String>,
    val createdAtEpochMs: Long
) {
    init {
        require(id.isNotBlank())
        require(name.isNotBlank())
    }
}

data class SurvivorTeamComparison(
    val left: SurvivorPlanResult,
    val right: SurvivorPlanResult,
    val statDeltas: Map<String, Double>,
    val leftOnlyStats: Set<String>,
    val rightOnlyStats: Set<String>,
    val scoreDelta: Double
)

object SurvivorTeamLibrary {
    fun compare(left: SurvivorPlanResult, right: SurvivorPlanResult): SurvivorTeamComparison {
        val shared = left.statTotals.keys intersect right.statTotals.keys
        return SurvivorTeamComparison(
            left = left,
            right = right,
            statDeltas = shared.associateWith { key -> right.statTotals.getValue(key) - left.statTotals.getValue(key) },
            leftOnlyStats = left.statTotals.keys - right.statTotals.keys,
            rightOnlyStats = right.statTotals.keys - left.statTotals.keys,
            scoreDelta = right.weightedScore - left.weightedScore
        )
    }
}
