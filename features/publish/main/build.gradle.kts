plugins {
    id("bgm.library")
}

kotlin {
    android {
        namespace = "top.xihale.bangumi.mini.features.publish.main"
        withHostTest {}
    }
    sourceSets {
        commonMain.dependencies {
            implementation(projects.shared.core)
            implementation(projects.shared.data)
            implementation(projects.shared.ui)
            implementation(libs.bundles.file.kit)
        }

        commonTest.dependencies {
            implementation(kotlin("test"))
        }
    }
}
