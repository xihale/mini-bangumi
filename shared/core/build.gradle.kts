plugins {
    id("bgm.library")
}

kotlin {

    android {
        namespace = "top.xihale.bangumi.mini.shared.core"
    }
    sourceSets {
        commonMain.dependencies {
            api(projects.shared.coreNative)
            api(projects.shared.coreResource)
            implementation(libs.ksoup)
            implementation(libs.ktor.client.core)
        }
    }
}
