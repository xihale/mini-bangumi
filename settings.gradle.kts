@file:Suppress("UnstableApiUsage")

enableFeaturePreview("TYPESAFE_PROJECT_ACCESSORS")

pluginManagement {
    repositories {
        mavenCentral()
        google {
            mavenContent {
                includeGroupAndSubgroups("androidx")
                includeGroupAndSubgroups("com.android")
                includeGroupAndSubgroups("com.google")
            }
        }
        maven("https://maven.aliyun.com/repository/gradle-plugin")
        gradlePluginPortal()
    }
}

dependencyResolutionManagement {
    repositories {
        mavenCentral()
        google {
            mavenContent {
                includeGroupAndSubgroups("androidx")
                includeGroupAndSubgroups("com.android")
                includeGroupAndSubgroups("com.google")
            }
        }
        maven("https://maven.aliyun.com/repository/public")
        mavenLocal()
        maven("https://jogamp.org/deployment/maven")
        maven("https://jitpack.io")
    }
}

plugins {
    id("org.gradle.toolchains.foojay-resolver-convention") version "1.0.0"
}

rootProject.name = "bangumi-multiplatform"

include(":android")
include(":composeApp")
include(":shared:core")
include(":shared:core-native")
include(":shared:core-resource")
include(":shared:data")
include(":shared:ui")
include(":shared:ui-platform")
include(":shared:ui-video")
include(":shared:ui-material3")
include(":features:sign:sign-in")
include(":features:splash")
include(":features:message:main")
include(":features:message:chat")
include(":features:notification")
include(":features:main")
include(":features:main-tab:home")
include(":features:main-tab:profile")
include(":features:main-tab:timeline")
include(":features:main-tab:rakuen")
include(":features:main-tab:tracking")
include(":features:main-tab:newest")
include(":features:settings:main")
include(":features:settings:account")
include(":features:settings:bar")
include(":features:settings:block")
include(":features:settings:dns")
include(":features:settings:network")
include(":features:settings:privacy")
include(":features:settings:ui")
include(":features:search:input")
include(":features:search:result")
include(":features:subject:detail")
include(":features:subject:page")
include(":features:subject:browser")
include(":features:mono:detail")
include(":features:mono:page")
include(":features:mono:browser")
include(":features:preview:gallery")
include(":features:preview:album")
include(":features:preview:text")
include(":features:preview:main")
include(":features:preview:video")
include(":features:web")
include(":features:blog:page")
include(":features:groups:detail")
include(":features:groups:page")
include(":features:index:detail")
include(":features:index:page")
include(":features:tag:detail")
include(":features:tag:page")
include(":features:topic:page")
include(":features:topic:detail")
include(":features:friend")
include(":features:report")
include(":features:user")
include(":features:calendar")
include(":features:timeline:page")
include(":features:timeline:detail")
include(":features:publish:main")
