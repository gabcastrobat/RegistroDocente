import java.util.Properties

plugins {
    id("com.android.application")
    id("org.jetbrains.kotlin.plugin.compose")
}

// La cadena de conexión de Neon vive en local.properties (nunca en git):
// NEON_URL=postgresql://usuario:clave@ep-xxxx.region.aws.neon.tech/neondb?sslmode=require
val local = Properties().apply {
    val f = rootProject.file("local.properties")
    if (f.exists()) f.inputStream().use { load(it) }
}

// Firma del APK de release (firma/firma.properties, fuera de git).
val firma = Properties().apply {
    val f = rootProject.file("firma/firma.properties")
    if (f.exists()) f.inputStream().use { load(it) }
}

android {
    namespace = "com.tiza.app"
    compileSdk {
        version = release(37) { minorApiLevel = 2 }
    }

    defaultConfig {
        applicationId = "com.tiza.app"
        minSdk = 26
        targetSdk = 37
        versionCode = 1
        versionName = "1.0"
        buildConfigField("String", "NEON_URL", "\"${local.getProperty("NEON_URL", "")}\"")
    }

    signingConfigs {
        if (firma.getProperty("storeFile") != null) create("release") {
            storeFile = rootProject.file(firma.getProperty("storeFile"))
            storePassword = firma.getProperty("storePassword")
            keyAlias = firma.getProperty("keyAlias")
            keyPassword = firma.getProperty("keyPassword")
        }
    }

    buildTypes {
        release {
            signingConfigs.findByName("release")?.let { signingConfig = it }
            isMinifyEnabled = true
            isShrinkResources = true
            proguardFiles(getDefaultProguardFile("proguard-android-optimize.txt"), "proguard-rules.pro")
        }
    }
    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }
    buildFeatures {
        compose = true
        buildConfig = true
    }
}

dependencies {
    // Nada de Retrofit, Room ni Hilt: HTTP nativo + org.json (vienen con Android).
    val bom = platform("androidx.compose:compose-bom:2026.12.00")
    implementation(bom)
    implementation("androidx.compose.material3:material3")
    implementation("androidx.compose.material:material-icons-core")
    implementation("androidx.compose.ui:ui-tooling-preview")
    debugImplementation("androidx.compose.ui:ui-tooling")
    implementation("androidx.activity:activity-compose:1.13.0")
    implementation("androidx.lifecycle:lifecycle-viewmodel-compose:2.11.1")
    implementation("androidx.core:core-ktx:1.19.1")
    // Lector de texto (OCR) en el celular para "Foto de la lista". Va por Google Play Services:
    // el modelo no viaja dentro del APK, así que la app sigue liviana, y la foto nunca sale del teléfono.
    implementation("com.google.android.gms:play-services-mlkit-text-recognition:19.0.2")

    testImplementation("junit:junit:4.13.2")
}
