package com.doomsdaymate.nativeapp.beasts

/**
 * Converts already-recognized OCR text into advisory Beast Base fields.
 * It never authorizes taps, upgrades, recycling, or resource spending.
 *
 * The parser deliberately requires an explicit label next to every number:
 * generic numbers on a screen are not treated as beast stats.
 */
data class BeastOcrSnapshot(
    val screenKind: BeastOcrScreenKind,
    val name: String? = null,
    val level: Int? = null,
    val tier: Int? = null,
    val fragments: Int? = null,
    val crit: Int? = null,
    val combo: Int? = null,
    val counter: Int? = null,
    val element: BeastElement? = null,
    val chipValues: Map<BeastChipSlot, Int> = emptyMap(),
    val warnings: List<String> = emptyList(),
    val requiresReview: Boolean = true
)

enum class BeastOcrScreenKind { BEAST_PROFILE, CHIP_DETAILS, UNKNOWN }

object BeastScreenOcrParser {
    private val levelPattern = Regex("(?iu)(?:level|уров(?:ень|ня))\\s*[:：#-]?\\s*(\\d{1,3})(?!\\d)")
    private val tierPattern = Regex("(?iu)(?:tier|rank|ранг|звезд(?:а|ы)?)\\s*[:：#-]?\\s*(\\d{1,2})(?!\\d)")
    private val fragmentsPattern = Regex("(?iu)(?:fragments?|фрагмент(?:ы|ов)?)\\s*[:：#-]?\\s*(\\d{1,6})(?!\\d)")
    private val critPattern = Regex("(?iu)\\bcrit(?:ical)?\\b\\s*[:：#-]?\\s*(\\d{1,6})(?!\\d)")
    private val comboPattern = Regex("(?iu)\\bcombo\\b\\s*[:：#-]?\\s*(\\d{1,6})(?!\\d)")
    private val counterPattern = Regex("(?iu)\\bcounter\\b\\s*[:：#-]?\\s*(\\d{1,6})(?!\\d)")
    private val namePattern = Regex("(?ium)^\\s*(?:beast(?:\\s+name)?|зверь)\\s*[:：-]\\s*([^\\r\\n|]{2,40})")
    private val chipPatterns = mapOf(
        BeastChipSlot.BRAIN to Regex("(?iu)\\bbrain\\b\\s*[:：#-]?\\s*(\\d{1,6})(?!\\d)"),
        BeastChipSlot.SPINE to Regex("(?iu)\\bspine\\b\\s*[:：#-]?\\s*(\\d{1,6})(?!\\d)"),
        BeastChipSlot.LEFT_ARM to Regex("(?iu)(?:left\\s+arm|левая\\s+рука)\\s*[:：#-]?\\s*(\\d{1,6})(?!\\d)"),
        BeastChipSlot.RIGHT_ARM to Regex("(?iu)(?:right\\s+arm|правая\\s+рука)\\s*[:：#-]?\\s*(\\d{1,6})(?!\\d)"),
        BeastChipSlot.LEFT_LEG to Regex("(?iu)(?:left\\s+leg|левая\\s+нога)\\s*[:：#-]?\\s*(\\d{1,6})(?!\\d)"),
        BeastChipSlot.RIGHT_LEG to Regex("(?iu)(?:right\\s+leg|правая\\s+нога)\\s*[:：#-]?\\s*(\\d{1,6})(?!\\d)")
    )

    fun parse(ocrText: String): BeastOcrSnapshot {
        val text = ocrText.replace('：', ':').trim()
        if (text.isBlank()) return BeastOcrSnapshot(BeastOcrScreenKind.UNKNOWN, warnings = listOf("OCR не распознал текст."))

        val profileSignal = namePattern.containsMatchIn(text) ||
            Regex("(?iu)\\bbeast(?:\\s+base)?\\b|\\blevel\\b|\\brank\\b|уров(?:ень|ня)|ранг").containsMatchIn(text)
        val chipValues = chipPatterns.mapNotNull { (slot, pattern) ->
            extract(pattern, text)?.takeIf { it in 0..1_000_000 }?.let { slot to it }
        }.toMap()
        val chipSignal = chipValues.isNotEmpty() || text.contains("chip", true) || text.contains("чип", true)
        val kind = when {
            chipSignal && !profileSignal -> BeastOcrScreenKind.CHIP_DETAILS
            profileSignal -> BeastOcrScreenKind.BEAST_PROFILE
            else -> BeastOcrScreenKind.UNKNOWN
        }

        val warnings = mutableListOf<String>()
        val level = bounded("уровень", extract(levelPattern, text), 1, BeastPlanner.MAX_LEVEL, warnings)
        val tier = bounded("ранг", extract(tierPattern, text), 0, BeastPlanner.MAX_TIER, warnings)
        val fragments = bounded("фрагменты", extract(fragmentsPattern, text), 0, 1_000_000, warnings)
        val crit = bounded("CRIT", extract(critPattern, text), 0, 1_000_000, warnings)
        val combo = bounded("Combo", extract(comboPattern, text), 0, 1_000_000, warnings)
        val counter = bounded("Counter", extract(counterPattern, text), 0, 1_000_000, warnings)

        val name = namePattern.find(text)?.groupValues?.getOrNull(1)?.trim()
            ?.takeIf { it.isNotBlank() && !it.matches(Regex("\\d+")) }
        val element = when {
            Regex("(?iu)\\bfire\\b|огонь").containsMatchIn(text) -> BeastElement.FIRE
            Regex("(?iu)\\bwater\\b|вода").containsMatchIn(text) -> BeastElement.WATER
            Regex("(?iu)\\bgrass\\b|трава").containsMatchIn(text) -> BeastElement.GRASS
            Regex("(?iu)\\bphysical\\b|физическ").containsMatchIn(text) -> BeastElement.PHYSICAL
            else -> null
        }
        if (kind == BeastOcrScreenKind.UNKNOWN) warnings += "Тип экрана зверя не подтверждён."
        if (level == null && tier == null && fragments == null && crit == null && combo == null &&
            counter == null && chipValues.isEmpty()) warnings += "Не найдено ни одного поля с явной подписью."
        warnings += "Результат OCR предварительный: сверьте значения с игровым экраном."
        return BeastOcrSnapshot(
            screenKind = kind, name = name, level = level, tier = tier,
            fragments = fragments, crit = crit, combo = combo, counter = counter,
            element = element, chipValues = chipValues, warnings = warnings.distinct()
        )
    }

    private fun extract(pattern: Regex, text: String): Int? {
        val matches = pattern.findAll(text).mapNotNull { it.groupValues.getOrNull(1)?.toIntOrNull() }.toList()
        return matches.distinct().singleOrNull()
    }

    private fun bounded(
        label: String,
        value: Int?,
        min: Int,
        max: Int,
        warnings: MutableList<String>
    ): Int? {
        if (value == null) return null
        if (value !in min..max) {
            warnings += "Значение $label=$value вне допустимого диапазона $min–$max и отброшено."
            return null
        }
        return value
    }
}
