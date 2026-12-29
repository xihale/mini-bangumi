plugins {
    id("bgm.library")
}


kotlin {
    android {
        namespace = "top.xihale.bangumi.mini.features.search.result"
        withHostTest {}
    }

    sourceSets {
        commonMain.dependencies {
            implementation(projects.shared.core)
            implementation(projects.shared.data)
            implementation(projects.shared.ui)
            implementation(projects.features.subject.page)
            implementation(projects.features.mono.page)
            implementation(projects.features.index.page)
            implementation(projects.features.tag.page)
        }

        commonTest.dependencies {
            implementation(kotlin("test"))
            implementation(projects.shared.testFixtures)
            implementation("org.jetbrains.kotlinx:kotlinx-coroutines-test:1.11.0")
        }
    }
}