plugins {
    id("bgm.library")
}


kotlin {
    android {
        namespace = "top.xihale.bangumi.mini.features.settings.network"
    }

    sourceSets {
        commonMain.dependencies {
            implementation(projects.shared.core)
            implementation(projects.shared.data)
            implementation(projects.shared.ui)
        }
    }
}