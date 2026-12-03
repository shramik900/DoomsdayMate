package com.doomsdaymate.nativeapp.data

data class AutomationModule(
    val id: String,
    val title: String,
    val description: String,
    val defaultIntervalSeconds: Int,
    val defaultEnabled: Boolean = false
)

/**
 * Intervals transcribed from the user's DLSBotAndroid screenshots.
 * These are configuration defaults only; they do not authorize or trigger game actions.
 */
object AutomationCatalog {
    val modules = listOf(
        AutomationModule("prize_hunt", "Охота за призом", "Проверять охоту за призом", 3),
        AutomationModule("water_war", "Война за воду", "Проверять события войны за воду", 3),
        AutomationModule("healing", "Лечение", "Проверять лечение войск", 1),
        AutomationModule("shelter_resources", "Сбор ресурсов в убежище", "Собирать готовые ресурсы убежища", 180),
        AutomationModule("region_resources", "Сбор ресурсов в регионе", "Собирать ресурсы на карте", 300),
        AutomationModule("create_rallies", "Создавать сборы на разум", "Создавать доступные сборы", 360),
        AutomationModule("join_rallies", "Вступать в чужие рейды", "Проверять доступные рейды", 60),
        AutomationModule("zombie_hunt", "Охота на зомби", "Проверять охоту на зомби", 60),
        AutomationModule("shelter_buffs", "Активировать бафы в убежище", "Проверять доступные усиления", 3600),
        AutomationModule("alliance_help", "Нажимать кнопку помощи", "Помогать участникам альянса", 60),
        AutomationModule("police_station", "Полицейский участок", "Запускать поиск в полицейском участке", 300),
        AutomationModule("radar", "Радар", "Проверять доступные задания радара", 180, false),
        AutomationModule("alliance_tech", "Взносы в технологии", "Делать взносы в технологии альянса", 900),
        AutomationModule("alliance_gifts", "Подарки", "Собирать подарки альянса", 600),
        AutomationModule("garage", "Гараж", "Запускать производство в гараже", 300),
        AutomationModule("mysterious_merchant", "Скупать всё у торговца", "Покупать доступные предметы у торговца", 900),
        AutomationModule("troop_training", "Тренировка войск", "Запускать тренировку войск", 3600),
        AutomationModule("mail", "Сбор почты", "Проверять и собирать вложения почты", 3600)
    )

    // Individual event entries; intervals mean how often to check availability, not event duration.
    val events = listOf(
        AutomationModule("event_arms_race", "Гонка вооружений", "Проверять текущий этап и доступные награды", 300),
        AutomationModule("event_titans", "Титаны", "Проверять попытки, бой и награды", 300),
        AutomationModule("event_wasteland_exploration", "Исследование пустоши", "Проверять задания исследования пустоши", 300),
        AutomationModule("event_island_raid", "Рейд на остров", "Проверять регистрацию, этапы и награды", 300),
        AutomationModule("event_archipelago_raid", "Рейд на архипелаг", "Проверять этапы рейда и состояние отрядов", 300),
        AutomationModule("event_district_showdown", "Районное противостояние", "Проверять расписание и задания соревнования", 300),
        AutomationModule("event_rustwaste_conquest", "Завоевание ржавых пустошей", "Проверять доступность и текущие цели", 300),
        AutomationModule("event_extreme_showdown", "Экстремальное противостояние", "Проверять доступность и награды", 300),
        AutomationModule("event_zvirus_adventure", "Приключение «Z-вирус»", "Проверять этапы приключения и награды", 300),
        AutomationModule("event_biochemical_beasts", "Биохимические звери", "Проверять попытки и доступные награды", 300),
        AutomationModule("event_harbor_salvage", "Спасение грузов в гавани", "Проверять ящики и доступные припасы", 300),
        AutomationModule("event_seasonal", "Сезонные события", "Проверять активные временные события", 300)
    )

    val allModules: List<AutomationModule> get() = modules + events
}
