plugins {
    alias(libs.plugins.android.application)
    alias(libs.plugins.kotlin.android)
    alias(libs.plugins.kotlin.compose)
    alias(libs.plugins.ksp)
}

// --- Bundled Vazirmatn (SIL OFL 1.1, Saber Rastikerdar) --------------------
// The font travels base64-encoded in fonts/ (the release pipeline is
// text-only); this pre-build step decodes it into res/font/ so the APK
// always embeds it — typography stays fully offline, no runtime download.
val ensureBundledFonts by tasks.registering(Exec::class) {
    description = "Materializes the bundled Vazirmatn TTFs from fonts/*.b64 into res/font."
    workingDir = rootProject.projectDir
    commandLine("bash", "scripts/fetch-fonts.sh")
}
tasks.named("preBuild") { dependsOn(ensureBundledFonts) }

android {
    namespace = "com.personalai.app"
    compileSdk = 35

    defaultConfig {
        applicationId = "com.personalai.app"
        minSdk = 26
        targetSdk = 35
        versionCode = 3
        versionName = "0.4.1"
        testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"
        ndk {
            // Practical ABIs: physical devices (arm64) + emulators (x86_64).
            // Cuts ~11 MB of unneeded LiteRT-LM natives from the APK.
            abiFilters += listOf("arm64-v8a", "x86_64")
        }
    }

    buildTypes {
        release {
            isMinifyEnabled = false
            proguardFiles(getDefaultProguardFile("proguard-android-optimize.txt"), "proguard-rules.pro")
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
    }
    packaging {
        resources {
            // LiteRT-LM and Compose both ship duplicate meta files; keep first.
            excludes += "/META-INF/{AL2.0,LGPL2.1}"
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

    // On-device inference (LiteRT-LM). Pinned exactly — upgrades are deliberate, tested steps.
    implementation(libs.litertlm.android)

    debugImplementation(libs.androidx.ui.tooling)
    testImplementation(libs.junit)
    testImplementation(libs.kotlinx.coroutines.test)
}
