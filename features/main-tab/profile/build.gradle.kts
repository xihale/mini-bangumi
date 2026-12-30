plugins {
    id("bgm.library")
}


kotlin {
    android {
        namespace = "top.xihale.bangumi.mini.features.main.tab.profile"
        withHostTest {
            isReturnDefaultValues = true
        }
    }

    sourceSets {
        commonMain.dependencies {
            implementation(projects.shared.core)
            implementation(projects.shared.data)
            implementation(projects.shared.ui)

            implementation(projects.features.mono.page)
            implementation(projects.features.index.page)
            implementation(projects.features.friend)
            implementation(projects.features.user)
            implementation(projects.features.community)
        }
        commonTest.dependencies {
            implementation(projects.shared.testFixtures)
            implementation(libs.androidx.datastore.preferences.core)
            implementation("org.jetbrains.kotlinx:kotlinx-coroutines-test:1.11.0")
        }
    }
}