# mini-bangumi — shared/core-native

`shared/core-native` 是 `mini-bangumi`（[xihale/mini-bangumi](https://github.com/xihale/mini-bangumi)，基于 [xiaoyvyv/bangumi](https://github.com/xiaoyvyv/bangumi) 的 Fork 分支）中负责 **Android 平台原生能力与底层绑定**的共享模块。

> **说明**：上游原版包含的 Live2D Cubism SDK、C++/JNI 渲染引擎以及 iOS/Desktop/JVM 目标已在本分支中移除；当前模块仅保留 Android 单端实现。

## 主要职责

- `System` / `ActionHandler` 平台能力封装（剪贴板、分享、浏览器跳转、深度链接设置、日志与缓存清理）
- 网络层：OkHttp 客户端构造、自定义 DNS Hosts 映射、TLS 分片与 Cloudflare 节点探测
- 本地存储：DataStore Preferences 与 SQLDelight 数据库（包名 `top.xihale.bangumi.mini.shared.native`）
- 图片加载与工具：Coil 3 Android 集成与 TinyPinyin 拼音工具

## 致谢与协议

本模块源码派生自上游项目 [Bangumi Multiplatform](https://github.com/xiaoyvyv/bangumi)（原作者：王怀玉 / `xiaoyvyv`），遵循根目录的 **[GPL-3.0](../../LICENSE)** 协议，详见 [NOTICE](../../NOTICE)。
