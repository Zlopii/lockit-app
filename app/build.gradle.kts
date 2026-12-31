import org.jetbrains.kotlin.gradle.dsl.JvmTarget

plugins {
    id("com.android.application")
    id("org.jetbrains.kotlin.android")
    id("org.jetbrains.kotlin.plugin.compose")
}

android {
    namespace = "app.lockit"
    compileSdk = 36

    defaultConfig {
        applicationId = "app.lockit"
        minSdk = 31
        targetSdk = 36
        versionCode = 5
        versionName = "1.0.4"
    }

    // Signing key comes from env vars (GitHub secrets). Without them, the debug key is used.
    val ksPath = System.getenv("LOCKIT_KEYSTORE")
    signingConfigs {
        if (ksPath != null && file(ksPath).exists()) {
            create("lockit") {
                storeFile = file(ksPath)
                storePassword = System.getenv("LOCKIT_KEYSTORE_PASSWORD")
                keyAlias = System.getenv("LOCKIT_KEY_ALIAS") ?: "lockit"
                keyPassword = System.getenv("LOCKIT_KEY_PASSWORD") ?: System.getenv("LOCKIT_KEYSTORE_PASSWORD")
            }
        }
    }
    val releaseSigning = signingConfigs.findByName("lockit") ?: signingConfigs.getByName("debug")

    buildTypes {
        release {
            // Off for now so crash reports show real class and line names.
            isMinifyEnabled = false
            isShrinkResources = false
            proguardFiles(getDefaultProguardFile("proguard-android-optimize.txt"), "proguard-rules.pro")
            signingConfig = releaseSigning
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

kotlin {
    compilerOptions { jvmTarget.set(JvmTarget.JVM_17) }
}

dependencies {
    implementation("androidx.activity:activity-compose:1.10.1")
    implementation("androidx.compose.material3:material3:1.4.0")
    implementation("androidx.compose.material:material-icons-core:1.7.8")
    implementation("androidx.graphics:graphics-shapes:1.0.1")
    implementation("org.jetbrains.kotlinx:kotlinx-coroutines-android:1.10.2")
}
