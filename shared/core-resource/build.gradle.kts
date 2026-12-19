plugins {
    id("bgm.library")
}

kotlin {
    android {
        namespace = "com.xiaoyv.bangumi.shared.resource"
    }
}

compose.resources {
    publicResClass = true
    generateResClass = always
}