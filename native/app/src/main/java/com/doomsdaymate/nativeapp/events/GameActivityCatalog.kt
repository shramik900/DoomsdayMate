package com.doomsdaymate.nativeapp.events

/**
 * Evidence-aware index of Doomsday: Last Survivors activities.
 *
 * Entries are discovery leads, not proof that an activity is currently available
 * on every server or game version. Runtime schedules and requirements must be
 * learned from official information or verified in-game observations.
 */
enum class ActivityGroup {
    DAILY, SHELTER, WORLD_MAP, ALLIANCE, COMPETITIVE, SEASONAL, REWARD
}

enum class EvidenceStatus {
    LEAD, PARTIALLY_CONFIRMED, VERIFIED, OUTDATED, DISPUTED
}

enum class InteractionLevel {
    ADVICE_ONLY,
    USER_CONFIRMED,
    DISABLED_UNTIL_RULES_REVIEW
}

data class GameActivity(
    val id: String,
    val title: String,
    val group: ActivityGroup,
    val aliases: Set<String> = emptySet(),
    val evidenceStatus: EvidenceStatus = EvidenceStatus.LEAD,
    val sourceUrls: List<String> = emptyList(),
    val interactionLevel: InteractionLevel = InteractionLevel.ADVICE_ONLY,
    val notes: String = ""
) {
    init {
        require(id.matches(Regex("[a-z0-9_]+"))) { "Invalid activity id: $id" }
        require(title.isNotBlank())
        require(sourceUrls.all { it.startsWith("https://") })
    }
}

object GameActivityCatalog {
    private const val WIKI = "https://doomsday-last-survivors.fandom.com/wiki/Event"
    private const val PLAY_STORE = "https://play.google.com/store/apps/details?id=com.igg.android.doomsdaylastsurvivors"
    private const val GUIDES = "https://doomsdayguides.blogspot.com/2026/"

    val all: List<GameActivity> = listOf(
        GameActivity("daily_missions", "Ежедневные задания", ActivityGroup.DAILY, setOf("Daily Missions"), sourceUrls = listOf(WIKI)),
        GameActivity("daily_rewards", "Ежедневные награды и вход", ActivityGroup.REWARD, setOf("Daily Rewards"), sourceUrls = listOf(WIKI)),
        GameActivity("mail_gifts", "Почта и подарки", ActivityGroup.REWARD),
        GameActivity("free_shop_gifts", "Бесплатные подарки магазина", ActivityGroup.REWARD),
        GameActivity("radar_missions", "Радарные задания", ActivityGroup.WORLD_MAP, setOf("Radar Missions"), sourceUrls = listOf(GUIDES)),
        GameActivity("zombie_hunt", "Охота на зомби", ActivityGroup.WORLD_MAP, setOf("Kill Zombies"), sourceUrls = listOf(WIKI, GUIDES)),
        GameActivity("hivemind_hunt", "Зачистка ульев", ActivityGroup.WORLD_MAP, setOf("Hiveminds"), sourceUrls = listOf(GUIDES)),
        GameActivity("resource_gathering", "Сбор ресурсов", ActivityGroup.WORLD_MAP, setOf("Gathering"), sourceUrls = listOf(GUIDES)),
        GameActivity("shelter_growth", "Строительство и развитие убежища", ActivityGroup.SHELTER, setOf("Headquarters Construction"), sourceUrls = listOf(WIKI)),
        GameActivity("research", "Исследования", ActivityGroup.SHELTER, sourceUrls = listOf(GUIDES)),
        GameActivity("troop_training", "Обучение войск", ActivityGroup.SHELTER, sourceUrls = listOf(WIKI, GUIDES)),
        GameActivity("troop_healing", "Лечение войск", ActivityGroup.SHELTER, sourceUrls = listOf(GUIDES)),
        GameActivity("hero_growth", "Развитие героев", ActivityGroup.SHELTER, sourceUrls = listOf(WIKI)),
        GameActivity("survivor_system", "Выжившие и тактические команды", ActivityGroup.SHELTER,
            aliases = setOf("Survivor System", "Tactical Teams", "Система выживших"),
            evidenceStatus = EvidenceStatus.PARTIALLY_CONFIRMED,
            sourceUrls = listOf("https://store.steampowered.com/news/posts/?enddate=1728439797&feed=steam_community_announcements"),
            notes = "Публичные заметки обновления описывают бонусы характеристик от выживших, связи между ними и тактические команды героев. Состав бонусов и доступность сверяй в текущей версии игры."
        ),
        GameActivity("survivor_shop", "Магазин выживших", ActivityGroup.REWARD,
            aliases = setOf("Survivor Shop"),
            evidenceStatus = EvidenceStatus.PARTIALLY_CONFIRMED,
            sourceUrls = listOf("https://www.youtube.com/watch?v=_jVDxtjLpvQ"),
            notes = "Руководство сообщества описывает еженедельную ротацию магазина и обмен жетонов. Цены, ассортимент и редкость предметов необходимо сверять на текущем экране магазина."
        ),
        GameActivity("doomsday_express", "Экспресс Судного дня", ActivityGroup.WORLD_MAP,
            aliases = setOf("Doomsday Express", "Shipment Center", "Центр отправки"),
            evidenceStatus = EvidenceStatus.PARTIALLY_CONFIRMED,
            sourceUrls = listOf("https://store.steampowered.com/news/posts/?enddate=1728439797&feed=steam_community_announcements"),
            notes = "Заметки обновления описывают Центр отправки, личное сопровождение транспорта героем и возможность налёта других игроков. Условия разблокировки и риски проверяй в игре."
        ),
        GameActivity("z_virus_expedition", "Экспедиция Z-Virus", ActivityGroup.COMPETITIVE,
            aliases = setOf("Z-Virus Expedition", "Z-Virus Adventure"),
            evidenceStatus = EvidenceStatus.PARTIALLY_CONFIRMED,
            sourceUrls = listOf(PLAY_STORE),
            notes = "Актуальное описание игры указывает на обновлённую экспедицию: команда собирается с нуля, исследует пустошь, добывает ресурсы и выживает под давлением орды. Точные этапы, таймеры и награды зависят от текущей версии."
        ),
        GameActivity("alliance_help", "Помощь альянсу", ActivityGroup.ALLIANCE, sourceUrls = listOf(GUIDES)),
        GameActivity("alliance_gifts", "Подарки альянса", ActivityGroup.ALLIANCE),
        GameActivity("alliance_league", "Лига альянсов", ActivityGroup.COMPETITIVE, sourceUrls = listOf(WIKI)),
        GameActivity("water_war", "Война за воду", ActivityGroup.COMPETITIVE, sourceUrls = listOf(WIKI)),
        GameActivity("bounty_ground", "Охота за призом (Bounty Ground)", ActivityGroup.COMPETITIVE, setOf("Bounty Ground"), sourceUrls = listOf(WIKI)),
        GameActivity("endless_war", "Бесконечная война (Endless War)", ActivityGroup.COMPETITIVE, sourceUrls = listOf(WIKI)),
        GameActivity("arms_race", "Гонка вооружений (Arms Race)", ActivityGroup.COMPETITIVE, sourceUrls = listOf(PLAY_STORE)),
        GameActivity("zombie_onslaught", "Натиск зомби (Zombie Onslaught)", ActivityGroup.COMPETITIVE, sourceUrls = listOf(WIKI)),
        GameActivity("island_raid", "Island Raid", ActivityGroup.COMPETITIVE, sourceUrls = listOf(PLAY_STORE)),
        GameActivity("archipelago_raid", "Archipelago Raid", ActivityGroup.COMPETITIVE, sourceUrls = listOf(PLAY_STORE)),
        GameActivity("rustwaste_conquest", "Rustwaste Conquest", ActivityGroup.COMPETITIVE, sourceUrls = listOf(PLAY_STORE)),
        GameActivity("extreme_showdown", "Extreme Showdown", ActivityGroup.COMPETITIVE, sourceUrls = listOf(PLAY_STORE)),
        GameActivity("beast_invasion", "Beast Invasion", ActivityGroup.COMPETITIVE,
            aliases = setOf("Вторжение зверей", "Biochemical Beast Invasion"),
            evidenceStatus = EvidenceStatus.PARTIALLY_CONFIRMED,
            sourceUrls = listOf("https://apps.apple.com/cy/app/doomsday-last-survivors/id1552206075", "https://doomsday-last-survivors.fandom.com/wiki/Biochemical_Beasts"),
            notes = "Официальные заметки версии 1.43.5 расширили режим до Area 100 — 1 000 этапов. В обновлении 1.39.0–1.39.1 изменялись сложность, выбор усилений и рейтинги альянса. Подавление и доступность этапов зависят от актуального состояния сервера; сверяй экран события."
        ),
        GameActivity("beast_exploration", "Beast Exploration", ActivityGroup.COMPETITIVE,
            aliases = setOf("Исследование зверей"),
            evidenceStatus = EvidenceStatus.PARTIALLY_CONFIRMED,
            sourceUrls = listOf("https://gamerch.com/doomsday/1026482"),
            notes = "Сторонние руководства описывают получение фрагментов через событийные контейнеры. Качество контейнера, стоимость ключей и доступные звери меняются по ротации."
        ),
        GameActivity("biohazard_frenzy", "Biohazard Frenzy", ActivityGroup.SEASONAL,
            aliases = setOf("Биоопасное безумие", "Off-Limits Exploration"),
            evidenceStatus = EvidenceStatus.PARTIALLY_CONFIRMED,
            sourceUrls = listOf("https://apps.apple.com/cy/app/doomsday-last-survivors/id1552206075"),
            notes = "Официальное описание версии 1.41: Bio-stabilizers открывают области и слоты Off-Limits Exploration; звери на назначенных слотах накапливают Protovirus Fragments, а рекомендуемые звери дают двойное количество."
        ),
        GameActivity("wasteland_exploration", "Wasteland Exploration", ActivityGroup.SEASONAL,
            aliases = setOf("Исследование пустоши"),
            evidenceStatus = EvidenceStatus.PARTIALLY_CONFIRMED,
            sourceUrls = listOf("https://apps.apple.com/cy/app/doomsday-last-survivors/id1552206075"),
            notes = "Официальные обновления связывают Advanced Ruins Coffers с Secret Beast Fragment Choice Pod. Набор фрагментов зависит от версии и даты события."
        ),
        GameActivity("antpede_hunt", "Antpede Hunt", ActivityGroup.ALLIANCE, sourceUrls = listOf(GUIDES)),
        GameActivity("pompeii", "События Помпеи", ActivityGroup.SEASONAL, setOf("Call of Pompeii", "Recovery of Pompeii"), sourceUrls = listOf(WIKI)),
        GameActivity("harvest_festival", "Harvest Festival", ActivityGroup.SEASONAL, sourceUrls = listOf(WIKI)),
        GameActivity("ark_of_tomorrow", "Ark of Tomorrow", ActivityGroup.SEASONAL, sourceUrls = listOf(WIKI)),
        GameActivity("doomsday_utopia", "Doomsday Utopia", ActivityGroup.SEASONAL, sourceUrls = listOf(WIKI)),
        GameActivity("heroic_mission", "Heroic Mission", ActivityGroup.COMPETITIVE, sourceUrls = listOf(WIKI)),
        GameActivity("lucky_roulette", "Lucky Roulette", ActivityGroup.REWARD, sourceUrls = listOf(WIKI)),
        GameActivity("russells_salvation", "Russell's Salvation", ActivityGroup.SEASONAL, sourceUrls = listOf(WIKI))
    )

    fun find(idOrAlias: String): GameActivity? {
        val key = idOrAlias.trim().lowercase()
        return all.firstOrNull {
            it.id == key || it.title.lowercase() == key || it.aliases.any { alias -> alias.lowercase() == key }
        }
    }

    fun inGroup(group: ActivityGroup): List<GameActivity> = all.filter { it.group == group }
}

/**
 * Hard safety boundary for any future executor. Catalog membership alone never
 * authorizes tapping, spending, combat, rallying, or account changes.
 */
object ActivityActionPolicy {
    fun mayExecute(level: InteractionLevel, requiresSpending: Boolean, changesAccountOrCombat: Boolean): Boolean =
        level == InteractionLevel.USER_CONFIRMED && !requiresSpending && !changesAccountOrCombat
}
