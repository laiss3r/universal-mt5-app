plugins {
    id("com.android.application")
    id("org.jetbrains.kotlin.android")
    id("org.jetbrains.kotlin.plugin.compose")
}

// Release signing.
// Priority:
//   1. Environment variables supplied by CI secrets (recommended for Play Store / private publishing).
//   2. The open-source sideload keystore committed at android/keystore/universal-mt5-release.jks so that
//      every public CI build produces a *signed*, installable APK with a stable signing identity
//      (meaning future releases upgrade in place instead of requiring an uninstall).
val envKeystorePath: String? = System.getenv("ANDROID_KEYSTORE_PATH")?.takeIf { it.isNotBlank() }
val fallbackKeystore = rootProject.file("keystore/universal-mt5-release.jks")
fun envOr(name: String, fallback: String): String =
    System.getenv(name)?.takeIf { it.isNotBlank() } ?: fallback

android {
    namespace = "com.universalm5.app"
    compileSdk = 35

    defaultConfig {
        applicationId = "com.universalm5.app"
        minSdk = 26
        targetSdk = 35
        versionCode = 11
        versionName = "1.5.2"

        testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"
    }

    signingConfigs {
        create("release") {
            val useEnv = envKeystorePath != null && file(envKeystorePath).exists()
            storeFile = if (useEnv) file(envKeystorePath!!) else fallbackKeystore
            storePassword = envOr("ANDROID_KEYSTORE_PASSWORD", "universalmt5")
            keyAlias = envOr("ANDROID_KEY_ALIAS", "universalmt5")
            keyPassword = envOr("ANDROID_KEY_PASSWORD", "universalmt5")
            enableV1Signing = true
            enableV2Signing = true
            enableV3Signing = true
            enableV4Signing = false
        }
        getByName("debug") {
            storeFile = fallbackKeystore
            storePassword = "universalmt5"
            keyAlias = "universalmt5"
            keyPassword = "universalmt5"
        }
    }

    buildTypes {
        release {
            isMinifyEnabled = false
            isShrinkResources = false
            signingConfig = signingConfigs.getByName("release")
            proguardFiles(
                getDefaultProguardFile("proguard-android-optimize.txt"),
                "proguard-rules.pro"
            )
        }
        debug {
            signingConfig = signingConfigs.getByName("debug")
        }
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }
    kotlinOptions {
        jvmTarget = "17"
    }
    buildFeatures {
        compose = true
    }
    packaging {
        resources {
            excludes += setOf("/META-INF/{AL2.0,LGPL2.1}")
        }
    }
    lint {
        abortOnError = false
    }
}

dependencies {
    implementation("androidx.core:core-ktx:1.15.0")
    implementation("androidx.lifecycle:lifecycle-runtime-ktx:2.8.7")
    implementation("androidx.lifecycle:lifecycle-viewmodel-compose:2.8.7")
    implementation("androidx.lifecycle:lifecycle-viewmodel-ktx:2.8.7")
    implementation("androidx.activity:activity-compose:1.9.3")
    implementation(platform("androidx.compose:compose-bom:2024.11.00"))
    implementation("androidx.compose.ui:ui")
    implementation("androidx.compose.ui:ui-graphics")
    implementation("androidx.compose.ui:ui-tooling-preview")
    implementation("androidx.compose.foundation:foundation")
    implementation("org.jetbrains.kotlinx:kotlinx-coroutines-android:1.9.0")
    implementation("com.squareup.okhttp3:okhttp:4.12.0")

    testImplementation("junit:junit:4.13.2")
    testImplementation("org.json:json:20240303")
}
