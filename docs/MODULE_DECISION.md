# 模块裁决与依赖审查清单

本文档用于记录 `mini-bangumi`（派生自 `xiaoyvyv/bangumi` @ `6fb2cd502d0449f165bd6b9c26b1967ac4a5ce30`）在瘦身重构阶段的模块裁剪结果、保留模块裁决项及第三方依赖审查结论。

---

## A. 已经在本轮直接裁剪的模块与资产

| 类别 | 已移除模块 / 路径 | 数量 / 体积 | 说明 |
| --- | --- | --- | --- |
| Pixiv 扩展 | `features/pixiv/{main,illust/main,illust/page,tag/main,login,user/main,user/setting,user/edit}` | 8 个模块 | 第三方插画扩展，非 Bangumi 核心功能 |
| Mikan 与 Garden | `features/mikan/{studio,detail}`、`features/garden` | 3 个模块 | 磁力 / 种子资源聚合扩展 |
| Workflow 工作流 | `features/workflows`、`shared/data-workflow` | 2 个模块（约 888 KB） | 独立 DAG 自动化工作流引擎及界面 |
| Live2D 看板娘 | `shared/core-native` 内 Live2D 原生库与 C++ 源码、`features/settings/live2d`、Live2D 资源包 | 约 25 MB | 重量级原生渲染引擎与模型资源；`core-native` 其余基础能力保留 |
| 其他非核心功能 | `features/dollars`、`features/almanac`、`features/detect`、`features/settings/translate` | 4 个模块 | 聊天室、年度报告、以图搜番/角色、翻译设置 |
| 无用占位模块 | `features/sign/sign-up` | 1 个模块 | 未在导航图中注册，无 Kotlin 引用 |
| 液态玻璃特效 | `shared/ui-liquid` | 1 个模块（约 300 KB） | 含 `com.kyant.backdrop`（Apache-2.0）AGSL/Skiko 着色器 |
| 跨平台目标 | `iosApp/`、`build.ios.sh`、`composeApp/src/{iosMain,jvmMain}`、相关 CI workflow | 若干目录 | 聚焦 Android 单端，移除 iOS 与 Desktop/JVM 目标 |
| 未引用资产 | `internal/`（含未引用字体 `internal/font` 121 MB、docs/worker/open-api/bmo/live2d） | 约 124 MB | 无 Gradle 或 Kotlin 引用 |
| 上游签名与基线 | `android/keystore/`（含 `pepk.jar` 8.8 MB）、`android/src/release/generated/baselineProfiles/`、`:baselineprofile` | 约 23.4 MB | 上游发布签名与可重新生成的性能基线文件 |

---

## B. 当前保留的核心 Bangumi + 社区模块裁决表

当前 `features/` 下保留 **50 个** 功能模块（原始 68 个 − 已裁剪 18 个）。请在确认后勾选。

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

### 6. 媒体预览与网页（6）

| 模块 | 一句话说明 | 建议 | 裁决 |
| --- | --- | --- | --- |
| `:features:preview:main` | 媒体预览主入口 | 保留 | [ ] 保留 / [ ] 移除 |
| `:features:preview:album` | 相册 / 多图预览 | 保留 | [ ] 保留 / [ ] 移除 |
| `:features:preview:gallery` | 图库网格预览 | 保留 | [ ] 保留 / [ ] 移除 |
| `:features:preview:text` | 长文本 / BBCode 纯文本预览 | 待裁决 | [ ] 保留 / [ ] 移除 |
| `:features:preview:video` | 内置视频播放预览（依赖 `ui-video` / `mediamp`） | 建议可砍 | [ ] 保留 / [ ] 移除 |
| `:features:web` | 内置 WebView 页面 | 保留 | [ ] 保留 / [ ] 移除 |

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

### 8. 社区与社交（15）

| 模块 | 一句话说明 | 建议 | 裁决 |
| --- | --- | --- | --- |
| `:features:main-tab:timeline` | 时间线动态主 Tab | 待裁决 | [ ] 保留 / [ ] 移除 |
| `:features:main-tab:rakuen` | 超展开主 Tab | 待裁决 | [ ] 保留 / [ ] 移除 |
| `:features:main-tab:newest` | 最新动态 / 发现 Tab | 建议可砍 | [ ] 保留 / [ ] 移除 |
| `:features:timeline:page` | 时间线列表分页 | 待裁决 | [ ] 保留 / [ ] 移除 |
| `:features:timeline:detail` | 时间线单条详情 | 待裁决 | [ ] 保留 / [ ] 移除 |
| `:features:topic:page` | 话题列表分页 | 待裁决 | [ ] 保留 / [ ] 移除 |
| `:features:topic:detail` | 话题详情与回复（被 `tracking`/`subject` 引用） | 待裁决 | [ ] 保留 / [ ] 移除 |
| `:features:blog:page` | 日志列表分页 | 待裁决 | [ ] 保留 / [ ] 移除 |
| `:features:groups:page` | 小组列表分页 | 待裁决 | [ ] 保留 / [ ] 移除 |
| `:features:groups:detail` | 小组详情 | 待裁决 | [ ] 保留 / [ ] 移除 |
| `:features:message:main` | 站内私信列表 | 待裁决 | [ ] 保留 / [ ] 移除 |
| `:features:message:chat` | 站内私信聊天页 | 待裁决 | [ ] 保留 / [ ] 移除 |
| `:features:notification` | 通知提醒页 | 待裁决 | [ ] 保留 / [ ] 移除 |
| `:features:friend` | 好友 / 关注关系列表（被多模块引用） | 待裁决 | [ ] 保留 / [ ] 移除 |
| `:features:report` | 举报提交页 | 建议可砍 | [ ] 保留 / [ ] 移除 |

> **共享模块备注**：当前仍保留 `:shared:core`、`:shared:core-native`（已去 Live2D）、`:shared:core-resource`、`:shared:data`、`:shared:ui`、`:shared:ui-platform`、`:shared:ui-material3`、`:shared:ui-video`（仅被 `features:preview:video` 引用，若砍视频预览可一并移除）。

---

## C. 第三方 UI / 通用依赖审查表

数据来源：`gradle/libs.versions.toml`。若后续重构目标是 **“纯原生 UI，尽量无第三方 UI 依赖”**，重点关注第 2 类。

### 1. 纯原生 / 官方 Jetpack & Kotlin（建议保留）

| 依赖 / 组 | 版本 | 用途 | 备注 |
| --- | --- | --- | --- |
| Kotlin / `kotlinx-serialization` / `datetime` / `atomicfu` / `immutable` / `coroutines` | 2.5.0 / 1.13.0 等 | 语言运行时与基础库 | 官方基础依赖 |
| Compose（`runtime` / `foundation` / `ui` / `ui-graphics` / `resources` / `material3` / `material-icons-extended`） | 1.13.0 / 1.7.3 | 声明式 UI 与 Material 3 | 后续纯原生重构核心底座；`material-icons-extended` 体积较大，可按需裁剪 |
| AndroidX（`activity-compose`、`lifecycle-*`、`navigation3-ui`、`adaptive*`、`paging-*`、`datastore-*`、`webkit`） | 各官方版本 | 页面容器、生命周期、导航、分页、偏好存储、WebView | 官方 Jetpack 体系 |
| `desugar_jdk_libs`、`androidx-profileinstaller` | 2.1.5 / 1.4.1 | API 兼容与启动优化 | 可按需保留 |
| 测试依赖（`junit`、`androidx-junit`、`espresso`、`uiautomator`、`benchmark`） | 各版本 | 单元/UI 测试 | 保留；若移除 `:baselineprofile` 可清理 benchmark |

### 2. 第三方 UI / 动效 / 图标 / 媒体组件库（重点审查）

| 依赖 | 坐标 / 版本 | 用途 | 是否违背“纯原生 UI 无第三方 UI 依赖” | 后续建议 |
| --- | --- | --- | --- | --- |
| `android-immersionbar` | `com.geyifeng.immersionbar:immersionbar:3.3.3` | 沉浸式状态栏 | 是（非官方系统栏库） | 建议移除，改用官方 `enableEdgeToEdge()` / `WindowInsets` |
| `compose-webview` | `io.github.kevinnzou:compose-webview-multiplatform:2.0.3` | 跨平台 WebView 封装 | 是（第三方 UI 封装） | Android 单端可改用官方 `AndroidView(WebView)` |
| `compose-confettikit` | `io.github.vinceglb:confettikit:0.9.0` | 撒花动效 | 是（纯装饰第三方动效） | 建议移除 |
| `compose-markdown`（core / m3） | `com.mikepenz:multiplatform-markdown-renderer*:0.46.0` | Markdown 渲染 | 是（第三方 UI 渲染库） | 待裁决（若无重度 Markdown 场景可移除） |
| `compose-kuiver` | `io.github.justdeko:kuiver:0.6.0` | 图表/关系图组件 | 是（第三方 UI 组件） | 建议排查引用并评估移除 |
| `compose-mediamp`（all / runtime） | `org.openani.mediamp:mediamp-*:0.5.3` | 视频播放器 (MPV) | 是（重量级播放器组件） | 若移除 `:features:preview:video` 则一并移除 |
| `vico`（multiplatform / m3） | `com.patrykandpatrick.vico:multiplatform*:2.5.2` | 统计图表库 | 是（第三方图表 UI） | 待裁决（若不保留复杂图表可移除或自绘） |
| `zoomimage`（core / coil3 / resources） | `io.github.panpf.zoomimage:zoomimage-compose*:1.7.0` | 图片缩放预览 | 是（第三方手势/预览 UI） | 待裁决（简单场景可用原生 `transformable`） |
| `ksoup-html` | `io.github.xiaoyvyv:compose-html:1.0.5` | 上游作者封装的 HTML 渲染 Compose 组件 | 是（第三方/上游 UI 封装） | 待裁决（可评估是否保留或自行简化） |
| `filekit`（core / dialogs-compose / coil） | `io.github.vinceglb:filekit-*:0.17.1` | 文件选择对话框与封装 | 部分（`dialogs-compose` 为 UI） | Android 单端可改用 `ActivityResultContracts` |
| `krop`（core / extensions-filekit） | `com.attafitamim.krop:*:0.2.0` | 图片裁剪 UI | 是（第三方 UI 组件） | 若无头像/图片裁剪刚需可移除 |

### 3. 第三方网络 / 架构 / 图片加载 / 工具库

| 依赖 | 坐标 / 版本 | 用途 | 备注 |
| --- | --- | --- | --- |
| Orbit MVI | `org.orbit-mvi:orbit-{core,compose}:12.0.1` | MVI 状态管理 | 非视觉 UI 库；后续重构决定保留或改用纯 `StateFlow` ViewModel |
| Koin | `io.insert-koin:koin-*:4.2.2` | 依赖注入 | 架构基础，建议保留 |
| Ktor Client & Ktorfit | `io.ktor:*:3.6.2`、`de.jensklingenberg.ktorfit:*:2.7.5` | HTTP 网络层与声明式 API | 保留；Android 单端可移除 `ktor-client-darwin` |
| Coil 3（含 gif/svg/video/network-ktor3） | `io.coil-kt.coil3:*:3.6.3` | 图片加载与缓存 | 保留核心；`coil3-video` 可随视频预览一并评估 |
| `avif-coder` | `io.github.awxkee:avif-coder-coil:3.0.0` | AVIF 图片解码 | 含原生库，按需保留 |
| SQLDelight | `app.cash.sqldelight:*:2.4.1` | 本地数据库 | Android 单端可移除 `native-driver` / `sqlite-driver` |
| `ksoup` | `com.fleeksoft.ksoup:ksoup:0.2.6` | HTML 解析（爬 Bangumi 网页） | 核心数据解析依赖，建议保留 |
| `conscrypt` | `org.conscrypt:conscrypt-*:2.10.0` | TLS 支持（反 SNI 代理相关） | Android 单端可移除 `conscrypt-openjdk` |
| `cryptohash` / `cryptorandom` | `1.0.2` / `0.6.0` | 哈希与随机数 | 工具库，按实际引用保留 |
| `tinypinyin` | `com.github.promeg:tinypinyin*:2.0.3` | 汉字转拼音 | Android 单端可移除 `tinypinyin-jvm` |
| `kmp-zip` | `no.synth:kmp-zip:2.1.0` | ZIP 压缩/解压 | 若仅 Workflow 使用可评估移除 |
