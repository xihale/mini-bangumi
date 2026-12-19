plugins {
    id("bgm.library")
    alias(libs.plugins.googleKsp)
    alias(libs.plugins.kotlinKtorfit)
}

kotlin {
    android {
        namespace = "top.xihale.bangumi.mini.shared.data"
        withHostTest {}
    }

    sourceSets {
        commonMain {
            kotlin.srcDir("build/generated/ksp/android/androidMain/kotlin")
        }
        commonTest.dependencies {
            implementation(libs.ktor.client.mock)
        }
        commonMain.dependencies {
            implementation(projects.shared.core)
            implementation(projects.shared.coreNative)
            implementation(libs.cryptohash)
            implementation(libs.ksoup)
            implementation(libs.ksoup.html)
            implementation(libs.bundles.ktor.common)
            implementation(libs.bundles.ktorfit.common)
            implementation(libs.bundles.file.kit)
            implementation(libs.androidx.datastore.preferences)
            implementation(libs.androidx.datastore.preferences.core)
            implementation(libs.androidx.datastore.core.okio)
        }
    }
}
