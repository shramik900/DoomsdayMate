#!/usr/bin/env bash
set -euo pipefail

# Generate the standard Flutter Android host project when absent.
if [ ! -f android/app/src/main/AndroidManifest.xml ]; then
  flutter create --platforms=android --project-name doomsday_mate --org com.doomsdaymate .
fi

mkdir -p android/app/src/main/kotlin/com/doomsdaymate/doomsday_mate
mkdir -p android/app/src/main/res/xml

cat > android/app/src/main/kotlin/com/doomsdaymate/doomsday_mate/MainActivity.kt <<'KOTLIN'
package com.doomsdaymate.doomsday_mate

import android.content.Intent
import android.provider.Settings
import android.text.TextUtils
import android.view.accessibility.AccessibilityManager
import io.flutter.embedding.android.FlutterActivity
import io.flutter.embedding.engine.FlutterEngine
import io.flutter.plugin.common.MethodChannel

class MainActivity : FlutterActivity() {
    private val channelName = "com.doomsdaymate/accessibility"

    override fun configureFlutterEngine(flutterEngine: FlutterEngine) {
        super.configureFlutterEngine(flutterEngine)
        MethodChannel(flutterEngine.dartExecutor.binaryMessenger, channelName)
            .setMethodCallHandler { call, result ->
                when (call.method) {
                    "openAccessibilitySettings" -> {
                        startActivity(Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS))
                        result.success(true)
                    }
                    "isAccessibilityEnabled" -> result.success(isServiceEnabled())
                    else -> result.notImplemented()
                }
            }
    }

    private fun isServiceEnabled(): Boolean {
        val expected = "$packageName/.DoomsdayAccessibilityService"
        val enabled = Settings.Secure.getString(
            contentResolver,
            Settings.Secure.ENABLED_ACCESSIBILITY_SERVICES
        ) ?: return false
        val splitter = TextUtils.SimpleStringSplitter(':')
        splitter.setString(enabled)
        while (splitter.hasNext()) {
            if (splitter.next().equals(expected, ignoreCase = true)) return true
        }
        return false
    }
}
KOTLIN

cat > android/app/src/main/kotlin/com/doomsdaymate/doomsday_mate/DoomsdayAccessibilityService.kt <<'KOTLIN'
package com.doomsdaymate.doomsday_mate

import android.accessibilityservice.AccessibilityService
import android.view.accessibility.AccessibilityEvent

/**
 * Permission-gated foundation only.
 * This first milestone observes lifecycle events and deliberately performs no game actions.
 */
class DoomsdayAccessibilityService : AccessibilityService() {
    override fun onAccessibilityEvent(event: AccessibilityEvent?) {
        // Intentionally passive: no automatic taps, swipes, or game manipulation yet.
    }

    override fun onInterrupt() = Unit
}
KOTLIN

cat > android/app/src/main/res/xml/doomsday_accessibility_service.xml <<'XML'
<?xml version="1.0" encoding="utf-8"?>
<accessibility-service xmlns:android="http://schemas.android.com/apk/res/android"
    android:description="@string/accessibility_service_description"
    android:accessibilityEventTypes="typeWindowStateChanged|typeWindowContentChanged"
    android:accessibilityFeedbackType="feedbackGeneric"
    android:notificationTimeout="250"
    android:canRetrieveWindowContent="true"
    android:canPerformGestures="true"
    android:accessibilityFlags="flagReportViewIds|flagRetrieveInteractiveWindows" />
XML

python3 - <<'PY'
from pathlib import Path
import xml.etree.ElementTree as ET

manifest = Path("android/app/src/main/AndroidManifest.xml")
tree = ET.parse(manifest)
root = tree.getroot()
android = "{http://schemas.android.com/apk/res/android}"
app = root.find("application")
if app is None:
    raise SystemExit("AndroidManifest.xml has no application element")
app.set(android + "label", "DoomsdayMate")
if not any(node.get(android + "name") == ".DoomsdayAccessibilityService" for node in app.findall("service")):
    service = ET.SubElement(app, "service")
    service.set(android + "name", ".DoomsdayAccessibilityService")
    service.set(android + "permission", "android.permission.BIND_ACCESSIBILITY_SERVICE")
    service.set(android + "exported", "true")
    intent = ET.SubElement(service, "intent-filter")
    action = ET.SubElement(intent, "action")
    action.set(android + "name", "android.accessibilityservice.AccessibilityService")
    meta = ET.SubElement(service, "meta-data")
    meta.set(android + "name", "android.accessibilityservice")
    meta.set(android + "resource", "@xml/doomsday_accessibility_service")
tree.write(manifest, encoding="utf-8", xml_declaration=True)

strings = Path("android/app/src/main/res/values/strings.xml")
strings.parent.mkdir(parents=True, exist_ok=True)
if strings.exists():
    st = ET.parse(strings)
    sr = st.getroot()
else:
    sr = ET.Element("resources")
if not any(x.get("name") == "accessibility_service_description" for x in sr.findall("string")):
    item = ET.SubElement(sr, "string", {"name": "accessibility_service_description"})
    item.text = "Пассивная служба DoomsdayMate. Пока не нажимает кнопки и не управляет игрой."
ET.ElementTree(sr).write(strings, encoding="utf-8", xml_declaration=True)
PY
