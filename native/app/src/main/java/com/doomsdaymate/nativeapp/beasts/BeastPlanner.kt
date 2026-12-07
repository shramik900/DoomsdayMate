package com.doomsdaymate.nativeapp.beasts

enum class BeastElement(val label: String) { FIRE("Огонь"), WATER("Вода"), GRASS("Трава"), PHYSICAL("Физический") }
enum class BeastChipSlot(val label: String) { BRAIN("Brain"), SPINE("Spine"), LEFT_ARM("Left Arm"), RIGHT_ARM("Right Arm"), LEFT_LEG("Left Leg"), RIGHT_LEG("Right Leg") }

object BeastPlanner {
    const val MAX_LEVEL = 100
    const val MAX_TIER = 13
    const val TOTAL_FRAGMENTS_TO_TIER_13 = 1200
    const val MAX_SUPPORT_INHERITANCE_PERCENT = 70
    fun chancePercent(value: Int): Double { val x = value.coerceAtLeast(0).toDouble(); return x / (x + 600.0) * 100.0 }
    fun fragmentsForNextTier(tier: Int): Int? = when (tier.coerceIn(0, MAX_TIER)) { in 0..6 -> 60; in 7..11 -> 120; 12 -> 180; else -> null }
    fun totalFragmentsSpent(tier: Int): Int { val t = tier.coerceIn(0, MAX_TIER); return when { t <= 7 -> t * 60; t <= 12 -> 420 + (t - 7) * 120; else -> 1200 } }
    fun fragmentsRemainingToMax(tier: Int) = (1200 - totalFragmentsSpent(tier)).coerceAtLeast(0)
    fun hasElementAdvantage(leader: BeastElement, opponent: BeastElement): Boolean = when (leader) {
        BeastElement.FIRE -> opponent == BeastElement.GRASS
        BeastElement.WATER -> opponent == BeastElement.FIRE
        BeastElement.GRASS -> opponent == BeastElement.WATER
        BeastElement.PHYSICAL -> false
    }
    fun supportInheritancePercent(value: Int) = value.coerceIn(0, MAX_SUPPORT_INHERITANCE_PERCENT)
    fun inheritedValue(supportValue: Double, percent: Int) = supportValue.coerceAtLeast(0.0) * supportInheritancePercent(percent) / 100.0
}
data class BeastAcquisitionSource(val title: String, val detail: String, val evidence: String)
object BeastAcquisitionGuide {
    val sources = listOf(
        BeastAcquisitionSource("Capture / Electronic Trapping", "Захват через Beast Base и задания героев.", "Стороннее руководство; проверять доступность в игре."),
        BeastAcquisitionSource("Beast Exploration", "Событийные контейнеры и фрагменты зверей.", "Стороннее руководство; награды зависят от ротации."),
        BeastAcquisitionSource("Biohazard Frenzy", "Bio-stabilizers, Off-Limits Exploration и Protovirus Fragments.", "Официальная механика обновления 1.41; текущую ротацию проверять в игре."),
        BeastAcquisitionSource("Wasteland Exploration", "Advanced Ruins Coffers и Secret Beast Fragment Choice Pod.", "Официальные заметки; содержимое зависит от версии."),
        BeastAcquisitionSource("Beast Invasion", "Этапные награды и материалы развития зверей.", "Официальные заметки подтверждают расширение до 100 областей / 1 000 этапов."),
        BeastAcquisitionSource("Chip Research", "Обычные и ограниченные исследования чипов.", "Источники и стоимость проверять по текущему экрану.")
    )
}
