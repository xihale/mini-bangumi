plugins {
    id("bgm.library")
    alias(libs.plugins.googleKsp)
    alias(libs.plugins.kotlinKtorfit)
}

kotlin {
    android {
        namespace = "com.xiaoyv.bangumi.shared.data"
    }

    sourceSets {
        androidMain {
            kotlin.srcDir("build/generated/ksp/android/androidMain/kotlin")
        }
        commonTest.dependencies {
            implementation(libs.ktor.client.mock)
        }
        commonMain.dependencies {
            implementation(projects.shared.core)
            implementation(projects.shared.coreNative)
        }
    }
}
