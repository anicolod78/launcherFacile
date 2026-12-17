import java.util.Properties

plugins {
    id("com.android.application")
    id("org.jetbrains.kotlin.android")
}

/**
 * Dati della chiave di firma. Stanno in keystore.properties, che NON entra nel
 * repository: la chiave e la sua password restano su chi pubblica l'app.
 * Se il file non c'e' si compila lo stesso, ma la release esce non firmata.
 */
val firma = Properties().apply {
    val file = rootProject.file("keystore.properties")
    if (file.exists()) file.inputStream().use { load(it) }
}

fun datoFirma(chiave: String, variabile: String): String? =
    firma.getProperty(chiave) ?: System.getenv(variabile)

android {
    namespace = "it.launcherfacile"
    compileSdk = 36

    defaultConfig {
        applicationId = "it.launcherfacile"
        minSdk = 26
        targetSdk = 35
        versionCode = 2
        versionName = "1.1"
    }

    buildFeatures {
        viewBinding = true
    }

    signingConfigs {
        val percorso = datoFirma("storeFile", "LF_STORE_FILE")
        if (percorso != null) {
            create("release") {
                storeFile = rootProject.file(percorso)
                storePassword = datoFirma("storePassword", "LF_STORE_PASSWORD")
                keyAlias = datoFirma("keyAlias", "LF_KEY_ALIAS")
                keyPassword = datoFirma("keyPassword", "LF_KEY_PASSWORD")
            }
        }
    }

    buildTypes {
        release {
            // Se la chiave non c'e', l'APK esce non firmato e non si installa:
            // e' voluto, meglio accorgersene subito che pubblicarlo cosi'.
            signingConfig = signingConfigs.findByName("release")
            isMinifyEnabled = false
            proguardFiles(getDefaultProguardFile("proguard-android-optimize.txt"), "proguard-rules.pro")
        }
        debug {
            // Il launcher di debug ha un applicationId diverso cosi' puoi
            // tenerlo installato accanto alla versione di release.
            applicationIdSuffix = ".debug"
        }
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }

    kotlinOptions {
        jvmTarget = "17"
    }
}

dependencies {
    implementation("androidx.core:core-ktx:1.16.0")
    implementation("androidx.appcompat:appcompat:1.7.0")
    implementation("androidx.recyclerview:recyclerview:1.3.0")
}
