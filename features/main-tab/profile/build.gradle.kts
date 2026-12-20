plugins {
    id("bgm.library")
}


kotlin {
    android {
        namespace = "top.xihale.bangumi.mini.features.main.tab.profile"
    }

    sourceSets {
        commonMain.dependencies {
            implementation(projects.shared.core)
            implementation(projects.shared.data)
            implementation(projects.shared.ui)

            implementation(projects.features.subject.page)
            implementation(projects.features.mono.page)
            implementation(projects.features.index.page)
            implementation(projects.features.friend)
            implementation(projects.features.user)
        }
    }
}