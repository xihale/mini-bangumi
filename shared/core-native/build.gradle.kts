plugins {
    id("bgm.library")
    id("app.cash.sqldelight") version "2.4.1"
    alias(libs.plugins.googleKsp)
}

kotlin {
    android {
        namespace = "com.xiaoyv.bangumi.shared.libnative"
    }

    sourceSets {
        androidMain.dependencies {
            implementation(libs.avif.coder)
            implementation(libs.androidx.webkit)
            implementation(libs.conscrypt.android)
        }
    }
}

sqldelight {
    databases {
        create("AppDatabase") {
            packageName.set("com.xiaoyv.bangumi.shared.native")
        }
    }
}
