package com.doomsdaymate.nativeapp.beasts

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import androidx.compose.ui.platform.LocalContext
import androidx.compose.runtime.LaunchedEffect
import com.google.gson.Gson
import com.google.gson.reflect.TypeToken
import java.util.Locale

@Composable
fun BeastOptimizerScreen(
    ocrSnapshot: BeastOcrSnapshot? = null,
    onApplyOcr: (BeastOcrSnapshot) -> Unit = {}
) {
    var name by remember { mutableStateOf("") }
    var element by remember { mutableStateOf(BeastElement.FIRE) }
    var opponent by remember { mutableStateOf(BeastElement.GRASS) }
    var level by remember { mutableStateOf("1") }
    var tier by remember { mutableStateOf("0") }
    var fragments by remember { mutableStateOf("0") }
    var crit by remember { mutableStateOf("0") }
    var combo by remember { mutableStateOf("0") }
    var counter by remember { mutableStateOf("0") }
    var inheritance by remember { mutableStateOf("0") }
    var supportAtk by remember { mutableStateOf("0") }
    val context = LocalContext.current
    val chipPrefs = remember(context) { context.getSharedPreferences("beast_chip_loadouts", android.content.Context.MODE_PRIVATE) }
    val chipListType = remember { object : TypeToken<List<BeastChip>>() {}.type }
    val gson = remember { Gson() }
    fun loadSavedChips(key: String): List<BeastChip> = runCatching {
        gson.fromJson<List<BeastChip>>(chipPrefs.getString(key, null), chipListType)
            ?.takeIf { it.isNotEmpty() }?.let { saved ->
                BeastChipSlot.entries.map { slot -> saved.firstOrNull { it.slot == slot } ?: BeastChip(slot) }
            } ?: BeastChipSlot.entries.map { BeastChip(it) }
    }.getOrDefault(BeastChipSlot.entries.map { BeastChip(it) })
    var currentChips by remember { mutableStateOf(loadSavedChips("current")) }
    var alternativeChips by remember { mutableStateOf(loadSavedChips("alternative")) }
    LaunchedEffect(currentChips, alternativeChips) {
        chipPrefs.edit().putString("current", gson.toJson(currentChips))
            .putString("alternative", gson.toJson(alternativeChips)).apply()
    }
    val currentTier = tier.toIntOrNull()?.coerceIn(0, 13) ?: 0
    val currentFragments = fragments.toIntOrNull()?.coerceAtLeast(0) ?: 0
    val nextCost = BeastPlanner.fragmentsForNextTier(currentTier)
    val nextRemaining = nextCost?.let { (it - currentFragments.coerceAtMost(it)).coerceAtLeast(0) }
    val advantaged = BeastPlanner.hasElementAdvantage(element, opponent)
    val inherited = BeastPlanner.inheritedValue(supportAtk.toDoubleOrNull() ?: 0.0, inheritance.toIntOrNull() ?: 0)
    fun pct(v: String) = String.format(Locale.US, "%.1f", BeastPlanner.chancePercent(v.toIntOrNull() ?: 0))

    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Text("Beast Optimizer", style = MaterialTheme.typography.headlineSmall)
        Text("OCR-текст поступает из общего захвата экрана. Найденные поля можно проверить и применить вручную.", color = Color.Gray)
        ocrSnapshot?.let { snapshot ->
            Card(Modifier.fillMaxWidth()) {
                Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("Предварительное распознавание", style = MaterialTheme.typography.titleMedium)
                    Text("Экран: ${snapshot.screenKind}")
                    snapshot.name?.let { Text("Зверь: $it") }
                    snapshot.level?.let { Text("Уровень: $it") }
                    snapshot.tier?.let { Text("Ранг: $it") }
                    snapshot.fragments?.let { Text("Фрагменты: $it") }
                    snapshot.crit?.let { Text("CRIT: $it") }
                    snapshot.combo?.let { Text("Combo: $it") }
                    snapshot.counter?.let { Text("Counter: $it") }
                    snapshot.element?.let { Text("Стихия: ${it.label}") }
                    snapshot.chipValues.forEach { (slot, value) -> Text("Число возле слота ${slot.label}: $value (не переносится как характеристика)") }
                    snapshot.chipStats.forEach { (slot, stats) ->
                        Text("Проверяемые данные ${slot.label}: ${stats.entries.joinToString { "${it.key}=${it.value}" }}")
                        Button(onClick = {
                            currentChips = currentChips.toMutableList().also { list ->
                                val index = list.indexOfFirst { it.slot == slot }
                                if (index >= 0) {
                                    val old = list[index]
                                    val first = stats.entries.firstOrNull()
                                    list[index] = old.copy(
                                        name = old.name.ifBlank { "OCR-поля" },
                                        primaryStat = first?.key ?: old.primaryStat,
                                        primaryStatValue = first?.value ?: old.primaryStatValue,
                                        secondaryStats = old.secondaryStats + stats.filterKeys { it != first?.key },
                                        source = "ocr-reviewed",
                                        confidence = null
                                    )
                                }
                            }
                        }) { Text("Подтвердить и применить в слот ${slot.label}") }
                    }
                    snapshot.warnings.forEach { Text("• $it", color = Color(0xFF946200), style = MaterialTheme.typography.bodySmall) }
                    Button(
                        onClick = {
                            snapshot.name?.let { name = it }
                            snapshot.level?.let { level = it.toString() }
                            snapshot.tier?.let { tier = it.toString() }
                            snapshot.fragments?.let { fragments = it.toString() }
                            snapshot.crit?.let { crit = it.toString() }
                            snapshot.combo?.let { combo = it.toString() }
                            snapshot.counter?.let { counter = it.toString() }
                            snapshot.element?.let { element = it }
                            onApplyOcr(snapshot)
                        },
                        enabled = snapshot.screenKind != BeastOcrScreenKind.UNKNOWN &&
                            (snapshot.name != null || snapshot.level != null || snapshot.tier != null ||
                                snapshot.fragments != null || snapshot.crit != null || snapshot.combo != null ||
                                snapshot.counter != null || snapshot.element != null || snapshot.chipValues.isNotEmpty() || snapshot.chipStats.isNotEmpty())
                    ) { Text("Применить распознанные поля") }
                }
            }
        } ?: Text("Пока нет результата OCR. Включи захват экрана и открой Beast Base или экран чипа.", color = Color.Gray)
        Card(Modifier.fillMaxWidth()) { Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text("Beast Base — открытие и развитие", style = MaterialTheme.typography.titleMedium)
            Text("Beast Base открывается на HQ 17 (изменение официального обновления 1.43.5). Support Beast открывается после исследования Combat Support при HQ 25.")
            Text("Training School: опыт зверя; Beast Development Center: исследования характеристик, утилитарных улучшений и наследования поддержки.")
            Text("Звери имеют отдельные от героев и войск характеристики и навыки. Уровень повышает характеристики, Potential развивает атрибуты, Tier/Rank усиливает навыки.")
            Text("У каждого зверя 4 навыка: Leader Skill, Active Skill и два Passive Skill. При назначении Support его Leader Skill не активируется; работают только предусмотренные эффекты поддержки.")
        } }
        Card(Modifier.fillMaxWidth()) { Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text("Beast Invasion — план прохождения", style = MaterialTheme.typography.titleMedium)
            Text("Официальные заметки версии 1.43.5: до Area 100, всего 1 000 этапов. Более ранние обновления корректировали сложность, выбор усилений и рейтинги альянса.")
            Text("Suppression: проверяй доступный предел и недельный прогресс прямо в событии. В опубликованных заметках указано, что стартовый предел связан с лучшим этапом прошлой недели; точное текущее правило зависит от версии.")
            Text("План действий: зафиксировать Area/Stage и тип босса → проверить активные усиления → подобрать Leader Beast по элементу и навыкам → выбрать Support Beast по тегам и наследованию → сохранить результат прохождения.")
            Text("DLSMate пока не определяет контрпик босса автоматически: для этого нужны актуальные скриншоты босса, его параметры и проверенные данные по навыкам зверей.", color = Color.Gray, style = MaterialTheme.typography.bodySmall)
        } }
        Card(Modifier.fillMaxWidth()) { Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text("Профиль зверя", style = MaterialTheme.typography.titleMedium)
            OutlinedTextField(name, { name = it }, Modifier.fillMaxWidth(), label = { Text("Название зверя") }, singleLine = true)
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(level, { level = it.filter(Char::isDigit).take(3) }, Modifier.weight(1f), label = { Text("Уровень 1–100") }, singleLine = true)
                OutlinedTextField(tier, { tier = it.filter(Char::isDigit).take(2) }, Modifier.weight(1f), label = { Text("Ранг 0–13") }, singleLine = true)
            }
            OutlinedTextField(fragments, { fragments = it.filter(Char::isDigit).take(6) }, Modifier.fillMaxWidth(), label = { Text("Фрагменты зверя") }, singleLine = true)
            Text("Уровень: ${level.toIntOrNull()?.coerceIn(1,100) ?: 1}/100 • Ранг: $currentTier/13")
            Text(if (nextCost == null) "Максимальный ранг достигнут." else "До следующего ранга: $nextRemaining из $nextCost фрагментов")
            Text("Всего до ранга 13 от ранга $currentTier: ${BeastPlanner.fragmentsRemainingToMax(currentTier)} фрагментов")
        } }
        Card(Modifier.fillMaxWidth()) { Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text("Элементальный подбор", style = MaterialTheme.typography.titleMedium)
            Text("Тип лидера")
            Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) { BeastElement.entries.forEach { e -> FilterChip(element == e, { element = e }, label = { Text(e.label) }) } }
            Text("Тип противника")
            Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) { BeastElement.entries.forEach { e -> FilterChip(opponent == e, { opponent = e }, label = { Text(e.label) }) } }
            Text(if (advantaged) "Преимущество лидера: +5% урона." else "Преимущество по известному циклу не обнаружено.", color = if (advantaged) Color(0xFF16834A) else Color.Gray)
            Text("Цикл: Fire → Grass → Water → Fire. Physical здесь считается нейтральным; тип поддержки не меняет преимущество.", color = Color.Gray, style = MaterialTheme.typography.bodySmall)
        } }
        Card(Modifier.fillMaxWidth()) { Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text("Leader / Support", style = MaterialTheme.typography.titleMedium)
            OutlinedTextField(inheritance, { inheritance = it.filter(Char::isDigit).take(3) }, Modifier.fillMaxWidth(), label = { Text("Наследование, % (макс. 70)") }, singleLine = true)
            OutlinedTextField(supportAtk, { supportAtk = it.filter { c -> c.isDigit() || c == '.' }.take(12) }, Modifier.fillMaxWidth(), label = { Text("ATK Support Beast") }, singleLine = true)
            Text("Передаваемая часть введённого ATK: ${String.format(Locale.US, "%.1f", inherited)}")
            Text("Это упрощённая оценка. Реальные правила наследования параметров и массивов чипов проверяются отдельно.", color = Color.Gray, style = MaterialTheme.typography.bodySmall)
        } }
        Card(Modifier.fillMaxWidth()) { Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text("Специальные характеристики", style = MaterialTheme.typography.titleMedium)
            OutlinedTextField(crit, { crit = it.filter(Char::isDigit).take(6) }, Modifier.fillMaxWidth(), label = { Text("CRIT") }, singleLine = true)
            OutlinedTextField(combo, { combo = it.filter(Char::isDigit).take(6) }, Modifier.fillMaxWidth(), label = { Text("Combo") }, singleLine = true)
            OutlinedTextField(counter, { counter = it.filter(Char::isDigit).take(6) }, Modifier.fillMaxWidth(), label = { Text("Counter") }, singleLine = true)
            Text("Расчётная вероятность: CRIT ${pct(crit)}% • Combo ${pct(combo)}% • Counter ${pct(counter)}%")
            Text("Формула X / (X + 600). Это расчёт по опубликованной формуле, не прогноз гарантированного результата боя.", color = Color.Gray, style = MaterialTheme.typography.bodySmall)
        } }
        val currentLoadout = BeastChipLoadout(currentChips)
        val alternativeLoadout = BeastChipLoadout(alternativeChips)
        val comparison = BeastChipLoadoutComparison.compare(currentLoadout, alternativeLoadout)
        ChipLoadoutEditor(
            title = "Текущий комплект чипов",
            chips = currentChips,
            onChipChange = { index, chip -> currentChips = currentChips.toMutableList().also { it[index] = chip } }
        )
        Card(Modifier.fillMaxWidth()) { Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Text("Состояние текущего комплекта", style = MaterialTheme.typography.titleMedium)
            Text(if (currentLoadout.isComplete) "Все шесть слотов заполнены." else "Не заполнены: ${currentLoadout.missingSlots.joinToString { it.label }.ifBlank { "нет" }}")
            currentLoadout.validationErrors().forEach { Text("• $it", color = Color(0xFFB3261E), style = MaterialTheme.typography.bodySmall) }
            if (currentLoadout.statTotals().isEmpty()) Text("Числовые итоги появятся после ввода характеристик.", color = Color.Gray)
            currentLoadout.statTotals().forEach { (stat, value) -> Text("$stat: ${String.format(Locale.US, "%.1f", value)}") }
        } }
        ChipLoadoutEditor(
            title = "Альтернативный комплект для сравнения",
            chips = alternativeChips,
            onChipChange = { index, chip -> alternativeChips = alternativeChips.toMutableList().also { it[index] = chip } }
        )
        Card(Modifier.fillMaxWidth()) { Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Text("Сравнение комплектов", style = MaterialTheme.typography.titleMedium)
            Text("Разница = альтернативный комплект − текущий. Положительное число означает большее введённое значение, но не гарантирует лучший боевой результат.")
            Text("Сравниваются только характеристики, явно заполненные в обоих комплектах. Отсутствующее значение не считается нулём.", color = Color.Gray, style = MaterialTheme.typography.bodySmall)
            if (comparison.deltas.isEmpty()) Text("Пока нет общих числовых характеристик для честного сравнения.", color = Color.Gray)
            comparison.deltas.forEach { (stat, delta) ->
                Text("$stat: ${if (delta > 0) "+" else ""}${String.format(Locale.US, "%.1f", delta)}")
            }
            if (comparison.onlyLeftStats.isNotEmpty()) Text("Есть только в текущем комплекте: ${comparison.onlyLeftStats.sorted().joinToString()}", color = Color.Gray)
            if (comparison.onlyRightStats.isNotEmpty()) Text("Есть только в альтернативном комплекте: ${comparison.onlyRightStats.sorted().joinToString()}", color = Color.Gray)
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedButton(onClick = { currentChips = BeastChipSlot.entries.map { BeastChip(it) } }) { Text("Очистить текущий") }
                OutlinedButton(onClick = { alternativeChips = BeastChipSlot.entries.map { BeastChip(it) } }) { Text("Очистить альтернативный") }
            }
            Text("Комплекты автоматически сохраняются на устройстве.", color = Color.Gray, style = MaterialTheme.typography.bodySmall)
        } }
        Card(Modifier.fillMaxWidth()) { Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text("Источники зверей и материалов", style = MaterialTheme.typography.titleMedium)
            BeastAcquisitionGuide.sources.forEach { source ->
                Text(source.title, style = MaterialTheme.typography.bodyLarge)
                Text(source.detail, style = MaterialTheme.typography.bodySmall)
                Text(source.evidence, color = Color(0xFF946200), style = MaterialTheme.typography.labelSmall)
            }
        } }
        Text("Расписание событий, содержимое контейнеров, цены и конкретные контрпики не фиксируются без проверки актуального игрового экрана.", color = Color.Gray, style = MaterialTheme.typography.bodySmall)
    }
}


@Composable
private fun ChipLoadoutEditor(
    title: String,
    chips: List<BeastChip>,
    onChipChange: (Int, BeastChip) -> Unit
) {
    Card(Modifier.fillMaxWidth()) {
        Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Text(title, style = MaterialTheme.typography.titleMedium)
            Text("Заполняй только данные, которые видны в игре. Вторичные характеристики вводи через запятую: ATK=12, HP=30.", color = Color.Gray, style = MaterialTheme.typography.bodySmall)
            chips.forEachIndexed { index, chip ->
                Divider()
                Text(chip.slot.label, style = MaterialTheme.typography.titleSmall)
                OutlinedTextField(chip.name, { onChipChange(index, chip.copy(name = it)) }, Modifier.fillMaxWidth(), label = { Text("Название чипа") }, singleLine = true)
                OutlinedTextField(chip.chipType.orEmpty(), { onChipChange(index, chip.copy(chipType = it.ifBlank { null })) }, Modifier.fillMaxWidth(), label = { Text("Тип чипа") }, singleLine = true)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(chip.level?.toString().orEmpty(), { onChipChange(index, chip.copy(level = it.filter(Char::isDigit).take(3).toIntOrNull())) }, Modifier.weight(1f), label = { Text("Уровень") }, singleLine = true)
                    OutlinedTextField(chip.rarity.orEmpty(), { onChipChange(index, chip.copy(rarity = it.ifBlank { null })) }, Modifier.weight(1f), label = { Text("Редкость") }, singleLine = true)
                }
                OutlinedTextField(chip.primaryStat.orEmpty(), { onChipChange(index, chip.copy(primaryStat = it.ifBlank { null })) }, Modifier.fillMaxWidth(), label = { Text("Основная характеристика") }, singleLine = true)
                OutlinedTextField(chip.primaryStatValue?.toString().orEmpty(), { onChipChange(index, chip.copy(primaryStatValue = it.replace(',', '.').toDoubleOrNull())) }, Modifier.fillMaxWidth(), label = { Text("Значение основной характеристики") }, singleLine = true)
                OutlinedTextField(
                    chip.secondaryStats.entries.joinToString(", ") { "${it.key}=${it.value}" },
                    { raw ->
                        val stats = raw.split(",").mapNotNull { item ->
                            val parts = item.trim().split("=", limit = 2)
                            if (parts.size != 2) null else parts[0].trim().takeIf { it.isNotBlank() }?.let { key -> parts[1].trim().replace(',', '.').toDoubleOrNull()?.let { key to it } }
                        }.toMap()
                        onChipChange(index, chip.copy(secondaryStats = stats))
                    },
                    Modifier.fillMaxWidth(),
                    label = { Text("Дополнительные характеристики") },
                    singleLine = true
                )
                OutlinedTextField(chip.setId.orEmpty(), { onChipChange(index, chip.copy(setId = it.ifBlank { null })) }, Modifier.fillMaxWidth(), label = { Text("ID / название набора") }, singleLine = true)
            }
        }
    }
}
