plugins {
    id("bgm.library")
}


kotlin {
    android {
        namespace = "top.xihale.bangumi.mini.features.subject.page"
        withHostTest {}
    }

    sourceSets {
        commonMain.dependencies {
            implementation(projects.shared.core)
            implementation(projects.shared.data)
            implementation(projects.shared.ui)
        }

        commonTest.dependencies {
            implementation(kotlin("test"))
            implementation(projects.shared.testFixtures)
            implementation(libs.androidx.datastore.preferences.core)
            implementation("org.jetbrains.kotlinx:kotlinx-coroutines-test:1.11.0")
        }
    }
}