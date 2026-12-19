# mini-bangumi

`mini-bangumi` 是基于 [xiaoyvyv/bangumi](https://github.com/xiaoyvyv/bangumi)（Bangumi Multiplatform）精简而来的 **Android 端** [Bangumi.tv（番组计划）](https://bgm.tv) 第三方客户端分支。

[![License: GPL-3.0](https://img.shields.io/badge/License-GPL--3.0-blue.svg)](LICENSE)

> **当前状态**：本项目正处于**模块与依赖裁剪阶段**。非核心第三方扩展、跨平台目标（iOS / Desktop）及冗余资产已先行移除；后续将按新的设计规范，使用纯原生组件与 Material 3 逐步重建 UI。模块保留/移除与依赖审查清单见 [docs/MODULE_DECISION.md](docs/MODULE_DECISION.md)。

---

## 项目简介

- **目标平台**：仅面向 Android（已移除 iOS 与 Desktop/JVM 构建目标）。
- **核心范围**：聚焦 Bangumi.tv 主站核心体验（登录、追番进度、条目/人物/标签浏览、搜索、目录、网页与媒体预览、用户与基础设置），社区模块待进一步裁决。
- **架构基础**：延续上游的模块化设计、MVI 架构（Orbit MVI）、Ktor/Ktorfit 网络层与 Koin 依赖注入。

### 当前目录结构

```text
mini-bangumi/
├── android/                # Android 壳工程与 Application 配置
├── composeApp/             # Compose 应用入口与导航/DI 组装
├── shared/                 # 共享基础设施（core / core-native / core-resource / data / ui 等）
├── features/               # 按页面拆分的独立业务功能模块
└── docs/                   # 模块裁决与依赖审查文档
```

---

## 编译与构建

### 环境要求

- JDK 17 及以上
- Android Studio（支持 Kotlin 与 AGP 9.x 的较新版本）

### Gradle 构建命令

```bash
./gradlew :android:assembleDebug
```

> **提示**：由于当前仍处于裁剪与重构过渡期，若部分分支模块尚未完成最终裁决，请先确认工作树状态再执行构建。Release 签名需自行配置本地 keystore 或环境变量，仓库不包含上游签名文件。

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
