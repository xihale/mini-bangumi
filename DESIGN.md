# mini-bangumi 设计系统规范（DESIGN.md）

> **来源与融合原则**：本规范以 [LitHub DESIGN.md](file:///home/xihale/Desktop/learning/android/lithub/DESIGN.md) 的视觉方向为骨架，结合 `mini-bangumi` 现有的 `shared/ui/.../theme/`（`Color.kt`、`Theme.kt`、`Layout.kt`、`Type.kt`）与 ACG 条目追番场景进行**取其精华的融合固化**。
>
> **实施原则**：**纯原生 Jetpack Compose / Material 3**，零第三方 UI 特效库依赖（`ui-liquid`、`immersionbar`、`compose-webview` 等均已移除）。在正式动手改 UI 代码前，先以本文档作为唯一设计基准。

---

## 1. 视觉风格与核心原则

1. **零杂讯、零重阴影（Zero Clutter, Zero Heavy Shadows）**
   - 层级来自清晰的表面阶梯对比、`0.5dp` 极细卡片边框（`8%` alpha）与更安静的内部割线（`5%` alpha）。
   - 禁止厚重投影、霓虹渐变、全宽饱和色顶栏以及 `2dp+` 粗边框。
   - **全局强制 `surfaceTint = Color.Transparent`**，避免 Material 3 默认 elevation 色偏污染纯白与黑曜石表面。
2. **双性格中性表面（Pure Paper × Linear Obsidian × AMOLED）**
   - **浅色（Pure Crisp Paper）**：纯白画布与卡片（`#FFFFFF`），内嵌胶囊/按压层（`#ECEFF4`），媒体/简介凹槽（`#F0F2F6`），深石板墨色（`#0F172A`）。
   - **深色（Linear Obsidian 4-Tier，默认）**：深石板黑画布（`#0B0D11`），抬升卡片（`#13161C`），胶囊/按压层（`#1C2029`），凹槽（`#0F1217`，刻意比卡片更深）。
   - **纯黑（AMOLED，可选开关）**：`#000000` 画布配合中性阶梯容器（`#0A0A0A` / `#121212` / `#1A1A1A` / `#242424`）。
   - *对比 `mini-bangumi` 现状*：原 `Color.kt` 深色模式直接默认 `#000000`，现改为 **Obsidian `#0B0D11` 为默认深色，AMOLED `#000000` 作为可选开关**。
3. **Calm First（克制默认）**
   - 默认收敛高频红点与彩虹标签噪音；未读提示在克制模式下可用 `6dp` 主色圆点替代数字红角标。
   - **只隐藏噪音，不隐藏功能** —— 任何核心追番/评分/收藏操作都必须保持可达。
4. **120Hz 可中断物理动效**
   - 空间位移/缩放使用弹簧（Spring），透明度/颜色使用无过冲缓动（Tween），列表滚动保持线性干脆、不做橡皮筋回弹。
5. **纯原生与无障碍底座**
   - 根主题支持三档对比度（`STANDARD` / `MEDIUM` / `HIGH`）、减弱动效（`reducedMotion`）、触觉反馈开关（`hapticFeedbackEnabled`）、纯黑模式（`pureBlackDarkMode`）。
   - 原生 `enableEdgeToEdge()` 与预测性返回手势（`android:enableOnBackInvokedCallback="true"`）作为基础能力。

---

## 2. 色彩系统与表面角色

### 2.1 中性表面与墨色（采用 LitHub 体系）

| 角色 | Light（Pure Paper） | Dark（Linear Obsidian） | Dark（AMOLED） | Compose / 语义角色 |
| :--- | :--- | :--- | :--- | :--- |
| **App 画布** | `#FFFFFF` | `#0B0D11` | `#000000` | `background` / `surface` |
| **分组卡片表面** | `#FFFFFF` | `#13161C` | `#0A0A0A` | `surfaceContainerLowest` / `cardSurface` |
| **媒体/简介凹槽** | `#F0F2F6` | `#0F1217` | `#080808` | `codeWell` / `mediaWell` |
| **胶囊/内嵌/按压** | `#ECEFF4` | `#1C2029` | `#121212` | `surfaceContainerHigh` / `subtlePill` |
| **最高容器** | `#DDE4EE` | `#2B3340` | `#242424` | `surfaceContainerHighest` |
| **分段轨道** | `#E8ECF2` | `#0F1217` | `#0C0C0C` | `segmentedTrack` |
| **分段激活胶囊** | `#FFFFFF` | `#242935` | `#1E1E1E` | `segmentedActive` |
| **卡片边框 (`0.5dp`)** | `rgba(15, 23, 42, 0.08)` | `rgba(255, 255, 255, 0.08)` | `rgba(255, 255, 255, 0.12)` | `outline` / `cardBorder` |
| **内部极细割线 (`0.5dp`)** | `rgba(15, 23, 42, 0.05)` | `rgba(255, 255, 255, 0.05)` | `rgba(255, 255, 255, 0.09)` | `outlineVariant` / `hairline` |
| **主墨色** | `#0F172A` | `#F2F4F8` | `#F2F4F8` | `onSurface` / `onBackground` |
| **次墨色** | `#475569` | `#949BA6` | `#949BA6` | `onSurfaceVariant` |
| **弱/三级墨色** | `#8896A8` | `#636B78` | `#636B78` | `textTertiary` |
| **骨架屏底色 / 高光** | `#E6ECF3` / `#F6F8FB` | `#1E242D` / `#2B3442` | `#121212` / `#1A1A1A` | `shimmerBase` / `shimmerHighlight` |

### 2.2 品牌主色与语义色（融合方案）

> **主色策略（待最终拍板，默认推荐方案 A）**
> - **方案 A（默认推荐 · Calm Blue）**：采用 LitHub 克制蓝，视觉更冷静耐看，适合纯纸/黑曜石界面与长列表阅读。
> - **方案 B（保留 Bangumi 识别色 · Refined Sakura）**：将原 `primaryLight = #E56C6C` / `primaryDark = #FF80AB` 适当降饱和度后接入相同表面阶梯，保留 Bangumi 标志性粉色记忆点。

| 语义角色 | Light Ink / Container | Dark Ink / Container | `mini-bangumi` 业务映射 |
| :--- | :--- | :--- | :--- |
| **Primary（Calm Blue 默认）** | `#2574E8` / `#E6F0FD` *(on: `#154CA1`)* | `#58A6FF` / `#1A2F4B` *(on: `#CDE4FF`)* | 主操作按钮、当前导航胶囊、链接、未读圆点、进度条 |
| **Primary（Sakura 备选）** | `#D9626C` / `#FDECEF` *(on: `#7A2B36`)* | `#F28BA8` / `#3A1E28` *(on: `#FFD9E4`)* | 若开启 Bangumi 品牌色模式 |
| **Emerald（积极/进行中）** | `#1A8754` / `#E6F6EE` | `#3FB950` / `#122B1E` | 在看（Doing）、放送中（Airing）、成功状态 |
| **Coral（警示/抛弃）** | `#D63E46` / `#FDECEE` | `#F85149` / `#36181C` | 抛弃（Dropped）、错误、删除操作 |
| **Amber（搁置/高亮/评分）** | `#C97A00` / `#FEF5E4` | `#D29922` / `#302410` | 搁置（OnHold）、星级评分、搜索命中高亮 |
| **Purple（完成/特殊）** | `#7552BF` / `#F2ECFC` | `#A371F7` / `#241B38` | 看过（Done，或使用 Primary 蓝）、已归档/特殊标记 |
| **Sakura Soft（想看）** | `#C95B72` / `#FCEEF2` | `#EA8BA0` / `#331B22` | 想看（Wish，降饱和融入中性表面，替代原高饱和 `#F09199` 纯色块） |

> **Bangumi 业务状态色改造原则**：原 `Color.kt` 中 `colorCollection*Container` 多为高饱和纯色底 + 白字；新规范统一改为 **「低饱和语义容器底 + 深/亮语义墨色」**（Status Pill），在列表里更耐看、不抢封面风头。

### 2.3 三档对比度动态插值

| 等级 | 主墨色 Lerp | 次墨色 Lerp | 三级墨色 Lerp | 割线 Alpha（L / D） | 边框 Alpha（L / D） |
| :--- | :--- | :--- | :--- | :--- | :--- |
| `STANDARD` | `0%` | `0%` | `0%` | `0.05` / `0.05` | `0.08` / `0.08` |
| `MEDIUM` | `35%` | `30%` | `25%` | `0.14` / `0.18` | `0.20` / `0.24` |
| `HIGH` | `100%` | `65%` | `55%` | `0.28` / `0.32` | `0.38` / `0.42` |

---

## 3. 排版系统（补齐 `mini-bangumi` 原空白 `Type.kt`）

- **字体族**：优先使用系统原生无衬线字体（不额外打包大体积 `.ttf` 字体文件，符合瘦身与纯原生原则）。
- **Android 垂直韵律**：统一关闭 `includeFontPadding = false`，保证中英文混排居中精确。
- **等宽数字（`fontFeatureSettings = "tnum"`）**：强制用于 **评分（8.4）、排名（#12）、集数进度（7/12）、放送日期、统计数字、时间戳**，防止列表刷新/更新进度时横向抖动。
- **中文长文舒适度**：`bodyLarge` 使用 `1.63×` 行高（`15 / 24.5`），优化条目简介与吐槽阅读体验。

| 角色 / Scale | 字重 | 字号 / 行高 | 字距 | 特性 / 用途 |
| :--- | :--- | :--- | :--- | :--- |
| `displaySmall` | Bold (700) | `32` / `38` | `-0.5` | 大评分、空状态/引导页主标题 |
| `headlineLarge` | Bold (700) | `28` / `34` | `-0.5` | 突出页面主标题 |
| `headlineMedium` | SemiBold (600) | `26` / `33` | `-0.3` | 一级 Tab 页顶栏标题（首页/追番/时间表/我的） |
| `headlineSmall` | SemiBold (600) | `21` / `29` | `-0.2` | 详情页标题、BottomSheet 标题 |
| `titleLarge` | SemiBold (600) | `17.5` / `24` | `-0.15` | 区块标题、弹窗标题 |
| `titleMedium` | Medium (500) | `15` / `21.5` | `-0.1` | 条目卡片标题、列表主标题 |
| `titleSmall` | SemiBold (600) | `14` / `20` | `-0.05` | 紧凑卡片头、分组标签 |
| `bodyLarge` | Regular (400) | `15` / `24.5` | `+0.1` | `1.63×` 行高，条目简介、评论正文 |
| `bodyMedium` | Regular (400) | `13.5` / `21` | `+0.05` | 次级说明、卡片摘要 |
| `bodySmall` | Regular (400) | `12.5` / `18` | `0` | 元信息、放送时间、副标题 |
| `labelLarge` | Medium (500) | `13` / `18` | `0` | 按钮、分段切换胶囊、筛选 Chip |
| `labelMedium` | Medium (500) | `12` / `15` | `+0.1` | 状态标签（想看/在看/看过）、工具栏文字 |
| `labelSmall` | SemiBold (600) | `11` / `14` | `+0.7` | 区块小眉标 / 微型角标 |
| `metaTabular` | Medium (500) | `12` / `16` | `0` | `tnum`，时间、集数、计数 |
| `numericTabular` | SemiBold (600) | `13` / `17` | `-0.1` | `tnum`，评分、排名、日期格 |
| `monoMeta` | Medium (500) Mono | `12` / `16` | `0` | `tnum`，条目 ID、版本/技术信息 |

---

## 4. 形状、间距与自适应布局（保留 `Layout.kt` 优势）

严格基于 **`4dp` 基准网格**。

### 4.1 圆角阶梯（`AppShapes`）

| Token | 圆角 | 用途 |
| :--- | :--- | :--- |
| `extraSmall` / `small` | `8.dp` | 按钮、Chip、紧凑输入框、封面小图、集数格 |
| `medium` | `10.dp` | 条目简介/媒体凹槽、中等封面、内联提示条 |
| `large` | `14.dp` | 分组卡片、下拉菜单、AlertDialog |
| `extraLarge` | `20.dp` *(顶部)* | Modal Bottom Sheet |
| `Pill` | `9999.dp` | 浮动底栏/操作栏、搜索框、状态标签、头像、FAB |

### 4.2 自适应间距（直接复用并对齐 `mini-bangumi` 的 `Layout.kt`）

| 令牌 | Compact（手机） | Medium（折叠屏/小平板） | Expanded（平板） | 说明 |
| :--- | :--- | :--- | :--- | :--- |
| `ContentMargin` | `16.dp` | `20.dp` | `24.dp` | 页面左右安全边距 |
| `ContentMarginGrid` | `12.dp` | `15.dp` | `18.dp` | 分组卡片 / 网格间距 |
| `ContentMarginHalf` | `8.dp` | `10.dp` | `12.dp` | Chip / 图标内联间距、紧凑分组间距 |
| `ContentCoverWidth` | `90.dp` | `100.dp` | `110.dp` | 条目标准封面宽度 |
| `ThinBorderStroke` | `0.5.dp` `outline` | 同左 | 同左 | 卡片外框（`8%` alpha） |
| `ThinBorderStrokeVariant` | `0.5.dp` `outlineVariant` | 同左 | 同左 | 列表内部极细割线（`5%` alpha） |

- **最小触控热区**：逐步将 `Theme.kt` 当前偏小的 `LocalMinimumInteractiveComponentSize provides 20.dp` 收敛回 **`48.dp`**（特殊极紧凑集数格除外）。
- **Edge-to-Edge**：状态栏/导航栏图标随亮暗主题自动切换明暗；浮动底栏始终避让手势条并额外留出 `16.dp` 呼吸边距。
- **保留现有能力**：保留 `MinWidthDensityProvider` 与 `SettingIndication`（`RIPPLE` / `FADE` / `NONE`）。

---

## 5. 120Hz 动效语言

### 5.1 规则
- **空间变换**（位置、缩放、尺寸）→ **Spring**（可中断）。
- **视觉属性**（透明度、颜色）→ **无过冲 Tween**。
- **GPU 优先**：优先 `graphicsLayer`（`scale`、`alpha`、`translation`），避免触发布局重排。
- **减弱动效**：当用户开启 `reducedMotion` 时，弹簧与过渡降级为极简无弹性切换。

### 5.2 缓动曲线与时长

| Token | 值 | 用途 |
| :--- | :--- | :--- |
| `EmphasizedEasing` | `CubicBezierEasing(0.2f, 0.0f, 0.0f, 1.0f)` | 标准颜色/视觉切换 |
| `EmphasizedDecelerateEasing` | `CubicBezierEasing(0.05f, 0.7f, 0.1f, 1.0f)` | 入场淡入 |
| `EmphasizedAccelerateEasing` | `CubicBezierEasing(0.3f, 0.0f, 0.8f, 0.15f)` | 退场淡出 |
| `ExitDuration` | `80ms` | 快速退场 |
| `FastDuration` | `110ms` | 微反馈、列表淡入 |
| `StandardDuration` | `150ms` | 骨架屏→内容交叉淡入、浮层 |
| `EmphasizedDuration` | `200ms` | 显著状态切换 |

### 5.3 弹簧规格

| Spec | DampingRatio | Stiffness | 用途 |
| :--- | :--- | :--- | :--- |
| `PressScaleSpec` | `0.88f` | `1600f` | 卡片/按钮/封面按压微缩放 |
| `FastSpatialSpec` | `0.90f` | `1600f` | Tab 指示器、胶囊、浮层退出 |
| `DefaultSpatialSpec` | `0.92f` | `1100f` | 页面推拉、底栏显隐 |
| `DefaultSizeSpatialSpec` | `0.95f` | `1100f` | 折叠区展开/收起 |
| `ListItemPlacementSpec` | `1.00f` *(无回弹)* | `900f` | 追番列表排序/移除 |
| `ExpressiveSpatialSpec` | `0.82f` | `850f` | FAB 变形、BottomSheet 落位 |

### 5.4 标准转场模式
- **骨架屏 → 内容**：`fadeIn(150ms)` + `fadeOut(80ms)`。
- **Tab / 分段切换**：同级 `fadeIn(110ms)` + `scaleIn(0.985 → 1.0)`；有方向切换加 `±width/22` 平移。
- **页面 Push / Pop**：入场 `±width/5` 平移 + 淡入；底层页面退让 `∓width/10` + `scale(0.97)` + 淡出。
- **1:1 预测性返回**：线性跟随（`scale 1.0 → 0.88`，平移 `±12% width`，延迟 `50ms` 后 `90ms` 淡出），变换原点偏向滑动对侧（左侧返回 `0.85`，右侧返回 `0.15`）。

---

## 6. 语义触觉反馈（Semantic Haptics）

按**交互语义**而非震动强度调用（受全局 `hapticFeedbackEnabled` 控制）：

| 语义方法 | Android 11–14+ 常量 | 降级常量 | 适用场景（Bangumi） |
| :--- | :--- | :--- | :--- |
| `confirm()` | `CONFIRM` | `VIRTUAL_KEY` | 点格子「看过」、收藏/评分保存成功 |
| `reject()` | `REJECT` | `LONG_PRESS` | 表单校验失败、网络拦截、取消删除 |
| `toggleOn()` | `TOGGLE_ON` | `CLOCK_TICK` | 开启开关/筛选 |
| `toggleOff()` | `TOGGLE_OFF` | `CLOCK_TICK` | 关闭开关/筛选 |
| `segmentTick()` | `SEGMENT_TICK` | `CLOCK_TICK` | 切换底部导航、Tab、分段控件、星期栏 |
| `gestureActivate()` | `GESTURE_THRESHOLD_ACTIVATE` | `VIRTUAL_KEY` | 滑动操作达到触发阈值 |

---

## 7. 核心可复用组件清单（放 `shared/ui/.../view` 或 `component`）

| 组件 | 规范 |
| :--- | :--- |
| **Grouped Card（分组卡片）** | `14.dp` 圆角，`cardSurface` 底，`0.5.dp` `cardBorder`，`0.dp` 阴影，内部行用 `hairline` 内缩割线；可选 `PressScaleSpec` 按压反馈。 |
| **Screen Header（顶栏）** | 一级页 `headlineMedium` (`26/33 SemiBold`)，右侧安静的状态胶囊或图标按钮；长列表/阅读视图支持 1:1 随手指收起。 |
| **Segmented Control（分段控件）** | `36–40.dp` 高，`segmentedTrack` 轨道 + `segmentedActive` 激活胶囊，`labelLarge` 文字 + `segmentTick()`。 |
| **Floating Bottom Dock（浮动底栏）** | 全圆角胶囊，`cardSurface` 底，`0.5.dp` `cardBorder`，`1–2.dp` 轻柔阴影，距手势条 `16.dp`。 |
| **Status Pill（状态胶囊）** | 全圆角，低饱和语义容器底 + 语义墨色文字（`labelMedium`），可选 `6.dp` 圆点或 `14.dp` 小图标（用于想看/在看/看过/放送状态）。 |
| **Subject Card（条目卡）** | 封面 `8–10.dp` 圆角，无重阴影；评分/排名/进度统一 `tnum`；弱化冗余标签，突出标题与当前集数进度。 |
| **Sync Progress Bar（细进度条）** | `2.dp` Primary 细线位于详情/列表顶栏下方，表示异步加载或追番同步中。 |
| **Modal Bottom Sheet** | 顶部 `20.dp` 圆角，居中胶囊拖拽条，原生返回关闭。 |
| **Dialog / Dropdown Menu** | `14.dp` 圆角，`cardSurface` 底，`0.5.dp` `cardBorder`。 |

---

## 8. 绝对不要做（Do Not）

- 不要使用厚重投影、霓虹发光、全宽纯色饱和顶栏。
- 不要使用 `2.dp+` 粗边框，不要让 Material 3 默认 elevation tint 弄脏纯白/黑曜石背景。
- 不要将 `#000000` 作为默认深色画布（仅作为可选 AMOLED 模式）。
- 不要给列表、简介文本或卡片内容做夸张的橡皮筋回弹滚动。
- 不要在未引入第三方 UI 库的情况下偷偷加回 `ui-liquid`、`immersionbar` 等依赖。
- 不要在没有弹窗/临时模式时拦截系统返回手势（纯滚动收起顶栏/底栏绝不拦截 Back）。

---

## 9. 落地前检查清单（后续分步重构）

1. [ ] 拍板 **品牌主色**：方案 A（Calm Blue `#2574E8` / `#58A6FF`）或 方案 B（Refined Sakura `#D9626C` / `#F28BA8`），或支持设置页切换。
2. [ ] 改造 `shared/ui/.../theme/Color.kt`、`Theme.kt`（加入 Obsidian 4-Tier、AMOLED 开关、`surfaceTint = Transparent`、三档对比度与扩展表面色）。
3. [ ] 补齐 `shared/ui/.../theme/Type.kt`（完整排版阶梯、`includeFontPadding = false`、`tnum` 数字样式）。
4. [ ] 新增 `Shape.kt`、`Motion.kt`、`Haptics.kt`（纯原生 Compose/Android API，零第三方依赖）。
5. [ ] 逐步收敛 `LocalMinimumInteractiveComponentSize`（从 `20.dp` 向 `48.dp` 靠拢）并替换 `colorCollection*` 高饱和色块为柔和 `Status Pill`。
6. [ ] 先从 **主框架底栏 + 首页 + 追番 + 条目详情 + 设置** 五个核心面试点迁移，再推进其余保留模块。
