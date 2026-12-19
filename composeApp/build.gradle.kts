plugins {
    id("bgm.library")
    id("org.jetbrains.compose.hot-reload")
}

kotlin {
    android {
        namespace = "com.xiaoyv.bangumi.compose"
    }

    sourceSets {
        commonMain.dependencies {
            implementation(projects.shared.ui)
            implementation(projects.shared.core)
            implementation(projects.shared.coreNative)
            implementation(projects.shared.coreResource)
            implementation(projects.shared.data)
            implementation(projects.features.splash)
            implementation(projects.features.sign.signIn)
            implementation(projects.features.main)
            implementation(projects.features.mainTab.home)
            implementation(projects.features.mainTab.timeline)
            implementation(projects.features.mainTab.tracking)
            implementation(projects.features.mainTab.profile)
            implementation(projects.features.mainTab.newest)
            implementation(projects.features.settings.main)
            implementation(projects.features.settings.account)
            implementation(projects.features.settings.dns)
            implementation(projects.features.settings.bar)
            implementation(projects.features.settings.block)
            implementation(projects.features.settings.network)
            implementation(projects.features.settings.privacy)
            implementation(projects.features.settings.ui)
            implementation(projects.features.message.main)
            implementation(projects.features.message.chat)
            implementation(projects.features.notification)
            implementation(projects.features.search.input)
            implementation(projects.features.search.result)
            implementation(projects.features.subject.detail)
            implementation(projects.features.subject.page)
            implementation(projects.features.subject.browser)
            implementation(projects.features.mono.detail)
            implementation(projects.features.mono.page)
            implementation(projects.features.mono.browser)
            implementation(projects.features.preview.album)
            implementation(projects.features.preview.gallery)
            implementation(projects.features.preview.main)
            implementation(projects.features.preview.text)
            implementation(projects.features.web)
            implementation(projects.features.report)
            implementation(projects.features.friend)
            implementation(projects.features.index.page)
            implementation(projects.features.index.detail)
            implementation(projects.features.user)
            implementation(projects.features.timeline.page)
            implementation(projects.features.timeline.detail)
            implementation(projects.features.publish.main)
            implementation(projects.features.calendar)
            implementation(projects.features.tag.page)
            implementation(projects.features.tag.detail)
        }
    }
}
