plugins {
    id("bgm.library")
}

kotlin {
    android {
        namespace = "top.xihale.bangumi.mini.features.sign.sign_in"
    }

    sourceSets {
        commonMain.dependencies {
            implementation(projects.shared.core)
            implementation(projects.shared.data)
            implementation(projects.shared.ui)
        }
    }
}