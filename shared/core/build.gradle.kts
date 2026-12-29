plugins {
    id("bgm.library")
}

kotlin {

    android {
        namespace = "top.xihale.bangumi.mini.shared.core"
        withHostTest {}
    }
    sourceSets {
        commonMain.dependencies {
            api(projects.shared.coreNative)
            api(projects.shared.coreResource)
            implementation(libs.ksoup)
            implementation(libs.ktor.client.core)
        }

        commonTest.dependencies {
            implementation(kotlin("test"))
            implementation(libs.ktor.client.mock)
            implementation("org.jetbrains.kotlinx:kotlinx-coroutines-test:1.11.0")
        }
    }
}
