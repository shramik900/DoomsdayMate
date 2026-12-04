package com.doomsdaymate.nativeapp.events

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp

private data class ActivityCategoryUi(val group: ActivityGroup?, val title: String)

@Composable
fun GameActivitiesScreen() {
    val categories = listOf(
        ActivityCategoryUi(null, "Все"),
        ActivityCategoryUi(ActivityGroup.DAILY, "Ежедневные"),
        ActivityCategoryUi(ActivityGroup.REWARD, "Награды"),
        ActivityCategoryUi(ActivityGroup.SHELTER, "Город"),
        ActivityCategoryUi(ActivityGroup.WORLD_MAP, "Карта"),
        ActivityCategoryUi(ActivityGroup.ALLIANCE, "Альянс"),
        ActivityCategoryUi(ActivityGroup.COMPETITIVE, "События"),
        ActivityCategoryUi(ActivityGroup.SEASONAL, "Сезонные")
    )
    var query by remember { mutableStateOf("") }
    var selectedCategory by remember { mutableStateOf<ActivityGroup?>(null) }
    var expandedIds by remember { mutableStateOf(setOf<String>()) }

    val normalized = query.trim().lowercase()
    val visible = GameActivityCatalog.all.filter { activity ->
        (selectedCategory == null || activity.group == selectedCategory) &&
            (normalized.isEmpty() ||
                activity.title.lowercase().contains(normalized) ||
                activity.id.contains(normalized) ||
                activity.aliases.any { it.lowercase().contains(normalized) })
    }
    val grouped = categories.drop(1).mapNotNull { category ->
        val entries = visible.filter { it.group == category.group }
        if (entries.isEmpty()) null else category to entries
    }

    Column(
        Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Text("Все активности", style = MaterialTheme.typography.headlineSmall)
        Text(
            "События разложены по разделам. Используй поиск или выбери категорию — не нужно листать весь список.",
            color = Color.Gray,
            style = MaterialTheme.typography.bodySmall
        )
        OutlinedTextField(
            value = query,
            onValueChange = { query = it },
            modifier = Modifier.fillMaxWidth(),
            singleLine = true,
            label = { Text("Найти событие или награду") }
        )
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            categories.take(4).forEach { category ->
                FilterChip(
                    selected = selectedCategory == category.group,
                    onClick = { selectedCategory = category.group },
                    label = { Text(category.title) }
                )
            }
        }
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            categories.drop(4).forEach { category ->
                FilterChip(
                    selected = selectedCategory == category.group,
                    onClick = { selectedCategory = category.group },
                    label = { Text(category.title) }
                )
            }
        }
        Text("Найдено: ${visible.size}", color = Color.Gray, style = MaterialTheme.typography.labelMedium)
        if (visible.isEmpty()) {
            Card(Modifier.fillMaxWidth()) {
                Text("Ничего не найдено. Попробуй другое название или категорию.", Modifier.padding(16.dp))
            }
        }
        grouped.forEach { (category, activities) ->
            Card(
                modifier = Modifier.fillMaxWidth(),
                colors = CardDefaults.cardColors(containerColor = Color(0xFFF0F4FC))
            ) {
                Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(category.title, style = MaterialTheme.typography.titleMedium)
                    Text("${activities.size} активностей", color = Color.Gray, style = MaterialTheme.typography.labelSmall)
                    activities.forEach { activity ->
                        val expanded = activity.id in expandedIds
                        Card(
                            modifier = Modifier.fillMaxWidth().clickable {
                                expandedIds = if (expanded) expandedIds - activity.id else expandedIds + activity.id
                            }
                        ) {
                            Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                    Text(activity.title, modifier = Modifier.weight(1f), style = MaterialTheme.typography.bodyLarge)
                                    Text(if (expanded) "−" else "+", color = Color(0xFF4969B0))
                                }
                                Text("Требует проверки", color = Color(0xFF946200), style = MaterialTheme.typography.labelSmall)
                                if (expanded) {
                                    if (activity.aliases.isNotEmpty()) {
                                        Text("Другие названия: ${activity.aliases.joinToString()}", color = Color.Gray, style = MaterialTheme.typography.bodySmall)
                                    }
                                    Text(
                                        activity.notes.ifBlank { "Механика, расписание, требования и награды будут заполнены после проверки источников и игрового экрана." },
                                        color = Color.Gray,
                                        style = MaterialTheme.typography.bodySmall
                                    )
                                    Text("Режим: советы и планирование; автоматические действия пока выключены.",
                                        color = Color.Gray, style = MaterialTheme.typography.bodySmall)
                                }
                            }
                        }
                    }
                }
            }
        }
        Text(
            "Каталог пополняется. Наличие активности в списке не означает, что она доступна на каждом сервере или в текущей версии игры.",
            color = Color.Gray,
            style = MaterialTheme.typography.bodySmall
        )
    }
}
