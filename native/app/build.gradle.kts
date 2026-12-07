import java.net.URL

plugins {
    id("com.android.application")
    id("org.jetbrains.kotlin.android")
    id("org.jetbrains.kotlin.plugin.compose")
    id("com.google.devtools.ksp")
    id("dev.flutter.flutter-gradle-plugin")
}

ksp { arg("room.schemaLocation", "$projectDir/schemas") }

android {
    namespace = "com.doomsdaymate.nativeapp"
    compileSdk = 35

    defaultConfig {
        applicationId = "com.doomsdaymate.nativeapp"
        minSdk = 26
        targetSdk = 35
        versionCode = 1
        versionName = "1.0.0"
    }

    buildFeatures { compose = true }
    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }
    kotlinOptions { jvmTarget = "17" }

}

flutter {
    source = "../.."
}

tasks.withType<org.gradle.api.tasks.testing.Test>().configureEach {
    // Let Robolectric resolve its exact SDK runtime from Maven Central.
    // Setting robolectric.dependency.dir forces LocalDependencyResolver and
    // fails when even one requested SDK jar is absent from that directory.
    systemProperty("robolectric.dependency.repo.url", "https://repo.maven.apache.org/maven2")
}

val russianTessdata = layout.projectDirectory.file("src/main/assets/tessdata/rus.traineddata")
val downloadRussianTessdata by tasks.registering {
    outputs.file(russianTessdata)
    doLast {
        val target = russianTessdata.asFile
        if (!target.exists() || target.length() < 1_000_000L) {
            target.parentFile.mkdirs()
            val temporary = File(target.parentFile, "rus.traineddata.download")
            URL("https://github.com/tesseract-ocr/tessdata_fast/raw/refs/heads/main/rus.traineddata").openStream().use { input ->
                temporary.outputStream().use { output -> input.copyTo(output) }
            }
            require(temporary.length() > 1_000_000L) { "Russian Tesseract model download is incomplete" }
            if (target.exists()) target.delete()
            check(temporary.renameTo(target)) { "Could not install Russian Tesseract model" }
        }
    }
}
tasks.named("preBuild").configure { dependsOn(downloadRussianTessdata) }

dependencies {
    implementation("androidx.core:core-ktx:1.15.0")
    implementation("androidx.room:room-runtime:2.6.1")
    implementation("androidx.room:room-ktx:2.6.1")
    ksp("androidx.room:room-compiler:2.6.1")
    implementation("androidx.lifecycle:lifecycle-runtime-ktx:2.8.7")
    implementation("androidx.activity:activity-compose:1.10.0")
    implementation("androidx.lifecycle:lifecycle-viewmodel-compose:2.8.7")
    implementation("org.jetbrains.kotlinx:kotlinx-coroutines-android:1.9.0")

    val composeBom = platform("androidx.compose:compose-bom:2025.01.01")
    implementation(composeBom)
    androidTestImplementation(composeBom)
    implementation("androidx.compose.ui:ui")
    implementation("androidx.compose.ui:ui-tooling-preview")
    implementation("androidx.compose.material3:material3")
    implementation("androidx.compose.material:material-icons-extended")
    debugImplementation("androidx.compose.ui:ui-tooling")

    implementation("org.opencv:opencv:4.10.0")
    implementation("org.tensorflow:tensorflow-lite:2.16.1")
    implementation("com.google.mlkit:text-recognition:16.0.1")
    implementation("cz.adaptech.tesseract4android:tesseract4android:4.8.0")
    testImplementation("junit:junit:4.13.2")
    testImplementation("androidx.room:room-testing:2.6.1")
    testImplementation("org.robolectric:robolectric:4.14.1")
    implementation("com.google.code.gson:gson:2.11.0")
}
