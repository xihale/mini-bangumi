plugins {
    id("bgm.library")
}


kotlin {
    android {
        namespace = "top.xihale.bangumi.mini.features.user"
        withHostTest {
            isReturnDefaultValues = true
        }
    }

    sourceSets {
        commonMain.dependencies {
            implementation(projects.shared.core)
            implementation(projects.shared.data)
            implementation(projects.shared.ui)
            implementation(projects.features.subject.page)
            implementation(projects.features.friend)
            implementation(projects.features.timeline.page)
            implementation(projects.features.community)
            implementation(libs.bundles.vico)
        }
        commonTest.dependencies {
            implementation(projects.shared.testFixtures)
            implementation(libs.androidx.datastore.preferences.core)
            implementation("org.jetbrains.kotlinx:kotlinx-coroutines-test:1.11.0")
        }
    }
}