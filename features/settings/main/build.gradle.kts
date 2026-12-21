plugins {
    id("bgm.library")
}


kotlin {
    android {
        namespace = "top.xihale.bangumi.mini.features.settings.main"
    }

    sourceSets {
        commonMain.dependencies {
            implementation(projects.shared.core)
            implementation(projects.shared.coreNative)
            implementation(projects.shared.data)
            implementation(projects.shared.ui)
        }
    }
}