package com.doomsdaymate.nativeapp

import android.app.Activity
import android.content.ComponentName
import android.content.Intent
import android.media.projection.MediaProjectionManager
import android.os.Bundle
import android.provider.Settings
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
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
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import com.doomsdaymate.nativeapp.accessibility.GameAccessibilityService
import com.doomsdaymate.nativeapp.capture.ScreenCaptureService
import com.doomsdaymate.nativeapp.vision.ScreenAnalyzer

class MainActivity : ComponentActivity() {
    private var captureActive by mutableStateOf(false)
    private var accessibilityActive by mutableStateOf(false)

    private val captureLauncher = registerForActivityResult(ActivityResultContracts.StartActivityForResult()) { result ->
        if (result.resultCode == Activity.RESULT_OK && result.data != null) {
            val service = Intent(this, ScreenCaptureService::class.java).apply {
                putExtra(ScreenCaptureService.EXTRA_RESULT_CODE, result.resultCode)
                putExtra(ScreenCaptureService.EXTRA_RESULT_DATA, result.data)
            }
            ContextCompat.startForegroundService(this, service)
            captureActive = true
        } else {
            captureActive = false
        }
    }

    override fun onResume() {
        super.onResume()
        val enabled = Settings.Secure.getString(
            contentResolver,
            Settings.Secure.ENABLED_ACCESSIBILITY_SERVICES
        ).orEmpty()
        val component = ComponentName(this, GameAccessibilityService::class.java).flattenToString()
        accessibilityActive = enabled.split(':').any { it.equals(component, ignoreCase = true) }
    }

    @OptIn(ExperimentalMaterial3Api::class)
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        ScreenAnalyzer.initializeOpenCv()
        setContent {
            MaterialTheme {
                Scaffold(
                    topBar = { TopAppBar(title = { Text("DoomsdayMate") }) },
                    containerColor = Color(0xFFF5F7FC)
                ) { padding ->
                    Column(
                        modifier = Modifier.fillMaxSize().padding(padding).verticalScroll(rememberScrollState()).padding(20.dp),
                        verticalArrangement = Arrangement.spacedBy(16.dp)
                    ) {
                        Card(
                            colors = CardDefaults.cardColors(containerColor = Color(0xFF18243A)),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(Modifier.padding(22.dp)) {
                                Text("КОМАНДНЫЙ ЦЕНТР", color = Color(0xFF9FC5FF), style = MaterialTheme.typography.labelLarge)
                                Spacer(Modifier.height(8.dp))
                                Text("Помощник командира", color = Color.White, style = MaterialTheme.typography.headlineMedium)
                                Spacer(Modifier.height(6.dp))
                                Text("Локальная автоматизация Doomsday: Last Survivors", color = Color(0xFFD7E1F2))
                            }
                        }
                        Text("Подключение к игре", style = MaterialTheme.typography.titleLarge)
                        StatusCard("Распознавание экрана", "OpenCV + ML Kit OCR", captureActive)
                        StatusCard("Управление касаниями", "Android Accessibility Service", accessibilityActive)
                        Button(
                            onClick = {
                                val manager = getSystemService(MEDIA_PROJECTION_SERVICE) as MediaProjectionManager
                                captureLauncher.launch(manager.createScreenCaptureIntent())
                            },
                            modifier = Modifier.fillMaxWidth()
                        ) { Text("Разрешить захват экрана") }
                        OutlinedButton(
                            onClick = { startActivity(Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS)) },
                            modifier = Modifier.fillMaxWidth()
                        ) { Text("Включить управление касаниями") }
                        Text("Функции", style = MaterialTheme.typography.titleLarge)
                        FeatureCard("Ежедневные награды", "Подготовка сценария сбора и проверка результата")
                        FeatureCard("Альянс и помощь", "Задания помощи, подарки и технологии")
                        FeatureCard("Отряды и ресурсы", "Проверка занятости отрядов перед отправкой")
                        FeatureCard("События и экспедиции", "Распознавание экранов событий и карты")
                        Text(
                            "Автоматические действия будут выполняться только после явного разрешения. Не отправляем занятые отряды повторно.",
                            color = Color(0xFF596579),
                            style = MaterialTheme.typography.bodySmall
                        )
                    }
                }
            }
        }
    }
}

@androidx.compose.runtime.Composable
private fun StatusCard(title: String, subtitle: String, active: Boolean) {
    Card(Modifier.fillMaxWidth()) {
        Row(Modifier.padding(16.dp), horizontalArrangement = Arrangement.SpaceBetween) {
            Column(Modifier.weight(1f)) {
                Text(title, style = MaterialTheme.typography.titleMedium)
                Text(subtitle, style = MaterialTheme.typography.bodySmall, color = Color.Gray)
            }
            Text(if (active) "ВКЛ." else "НЕ ВКЛ.", color = if (active) Color(0xFF16834A) else Color(0xFF8A6470))
        }
    }
}

@androidx.compose.runtime.Composable
private fun FeatureCard(title: String, description: String) {
    Card(Modifier.fillMaxWidth()) {
        Column(Modifier.padding(16.dp)) {
            Text(title, style = MaterialTheme.typography.titleMedium)
            Text(description, style = MaterialTheme.typography.bodyMedium, color = Color.Gray)
        }
    }
}
