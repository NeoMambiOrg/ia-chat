// SPDX-License-Identifier: Apache-2.0
// Copyright 2025-2026 Neo Mambi, LLC

import java.util.Properties
import org.jetbrains.kotlin.gradle.dsl.JvmTarget

// Pull signing creds from the gitignored `keystore.properties` at the repo
// root. The file is optional — when missing (e.g. CI without secrets) the
// release build still compiles but produces an unsigned APK that
// `assembleRelease` will refuse to upload to the Play Store, which is the
// right failure mode.
val keystoreProperties = Properties().apply {
    val f = rootProject.file("keystore.properties")
    if (f.exists()) load(f.inputStream())
}

plugins {
    alias(libs.plugins.kotlinMultiplatform)
    alias(libs.plugins.androidApplication)
    alias(libs.plugins.composeMultiplatform)
    alias(libs.plugins.composeCompiler)
    alias(libs.plugins.kotlinSerialization)
    alias(libs.plugins.ksp)
    alias(libs.plugins.room)
    alias(libs.plugins.aboutLibraries)
}

// Firebase (Analytics + Crashlytics) is optional. Store builds drop their
// private `composeApp/google-services.json` in place and get Firebase; builds
// from the public sources have no such file, skip both plugins and use no-op
// analytics at runtime (see `firebaseConfigured`). The file is gitignored.
if (file("google-services.json").exists()) {
    apply(plugin = libs.plugins.googleServices.get().pluginId)
    apply(plugin = libs.plugins.firebase.crashlytics.gradle.get().pluginId)
}

kotlin {
    androidTarget {
        compilerOptions {
            jvmTarget.set(JvmTarget.JVM_11)
        }
    }

    listOf(
        iosArm64(),
        iosSimulatorArm64()
    ).forEach { iosTarget ->
        iosTarget.binaries.framework {
            baseName = "ComposeApp"
            isStatic = true
            // The Swift bridges implement SDK interfaces (NativeLlmBridge,
            // NativeDownloadBridge), so the SDK is exported to Swift.
            export(libs.freedom.offline.ai)
        }
    }

    sourceSets {
        androidMain.dependencies {
            // Pulls models from the CAVS DB model hub (prebuilt native client,
            // found by the SDK through ServiceLoader). Without it the SDK
            // downloads over plain HTTPS.
            implementation(libs.freedom.offline.ai.cavs)
            implementation(libs.compose.uiToolingPreview)
            implementation(libs.androidx.activity.compose)
            implementation(libs.androidx.core.ktx)

            // Coroutines (Android dispatcher)
            implementation(libs.kotlinx.coroutines.android)
            implementation(libs.kotlinx.coroutines.play.services)

            // Ktor engine on Android
            implementation(libs.ktor.client.okhttp)

            // Koin Android
            implementation(libs.koin.android)
            implementation(libs.koin.androidx.workmanager)

            // DataStore on Android
            implementation(libs.datastore.preferences)

            // WorkManager (configured by the app; downloads run in the SDK's worker)
            implementation(libs.androidx.work.runtime)
            implementation(libs.androidx.documentfile)
            implementation(libs.androidx.window)

            // Firebase is only initialised when google-services.json is present.
            implementation(project.dependencies.platform(libs.firebase.bom))
            implementation(libs.firebase.analytics.ktx)
            implementation(libs.firebase.crashlytics)
        }
        commonMain.dependencies {
            // On-device inference, downloads, model import and document search.
            api(libs.freedom.offline.ai)

            implementation(libs.compose.runtime)
            implementation(libs.compose.foundation)
            implementation(libs.compose.material3)
            implementation(libs.compose.ui)
            implementation(libs.compose.ui.backhandler)
            implementation(libs.compose.components.resources)
            implementation(libs.compose.uiToolingPreview)
            implementation(libs.androidx.lifecycle.viewmodel)
            implementation(libs.androidx.lifecycle.viewmodelCompose)
            implementation(libs.androidx.lifecycle.runtimeCompose)

            // kotlinx
            implementation(libs.kotlinx.coroutines.core)
            implementation(libs.kotlinx.serialization.json)
            implementation(libs.kotlinx.datetime)

            // Ktor
            implementation(libs.ktor.client.core)
            implementation(libs.ktor.client.content.negotiation)
            implementation(libs.ktor.serialization.json)
            implementation(libs.ktor.client.logging)

            // Koin
            implementation(libs.koin.core)
            implementation(libs.koin.compose)
            implementation(libs.koin.compose.viewmodel)

            // Room (KMP)
            implementation(libs.room.runtime)
            implementation(libs.sqlite.bundled)

            // DataStore (multiplatform core)
            implementation(libs.datastore.preferences.core)

            // Navigation Compose MP
            implementation(libs.navigation.compose)

            // Coil 3 (image loading in Compose)
            implementation(libs.coil.compose)

            // markdown
            implementation(libs.markdown.render)
            implementation(libs.markdown.render.m3)
        }
        // iosMain and the per-target sets below it must share the same opt-ins.
        matching { it.name.startsWith("ios") }.configureEach {
            languageSettings.optIn("kotlinx.cinterop.ExperimentalForeignApi")
            languageSettings.optIn("kotlinx.cinterop.BetaInteropApi")
        }
        iosMain.dependencies {
            // Ktor engine on iOS (NSURLSession)
            implementation(libs.ktor.client.darwin)
        }
        commonTest.dependencies {
            implementation(libs.kotlin.test)
        }
    }
}

android {
    namespace = "com.neomambi.iachat"
    compileSdk {
        version = release(libs.versions.android.compileSdk.get().toInt()) {
            minorApiLevel = libs.versions.android.compileSdkMinor.get().toInt()
        }
    }

    defaultConfig {
        applicationId = "com.neomambi.iachat"
        minSdk = libs.versions.android.minSdk.get().toInt()
        targetSdk = libs.versions.android.targetSdk.get().toInt()
        versionCode = 13
        versionName = "1.5.0"
        ndk {
            // Drop x86 / x86_64 — Chromebook + emulator only, never seen on a
            // real Cuban handset. Keep arm64-v8a (modern 64-bit) and
            // armeabi-v7a (older 32-bit phones still common locally).
            // Roughly halves the AAB upload size.
            abiFilters += listOf("arm64-v8a", "armeabi-v7a")
        }
    }
    packaging {
        resources {
            excludes += "/META-INF/{AL2.0,LGPL2.1}"
            // BouncyCastle ships ~7 MB of post-quantum crypto data tables
            // (picnic, sike) as transitive baggage. Nothing in this app
            // touches PQC, so the properties never get loaded at runtime.
            excludes += "org/bouncycastle/pqc/crypto/picnic/*.properties"
            excludes += "org/bouncycastle/pqc/crypto/sike/*.properties"
        }
    }

    signingConfigs {
        // All signing material comes from the gitignored `keystore.properties`
        // (see keystore.properties.example); nothing secret lives in the repo.
        // Without the debug entries AGP falls back to ~/.android/debug.keystore.
        if (keystoreProperties.getProperty("debugStoreFile") != null) {
            getByName("debug") {
                storeFile = rootProject.file(keystoreProperties.getProperty("debugStoreFile"))
                storePassword = keystoreProperties.getProperty("debugStorePassword")
                keyAlias = keystoreProperties.getProperty("debugKeyAlias")
                keyPassword = keystoreProperties.getProperty("debugKeyPassword")
            }
        }
        if (keystoreProperties.getProperty("releaseStoreFile") != null) {
            create("release") {
                storeFile = rootProject.file(keystoreProperties.getProperty("releaseStoreFile"))
                storePassword = keystoreProperties.getProperty("releaseStorePassword")
                keyAlias = keystoreProperties.getProperty("releaseKeyAlias")
                keyPassword = keystoreProperties.getProperty("releaseKeyPassword")
            }
        }
    }

    buildTypes {
        getByName("debug") {
            signingConfig = signingConfigs.getByName("debug")
        }
        getByName("release") {
            // R8 in full mode: shrink (remove unused code), optimize, obfuscate.
            // Resource shrinking is gated on minify being on, which it is.
            isMinifyEnabled = true
            isShrinkResources = true
            proguardFiles(
                getDefaultProguardFile("proguard-android-optimize.txt"),
                "proguard-rules.pro",
            )
            // Only attach the release signing config when the user actually
            // filled `keystore.properties` — otherwise the build just produces
            // an unsigned APK rather than failing with a cryptic Gradle error.
            if (keystoreProperties.getProperty("releaseStoreFile") != null) {
                signingConfig = signingConfigs.getByName("release")
            }
        }
    }
    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_11
        targetCompatibility = JavaVersion.VERSION_11
    }
}

room {
    schemaDirectory("$projectDir/schemas")
}

dependencies {
    debugImplementation(libs.compose.uiTooling)
    add("kspAndroid", libs.room.compiler)
    add("kspIosArm64", libs.room.compiler)
    add("kspIosSimulatorArm64", libs.room.compiler)
}

// Open-source licences shown in Ajustes → Licencias de código abierto.
// The list is generated from the Maven POMs of the Gradle dependencies and
// committed, so iOS and offline builds read the same file. Regenerate after
// any dependency change:
//   ./gradlew :composeApp:exportLibraryDefinitions
// (see docs/THIRD_PARTY_NOTICES.md).
aboutLibraries {
    export {
        outputFile = file("src/commonMain/composeResources/files/licenses/libraries.json")
        prettyPrint = true
    }
    collect {
        // POM metadata only; never call the network for licence text.
        fetchRemoteLicense = false
        fetchRemoteFunding = false
    }
    library {
        duplicationMode = com.mikepenz.aboutlibraries.plugin.DuplicateMode.MERGE
        duplicationRule = com.mikepenz.aboutlibraries.plugin.DuplicateRule.SIMPLE
    }
}
