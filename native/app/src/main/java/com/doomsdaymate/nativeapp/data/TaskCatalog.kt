package com.doomsdaymate.nativeapp.data

data class GameTask(val id: String, val title: String, val detail: String)
data class TaskGroup(val id: String, val title: String, val tasks: List<GameTask>)

object TaskCatalog {
    val groups = listOf(
        TaskGroup("daily", "Ежедневные награды", listOf(
            GameTask("daily_login", "Ежедневный вход", "Проверить награду за вход"),
            GameTask("alliance_gifts", "Подарки альянса", "Проверить и забрать доступные подарки"),
            GameTask("daily_missions", "Ежедневные миссии", "Проверить задания и сундуки активности"),
            GameTask("event_rewards", "Награды событий", "Проверить временные события и этапы"),
            GameTask("mail", "Почта и системные письма", "Проверить вложения и награды"),
            GameTask("free_shop", "Магазин и бесплатные наборы", "Проверить бесплатные предложения")
        )),
        TaskGroup("shelter", "Убежище и развитие", listOf(
            GameTask("construction", "Строительство", "Проверить очередь и завершение улучшений"),
            GameTask("hq", "Штаб-квартира", "Проверить требования следующего уровня"),
            GameTask("production", "Сбор ресурсов", "Проверить готовность ферм и производств"),
            GameTask("warehouse", "Склад и запасы", "Записать дерево, еду, металл и топливо"),
            GameTask("research", "Исследования", "Проверить научную очередь"),
            GameTask("factory", "Переработка на заводе", "Проверить сырьё, масло и сплавы"),
            GameTask("equipment", "Экипировка отрядов", "Проверить оружие, броню и маски"),
            GameTask("building_upgrades", "Улучшение зданий", "Проверить доступные улучшения")
        )),
        TaskGroup("heroes", "Герои и отряды", listOf(
            GameTask("hero_shards", "Осколки и набор героев", "Проверить доступные призывы и фрагменты"),
            GameTask("hero_skills", "Уровни и навыки героев", "Проверить опыт, навыки и развитие"),
            GameTask("talents", "Таланты и снаряжение", "Проверить сборки героев"),
            GameTask("infantry", "Тренировка пехоты", "Проверить очередь казарм"),
            GameTask("shooters", "Тренировка стрелков", "Проверить очередь стрелковых отрядов"),
            GameTask("riders", "Тренировка всадников", "Проверить очередь мобильных отрядов"),
            GameTask("hospital", "Лечение в госпитале", "Проверить раненых и свободные места"),
            GameTask("auto_heal", "Автолечение и ускорения", "Проверить расход ресурсов и ускорителей"),
            GameTask("formations", "Боевые построения", "Проверить состав и героев отрядов")
        )),
        TaskGroup("map", "Карта и вылазки", listOf(
            GameTask("scout_radar", "Разведка и радар", "Проверить задания и цели разведки"),
            GameTask("zombies", "Зомби и заражённые", "Проверить доступные цели на карте"),
            GameTask("wasteland", "Исследование пустоши", "Проверить области, руины и награды"),
            GameTask("zvirus", "Z-Virus Adventure", "Проверить экспедицию и этапы"),
            GameTask("beasts", "Биохимические звери", "Проверить ловушки и доступные попытки"),
            GameTask("harbor", "Harbor Salvage", "Проверить ящики и припасы"),
            GameTask("backpack_energy", "Энергия рюкзака", "Проверить предметы энергии и лимиты")
        )),
        TaskGroup("alliance", "Альянс и войны", listOf(
            GameTask("donations", "Пожертвования альянсу", "Проверить попытки и исследования"),
            GameTask("help", "Помощь союзникам", "Проверить запросы на помощь"),
            GameTask("rallies", "Сборы и ралли", "Проверить сборы и время отправки"),
            GameTask("territories", "Территории и башни", "Проверить строительство и захват"),
            GameTask("raids", "Рейды и защита", "Проверить цели и защиту альянса"),
            GameTask("alliance_events", "События альянса", "Проверить регистрацию и расписание")
        )),
        TaskGroup("events", "События и соревнования", listOf(
            GameTask("arms_race", "Arms Race", "Проверить тему раунда, очки и сундуки"),
            GameTask("titans", "Титаны", "Проверить попытки и награды за урон"),
            GameTask("wasteland_exploration", "Wasteland Exploration", "Проверить звёзды, руины и цели"),
            GameTask("island_raid", "Island Raid", "Проверить регистрацию и команду"),
            GameTask("archipelago_raid", "Archipelago Raid", "Проверить этапы и лечение войск"),
            GameTask("district_showdown", "District Showdown", "Проверить расписание соревнования"),
            GameTask("rustwaste", "Rustwaste Conquest", "Проверить регистрацию и задачи"),
            GameTask("extreme_showdown", "Extreme Showdown", "Проверить доступность события"),
            GameTask("seasonal", "Сезонные события", "Проверить временные задания и обмен")
        ))
    )

    val totalTasks: Int get() = groups.sumOf { it.tasks.size }
}
