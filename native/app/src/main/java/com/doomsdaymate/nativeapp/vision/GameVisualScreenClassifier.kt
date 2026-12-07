package com.doomsdaymate.nativeapp.vision

import java.util.Locale

/**
 * Conservative visual-only classifier. It consumes detector/template labels,
 * never OCR text, and returns evidence rather than an actionable instruction.
 *
 * A screen is accepted only when at least two distinct visual signals agree.
 * Repeated detections of one label cannot inflate the score. Ambiguous screens
 * and weak detections remain UNKNOWN.
 */
object GameVisualScreenClassifier {
    enum class Screen {
        SHELTER,
        WORLD_MAP,
        HEROES,
        ALLIANCE,
        RADAR,
        MYSTERIOUS_TRADER,
        REFINERY,
        TROOP_TRAINING,
        RESOURCES,
        REWARD_CHESTS,
        BEAST_HUNT,
        EVENTS,
        UNKNOWN
    }

    data class Result(
        val screen: Screen,
        val confidence: Float,
        val matchedSignals: Set<String>
    ) {
        val recognized: Boolean get() = screen != Screen.UNKNOWN
    }

    private data class Profile(
        val screen: Screen,
        val aliases: Set<String>
    )

    private val profiles = listOf(
        Profile(Screen.SHELTER, setOf(
            "building_hq", "building_shelter", "building_barracks",
            "icon_garage", "icon_hospital", "icon_police_station",
            "building_wall", "building_warehouse"
        )),
        Profile(Screen.WORLD_MAP, setOf(
            "map_marker", "world_map_marker", "resource_node",
            "icon_zombie", "zombie_target", "radar_map_marker"
        )),
        Profile(Screen.HEROES, setOf(
            "hero_portrait", "hero_skill", "hero_fragment",
            "hero_equipment", "hero_badge"
        )),
        Profile(Screen.ALLIANCE, setOf(
            "alliance_gift", "alliance_help", "alliance_member",
            "alliance_tech", "alliance_donation", "alliance_flag"
        )),
        Profile(Screen.RADAR, setOf(
            "radar_station", "radar_task", "radar_scan",
            "radar_target", "icon_radar_task"
        )),
        Profile(Screen.MYSTERIOUS_TRADER, setOf(
            "trader_panel", "trader_offer", "merchant_portrait",
            "trader_currency", "offer_discount", "mysterious_trader"
        )),
        Profile(Screen.REFINERY, setOf(
            "refinery_building", "refinery_icon", "smelting",
            "furnace", "alloy", "blacksmith"
        )),
        Profile(Screen.TROOP_TRAINING, setOf(
            "troop_training", "training_queue", "soldier_training",
            "barracks_training", "troop_icon"
        )),
        Profile(Screen.RESOURCES, setOf(
            "icon_resource_food", "icon_resource_wood", "icon_resource_steel",
            "icon_resource_oil", "resource_food", "resource_wood",
            "resource_steel", "resource_oil", "resource_panel"
        )),
        Profile(Screen.REWARD_CHESTS, setOf(
            "icon_reward_chest", "reward_chest", "gift_chest",
            "chest_gold", "chest_silver", "alliance_chest"
        )),
        Profile(Screen.BEAST_HUNT, setOf(
            "beast_marker", "infected_beast", "beast_target",
            "monster_marker", "beast_hunt"
        )),
        Profile(Screen.EVENTS, setOf(
            "event_badge", "event_banner", "calendar_event",
            "event_icon", "event_reward", "event_panel"
        ))
    )

    private val normalizedProfiles = profiles.map { profile ->
        profile.screen to profile.aliases.map(::normalize).toSet()
    }

    /**
     * @param icons icon detections from the current frame (YOLO or reviewed
     * template matching). Coordinates are retained by ScreenIcon but this
     * first conservative pass scores distinct semantic labels only.
     * @param minimumConfidence ignore detections below this confidence.
     */
    fun classify(
        icons: List<ScreenIcon>,
        minimumConfidence: Float = 0.72f
    ): Result {
        if (!minimumConfidence.isFinite() || minimumConfidence !in 0f..1f) {
            return unknown()
        }

        val validDetections = icons.filter {
            it.confidence.isFinite() && it.confidence >= minimumConfidence &&
                it.confidence <= 1f && normalize(it.label).isNotBlank()
        }
        val labels = validDetections.map { normalize(it.label) }.toSet()

        if (labels.isEmpty()) return unknown()

        val scores = normalizedProfiles.mapNotNull { (screen, aliases) ->
            val matched = labels.filter { label ->
                label in aliases || aliases.any { alias ->
                    label.startsWith("${alias}_") || label.endsWith("_${alias}")
                }
            }.toSet()
            if (matched.size >= 2) screen to matched else null
        }

        if (scores.isEmpty()) return unknown()
        val highest = scores.maxOf { it.second.size }
        val winners = scores.filter { it.second.size == highest }
        if (winners.size != 1) return unknown()

        val (screen, matched) = winners.single()
        // Confidence reflects both detector certainty and agreement count.
        val detectorMean = validDetections.asSequence()
            .filter { normalize(it.label) in matched }
            .map { it.confidence }
            .average()
            .toFloat()
        val agreement = (matched.size / 3f).coerceIn(0.67f, 1f)
        return Result(screen, (detectorMean * agreement).coerceIn(0f, 1f), matched)
    }

    private fun unknown() = Result(Screen.UNKNOWN, 0f, emptySet())

    private fun normalize(value: String): String = value.trim()
        .lowercase(Locale.ROOT)
        .replace('-', '_')
        .replace(' ', '_')
        .replace(Regex("_+"), "_")
}
