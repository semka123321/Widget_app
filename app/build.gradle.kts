plugins {
    id("com.android.application")
    id("org.jetbrains.kotlin.android")
}

android {
    namespace = "com.chaurma.schedule"
    compileSdk = 35

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }

    kotlinOptions {
        jvmTarget = "17"
    }

    signingConfigs {
        create("stable") {
            val keyPath = System.getenv("SIGNING_KEYSTORE_PATH")
            val keyPassword = System.getenv("SIGNING_STORE_PASSWORD")
            if (!keyPath.isNullOrBlank() && !keyPassword.isNullOrBlank()) {
                storeFile = file(keyPath)
                storePassword = keyPassword
                keyAlias = "scheduleapp"
                this.keyPassword = keyPassword
            }
        }
    }

    buildTypes {
        getByName("debug") {
            val keyPath = System.getenv("SIGNING_KEYSTORE_PATH")
            val keyPassword = System.getenv("SIGNING_STORE_PASSWORD")
            if (!keyPath.isNullOrBlank() && !keyPassword.isNullOrBlank()) {
                signingConfig = signingConfigs.getByName("stable")
            }
        }
    }

    defaultConfig {
        applicationId = "com.chaurma.schedule"
        minSdk = 23
        targetSdk = 35
        versionCode = 1
        versionName = "1.0"
    }
}


dependencies {
    implementation("com.google.mlkit:text-recognition:16.0.1")
}
