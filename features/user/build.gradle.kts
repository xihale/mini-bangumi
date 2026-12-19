plugins {
    id("bgm.library")
}


kotlin {
    android {
        namespace = "top.xihale.bangumi.mini.features.user"
    }

    sourceSets {
        commonMain.dependencies {
            implementation(projects.shared.core)
            implementation(projects.shared.data)
            implementation(projects.shared.ui)
            implementation(projects.features.subject.page)
            implementation(projects.features.friend)
            implementation(projects.features.timeline.page)
            implementation(libs.bundles.vico)
        }
    }
}