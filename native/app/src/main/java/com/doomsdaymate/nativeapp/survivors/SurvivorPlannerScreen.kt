package com.doomsdaymate.nativeapp.survivors

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.Checkbox
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.platform.LocalContext
import com.google.gson.Gson
import com.google.gson.reflect.TypeToken
import java.util.UUID
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp

@Composable
fun SurvivorPlannerScreen() {
    val context = LocalContext.current
    val prefs = remember { context.getSharedPreferences("survivor_planner", android.content.Context.MODE_PRIVATE) }
    val gson = remember { Gson() }
    val survivorType = remember { object : TypeToken<List<SurvivorProfile>>() {}.type }
    val survivors = remember {
        val saved = runCatching {
            gson.fromJson<List<SurvivorProfile>>(prefs.getString("survivors", null), survivorType)
        }.getOrNull().orEmpty()
        mutableStateListOf<SurvivorProfile>().apply { addAll(saved) }
    }
    val selected = remember {
        mutableStateListOf<String>().apply {
            addAll(prefs.getStringSet("selected_survivors", emptySet()).orEmpty())
        }
    }
    val teamType = remember { object : TypeToken<List<SavedSurvivorTeam>>() {}.type }
    val savedTeams = remember {
        val saved = runCatching { gson.fromJson<List<SavedSurvivorTeam>>(prefs.getString("saved_teams", null), teamType) }.getOrNull().orEmpty()
        mutableStateListOf<SavedSurvivorTeam>().apply { addAll(saved) }
    }
    var teamName by remember { mutableStateOf("") }
    var comparisonAnchorId by remember { mutableStateOf<String?>(null) }
    var comparison by remember { mutableStateOf<SurvivorTeamComparison?>(null) }
    LaunchedEffect(savedTeams.toList()) {
        prefs.edit().putString("saved_teams", gson.toJson(savedTeams.toList())).apply()
    }
    LaunchedEffect(survivors.toList(), selected.toList()) {
        prefs.edit()
            .putString("survivors", gson.toJson(survivors.toList()))
            .putStringSet("selected_survivors", selected.toSet())
            .apply()
    }
    var name by remember { mutableStateOf("") }
    var role by remember { mutableStateOf("") }
    var atk by remember { mutableStateOf("") }
    var hp by remember { mutableStateOf("") }
    var def by remember { mutableStateOf("") }
    var result by remember { mutableStateOf<SurvivorPlanResult?>(null) }
    var message by remember { mutableStateOf("Добавьте выживших вручную по данным игрового экрана.") }

    Column(
        Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Text("Оптимизатор выживших", style = MaterialTheme.typography.headlineSmall)
        Text(
            "Ручной учёт состава и характеристик. Игра не предоставляет сюда данные автоматически; бонусы связей не угадываются.",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Card(Modifier.fillMaxWidth()) {
            Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("Добавить выжившего", style = MaterialTheme.typography.titleMedium)
                OutlinedTextField(name, { name = it }, modifier = Modifier.fillMaxWidth(), label = { Text("Имя") }, singleLine = true)
                OutlinedTextField(role, { role = it }, modifier = Modifier.fillMaxWidth(), label = { Text("Роль / специализация") }, singleLine = true)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(atk, { atk = it }, modifier = Modifier.weight(1f), label = { Text("ATK") }, singleLine = true)
                    OutlinedTextField(hp, { hp = it }, modifier = Modifier.weight(1f), label = { Text("HP") }, singleLine = true)
                    OutlinedTextField(def, { def = it }, modifier = Modifier.weight(1f), label = { Text("DEF") }, singleLine = true)
                }
                Button(
                    onClick = {
                        val attack = atk.toDoubleOrNull()
                        val health = hp.toDoubleOrNull()
                        val defense = def.toDoubleOrNull()
                        if (name.isBlank() || listOf(attack, health, defense).any { it == null || !it.isFinite() || it < 0.0 }) {
                            message = "Укажите имя и неотрицательные числовые ATK, HP и DEF."
                        } else {
                            val id = UUID.randomUUID().toString()
                            survivors.add(SurvivorProfile(id, name.trim(), role.trim(),
                                mapOf("atk" to attack!!, "hp" to health!!, "def" to defense!!)))
                            selected.add(id)
                            name = ""; role = ""; atk = ""; hp = ""; def = ""
                            result = null
                            message = "Выживший добавлен. Отметьте состав и нажмите «Рассчитать»."
                        }
                    },
                    modifier = Modifier.fillMaxWidth()
                ) { Text("Добавить в список") }
            }
        }
        Text("Состав команды", style = MaterialTheme.typography.titleLarge)
        if (survivors.isNotEmpty()) {
            OutlinedTextField(teamName, { teamName = it }, modifier = Modifier.fillMaxWidth(), label = { Text("Название сохраняемого состава") }, singleLine = true)
            Button(onClick = {
                if (teamName.isBlank()) {
                    message = "Введите название состава."
                } else if (selected.isEmpty()) {
                    message = "Выберите хотя бы одного выжившего."
                } else {
                    savedTeams.add(SavedSurvivorTeam(UUID.randomUUID().toString(), teamName.trim(), selected.toSet(), System.currentTimeMillis()))
                    teamName = ""
                    message = "Состав сохранён на устройстве."
                }
            }, modifier = Modifier.fillMaxWidth()) { Text("Сохранить этот состав") }
        }
        if (survivors.isEmpty()) {
            Text("Список пока пуст.")
        } else {
            survivors.forEach { survivor ->
                Card(Modifier.fillMaxWidth()) {
                    Row(Modifier.fillMaxWidth().padding(8.dp), horizontalArrangement = Arrangement.SpaceBetween) {
                        Column(Modifier.weight(1f)) {
                            Text(survivor.name, style = MaterialTheme.typography.titleMedium)
                            Text(survivor.role.ifBlank { "Роль не указана" }, style = MaterialTheme.typography.bodySmall)
                            Text("ATK ${survivor.stats["atk"]} · HP ${survivor.stats["hp"]} · DEF ${survivor.stats["def"]}",
                                style = MaterialTheme.typography.bodySmall)
                        }
                        Column {
                            Checkbox(checked = survivor.id in selected, onCheckedChange = {
                                if (it) {
                                    if (survivor.id !in selected) selected.add(survivor.id)
                                } else selected.remove(survivor.id)
                                result = null
                            })
                            TextButton(onClick = {
                                survivors.remove(survivor)
                                selected.remove(survivor.id)
                                result = null
                                message = "Выживший удалён из локального списка."
                            }) { Text("Удалить") }
                        }
                    }
                }
            }
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Button(onClick = {
                    result = SurvivorPlanner.evaluate(
                        survivors.toList(), selected.toSet(),
                        mapOf("atk" to 1.0, "hp" to 0.1, "def" to 0.5),
                        emptyList()
                    )
                    message = "Расчёт выполнен по введённым характеристикам. Веса ATK/HP/DEF условные и редактируемые в коде."
                }, modifier = Modifier.weight(1f)) { Text("Рассчитать") }
                TextButton(onClick = { selected.clear(); result = null }) { Text("Очистить состав") }
            }
        }
        if (savedTeams.isNotEmpty()) {
            Text("Сохранённые команды", style = MaterialTheme.typography.titleLarge)
            Text(if (comparisonAnchorId == null) "Выберите первую команду для сравнения, затем вторую." else "Первая команда выбрана. Нажмите сравнение у другой команды.", style = MaterialTheme.typography.bodySmall)
            savedTeams.toList().forEach { team ->
                Card(Modifier.fillMaxWidth()) {
                    Row(Modifier.fillMaxWidth().padding(10.dp), horizontalArrangement = Arrangement.SpaceBetween) {
                        Column(Modifier.weight(1f)) {
                            Text(team.name, style = MaterialTheme.typography.titleMedium)
                            Text("Участников: ${team.memberIds.size}", style = MaterialTheme.typography.bodySmall)
                        }
                        Column {
                            TextButton(onClick = {
                                if (comparisonAnchorId == null) {
                                    comparisonAnchorId = team.id
                                    comparison = null
                                    message = "Первая команда выбрана для сравнения."
                                } else if (comparisonAnchorId == team.id) {
                                    comparisonAnchorId = null
                                    comparison = null
                                    message = "Выбор сравнения сброшен."
                                } else {
                                    val first = savedTeams.firstOrNull { it.id == comparisonAnchorId }
                                    if (first == null) {
                                        comparisonAnchorId = team.id
                                        message = "Предыдущая команда не найдена. Выбрана новая первая команда."
                                    } else {
                                        val weights = mapOf("atk" to 1.0, "hp" to 0.1, "def" to 0.5)
                                        val left = SurvivorPlanner.evaluate(survivors.toList(), first.memberIds, weights, emptyList())
                                        val right = SurvivorPlanner.evaluate(survivors.toList(), team.memberIds, weights, emptyList())
                                        comparison = SurvivorTeamLibrary.compare(left, right)
                                        message = "Сравнение: ${first.name} → ${team.name}. Баллы условные."
                                        comparisonAnchorId = null
                                    }
                                }
                            }) { Text(if (comparisonAnchorId == team.id) "Сбросить выбор" else "Выбрать / сравнить") }
                            TextButton(onClick = {
                                savedTeams.remove(team)
                                if (comparisonAnchorId == team.id) comparisonAnchorId = null
                                comparison = null
                                message = "Сохранённый состав удалён."
                            }) { Text("Удалить") }
                        }
                    }
                }
            }
        }
        comparison?.let { diff ->
            Card(Modifier.fillMaxWidth()) {
                Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(5.dp)) {
                    Text("Сравнение команд", style = MaterialTheme.typography.titleLarge)
                    Text("Разница условных баллов (вторая − первая): ${"%.2f".format(diff.scoreDelta)}")
                    diff.statDeltas.forEach { (key, value) -> Text("${key.uppercase()}: ${if (value >= 0) "+" else ""}${"%.2f".format(value)}") }
                    if (diff.leftOnlyStats.isNotEmpty()) Text("Только в первой: ${diff.leftOnlyStats.joinToString()}")
                    if (diff.rightOnlyStats.isNotEmpty()) Text("Только во второй: ${diff.rightOnlyStats.joinToString()}")
                    Text("Расчёт использует только введённые ATK/HP/DEF и условные веса, не боевую симуляцию.", style = MaterialTheme.typography.bodySmall)
                }
            }
        }
        Text(message, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        result?.let { plan ->
            Card(Modifier.fillMaxWidth()) {
                Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text("Результат расчёта", style = MaterialTheme.typography.titleLarge)
                    Text("Участников: ${plan.members.size}")
                    Text("ATK: ${plan.statTotals["atk"] ?: 0.0}")
                    Text("HP: ${plan.statTotals["hp"] ?: 0.0}")
                    Text("DEF: ${plan.statTotals["def"] ?: 0.0}")
                    Text("Условный балл: ${"%.2f".format(plan.weightedScore)}")
                    Text("Связи не учтены: их бонусы нужно подтвердить и добавить отдельно.",
                        style = MaterialTheme.typography.bodySmall)
                    plan.warnings.forEach { Text("• $it", style = MaterialTheme.typography.bodySmall) }
                }
            }
        }
        Spacer(Modifier.height(12.dp))
    }
}
