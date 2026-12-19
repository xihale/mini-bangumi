# mini-bangumi

`mini-bangumi` 是基于 [xiaoyvyv/bangumi](https://github.com/xiaoyvyv/bangumi)（Bangumi Multiplatform）精简而来的 **Android 端** [Bangumi.tv（番组计划）](https://bgm.tv) 第三方客户端分支。

[![License: GPL-3.0](https://img.shields.io/badge/License-GPL--3.0-blue.svg)](LICENSE)

> **当前状态**：已完成两轮模块与依赖裁剪（共保留 **52 个** Gradle 模块，其中 **43 个** `features/` 模块），移除了非核心第三方扩展、iOS/Desktop 目标、内置视频播放器、部分重型社区页面及冗余 UI 依赖；后续将按新的设计规范继续重构原生 Material 3 界面。详细清单见 [docs/MODULE_DECISION.md](docs/MODULE_DECISION.md)。

---

## 项目简介

- **目标平台**：仅面向 Android（`compileSdk` / `targetSdk 37`，`minSdk 24`）。
- **核心范围**：聚焦 Bangumi.tv 主站核心体验（登录、追番进度、条目/人物/标签浏览、搜索、目录、网页、图片预览、用户与设置）；超展开/话题/小组/日志等已转为网页打开。
- **原生与构建优化**：
  - 内置网页与人机验证已替换为纯原生 `AndroidView(WebView)`；启用 `enableEdgeToEdge()` 与预测性返回手势（`enableOnBackInvokedCallback="true"`）。
  - Release 启用 R8 Full Mode、代码混淆与资源压缩、日志剥离及精简打包排除项；Gradle 开启并行、构建缓存与配置缓存。
- **架构基础**：延续上游的模块化设计、MVI 架构（Orbit MVI）、Ktor/Ktorfit 网络层、Coil 3 与 Koin 依赖注入。

### 当前目录结构

```text
mini-bangumi/
├── android/                # Android 壳工程与 Application 配置
├── composeApp/             # Compose 应用入口与导航/DI 组装
├── shared/                 # 7 个共享基础模块（core / core-native / core-resource / data / ui / ui-platform / ui-material3）
├── features/               # 43 个按页面拆分的独立业务功能模块
└── docs/                   # 模块裁决、依赖审查与优化记录
```

---

## 编译与构建

### 环境要求

- JDK 17 及以上
- Android Studio（支持 Kotlin 2.5 与 AGP 9.x 的较新版本）

### Gradle 构建命令

```bash
./gradlew :android:assembleDebug
```

> **提示**：Release 签名需通过环境变量（`ANDROID_KEYSTORE_PATH` / `ANDROID_KEYSTORE_PASSWORD` / `ANDROID_KEY_ALIAS` / `ANDROID_KEY_PASSWORD`）提供，未配置时自动回退至 debug 签名；仓库不包含上游签名文件。离线环境尚需在联网后完成依赖同步与完整编译校验。

---

## 致谢 / Acknowledgments

本项目派生自开源项目 **[Bangumi Multiplatform](https://github.com/xiaoyvyv/bangumi)**，衷心感谢原作者及所有上游贡献者的辛勤工作：

- **原作者**：王怀玉（`xiaoyvyv`，[bangumi.tv/user/837364](https://bangumi.tv/user/837364)）
- **上游仓库**：[https://github.com/xiaoyvyv/bangumi](https://github.com/xiaoyvyv/bangumi)
- **分叉基线提交**：`6fb2cd502d0449f165bd6b9c26b1967ac4a5ce30`（2026-12-13, PR #129）
- **其他上游贡献者**：`zimya` / `melon`、`perqin`、`ɴᴇᴋᴏ`、`nanguaguag`、`lastou`、`henrik242`、`Hanfeng Lin` 等

详细的来源说明与主要修改记录请参阅 [NOTICE](NOTICE)。

---

## 开源协议 / License

本项目遵循 **[GNU General Public License v3.0 (GPL-3.0)](LICENSE)** 开源协议发布。上游归属与变更说明见 [NOTICE](NOTICE)。
