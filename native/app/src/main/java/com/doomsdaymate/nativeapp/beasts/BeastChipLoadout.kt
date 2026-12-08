package com.doomsdaymate.nativeapp.beasts

/** Manually verified chip data. No undocumented game rules or stat weights are inferred. */
data class BeastChip(
    val slot: BeastChipSlot,
    val name: String = "",
    val chipType: String? = null,
    val level: Int? = null,
    val rarity: String? = null,
    val primaryStat: String? = null,
    val primaryStatValue: Double? = null,
    val secondaryStats: Map<String, Double> = emptyMap(),
    val setId: String? = null,
    val source: String = "manual",
    val confidence: Double? = null
) {
    fun validationErrors(): List<String> = buildList {
        if (name.isBlank() && chipType.isNullOrBlank() && primaryStat.isNullOrBlank() && secondaryStats.isEmpty()) {
            add("Для чипа ${slot.label} не указаны характеристики.")
        }
        if (level != null && level < 0) add("Уровень чипа не может быть отрицательным.")
        if (confidence != null && (!confidence.isFinite() || confidence !in 0.0..1.0)) {
            add("Уверенность должна быть в диапазоне от 0 до 1.")
        }
        if (primaryStatValue != null && !primaryStatValue.isFinite()) {
            add("Значение основной характеристики должно быть конечным числом.")
        }
        if (secondaryStats.any { (key, value) -> key.isBlank() || !value.isFinite() }) {
            add("Названия характеристик должны быть заполнены, значения — конечными числами.")
        }
    }

    fun numericStats(): Map<String, Double> = buildMap {
        if (primaryStat != null && primaryStatValue != null) put(primaryStat, primaryStatValue)
        secondaryStats.forEach { (key, value) -> put(key, value) }
    }
}

/** Descriptive set metadata supplied by the user; undocumented bonuses are never assumed. */
data class BeastChipSetBonus(
    val setId: String,
    val title: String,
    val description: String,
    val requiredPieces: Int? = null
) {
    fun validationErrors(): List<String> = buildList {
        if (setId.isBlank()) add("Не указан идентификатор набора.")
        if (title.isBlank()) add("Не указано название бонуса набора.")
        if (requiredPieces != null && requiredPieces <= 0) add("Количество частей набора должно быть больше нуля.")
    }
}

data class BeastChipLoadout(
    val chips: List<BeastChip>,
    val setBonuses: List<BeastChipSetBonus> = emptyList()
) {
    val duplicateSlots: Set<BeastChipSlot>
        get() = chips.groupBy { it.slot }.filterValues { it.size > 1 }.keys

    val missingSlots: Set<BeastChipSlot>
        get() = BeastChipSlot.values().toSet() - chips.map { it.slot }.toSet()

    val isComplete: Boolean
        get() = chips.size == BeastChipSlot.values().size && duplicateSlots.isEmpty() &&
            missingSlots.isEmpty() && chips.all { it.validationErrors().isEmpty() }

    fun validationErrors(): List<String> = buildList {
        if (duplicateSlots.isNotEmpty()) add("Повторяются слоты: ${duplicateSlots.joinToString { it.label }}.")
        if (chips.size > BeastChipSlot.values().size) add("В комплекте больше шести чипов.")
        chips.forEach { addAll(it.validationErrors()) }
        setBonuses.forEach { addAll(it.validationErrors()) }
    }

    /** Sum only values explicitly entered under the same stat key. */
    fun statTotals(): Map<String, Double> {
        val totals = linkedMapOf<String, Double>()
        chips.forEach { chip ->
            chip.numericStats().forEach { (key, value) -> totals[key] = (totals[key] ?: 0.0) + value }
        }
        return totals
    }

    fun piecesForSet(setId: String): Int = chips.count { it.setId == setId }
}

data class BeastChipLoadoutComparison(
    val leftTotals: Map<String, Double>,
    val rightTotals: Map<String, Double>,
    /** Deltas exist only where both loadouts have an explicitly entered value. */
    val deltas: Map<String, Double>,
    val onlyLeftStats: Set<String>,
    val onlyRightStats: Set<String>
) {
    companion object {
        fun compare(left: BeastChipLoadout, right: BeastChipLoadout): BeastChipLoadoutComparison {
            val leftTotals = left.statTotals()
            val rightTotals = right.statTotals()
            val sharedKeys = (leftTotals.keys intersect rightTotals.keys).toSortedSet()
            val deltas = sharedKeys.associateWith { key -> rightTotals.getValue(key) - leftTotals.getValue(key) }
            return BeastChipLoadoutComparison(
                leftTotals = leftTotals,
                rightTotals = rightTotals,
                deltas = deltas,
                onlyLeftStats = leftTotals.keys - rightTotals.keys,
                onlyRightStats = rightTotals.keys - leftTotals.keys
            )
        }
    }
}
