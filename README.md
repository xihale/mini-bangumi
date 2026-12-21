# mini-bangumi

`mini-bangumi` 是个人维护的 **Android 端** [Bangumi.tv（番组计划）](https://bgm.tv) 第三方客户端 Fork 分支，基于开源项目 [xiaoyvyv/bangumi](https://github.com/xiaoyvyv/bangumi)（Bangumi Multiplatform）精简、重构而来。

- **Fork 仓库**：[https://github.com/xihale/mini-bangumi](https://github.com/xihale/mini-bangumi)
- **上游仓库**：[https://github.com/xiaoyvyv/bangumi](https://github.com/xiaoyvyv/bangumi)
- **开源协议**：[![License: GPL-3.0](https://img.shields.io/badge/License-GPL--3.0-blue.svg)](LICENSE)（遵循上游 GPL-3.0 协议）

> **说明**：本项目严格遵循上游 **GNU General Public License v3.0 (GPL-3.0)** 协议，完整保留原作者版权声明、贡献者名单与变更记录（见 [LICENSE](LICENSE) 与 [NOTICE](NOTICE)）。

---

## 核心特色

### 1. 纯 Android 聚焦的模块化 MVI 架构
- **50 个 Gradle 模块**：`android`、`composeApp`、7 个 `shared/*` 基础模块、41 个 `features/*` 按页面拆分的独立业务模块，页面之间互不耦合。
- **技术栈**：Kotlin 2.5、Compose 1.13、Material 3、Navigation 3、Orbit MVI、Koin、Ktor / Ktorfit、Coil 3、SQLDelight；通过 `buildSrc` 约定插件统一构建配置。
- **包名与平台**：仅面向 Android（`minSdk 24`、`compileSdk` / `targetSdk 37`），`applicationId` 与主包名为 `top.xihale.bangumi.mini`。

### 2. 多级缓存与跨页面状态同步
- **多级缓存体系**（`MultiLevelCache` / `SingleFlight` / `CacheInvalidationCoordinator`）：整合内存 LRU、磁盘持久化、HTTP 磁盘缓存与 SQLDelight 临时缓存，支持按命名空间统计与防并发击穿。
- **缓存可观测与细粒度清理**：设置页提供缓存明细底部弹窗，展示总体积、条目数、命中率及按模块分布（首页/条目/人物/用户/放送/画廊/索引/豆瓣/API），支持单项清理与一键清空。
- **全局个人状态同步**：通过 `PersonalStateStore`、`MemoryPagingStore` 与 `SubjectQuickCollectHost` 实现收藏、进度等个人状态在列表分页与详情页间的实时同步。

### 3. 反 SNI / DNS 优选与原生网络层
- 支持自定义 DNS Hosts 映射、**TLS 分片**（`tlsFragmentationDomains`）与 `AntiSniWebProxy`。
- **Cloudflare 节点探测**：采用两阶段 warm TTFB 探测与扩展候选池，持久化 DNS 缓存元数据，进入页面不强制自动刷新，原生 Material 3 界面重构。

### 4. 启动、包体与构建速度优化
- **原生替代与瘦身**：
  - 内置网页与 Turnstile 人机验证替换为纯原生 `AndroidView(WebView)`（移除第三方 `compose-webview`）。
  - 移除 `avif-coder`，改为使用 Android API 31+ 原生 AVIF 解码。
  - 原生 `enableEdgeToEdge()` 与预测性返回手势（`enableOnBackInvokedCallback="true"`）。
  - 保留 `androidx-profileinstaller`，优化 Compose 重组与启动渲染，消除多余双层加载动画。
- **资源与混淆**：合并去重 `composeResources` 到 `commonMain`；Release 启用 R8 Full Mode、代码混淆与资源压缩、日志剥离及打包排除项。
- **构建提速**：依赖按实际消费模块下沉（不再经约定插件向全部 50 个模块泄漏重型依赖），移除无用的 `withJava()`、全局 `withHostTest {}` 与非资源模块 `androidResources`，启用并行、构建缓存与配置缓存。

### 5. 交互与可定制性增强
- 首页底栏 Tab 与快捷入口支持**拖拽排序编辑器**，支持双色画布编辑与 3–6 列自适应布局。
- 收藏列表支持排序与卡片布局优化；条目支持快捷收藏弹窗。
- 完善目录（Index）管理 UI 与仓储能力。

---

## 能力清单

| 领域 | 包含模块（41 个 `features/`） | 主要能力 |
| --- | --- | --- |
| 启动与框架 | `splash`、`sign/sign-in`、`main`、`main-tab/{home,profile,timeline,tracking}` | 启动页、登录、主框架、首页、个人中心、时间线、追番进度 |
| 条目与放送 | `calendar`、`subject/{detail,page,browser}` | 每日放送、条目详情（动画/书籍/游戏/音乐/三次元）、关联分页、筛选浏览 |
| 搜索与标签 | `search/{input,result}`、`tag/{detail,page}` | 搜索输入/历史/结果、标签详情与列表 |
| 角色与人物 | `mono/{detail,page,browser}` | 角色/人物详情、列表分页、分类浏览 |
| 目录与发布 | `index/{detail,page}`、`publish/main` | 目录详情/管理/分页、内容发布编辑 |
| 社区与社交 | `timeline/{page,detail}`、`message/{main,chat}`、`notification`、`friend`、`user` | 时间线、私信与聊天、通知、好友关系、用户主页 |
| 媒体与网页 | `preview/{main,album,gallery,text}`、`web` | 图片预览/相册/图库/纯文本预览、原生 WebView（承载超展开/话题/小组/日志等） |
| 设置 | `settings/{main,account,bar,block,dns,network,privacy,ui}` | 账号、底栏/快捷入口定制、屏蔽、DNS/优选、网络、隐私、外观、缓存明细与关于弹窗 |

**7 个 `shared/` 基础模块**：`core`、`core-native`、`core-resource`、`data`、`ui`、`ui-platform`、`ui-material3`。

### 目录结构

```text
mini-bangumi/
├── android/                # Android 壳工程与 Application 配置
├── composeApp/             # Compose 应用入口与导航/DI 组装
├── shared/                 # 7 个共享基础模块
└── features/               # 41 个按页面拆分的独立业务功能模块
```

---

## 与上游 `xiaoyvyv/bangumi` 的区别

| 维度 | 上游 `xiaoyvyv/bangumi` | 本分支 `mini-bangumi` |
| --- | --- | --- |
| **目标平台** | KMP 多端（Android + iOS + Desktop/JVM） | **仅 Android**（`minSdk 24`、`compileSdk` / `targetSdk 37`） |
| **包名与工程标识** | `com.xiaoyv.bangumi` / `bangumi-multiplatform` | `top.xihale.bangumi.mini` / `mini-bangumi`（保留 `androidx.compose.material3` 与三方 `com.xiaoyv.library` 不变） |
| **第三方扩展** | 含 Pixiv（8 模块）、Mikan/Garden（3 模块）、Workflow 自动化（2 模块） | **全部移除** |
| **Live2D 与液态玻璃** | 含 Live2D Cubism Native/C++/模型资产（约 25 MB）、`shared/ui-liquid` | **全部移除** |
| **视频与重社区模块** | 含 `shared/ui-video`、`preview/video`、超展开/话题/小组/日志原生模块、dollars/almanac/detect/translate/sign-up | **移除**；社区长尾页面统一走内置原生 `WebView`，视频改外部打开 |
| **WebView 与 AVIF** | 第三方 `compose-webview` + `avif-coder` | 原生 `AndroidView(WebView)` + API 31+ 原生 AVIF |
| **缓存与状态** | 基础缓存与各页独立请求 | 新增 `MultiLevelCache` + `SingleFlight` + HTTP 缓存 + 缓存明细清理弹窗；增强 `PersonalStateStore` 与跨页同步 |
| **DNS / 反 SNI** | 基础自定义 Hosts / SNI | 两阶段 warm TTFB Cloudflare 探测、扩大候选池、元数据持久化与原生 M3 重构 |
| **首页/收藏/目录体验** | 固定/基础配置 | 新增底栏与快捷入口**拖拽编辑**、**快捷收藏 Host**、**收藏排序与 3–6 列自适应**、完善目录管理 |
| **构建与分发** | 约定插件统一注入重依赖、含上游签名与多端 CI | 依赖精细化下沉（Debug 任务数 `928 → 552`）、移除上游签名文件与 `internal/` 资产、R8 Full Mode 与资源去重 |
| **仓库与致谢** | 原仓库 `xiaoyvyv/bangumi` | 设置/关于页与文档链接至 `xihale/mini-bangumi`，内置「关于 mini-bangumi」弹窗说明 Fork 来源并致谢原作者及上游贡献者 |

> **说明**：`io.github.xiaoyvyv:compose-html`（`ksoup-html`，用于 BBCode/HTML 渲染）以及部分上游运行时接口/代理地址目前仍保留以确保功能完整。

---

## 编译与构建

### 环境要求

- JDK 17 及以上
- Android SDK（需配置 `ANDROID_HOME` 环境变量或项目根目录 `local.properties`）
- Android Studio（支持 Kotlin 2.5 与 AGP 9.x 的较新版本）

### 环境变量与凭据配置

构建前可复制 `.env.example` 为 `.env` 并填入自己的凭据（`.env` 已被 `.gitignore` 忽略）：

- **Bangumi OAuth（登录后必需）**：前往 [bgm.tv/dev/app](https://bgm.tv/dev/app) 创建应用，填写 `BGM_APP_ID`、`BGM_APP_SECRET`、`BGM_APP_CALLBACK`。未配置时仍可编译，但 OAuth 登录不可用。
- **豆瓣 API（可选）**：`DOUBAN_API_KEY`、`DOUBAN_KEY`、`DOUBAN_UA`。

### Gradle 构建命令

```bash
# 编译 Debug APK
ANDROID_HOME=/path/to/Android/Sdk ./gradlew :android:assembleDebug

# 运行宿主单元测试（shared:data 与 shared:ui）
ANDROID_HOME=/path/to/Android/Sdk ./gradlew :shared:data:testAndroidHostTest :shared:ui:testAndroidHostTest
```

> **提示**：Release 签名需通过环境变量（`ANDROID_KEYSTORE_PATH` / `ANDROID_KEYSTORE_PASSWORD` / `ANDROID_KEY_ALIAS` / `ANDROID_KEY_PASSWORD`）提供，未配置时自动回退至 debug 签名；本仓库不包含任何上游签名文件。

---

## 致谢 / Acknowledgments

本项目派生自开源项目 **[Bangumi Multiplatform](https://github.com/xiaoyvyv/bangumi)**，衷心感谢原作者及所有上游贡献者的辛勤工作与无私分享：

- **原作者**：王怀玉（`xiaoyvyv`，[GitHub](https://github.com/xiaoyvyv) / [bangumi.tv/user/837364](https://bangumi.tv/user/837364)）
- **上游仓库**：[https://github.com/xiaoyvyv/bangumi](https://github.com/xiaoyvyv/bangumi)
- **分叉基线提交**：`6fb2cd502d0449f165bd6b9c26b1967ac4a5ce30`（2026-12-13, PR #129）
- **其他上游贡献者**：`zimya` / `melon`、`perqin`、`ɴᴇᴋᴏ`、`nanguaguag`、`lastou`、`henrik242`、`Hanfeng Lin` 等

详细的来源说明与主要修改记录请参阅 [NOTICE](NOTICE)。

---

## 开源协议 / License

本项目遵循上游项目的 **[GNU General Public License v3.0 (GPL-3.0)](LICENSE)** 协议发布，上游归属与变更说明见 [NOTICE](NOTICE)。
