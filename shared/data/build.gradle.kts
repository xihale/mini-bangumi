plugins {
    id("bgm.library")
    alias(libs.plugins.googleKsp)
    alias(libs.plugins.kotlinKtorfit)
}

val generateBuildSecrets = tasks.register<GenerateBuildSecretsTask>("generateBuildSecrets") {
    envAppId.set(providers.environmentVariable(GenerateBuildSecretsTask.KEY_APP_ID))
    envAppSecret.set(providers.environmentVariable(GenerateBuildSecretsTask.KEY_APP_SECRET))
    envAppCallback.set(providers.environmentVariable(GenerateBuildSecretsTask.KEY_APP_CALLBACK))
    envDouBanApiKey.set(providers.environmentVariable(GenerateBuildSecretsTask.KEY_DOUBAN_API_KEY))
    envDouBanKey.set(providers.environmentVariable(GenerateBuildSecretsTask.KEY_DOUBAN_KEY))
    envDouBanUa.set(providers.environmentVariable(GenerateBuildSecretsTask.KEY_DOUBAN_UA))
    dotEnvContent.set(
        providers.fileContents(rootProject.layout.projectDirectory.file(".env")).asText
    )
    outputDir.set(layout.buildDirectory.dir("generated/secrets/commonMain/kotlin"))
}

kotlin {
    android {
        namespace = "top.xihale.bangumi.mini.shared.data"
        withHostTest {
            isReturnDefaultValues = true
        }
    }

    sourceSets {
        commonMain {
            kotlin.srcDir("build/generated/ksp/android/androidMain/kotlin")
            kotlin.srcDir(generateBuildSecrets.flatMap { it.outputDir })
        }
        commonTest.dependencies {
            implementation(projects.shared.testFixtures)
            implementation(libs.ktor.client.mock)
            implementation("org.jetbrains.kotlinx:kotlinx-coroutines-test:1.11.0")
        }
        getByName("androidHostTest").dependencies {
            implementation(libs.sqldelight.sqlite.driver)
        }
        commonMain.dependencies {
            implementation(projects.shared.core)
            implementation(projects.shared.coreNative)
            implementation(libs.cryptohash)
            implementation(libs.ksoup)
            implementation(libs.ksoup.html)
            implementation(libs.bundles.ktor.common)
            implementation(libs.bundles.ktorfit.common)
            implementation(libs.bundles.file.kit)
            implementation(libs.androidx.datastore.preferences)
            implementation(libs.androidx.datastore.preferences.core)
            implementation(libs.androidx.datastore.core.okio)
        }
    }
}
