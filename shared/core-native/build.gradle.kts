plugins {
    id("bgm.library")
    id("app.cash.sqldelight") version "2.4.1"
}

kotlin {
    android {
        namespace = "top.xihale.bangumi.mini.shared.libnative"
        withHostTest {}
    }

    sourceSets {
        androidMain.dependencies {
            implementation(libs.androidx.webkit)
            implementation(libs.conscrypt.android)
            implementation(libs.bundles.coil3.android)
            implementation(libs.ktor.client.okhttp)
            implementation(libs.sqldelight.android.driver)
            implementation(libs.tinypinyin.android)
        }
        getByName("androidHostTest").dependencies {
            implementation(libs.sqldelight.sqlite.driver)
        }
        commonMain.dependencies {
            implementation(libs.bundles.ktor.common)
            implementation(libs.bundles.file.kit)
            implementation(libs.sqldelight.runtime)
            implementation(libs.tinypinyin.core)
            implementation(libs.androidx.datastore.preferences)
            implementation(libs.androidx.datastore.preferences.core)
            implementation(libs.androidx.datastore.core.okio)
        }
    }
}

sqldelight {
    databases {
        create("AppDatabase") {
            packageName.set("top.xihale.bangumi.mini.shared.native")
        }
    }
}
