
plugins {
    id("com.android.application")
    id("org.jetbrains.kotlin.android")
}

android {
    namespace = "com.boomys.jarvis"
    compileSdk = 34

    defaultConfig {
        applicationId = "com.boomys.jarvis"
        minSdk = 26
        targetSdk = 34
        versionCode = 1
        versionName = "1.0"

        val geminiKey = System.getenv("GEMINI_KEY") ?: ""
        buildConfigField("String", "GEMINI_KEY", "\"$geminiKey\"")
    }

    buildFeatures {
        buildConfig = true
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }

    kotlinOptions {
        jvmTarget = "17"
    }
}
