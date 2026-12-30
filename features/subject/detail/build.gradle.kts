plugins {
    id("bgm.library")
}


kotlin {
    android {
        namespace = "top.xihale.bangumi.mini.features.subject.detail"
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
            implementation(projects.features.preview.album)
            implementation(projects.features.index.page)
            implementation(projects.features.subject.page)
            implementation(libs.bundles.vico)
        }
        commonTest.dependencies {
            implementation(projects.shared.testFixtures)
            implementation("org.jetbrains.kotlinx:kotlinx-coroutines-test:1.11.0")
            implementation(libs.androidx.datastore.preferences.core)
        }
    }
}
