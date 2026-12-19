plugins {
    id("bgm.library")
}

kotlin {
    android {
        namespace = "top.xihale.bangumi.mini.shared.resource"

        androidResources {
            enable = true
        }
    }

    sourceSets {
        commonMain.dependencies {
            implementation(libs.bundles.file.kit)
        }
    }
}

compose.resources {
    publicResClass = true
    generateResClass = always
}