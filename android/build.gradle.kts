@file:Suppress("UnstableApiUsage")

import org.jetbrains.kotlin.gradle.dsl.JvmTarget

val appVersionCode = providers.gradleProperty("appVersionCode").get().toInt()
val appVersionName = providers.gradleProperty("appVersionName").get()

plugins {
    id("org.jetbrains.compose")
    id("org.jetbrains.kotlin.plugin.compose")
    id("com.android.application")
}

kotlin {
    compilerOptions {
        jvmTarget.set(JvmTarget.JVM_11)
    }
}

android {
    namespace = "top.xihale.bangumi.mini"
    compileSdk {
        version = release(libs.versions.android.compileSdk.get().toInt()) {
            minorApiLevel = libs.versions.android.compileSdkMinor.get().toInt()
        }
    }

    defaultConfig {
        applicationId = "top.xihale.bangumi.mini"
        minSdk = libs.versions.android.minSdk.get().toInt()
        targetSdk = libs.versions.android.targetSdk.get().toInt()
        versionCode = appVersionCode
        versionName = appVersionName

        testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"
        testInstrumentationRunnerArguments["clearPackageData"] = "false"
    }

    packaging {
        resources {
            excludes += listOf(
                "/META-INF/{AL2.0,LGPL2.1}",
                "/META-INF/LICENSE*",
                "/META-INF/NOTICE*",
                "/META-INF/DEPENDENCIES",
                "/META-INF/INDEX.LIST",
                "/META-INF/*.version"
            )
        }
        jniLibs {
            useLegacyPackaging = false
        }
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_11
        targetCompatibility = JavaVersion.VERSION_11
        isCoreLibraryDesugaringEnabled = false
    }

    buildFeatures {
        compose = true
    }

    splits {
        abi {
            isEnable = true
            isUniversalApk = false
            reset()
            include("arm64-v8a")
        }
    }

    val dotEnvValues = providers.fileContents(rootProject.layout.projectDirectory.file(".env"))
        .asText
        .orNull
        .orEmpty()
        .lineSequence()
        .map(String::trim)
        .filter { it.isNotEmpty() && !it.startsWith("#") && '=' in it }
        .associate { line ->
            val normalized = line.removePrefix("export ").trim()
            val key = normalized.substringBefore('=').trim()
            val rawValue = normalized.substringAfter('=').trim()
            val value = if (
                rawValue.length >= 2 &&
                ((rawValue.startsWith('"') && rawValue.endsWith('"')) ||
                    (rawValue.startsWith('\'') && rawValue.endsWith('\'')))
            ) {
                rawValue.substring(1, rawValue.lastIndex)
            } else {
                rawValue
            }
            key to value
        }

    fun resolveSigningValue(key: String): String? =
        providers.environmentVariable(key).orNull?.trim()?.takeIf { it.isNotEmpty() }
            ?: dotEnvValues[key]?.trim()?.takeIf { it.isNotEmpty() }

    val releaseStoreFile = resolveSigningValue("ANDROID_KEYSTORE_PATH")
        ?.let { path ->
            val candidate = file(path)
            if (candidate.exists()) candidate else rootProject.file(path)
        }
        ?.takeIf { it.exists() }
    val releaseStorePassword = resolveSigningValue("ANDROID_KEYSTORE_PASSWORD")
    val releaseKeyAlias = resolveSigningValue("ANDROID_KEY_ALIAS")
    val releaseKeyPassword = resolveSigningValue("ANDROID_KEY_PASSWORD")
    val hasReleaseSigning = releaseStoreFile != null &&
        !releaseStorePassword.isNullOrBlank() &&
        !releaseKeyAlias.isNullOrBlank() &&
        !releaseKeyPassword.isNullOrBlank()

    signingConfigs {
        if (hasReleaseSigning) {
            create("release") {
                storeFile = releaseStoreFile
                storePassword = releaseStorePassword
                keyAlias = releaseKeyAlias
                keyPassword = releaseKeyPassword
            }
        }
    }

    buildTypes {
        release {
            isMinifyEnabled = true
            isShrinkResources = true
            signingConfig = if (hasReleaseSigning) {
                signingConfigs.getByName("release")
            } else {
                signingConfigs.getByName("debug")
            }
            proguardFiles(
                getDefaultProguardFile("proguard-android-optimize.txt"),
                "proguard.pro"
            )
        }

        debug {
            applicationIdSuffix = ".debug"
            signingConfig = signingConfigs.getByName("debug")
        }

        create("benchmark") {
            initWith(getByName("release"))
            signingConfig = signingConfigs.getByName("debug")
            isProfileable = true
            matchingFallbacks += listOf("release")
        }
    }
}

dependencies {
    implementation(projects.composeApp)

    implementation(libs.bundles.compose.common)
    implementation(libs.bundles.kotlinx)

    implementation(projects.shared.ui)
    implementation(projects.shared.coreNative)
    implementation(projects.shared.coreResource)

    implementation(libs.androidx.activity.compose)
    implementation(libs.androidx.profileinstaller)
    implementation(libs.androidx.datastore.preferences)
    implementation(libs.androidx.datastore.preferences.core)

    debugImplementation(libs.compose.ui.tooling)


    testImplementation(libs.junit)
    androidTestImplementation(libs.androidx.test.core)
    androidTestImplementation(libs.androidx.test.ext.junit)
    androidTestImplementation(libs.androidx.test.runner)
    androidTestImplementation(libs.sqldelight.android.driver)
    androidTestImplementation(projects.shared.data)
}
