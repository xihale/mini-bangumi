plugins {
    id("bgm.library")
}

kotlin {
    android {
        namespace = "com.xiaoyv.bangumi.shared.resource"
        androidResources {
            enable = false
        }
    }
}

compose.resources {
    publicResClass = true
    generateResClass = always

    customDirectory(
        sourceSetName = "commonMain",
        directoryProvider = provider { layout.projectDirectory.dir("src/androidMain/res") }
    )
}