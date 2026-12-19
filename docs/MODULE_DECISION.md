# 模块裁决与依赖审查清单

本文档记录 `mini-bangumi`（派生自 `xiaoyvyv/bangumi` @ `6fb2cd502d0449f165bd6b9c26b1967ac4a5ce30`）在两轮瘦身后的模块裁剪结果、保留模块裁决项、第三方依赖审查结论及已启用的构建/原生优化。

当前 Gradle 总模块数：**52 个**（`android`、`composeApp`、7 个 `shared/*`、43 个 `features/*`）。

---

## A. 已经在本轮及上一轮直接裁剪的模块与资产

| 轮次 | 类别 | 已移除模块 / 路径 | 数量 / 体积 | 说明 |
| --- | --- | --- | --- | --- |
| Round 1 | Pixiv 扩展 | `features/pixiv/{main,illust/main,illust/page,tag/main,login,user/main,user/setting,user/edit}` | 8 个模块 | 第三方插画扩展，非 Bangumi 核心功能 |
| Round 1 | Mikan 与 Garden | `features/mikan/{studio,detail}`、`features/garden` | 3 个模块 | 磁力 / 种子资源聚合扩展 |
| Round 1 | Workflow 工作流 | `features/workflows`、`shared/data-workflow` | 2 个模块（约 888 KB） | 独立 DAG 自动化工作流引擎及界面 |
| Round 1 | Live2D 看板娘 | `shared/core-native` 内 Live2D 原生库与 C++ 源码、`features/settings/live2d`、Live2D 资源包 | 约 25 MB | 重量级原生渲染引擎与模型资源；`core-native` 其余基础能力保留 |
| Round 1 | 其他非核心功能 | `features/dollars`、`features/almanac`、`features/detect`、`features/settings/translate` | 4 个模块 | 聊天室、年度报告、以图搜番/角色、翻译设置 |
| Round 1 | 无用占位模块 | `features/sign/sign-up` | 1 个模块 | 未在导航图中注册，无 Kotlin 引用 |
| Round 1 | 液态玻璃特效 | `shared/ui-liquid` | 1 个模块（约 300 KB） | 含 `com.kyant.backdrop`（Apache-2.0）AGSL/Skiko 着色器 |
| Round 1 | 跨平台目标 | `iosApp/`、`build.ios.sh`、`composeApp/src/{iosMain,jvmMain}`、相关 CI workflow | 若干目录 | 聚焦 Android 单端，移除 iOS 与 Desktop/JVM 目标 |
| Round 1 | 未引用资产 | `internal/`（含未引用字体 `internal/font` 121 MB、docs/worker/open-api/bmo/live2d） | 约 124 MB | 无 Gradle 或 Kotlin 引用 |
| Round 1 | 上游签名与基线 | `android/keystore/`（含 `pepk.jar` 8.8 MB）、`android/src/release/generated/baselineProfiles/`、`:baselineprofile` | 约 23.4 MB | 上游发布签名与可重新生成的性能基线文件 |
| Round 2 | 视频预览与播放器 | `features/preview/video`、`shared/ui-video` | 2 个模块 | 移除内置 MPV 视频播放模块，`openVideo` 改为外部打开 |
| Round 2 | 社区重模块 | `features/main-tab/rakuen`、`features/topic/{detail,page}`、`features/groups/{detail,page}`、`features/blog/page` | 6 个模块 | 超展开、话题、小组、日志页面改为 `Screen.Web` 跳转 |
| Round 2 | 残留资源与死代码 | `shared/core-resource/.../files/mikan/mikan.json`、`ComposeRaKuen.kt`、`RakuenPageItem.kt`、`WebViewKt*.kt` | 若干文件 | 清理 Round 1/2 遗留的孤立资源与封装 |

---

## B. 当前保留的核心 Bangumi + 社区模块裁决表

当前 `features/` 下保留 **43 个** 功能模块（原始 68 个 − 已裁剪 25 个）。请在确认后勾选。

### 1. 外壳与登录（5）

| 模块 | 一句话说明 | 建议 | 裁决 |
| --- | --- | --- | --- |
| `:features:splash` | 启动页与初始化跳转 | 保留 | [ ] 保留 / [ ] 移除 |
| `:features:sign:sign-in` | Bangumi 账号登录页 | 保留 | [ ] 保留 / [ ] 移除 |
| `:features:main` | 主框架壳与底部导航容器 | 保留 | [ ] 保留 / [ ] 移除 |
| `:features:main-tab:home` | 首页主 Tab | 保留 | [ ] 保留 / [ ] 移除 |
| `:features:main-tab:profile` | 个人中心主 Tab | 保留 | [ ] 保留 / [ ] 移除 |

### 2. 条目与追番（5）

| 模块 | 一句话说明 | 建议 | 裁决 |
| --- | --- | --- | --- |
| `:features:main-tab:tracking` | 追番 / 在看进度主 Tab | 保留 | [ ] 保留 / [ ] 移除 |
| `:features:calendar` | 每日放送时间表 | 保留 | [ ] 保留 / [ ] 移除 |
| `:features:subject:detail` | 条目详情页（动画/书籍/游戏/音乐/三次元） | 保留 | [ ] 保留 / [ ] 移除 |
| `:features:subject:page` | 条目关联列表分页（评论/吐槽/角色等） | 保留 | [ ] 保留 / [ ] 移除 |
| `:features:subject:browser` | 条目条件筛选与分类浏览 | 保留 | [ ] 保留 / [ ] 移除 |

### 3. 搜索与发现（2）

| 模块 | 一句话说明 | 建议 | 裁决 |
| --- | --- | --- | --- |
| `:features:search:input` | 搜索输入与历史记录页 | 保留 | [ ] 保留 / [ ] 移除 |
| `:features:search:result` | 搜索结果展示页 | 保留 | [ ] 保留 / [ ] 移除 |

### 4. 人物与标签（5）

| 模块 | 一句话说明 | 建议 | 裁决 |
| --- | --- | --- | --- |
| `:features:mono:detail` | 角色 / 人物详情页 | 保留 | [ ] 保留 / [ ] 移除 |
| `:features:mono:page` | 角色 / 人物列表分页 | 保留 | [ ] 保留 / [ ] 移除 |
| `:features:mono:browser` | 角色 / 人物分类浏览 | 保留 | [ ] 保留 / [ ] 移除 |
| `:features:tag:detail` | 标签详情页 | 保留 | [ ] 保留 / [ ] 移除 |
| `:features:tag:page` | 标签列表分页 | 保留 | [ ] 保留 / [ ] 移除 |

### 5. 目录与发布（3）

| 模块 | 一句话说明 | 建议 | 裁决 |
| --- | --- | --- | --- |
| `:features:index:detail` | 目录详情页 | 保留 | [ ] 保留 / [ ] 移除 |
| `:features:index:page` | 目录列表分页 | 保留 | [ ] 保留 / [ ] 移除 |
| `:features:publish:main` | 发帖 / 发布内容编辑页 | 保留 | [ ] 保留 / [ ] 移除 |

### 6. 媒体预览与网页（5）

| 模块 | 一句话说明 | 建议 | 裁决 |
| --- | --- | --- | --- |
| `:features:preview:main` | 媒体预览主入口 | 保留 | [ ] 保留 / [ ] 移除 |
| `:features:preview:album` | 相册 / 多图预览 | 保留 | [ ] 保留 / [ ] 移除 |
| `:features:preview:gallery` | 图库网格预览 | 保留 | [ ] 保留 / [ ] 移除 |
| `:features:preview:text` | 长文本 / BBCode 纯文本预览 | 待裁决 | [ ] 保留 / [ ] 移除 |
| `:features:web` | 内置纯原生 `AndroidView(WebView)` 页面 | 保留 | [ ] 保留 / [ ] 移除 |

### 7. 用户与设置（9）

| 模块 | 一句话说明 | 建议 | 裁决 |
| --- | --- | --- | --- |
| `:features:user` | 用户主页 | 保留 | [ ] 保留 / [ ] 移除 |
| `:features:settings:main` | 设置首页入口 | 保留 | [ ] 保留 / [ ] 移除 |
| `:features:settings:account` | 账号与同步设置 | 保留 | [ ] 保留 / [ ] 移除 |
| `:features:settings:bar` | 底栏 / 导航栏定制设置 | 待裁决 | [ ] 保留 / [ ] 移除 |
| `:features:settings:block` | 屏蔽词 / 黑名单设置 | 保留 | [ ] 保留 / [ ] 移除 |
| `:features:settings:dns` | DNS / 代理相关设置 | 待裁决 | [ ] 保留 / [ ] 移除 |
| `:features:settings:network` | 网络请求与缓存设置 | 保留 | [ ] 保留 / [ ] 移除 |
| `:features:settings:privacy` | 隐私与安全设置 | 保留 | [ ] 保留 / [ ] 移除 |
| `:features:settings:ui` | 主题与界面外观设置 | 保留 | [ ] 保留 / [ ] 移除 |

### 8. 社区与社交（9）

| 模块 | 一句话说明 | 建议 | 裁决 |
| --- | --- | --- | --- |
| `:features:main-tab:timeline` | 时间线动态主 Tab | 待裁决 | [ ] 保留 / [ ] 移除 |
| `:features:main-tab:newest` | 最新动态 / 发现 Tab | 建议可砍 | [ ] 保留 / [ ] 移除 |
| `:features:timeline:page` | 时间线列表分页 | 待裁决 | [ ] 保留 / [ ] 移除 |
| `:features:timeline:detail` | 时间线单条详情 | 待裁决 | [ ] 保留 / [ ] 移除 |
| `:features:message:main` | 站内私信列表 | 待裁决 | [ ] 保留 / [ ] 移除 |
| `:features:message:chat` | 站内私信聊天页 | 待裁决 | [ ] 保留 / [ ] 移除 |
| `:features:notification` | 通知提醒页 | 待裁决 | [ ] 保留 / [ ] 移除 |
| `:features:friend` | 好友 / 关注关系列表（被多模块引用） | 待裁决 | [ ] 保留 / [ ] 移除 |
| `:features:report` | 举报提交页 | 建议可砍 | [ ] 保留 / [ ] 移除 |

> **共享模块备注**：当前保留 7 个 `shared/*` 模块（`:shared:core`、`:shared:core-native`、`:shared:core-resource`、`:shared:data`、`:shared:ui`、`:shared:ui-platform`、`:shared:ui-material3`）。部分 `topic`/`group`/`blog` 的 Data Repository/API/Parser 及 `TopicPageItem`、`ComposeTopicDetail`、`ComposeBlogDisplay` 因仍被 `home`、`publish`、`subject/detail`、`index/detail` 等保留模块引用而暂时留存。

---

## C. 第三方 UI / 通用依赖审查表

数据来源：Round 2 清理后的 `gradle/libs.versions.toml`。

### 1. 已在本轮移除的依赖

- **第三方 UI / 动效 / 媒体 / 工具库**：`mediamp`（`mediamp-all` / `mediamp-mpv-runtime`）、`coil3-video`、`android-immersionbar`、`compose-kuiver`、`compose-confettikit`、`ksoup-html`、`cryptorandom`、`compose-webview`、`compose-material-icons-extended`、`kmp-zip`。
  - `features/web` 与 `BgmTurnstile` 已全部替换为纯原生 `AndroidView(WebView)` + `WebSettings` / `WebViewClient` / `WebChromeClient` / `DisposableEffect { destroy() }`。
- **非 Android 平台驱动与测试工具**：`ktor-client-darwin`、`conscrypt-openjdk`、`sqldelight-native-driver`、`sqldelight-sqlite-driver`、`tinypinyin-jvm`、`kotlinx-coroutinesSwing`、`baselineprofile`、`uiautomator`、`benchmarkMacroJunit4`。

### 2. 纯原生 / 官方 Jetpack & Kotlin（当前保留）

| 依赖 / 组 | 版本 | 用途 | 备注 |
| --- | --- | --- | --- |
| Kotlin / `kotlinx-serialization` / `datetime` / `atomicfu` / `immutable` | 2.5.0 / 1.13.0 等 | 语言运行时与基础库 | 官方基础依赖 |
| Compose（`runtime` / `foundation` / `ui` / `ui-graphics` / `resources` / `material3`） | 1.13.0 | 声明式 UI 与 Material 3 | 后续纯原生重构核心底座 |
| AndroidX（`activity-compose`、`lifecycle-*`、`navigation3-ui`、`adaptive*`、`paging-*`、`datastore-*`、`webkit`） | 各官方版本 | 容器、生命周期、导航、分页、偏好存储、WebView | 官方 Jetpack 体系 |
| `desugar_jdk_libs`、`androidx-profileinstaller` | 2.1.5 / 1.4.1 | API 兼容与启动优化 | 保留 |
| 测试依赖（`junit`、`androidx-junit`、`espresso`） | 各版本 | 单元/UI 测试 | 保留 |

### 3. 仍保留的第三方 UI / 媒体组件库（后续 UI 重构可逐个裁决）

| 依赖 | 坐标 / 版本 | 用途 | 后续建议 |
| --- | --- | --- | --- |
| `compose-markdown`（core / m3） | `com.mikepenz:multiplatform-markdown-renderer*:0.46.0` | Markdown 渲染 | 仅 1 处引用，若无重度场景可移除 |
| `vico`（multiplatform / m3） | `com.patrykandpatrick.vico:multiplatform*:2.5.2` | 统计图表库 | 仅 2 处引用，可评估自绘或移除 |
| `zoomimage`（core / coil3 / resources） | `io.github.panpf.zoomimage:zoomimage-compose*:1.7.0` | 图片缩放预览 | 仅 1 处引用，简单场景可用原生 `transformable` |
| `filekit`（core / dialogs-compose / coil） | `io.github.vinceglb:filekit-*:0.17.1` | 文件选择对话框与封装 | Android 单端可改用 `ActivityResultContracts` |
| `krop`（core / extensions-filekit） | `com.attafitamim.krop:*:0.2.0` | 图片裁剪 UI | 仅 3 处引用，无裁剪刚需可移除 |

### 4. 第三方网络 / 架构 / 图片加载 / 工具库

| 依赖 | 坐标 / 版本 | 用途 | 备注 |
| --- | --- | --- | --- |
| Orbit MVI | `org.orbit-mvi:orbit-{core,compose}:12.0.1` | MVI 状态管理 | 架构依赖，保留或后续改纯 `StateFlow` |
| Koin | `io.insert-koin:koin-*:4.2.2` | 依赖注入 | 架构基础，保留 |
| Ktor Client & Ktorfit | `io.ktor:*:3.6.2`、`de.jensklingenberg.ktorfit:*:2.7.5` | HTTP 网络层与声明式 API | 保留（已移除 darwin） |
| Coil 3（core / compose / network-ktor3 / gif / svg） | `io.coil-kt.coil3:*:3.6.3` | 图片加载与缓存 | 保留（已移除 `coil3-video`） |
| `avif-coder` | `io.github.awxkee:avif-coder-coil:3.0.0` | AVIF 图片解码 | 按需保留 |
| SQLDelight | `app.cash.sqldelight:*:2.4.1` | 本地数据库 | 保留（已移除 native/sqlite driver） |
| `ksoup` | `com.fleeksoft.ksoup:ksoup:0.2.6` | HTML 解析 | 核心数据解析依赖，保留 |
| `conscrypt-android` | `org.conscrypt:conscrypt-android:2.10.0` | TLS 支持（反 SNI 相关） | 保留（已移除 openjdk） |
| `cryptohash` | `com.appmattus.crypto:cryptohash:1.0.2` | 哈希工具 | 保留（11 处引用） |
| `tinypinyin`（core / android） | `com.github.promeg:tinypinyin*:2.0.3` | 汉字转拼音 | 保留（已移除 jvm 词库） |

---

## D. 已启用的构建优化与原生 Android 特性

- **R8 / 混淆与资源压缩**：
  - `gradle.properties`：`android.enableR8.fullMode=true`
  - `android/build.gradle.kts`：`release` 启用 `isMinifyEnabled = true`、`isShrinkResources = true`，使用 `proguard-android-optimize.txt` + `proguard.pro`
  - `android/proguard.pro`：通过 `-assumenosideeffects` 移除 release 中的 `android.util.Log.{v,d,i}`，清理过期 Live2D/CEF/Swing/ksoup-html 规则
  - `packaging.resources.excludes`：排除 `META-INF/{AL2.0,LGPL2.1}`、`LICENSE*`、`NOTICE*`、`DEPENDENCIES`、`INDEX.LIST`、`*.version`
- **Gradle 构建性能**：启用 `org.gradle.parallel=true`、`org.gradle.caching=true`、`org.gradle.configuration-cache=true`、`isolated-projects` 与 `nonTransitiveRClass`；清理废弃 Apple/cinterop 标志。
- **Android 原生特性**：
  - `MainActivity.onCreate()` 使用原生 `enableEdgeToEdge()`（无 `ImmersionBar`）
  - `AndroidManifest.xml` 启用 `android:enableOnBackInvokedCallback="true"`（预测性返回手势）
  - `compileSdk` / `targetSdk` 均已就绪为 `37`（`minSdk 24`）
- **待办验证说明**：受当前离线环境无法访问 `dl.google.com` SSL 限制，依赖版本升级与完整 `./gradlew :android:assembleDebug` 编译校验需在联网环境下执行。
