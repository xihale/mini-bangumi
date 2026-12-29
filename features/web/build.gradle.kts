plugins {
    id("bgm.library")
}

kotlin {
    android {
        namespace = "top.xihale.bangumi.mini.features.web"
        withHostTest {}
    }

    sourceSets {
        commonMain.dependencies {
            implementation(projects.shared.core)
            implementation(projects.shared.data)
            implementation(projects.shared.ui)
            implementation(libs.ktor.client.core)
        }
        commonTest.dependencies {
            implementation(projects.shared.testFixtures)
            implementation(kotlin("test"))
        }
    }
}