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
        AutomationModule("region_resources", "Сбор ресурсов в регионе", "Отряд «0» — стандартный выбор игры. При ручном выборе использовать только указанный отряд; занятые отряды не отзывать.", 300),
        AutomationModule("create_rallies", "Создавать сборы на разум", "Создавать доступные сборы", 360),
        AutomationModule("join_rallies", "Вступать в чужие рейды", "Проверять доступные рейды", 60),
        AutomationModule("zombie_hunt", "Охота на зомби", "Отряд «0» — стандартный выбор игры. При ручном выборе использовать только указанный отряд; занятые отряды не отзывать.", 60),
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
        AutomationModule("event_arms_race", "Гонка вооружений", "Проверять текущий этап, очки и сундуки", 300),
        AutomationModule("event_district_showdown", "Районное противостояние", "Проверять регистрацию, расписание, этапы, задания и награды", 300),
        AutomationModule("event_titans", "Титаны и экспедиция титанов", "Проверять экспедиции, попытки, урон и награды", 300),
        AutomationModule("event_wasteland_exploration", "Исследование пустоши", "Проверять задания, руины, звёзды и награды", 300),
        AutomationModule("event_island_raid", "Рейд на остров", "Проверять регистрацию, этапы и награды", 300),
        AutomationModule("event_archipelago_raid", "Рейд на архипелаг", "Проверять регистрацию, этапы, туман войны и награды", 300),
        AutomationModule("event_rustwaste_conquest", "Завоевание ржавых пустошей", "Проверять регистрацию, расписание и цели", 300),
        AutomationModule("event_extreme_showdown", "Экстремальное противостояние", "Проверять регистрацию, этапы и награды", 300),
        AutomationModule("event_genesis_war_legacy", "Война «Генезис»", "Проверять архивные или доступные в регионе активности", 300),
        AutomationModule("event_jungle_crisis", "Кризис в джунглях", "Проверять регистрацию, задания, поддержку и награды", 300),
        AutomationModule("event_pompeii", "Восстановление Помпеи", "Проверять этапы поля боя, сезон и награды", 300),
        AutomationModule("event_pompeii_glory", "Лига славы Помпеи", "Проверять лигу, матчи, прогнозы и награды", 300),
        AutomationModule("event_alliance_league", "Лига альянса", "Проверять регистрацию, миссии и рейтинг альянса", 300),
        AutomationModule("event_alliance_events", "События альянса", "Проверять все доступные активности и награды альянса", 300),
        AutomationModule("event_arms_race_side", "Этапы гонки вооружений", "Проверять ежедневную тему и награды этапов", 300),
        AutomationModule("event_endless_war", "Бесконечная война", "Проверять фазы, очки прогресса и рейтинг", 300),
        AutomationModule("event_zombie_onslaught", "Натиск зомби", "Проверять ежедневные цели уничтожения зомби и награды", 300),
        AutomationModule("event_beast_invasion", "Вторжение биохимических зверей", "Проверять области, этапы, подавление и награды", 300),
        AutomationModule("event_biohazard_frenzy", "Биологическая тревога", "Проверять активности обновлённого испытания пустоши", 300),
        AutomationModule("event_wasteland_challenge", "Испытание пустоши", "Проверять входящие в цикл испытания и награды", 300),
        AutomationModule("event_heroic_mission", "Героическая миссия", "Проверять задания героев, сборы и награды", 300),
        AutomationModule("event_top_commander", "Лучший командир", "Проверять тему дня, очки и рейтинг", 300),
        AutomationModule("event_rnd_specialist", "Специалист по исследованиям", "Проверять задания развития и рейтинговые награды", 300),
        AutomationModule("event_ark_tomorrow", "Ковчег будущего", "Проверять миссии строительства, запасов и тренировки", 300),
        AutomationModule("event_doomsday_utopia", "Утопия Судного дня", "Проверять ежедневные задания и этапные награды", 300),
        AutomationModule("event_great_rebates", "Большие скидки", "Проверять миссии события и доступные награды", 300),
        AutomationModule("event_bountiful_oasis", "Изобильный оазис", "Проверять ежедневные задания и награды", 300),
        AutomationModule("event_ultimate_rally", "Решающий сбор", "Проверять задания события и награды", 300),
        AutomationModule("event_headquarters_construction", "Строительство штаб-квартиры", "Проверять этапы повышения уровня штаба", 300),
        AutomationModule("event_horde_defense", "Оборона орды", "Проверять расписание кооперативного боя и награды", 300),
        AutomationModule("event_off_limits_war", "Война вне границ", "Проверять регистрацию, расписание и награды поля боя", 300),
        AutomationModule("event_titan_approaches", "Приближение титанов", "Проверять этапы и награды события титанов", 300),
        AutomationModule("event_fishing_tournament", "Рыболовный турнир", "Проверять попытки, коллекцию и награды", 300),
        AutomationModule("event_harbor_salvage", "Спасение грузов в гавани", "Проверять ящики, автосбор и припасы", 300),
        AutomationModule("event_zvirus_adventure", "Приключение «Z-вирус»", "Проверять этапы приключения и награды", 300),
        AutomationModule("event_biochemical_beasts", "Биохимические звери", "Проверять попытки, задания и награды", 300),
        AutomationModule("event_bounty_ground", "Поле наград", "Проверять доступные цели, попытки и награды", 300),
        AutomationModule("event_memory_lane", "Память о прошлом", "Проверять доступные этапы и награды", 300),
        AutomationModule("event_harvest_festival", "Праздник урожая", "Проверять сезонные задания, ресурсы события и обмен", 300),
        AutomationModule("event_all_star_night", "Ночь всех звёзд", "Проверять участие, очки, рейтинг и награды", 300),
        AutomationModule("event_undead_bride", "Невеста нежити", "Проверять тематическую серию и временные задания", 300),
        AutomationModule("event_eternal_night_vow", "Клятва вечной ночи", "Проверять тематические задания и награды", 300),
        AutomationModule("event_pinnacle_glory", "Вершина славы", "Проверять поддержку финалистов и награды", 300),
        AutomationModule("event_odysseus_returns", "Возвращение Одиссея", "Проверять этапы сезонной серии", 300),
        AutomationModule("event_fairy_tail", "Коллаборация Fairy Tail", "Проверять временные задания и обмен", 300),
        AutomationModule("event_seven_deadly_sins", "Коллаборация Семь смертных грехов", "Проверять временные задания и награды", 300),
        AutomationModule("event_ghost_in_shell", "Коллаборация Призрак в доспехах", "Проверять временные задания и награды", 300),
        AutomationModule("event_attack_titan", "Коллаборация Атака титанов", "Проверять временные задания и награды", 300),
        AutomationModule("event_godzilla_kong", "Коллаборация Годзилла и Конг", "Проверять временные задания и награды", 300),
        AutomationModule("event_seasonal", "Сезонные и праздничные события", "Проверять все новые временные события, задания и обмен", 300),
        AutomationModule("event_limited_collab", "Новые коллаборации", "Проверять появление новых ограниченных серий событий", 300)
    )

    val allModules: List<AutomationModule> get() = modules + events
}
