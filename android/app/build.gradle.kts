plugins {
    id("com.android.application")
    id("org.jetbrains.kotlin.android")
}

android {
    namespace = "com.fireplus.launcher"
    compileSdk = 35

    defaultConfig {
        applicationId = "com.fireplus.launcher"
        minSdk = 26
        targetSdk = 35
        versionCode = 1
        versionName = "0.3.2-android-dev"
    }

    buildTypes {
        release {
            isMinifyEnabled = false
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
