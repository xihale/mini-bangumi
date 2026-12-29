plugins {
    id("bgm.library")
}

kotlin {
    android {
        namespace = "top.xihale.bangumi.mini.shared.ui"
        withHostTest {}
    }

    sourceSets {
        commonMain.dependencies {
            implementation(projects.shared.core)
            implementation(projects.shared.data)

            api(projects.shared.uiPlatform)
            api(projects.shared.uiMaterial3)

            implementation(libs.ksoup.html)
            implementation(libs.ktor.client.core)
            implementation(libs.bundles.markdown)
            implementation(libs.bundles.file.kit)
        }

        commonTest.dependencies {
            implementation(kotlin("test"))
            implementation(projects.shared.testFixtures)
            implementation("org.jetbrains.kotlinx:kotlinx-coroutines-test:1.11.0")
        }
    }
}
