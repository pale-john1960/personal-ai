import java.util.Properties

// Release signing: reads keystore.properties (gitignored) at the repo root.
// The owner keeps the .jks and credentials; CI can inject the same file.
val keystoreProps = Properties().apply {
    rootProject.file("keystore.properties").takeIf { it.exists() }
        ?.inputStream()?.use { load(it) }
}

plugins {
    alias(libs.plugins.android.application)
    alias(libs.plugins.kotlin.android)
    alias(libs.plugins.kotlin.compose)
    alias(libs.plugins.ksp)
}

android {
    namespace = "com.personalai.app"
    compileSdk = 35

    defaultConfig {
        applicationId = "com.personalai.app"
        minSdk = 26
        targetSdk = 35
        versionCode = 5
        versionName = "0.4.1"
        testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"
        ndk {
            // Practical ABIs: physical devices (arm64) + emulators (x86_64).
            // Cuts ~11 MB of unneeded LiteRT-LM natives from the APK.
            abiFilters += listOf("arm64-v8a", "x86_64")
        }
    }

    signingConfigs {
        create("release") {
            if (keystoreProps.getProperty("storeFile") != null) {
                storeFile = rootProject.file(keystoreProps.getProperty("storeFile"))
                storePassword = keystoreProps.getProperty("storePassword")
                keyAlias = keystoreProps.getProperty("keyAlias")
                keyPassword = keystoreProps.getProperty("keyPassword")
            }
        }
    }

    buildTypes {
        release {
            isMinifyEnabled = false
            proguardFiles(getDefaultProguardFile("proguard-android-optimize.txt"), "proguard-rules.pro")
            signingConfig = signingConfigs.getByName("release")
        }
    }
    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }
    kotlin {
        compilerOptions {
            jvmTarget.set(org.jetbrains.kotlin.gradle.dsl.JvmTarget.JVM_17)
        }
    }
    buildFeatures {
        compose = true
        buildConfig = true
    }
    packaging {
        resources {
            // LiteRT-LM and Compose both ship duplicate meta files; keep first.
            excludes += "/META-INF/{AL2.0,LGPL2.1}"
            // Jackson (pulled in by llama-android) ships duplicate licence/notice
            // files that clash with other libraries.
            excludes += "/META-INF/{LICENSE.md,LICENSE-notice.md,NOTICE.md,LICENSE,NOTICE,DEPENDENCIES,versions/9/OSGI-INF/MANIFEST.MF}"
        }
    }
}

dependencies {
    implementation(libs.androidx.core.ktx)
    implementation(libs.androidx.lifecycle.runtime.ktx)
    implementation(libs.androidx.lifecycle.runtime.compose)
    implementation(libs.androidx.lifecycle.viewmodel.compose)
    implementation(libs.androidx.activity.compose)

    implementation(platform(libs.androidx.compose.bom))
    implementation(libs.androidx.ui)
    implementation(libs.androidx.ui.graphics)
    implementation(libs.androidx.ui.tooling.preview)
    implementation(libs.androidx.material3)
    implementation(libs.androidx.material.icons)
    implementation(libs.androidx.navigation.compose)

    implementation(libs.androidx.room.runtime)
    implementation(libs.androidx.room.ktx)
    ksp(libs.androidx.room.compiler)
    implementation(libs.androidx.datastore)

    implementation(libs.kotlinx.coroutines.android)
    implementation(libs.androidx.biometric)
    implementation(libs.androidx.fragment)

    // On-device inference (LiteRT-LM). Pinned exactly — upgrades are deliberate, tested steps.
    implementation(libs.litertlm.android)

    // GGUF models on device via llama.cpp (java-llama.cpp Android AAR: CPU backend,
    // arm64-v8a + x86_64, 16 KB page aligned) plus its Kotlin Flow streaming
    // facade. Pinned exactly like LiteRT-LM — upgrades are deliberate steps.
    implementation(libs.llama.android)
    implementation(libs.llama.kotlin)

    debugImplementation(libs.androidx.ui.tooling)
    testImplementation(libs.junit)
    testImplementation(libs.kotlinx.coroutines.test)
}
