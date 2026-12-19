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
            implementation(libs.bundles.krop)
        }

        commonTest.dependencies {
            implementation(kotlin("test"))
        }
    }
}
