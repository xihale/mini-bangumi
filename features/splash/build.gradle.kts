plugins {
    id("bgm.library")
}

kotlin {
    android {
        namespace = "top.xihale.bangumi.mini.features.settings"
        withHostTest {}
    }

    sourceSets {
        commonMain.dependencies {
            implementation(projects.shared.core)
            implementation(projects.shared.data)
            implementation(projects.shared.ui)
        }
        commonTest.dependencies {
            implementation(projects.shared.testFixtures)
            implementation(libs.androidx.datastore.preferences.core)
            implementation(libs.bundles.file.kit)
        }
    }
}