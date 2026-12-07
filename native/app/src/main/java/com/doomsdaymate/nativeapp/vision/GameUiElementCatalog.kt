package com.doomsdaymate.nativeapp.vision

import java.util.Locale

/** Which independent vision channel can provide evidence for an element. */
enum class UiDetectionChannel {
    OCR,
    YOLO,
    TEMPLATE,
    OCR_AND_TEMPLATE,
    YOLO_AND_OCR
}

/**
 * Semantic lookup table for common Doomsday: Last Survivors controls and icons.
 *
 * Labels are recognition targets, not proof that a control is clickable. This
 * catalogue deliberately never authorizes taps; SafeActionGate remains the
 * final fail-closed boundary and requires a fresh verified screen plus the
 * user's confirmation.
 */
data class GameUiElement(
    val id: String,
    val title: String,
    val screenIds: Set<String>,
    val aliases: Set<String>,
    val channel: UiDetectionChannel,
    val minimumConfidence: Float,
    val isActionCandidate: Boolean = false
)

object GameUiElementCatalog {
    val all: List<GameUiElement> = listOf(
        GameUiElement("button_use", "Кнопка «Использовать»", setOf("home", "inventory", "event"),
            setOf("использовать", "use", "button_use"), UiDetectionChannel.OCR_AND_TEMPLATE, 0.92f, true),
        GameUiElement("button_ok", "Кнопка «ОК»", setOf("dialog", "event", "home", "world_map"),
            setOf("ок", "ok", "button_ok", "подтвердить"), UiDetectionChannel.OCR_AND_TEMPLATE, 0.94f, true),
        GameUiElement("button_march", "Кнопка «Марш»", setOf("world_map", "squad_dispatch"),
            setOf("марш", "march", "button_march"), UiDetectionChannel.OCR_AND_TEMPLATE, 0.94f, true),
        GameUiElement("button_pickup", "Кнопка «Подбор»", setOf("world_map", "resource_node"),
            setOf("подбор", "собрать", "pickup", "button_pickup"), UiDetectionChannel.OCR_AND_TEMPLATE, 0.93f, true),
        GameUiElement("button_help", "Кнопка помощи альянсу", setOf("alliance", "alliance_help"),
            setOf("помощь", "помочь", "help", "button_help"), UiDetectionChannel.OCR_AND_TEMPLATE, 0.92f, true),
        GameUiElement("button_heal", "Кнопка лечения", setOf("hospital", "shelter"),
            setOf("лечить", "лечение", "исцелить", "heal", "button_heal"), UiDetectionChannel.OCR_AND_TEMPLATE, 0.93f, true),
        GameUiElement("button_search", "Кнопка поиска", setOf("police_station", "radar", "world_map"),
            setOf("поиск", "искать", "search", "button_search"), UiDetectionChannel.OCR_AND_TEMPLATE, 0.92f, true),
        GameUiElement("button_close", "Кнопка закрытия", setOf("dialog", "event", "inventory", "home"),
            setOf("закрыть", "close", "крестик", "button_close"), UiDetectionChannel.TEMPLATE, 0.96f, true),
        GameUiElement("button_cancel", "Кнопка отмены", setOf("dialog", "squad_dispatch", "event"),
            setOf("отмена", "назад", "cancel", "button_cancel"), UiDetectionChannel.OCR_AND_TEMPLATE, 0.94f, true),
        GameUiElement("button_rally", "Кнопка сбора / рейда", setOf("world_map", "rally"),
            setOf("сбор", "рейд", "rally", "button_rally"), UiDetectionChannel.OCR_AND_TEMPLATE, 0.94f, true),
        GameUiElement("icon_resource_food", "Ресурс: еда", setOf("world_map", "shelter", "resource_node"),
            setOf("еда", "food", "resource_food"), UiDetectionChannel.YOLO_AND_OCR, 0.70f),
        GameUiElement("icon_resource_wood", "Ресурс: древесина", setOf("world_map", "shelter", "resource_node"),
            setOf("древесина", "дерево", "wood", "resource_wood"), UiDetectionChannel.YOLO_AND_OCR, 0.70f),
        GameUiElement("icon_resource_steel", "Ресурс: сталь", setOf("world_map", "shelter", "resource_node"),
            setOf("сталь", "steel", "resource_steel"), UiDetectionChannel.YOLO_AND_OCR, 0.70f),
        GameUiElement("icon_resource_oil", "Ресурс: нефть", setOf("world_map", "shelter", "resource_node"),
            setOf("нефть", "oil", "resource_oil"), UiDetectionChannel.YOLO_AND_OCR, 0.70f),
        GameUiElement("icon_zombie", "Зомби / цель охоты", setOf("world_map", "zombie_hunt"),
            setOf("зомби", "zombie", "zombie_target"), UiDetectionChannel.YOLO, 0.72f),
        GameUiElement("icon_radar_task", "Маркер задания радара", setOf("world_map", "radar"),
            setOf("радар", "задание радара", "radar_task"), UiDetectionChannel.YOLO_AND_OCR, 0.72f),
        GameUiElement("icon_reward_chest", "Сундук награды", setOf("home", "event", "alliance"),
            setOf("сундук", "награда", "reward_chest", "gift_chest"), UiDetectionChannel.YOLO, 0.74f),
        GameUiElement("icon_notification", "Значок нового события", setOf("home", "alliance", "event"),
            setOf("уведомление", "красная точка", "notification_badge"), UiDetectionChannel.YOLO, 0.78f),
        GameUiElement("icon_hospital_bandage", "Значок лечения / госпиталя", setOf("home", "hospital"),
            setOf("бинт", "госпиталь", "лечение", "hospital_bandage"), UiDetectionChannel.YOLO, 0.76f),
        GameUiElement("icon_alliance_gift", "Подарок альянса", setOf("alliance", "home"),
            setOf("подарок альянса", "alliance_gift"), UiDetectionChannel.YOLO, 0.74f),
        GameUiElement("icon_garage", "Значок гаража", setOf("shelter", "garage"),
            setOf("гараж", "garage"), UiDetectionChannel.YOLO_AND_OCR, 0.72f),
        GameUiElement("icon_police_station", "Значок полицейского участка", setOf("shelter", "police_station"),
            setOf("полицейский участок", "участок", "police_station"), UiDetectionChannel.YOLO_AND_OCR, 0.72f),
        GameUiElement("panel_shelter", "Экран убежища", setOf("shelter", "home"),
            setOf("убежище", "shelter", "главный экран"), UiDetectionChannel.OCR_AND_TEMPLATE, 0.90f),
        GameUiElement("panel_world_map", "Карта мира", setOf("world_map"),
            setOf("карта мира", "регион", "world map", "world_map"), UiDetectionChannel.OCR_AND_TEMPLATE, 0.92f),
        GameUiElement("panel_alliance", "Раздел альянса", setOf("alliance"),
            setOf("альянс", "участники", "технологии альянса", "alliance"), UiDetectionChannel.OCR, 0.90f),
        GameUiElement("panel_radar", "Экран радара", setOf("radar"),
            setOf("радар", "задания радара", "radar"), UiDetectionChannel.OCR_AND_TEMPLATE, 0.90f),
        GameUiElement("panel_hospital", "Экран госпиталя", setOf("hospital"),
            setOf("госпиталь", "раненые", "лечение войск", "hospital"), UiDetectionChannel.OCR_AND_TEMPLATE, 0.90f),
        GameUiElement("panel_mysterious_trader", "Таинственный торговец", setOf("mysterious_trader"),
            setOf("таинственный торговец", "торговец", "mysterious trader"), UiDetectionChannel.OCR, 0.90f)
    )

    private val byId = all.associateBy { it.id }
    private val byAlias = all.flatMap { element ->
        (element.aliases + element.id).map { normalize(it) to element }
    }.groupBy({ it.first }, { it.second })

    init {
        require(byId.size == all.size) { "Duplicate UI element id" }
        require(all.all { it.minimumConfidence.isFinite() && it.minimumConfidence in 0.60f..1.0f }) {
            "UI element confidence must be between 0.60 and 1.0"
        }
    }

    fun find(idOrAlias: String): GameUiElement? =
        byAlias[normalize(idOrAlias)]?.distinctBy { it.id }?.singleOrNull()

    fun forScreen(screenId: String): List<GameUiElement> =
        all.filter { screenId in it.screenIds }

    fun detectorLabels(): Set<String> =
        all.filter { it.channel == UiDetectionChannel.YOLO || it.channel == UiDetectionChannel.YOLO_AND_OCR }
            .mapTo(linkedSetOf()) { it.id }

    /** No catalogue entry can independently authorize a screen tap. */
    fun mayTap(element: GameUiElement): Boolean = false

    private fun normalize(value: String): String = value.trim()
        .lowercase(Locale.ROOT)
        .replace('ё', 'е')
        .replace(Regex("\\s+"), " ")
}
