#!/usr/bin/env bash
set -euo pipefail

# Generate the standard Flutter Android host project when absent.
if [ ! -f android/app/src/main/AndroidManifest.xml ]; then
  flutter create --platforms=android --project-name doomsday_mate --org com.doomsdaymate .
fi

mkdir -p android/app/src/main/kotlin/com/doomsdaymate/doomsday_mate
mkdir -p android/app/src/main/res/xml

# Add only the computer-vision/OCR engines; do not import the upstream bot's
# unrelated Discord/Twitter integrations or its GPL-3.0 automation layer.
python3 - <<'PY'
from pathlib import Path
gradle = Path("android/app/build.gradle.kts")
text = gradle.read_text()
if 'org.opencv:opencv' not in text:
    if 'dependencies {' not in text:
        text += '\n\ndependencies {\n    implementation("org.opencv:opencv:4.10.0")\n    implementation("com.google.mlkit:text-recognition:16.0.1")\n}\n'
    else:
        text = text.replace('dependencies {', 'dependencies {\n    implementation("org.opencv:opencv:4.10.0")\n    implementation("com.google.mlkit:text-recognition:16.0.1")', 1)
gradle.write_text(text)
PY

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

cat > android/app/src/main/kotlin/com/doomsdaymate/doomsday_mate/DoomsdayCvMatcher.kt <<'KOTLIN'
package com.doomsdaymate.doomsday_mate

import android.graphics.BitmapFactory
import org.opencv.android.OpenCVLoader
import org.opencv.android.Utils
import org.opencv.core.Core
import org.opencv.core.CvType
import org.opencv.core.Mat
import org.opencv.core.Point
import org.opencv.imgproc.Imgproc

/**
 * On-device template matching. Call only with a user-authorized screenshot
 * and a locally stored reference image; no image is uploaded.
 */
object DoomsdayCvMatcher {
    data class Match(val centerX: Int, val centerY: Int, val confidence: Double)

    fun find(screenBytes: ByteArray, templateBytes: ByteArray, threshold: Double = 0.88): Match? {
        require(threshold in 0.0..1.0) { "threshold must be between 0 and 1" }
        check(OpenCVLoader.initLocal()) { "OpenCV could not be initialized" }

        val screenBitmap = BitmapFactory.decodeByteArray(screenBytes, 0, screenBytes.size)
            ?: return null
        val templateBitmap = BitmapFactory.decodeByteArray(templateBytes, 0, templateBytes.size)
            ?: return null
        if (templateBitmap.width > screenBitmap.width || templateBitmap.height > screenBitmap.height) {
            return null
        }

        val screen = Mat()
        val template = Mat()
        val screenGray = Mat()
        val templateGray = Mat()
        val result = Mat()
        try {
            Utils.bitmapToMat(screenBitmap, screen)
            Utils.bitmapToMat(templateBitmap, template)
            Imgproc.cvtColor(screen, screenGray, Imgproc.COLOR_RGBA2GRAY)
            Imgproc.cvtColor(template, templateGray, Imgproc.COLOR_RGBA2GRAY)
            val resultRows = screenGray.rows() - templateGray.rows() + 1
            val resultCols = screenGray.cols() - templateGray.cols() + 1
            result.create(resultRows, resultCols, CvType.CV_32FC1)
            Imgproc.matchTemplate(screenGray, templateGray, result, Imgproc.TM_CCOEFF_NORMED)
            val minMax = Core.minMaxLoc(result)
            if (minMax.maxVal < threshold) return null
            return Match(
                (minMax.maxLoc.x + templateGray.cols() / 2.0).toInt(),
                (minMax.maxLoc.y + templateGray.rows() / 2.0).toInt(),
                minMax.maxVal
            )
        } finally {
            screen.release()
            template.release()
            screenGray.release()
            templateGray.release()
            result.release()
            screenBitmap.recycle()
            templateBitmap.recycle()
        }
    }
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
