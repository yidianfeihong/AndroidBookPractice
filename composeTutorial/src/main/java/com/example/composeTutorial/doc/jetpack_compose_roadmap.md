# 资深原生 Android 开发者定制版：Jetpack Compose 渐进迁移 + Remote Compose 学习路线

> [!TIP]
> **画像与定制原则**：主力语言 **Kotlin**｜**协程与 Flow 使用较少**｜**老项目渐进式落地（无跨端规划）**｜**计划进阶学习 Remote Compose**。
> 本路线做了四项针对性调整：
> 1. **第 1 周补齐“Compose 必备协程/Flow 最小集”**，只学 Compose 强相关的 20% 核心，拒绝陷入协程源码泥潭。
> 2. **把“老项目混编迁移”提前至第 4 周**，让你学完基础和状态就能立刻在现有 XML/Fragment 项目中局部落地。
> 3. **聚焦纯 Android 原生生态**，去掉多平台（CMP）枝节，导航与架构完全兼容存量 Fragment / 路由体系。
> 4. **新增第 8~9 周 Remote Compose 专项模块**，从原理到 Creation/Player 双端实战吃透新一代远程/动态化 UI 架构。

---

## 一、定制学习全景路线图（9 周）

```mermaid
flowchart TD
    S0["阶段零（第 1 周上半）：协程与 Flow 最小实战集\nStructured Concurrency · StateFlow · 高频操作符"]
    S1["阶段一（第 1 周下半-第 2 周初）：声明式思维与基础 UI\nModifier 顺序 · Material 3 · Slot API · Preview"]
    S2["阶段二（第 2-3 周）：状态、副作用与 UDF 架构\nState Hoisting · LiveData 到 StateFlow · Effect 全家桶"]
    S3["阶段三（第 4 周）：老项目渐进式混编落地（提前实战）\nComposeView · ViewCompositionStrategy · AndroidView · 主题对齐"]
    S4["阶段四（第 5 周）：高性能列表、动画与存量导航兼容\nLazy 列表 · 状态/共享元素动画 · Fragment 过渡与 Type-safe Nav"]
    S5["阶段五（第 6 周）：自定义布局、绘制与手势\n渲染三阶段 · Layout/Canvas · Modifier.Node · 嵌套滚动"]
    S6["阶段六（第 7 周）：重组原理与生产级性能调优\nStability/Strong Skipping · 延迟状态读取 · Layout Inspector · Baseline Profiles"]
    S7["阶段七（第 8-9 周）：Remote Compose 专项突破\nCreate-Transport-Play 架构 · RemoteComposable · 本地状态/表达式 · Player 实战"]

    S0 --> S1 --> S2 --> S3 --> S4 --> S5 --> S6 --> S7
```

---

## 二、核心思维转换对照表（View / LiveData → Compose / Flow）

| 维度 | 传统原生开发习惯 | Compose 现代范式 | 转换要点 |
| :--- | :--- | :--- | :--- |
| **UI 更新** | `binding.tvName.text = user.name` | `UI = f(State)`，改状态自动局部重组 | 放弃“持有 View 引用去改属性”的思路 |
| **组件复用** | 继承 `CustomView` + `<include>` | 组合函数 + **Slot API**（传 `@Composable () -> Unit`） | 优先用 lambda 插槽定制内部区域 |
| **边距与样式** | `layout_margin` / `padding` / `background` | 链式 **`Modifier`** | **调用顺序决定结果**；`padding` 在前是外边距，在后是内边距 |
| **异步与状态流** | 回调 / RxJava / `LiveData` | **协程 + `StateFlow` + `collectAsStateWithLifecycle()`** | `StateFlow` 必须有初始值且天然去重，是 Compose 最佳拍档 |
| **生命周期回调** | `onStart` / `onStop` / `onDestroyView` | 组合生命周期 + **Effect API**（`LaunchedEffect`/`DisposableEffect`） | 绝不在 Composable 函数体直接发请求或注册监听 |
| **测量绘制** | `onMeasure` / `onLayout` / `onDraw`（允许多遍测量） | **Composition → Layout → Drawing**（单遍测量） | 嵌套布局不再昂贵，95% 场景无需 `ConstraintLayout` |
| **动态化 / 跨进程 UI** | WebView / JSON 模板 SDUI / `RemoteViews` | **Remote Compose（`androidx.compose.remote`）** | 录制二进制绘制与布局指令，由 Player 原生播放并支持本地状态与动画 |

---

## 三、分阶段详细学习计划（9 周）

> [!NOTE]
> 节奏基准：工作日每天 1~1.5 小时 + 周末 3~4 小时。如果你可以在公司项目的非核心页面直接边学边做，进度会更快。

### 阶段零：Compose 必备协程与 Flow 最小实战集（第 1 周 Day 1~3）

> [!IMPORTANT]
> **不要去啃几百页的协程底层原理书！** 先只掌握以下 5 个高频知识点，足以覆盖 95% 的 Compose 开发场景：

1. **结构化并发与 Scope（作用域）**
   * 理解 `suspend` 函数“挂起不阻塞主线程”的直觉。
   * 记住 Android 中最常用的三个作用域：`viewModelScope`（随 ViewModel 销毁自动取消）、`lifecycleScope`（随页面生命周期）、`rememberCoroutineScope()`（Compose 内部点击事件中用）。
   * 掌握 `withContext(Dispatchers.IO)` 切线程与 `coroutineScope { async { ... } }` 并行请求。
2. **热流 `StateFlow`（替代 `LiveData`）**
   * 写法模板：`private val _uiState = MutableStateFlow(UiState())` + `val uiState: StateFlow<UiState> = _uiState.asStateFlow()`。
   * 更新状态的线程安全姿势：`_uiState.update { it.copy(isLoading = false) }`。
3. **热流 `SharedFlow` / `Channel`（对比一次性事件）**
   * 了解 Toast/导航跳转这类“一次性事件”在 Compose 里的推荐建模方式（官方建议尽量转成 `UiState` 中的状态并在消费后回调清除，而非滥用 `SharedFlow`）。
4. **冷流 `Flow` 与 5 个必会操作符**
   * `map`（数据转换）、`combine`（合并多个流生成统一 `UiState`）、`flatMapLatest`（搜索框输入切换请求自动取消旧请求）、`debounce`（防抖）、`distinctUntilChanged`（去重）。
   * 冷流转热流：`stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), initialValue)`（5 秒防旋转屏幕重拉数据）。
5. **异常与取消注意**
   * `try-catch` 捕获异常时，**绝不要吞掉 `CancellationException`**，否则结构化并发的取消机制会失效。

* **小实战（2 小时）**：写一个不带 UI 的 `SearchViewModel` 单元测试：模拟输入框 `MutableStateFlow<String>` 经过 `debounce(300)` + `flatMapLatest` 调模拟接口，并用 `combine` 合成最终 `UiState` 输出 `StateFlow`。

---

### 阶段一：声明式思维与基础 UI（第 1 周 Day 4~7）

* **环境准备**：接入 **Kotlin 2.x Compose Compiler Gradle Plugin** 与 **Compose BOM**（在现有项目的某个非核心 module 或独立 demo 工程中先跑通）。
* **核心布局**：`Column`、`Row`、`Box`、`Spacer`、`FlowRow`。
* **吃透 `Modifier`**：
  * 重点实验顺序差异：`padding().background().clickable()` 与 `clickable().background().padding()` 的视觉和点击热区区别。
  * 区分 `size`、`requiredSize`、`fillMaxWidth`、`weight`、`wrapContentSize`。
* **Material 3 与 Slot API**：直接用 Material 3（含 M3 Expressive 新组件），跳过已淘汰的 Material 2；学习用 Slot API 封装通用卡片、通用标题栏和弹窗。
* **高效预览**：用 `@PreviewLightDark`、`@PreviewFontScale` 快速验证多主题与大字体适配。
* **本周实战**：把你公司项目里 1 个中等复杂度的静态信息页（如设置页/详情头部卡片），用纯 Compose 复刻并在 Preview 里跑通。

---

### 阶段二：状态管理、副作用与单向数据流（第 2~3 周）

* **第 2 周：State 核心与 ViewModel 接入**
  * 区分 `remember`（跨重组）、`rememberSaveable`（跨配置变更/进程被杀重建，自定义对象配合 `Parcelize` 或 `Saver`）与 `ViewModel`。
  * 掌握 **状态提升（State Hoisting）**：页面顶层负责对接 `ViewModel`（Stateful），下层纯 UI 组件只接收数据和事件回调（Stateless）。
  * **老项目过渡技巧**：如果老 `ViewModel` 目前用的还是 `LiveData`，先用 `observeAsState()` 过渡；新写模块统一用 `StateFlow` + `collectAsStateWithLifecycle()`。
  * 掌握 `StateHolder` 类（把 `LazyListState`、`DrawerState` 等纯 UI 交互状态抽离管理，保持 Composable 干净）。
* **第 3 周：副作用（Side-Effects）与流桥接**
  * 把第 1 周学的协程/Flow 和 Compose 真正串起来：
    * `LaunchedEffect(key)`：进入组合或 `key` 变化时启动挂起函数（如页面初始化、SnackBar 提示）。
    * `rememberCoroutineScope()`：在 `onClick` 等非 Composable 回调里启动协程（如点击按钮平滑滚动列表 `listState.animateScrollToItem(0)`）。
    * `DisposableEffect(key)`：注册与反注册成对资源（监听 `LifecycleEventObserver`、广播、老 SDK 回调）。
    * `rememberUpdatedState`：防止长周期 `LaunchedEffect` 闭包捕获到过期的回调引用。
    * `derivedStateOf`：将高频变化的状态（如滚动偏移）收敛为低频布尔状态（如“是否显示返回顶部按钮”）。
    * `snapshotFlow`：把 Compose `State` 变成 Kotlin `Flow`，无缝接上 `debounce`、`distinctUntilChanged` 做曝光埋点或联动监听。
* **阶段实战**：用 `StateFlow` + `UiState` + 副作用 API 完成一个带搜索防抖、筛选条件组合、加载/空态/错误重试的完整页面。

---

### 阶段三：老项目渐进式混编落地（第 4 周，实战核心）

> [!TIP]
> **渐进式迁移的黄金原则**：不要上来就重构主页或强推全项目换 Navigation Compose！按照 **“局部小组件 → 独立新页面 → 双向混编 → 统一 Design System”** 四步推进，风险最低、收益最快。

* **Step 1：在 XML / Fragment / RecyclerView 中嵌入 Compose（`ComposeView`）**
  * 掌握 `ComposeView` 的接入方式。
  * **必防内存泄漏**：在 Fragment 中使用 `ComposeView` 时，必须设置 `setViewCompositionStrategy(ViewCompositionStrategy.DisposeOnViewTreeLifecycleDestroyed)`；在 `RecyclerView` Item 中使用时关注复用与回收策略。
  * 掌握在 Compose 中引用老项目资源：`stringResource`、`painterResource`、`dimensionResource`，以及用 `Coil`（`AsyncImage`）替代旧图片加载姿势。
* **Step 2：在 Compose 中嵌入老原生 View（`AndroidView`）**
  * 遇到地图 SDK、WebView、自定义播放器、复杂老图表时，直接用 `AndroidView(factory = ..., update = ...)` 包装，不要强行重造轮子。
  * 在 `LazyColumn` 中嵌套 `AndroidView` 时，掌握 `onReset` 参数实现 View 复用，避免频繁新建 View 卡顿。
* **Step 3：主题与设计规范对齐**
  * 将现有项目的 `colors.xml`、`styles.xml`、`dimens.xml` 映射成一套团队共享的 `AppTheme`（`MaterialTheme` + 自定义 `CompositionLocal` 扩展色板/字号），保证新老页面视觉零割裂。
* **Step 4：与存量导航共存**
  * 新页面可以继续套一层极薄的 `Fragment` 壳（`onCreateView` 直接返回 `ComposeView`），无缝接入你老项目现有的 ARouter / TheRouter / FragmentTransaction / Jetpack Navigation(XML) 体系，**零迁移成本**。
* **本周实战**：在你的真实老项目（或拉一个仿老项目分支）中，把一个新需求弹窗/卡片用 `ComposeView` 落地，并尝试在一个 Compose 页面中用 `AndroidView` 嵌入一个现有原生自定义 View。

---

### 阶段四：高性能列表、动画与手势交互（第 5 周）

* **高性能列表**：`LazyColumn`、`LazyRow`、`LazyVerticalStaggeredGrid`；养成条件反射——**必传 `key` 与 `contentType`**；掌握 `stickyHeader`、`animateItem()` 以及与 **Paging 3** 的集成。
* **声明式动画**：
  * 轻量动画：`animate*AsState`、`AnimatedVisibility`、`AnimatedContent`、`animateContentSize()`。
  * 组合编排：`updateTransition`、`Animatable`（配合协程与手势打断）。
  * **共享元素转场**：`SharedTransitionLayout` + `Modifier.sharedElement()` / `sharedBounds()`。
* **现代化导航（为纯 Compose 新模块储备）**：
  * 了解 **Type-safe Navigation Compose 2.x**（`@Serializable` 数据类路由）与新一代 **Navigation 3**（用户自持 `SnapshotStateList` 回退栈）。
* **本周实战**：实现一个支持多类型 Item、吸顶分类、下拉刷新 + 点击卡片共享元素展开详情的完整闭环。

---

### 阶段五：自定义布局、绘制与手势（第 6 周）

* **渲染三阶段深入**：**Composition（组合）→ Layout（测量与摆放）→ Drawing（绘制）**，理解状态变化在哪个阶段被读取，就会从哪个阶段开始重跑。
* **自定义布局**：`Modifier.layout`（微调单个元素）、`Layout` Composable（多子元素测量摆放，如流式标签/自定义仪表盘）、`IntrinsicMeasurements`（固有特性测量）、`SubcomposeLayout`（先测再组合）。
* **自定义 Modifier**：直接学现代的 **`Modifier.Node` API**（跳过已不推荐的 `Modifier.composed`），零额外重组开销。
* **Canvas 绘制与嵌套滚动**：
  * `Canvas`、`Modifier.drawWithContent`、`Modifier.drawWithCache`（缓存 `Path`/`Brush`/`Shader` 对象避免每帧重建）。
  * `pointerInput`（协程驱动的手势检测：`detectTapGestures`、`detectDragGestures`）与 `NestedScrollConnection`（实现吸顶联动、自定义刷新头）。
* **本周实战**：用 `Layout` + `Canvas` + `NestedScrollConnection` 复刻一个你们项目里曾用自定义 View 写过的复杂控件（比如折叠头部或自定义图表），体会代码量与维护性的对比。

---

### 阶段六：重组原理、稳定性与生产级性能调优（第 7 周）

* **重组与稳定性（Stability）**：
  * 理解 `Recomposition Scope`（重组作用域）与 `Skippable`（可跳过）。
  * 理解 **Strong Skipping Mode**（Kotlin 2.x Compose 编译器默认开启）：不稳定参数按引用相等跳过、Lambda 自动记忆化，以及何时仍需要 `@Immutable`/`@Stable` 或 `stability_config.conf`（如跨模块数据类、第三方库模型）。
* **性能调优核心法则**：
  1. **推迟状态读取（Defer reads）**：把滚动/动画等高频状态读取下沉到 Layout 或 Draw 阶段——用 `Modifier.offset { ... }` 替代 `Modifier.offset(dp)`，用 `Modifier.graphicsLayer { ... }` 替代 `Modifier.alpha()`/`scale()`。
  2. **缩小重组范围**：不要在顶层大容器里直接读高频状态，拆出独立小 Composable。
  3. **列表防坑**：禁止在 `LazyColumn` item 内部做耗时计算，复杂排序/过滤放进 `ViewModel` 或 `remember(key)`。
* **测量工具链**：
  * **Android Studio Layout Inspector**：实时观察每个组件的重组次数（Recomposition count）和跳过次数（Skipped count）。
  * **Compose Compiler Metrics & Reports**：一键分析哪些类不稳定、哪些函数不可跳过。
  * **Release + R8 + Baseline Profiles**：永远只在 Release 包下测滑动帧率，配合 Macrobenchmark 生成 Baseline Profile 消除首次冷启与首次滑动 JIT 卡顿。
* **底层源码精读（加分项）**：精读 **SlotTable（Gap Buffer）** 与 **Snapshot 系统（MVCC 响应式追踪）** 原理，知其然更知其所以然。

---

### 阶段七：Remote Compose 专项突破（第 8~9 周）

> [!IMPORTANT]
> **为什么放在第 8~9 周学？** Remote Compose（`androidx.compose.remote`）复用了 Compose 的声明式心智模型与 Modifier/Canvas/Layout 概念，但底层执行模型完全不同（**录制期 vs 播放期分离**）。先吃透前面 7 周的标准 Compose，学 Remote Compose 会事半功倍。

#### 1. 理解定位与三段式架构（第 8 周 Day 1~3）
* **解决什么痛点**：
  * 相比传统 JSON-SDUI（表达能力弱、难做复杂动画/自定义绘制）和 WebView（内存重、体验割裂），Remote Compose 通过**捕获底层布局与绘制操作指令**，将其序列化为极轻量的二进制文档（`.rc`），传输到目标端后由原生 Player 直接渲染。
  * **两大核心应用场景**：
    1. **系统跨进程 UI**：App Widgets（桌面微件）、Wear OS Tiles 等替代老旧受限的 `RemoteViews`。
    2. **服务端驱动动态化 UI（SDUI）**：在后端 JVM（如 Ktor / Spring）无 Android SDK 环境下生成二进制 UI 文档，下发给客户端原生渲染，实现**免发版动态更新运营位、活动卡片、营销弹窗**。
* **三段式架构（Create → Transport → Play）**：
  * **Create（生成端）**：调用 `@RemoteComposable` 函数，把布局、绘制指令、远程状态变量、表达式与交互动作录制进二进制流。
  * **Transport（传输层）**：通过网络（HTTP/WebSocket）或系统 IPC 传输紧凑的字节数组。
  * **Play（播放端）**：客户端集成 `RemoteComposePlayer` 解析字节流并原生绘制，**本地直接处理点击、状态切换、动画与数学表达式，无需每次交互都回调服务端/主进程**。

#### 2. 拆解模块与核心编程模型（第 8 周 Day 4~7）
* **熟悉 AndroidX 模块分工**：
  * **生成端（Producer）**：`remote-core`、`remote-creation-core`、`remote-creation-compose`、`remote-creation-jvm` / `remote-creation-android`。
  * **播放端（Player）**：`remote-player-core`、`remote-player-view`（可无缝嵌入你现有的原生 View 或 Compose 页面！）。
* **吃透“录制期 vs 播放期”思维差异（最核心难点）**：
  * 在普通 Compose 里，`if (count > 5)` 是在端侧实时执行的 Kotlin 代码；
  * 在 Remote Compose 里，生成端运行 `@RemoteComposable` 只是**录制指令**！如果把动态条件写成普通 Kotlin `if`，逻辑会在生成期就被写死。
  * 必须使用 Remote Compose 的**远程响应式原语**：如 `RemoteFloat`、`RemoteColor`、`rememberNamedRemote*`、`RemoteStateLayout` 及内置表达式/动画指令，才能让逻辑真正在 Player 端动态求值与响应交互。

#### 3. 端到端实战（第 9 周）
* **实战项目（二选一或全做）**：
  * **方案 A（SDUI 动态化方向）**：本地起一个极简 Kotlin Ktor（纯 JVM）服务，用 `remote-creation-compose` + `remote-creation-jvm` 生成一张带交互切换与简单动画的活动卡片二进制流；在你的 Android 老项目里用 `remote-player-view` 拉取并原生渲染，体验不发版改 UI 的全流程。
  * **方案 B（桌面微件 / 跨进程方向）**：结合 AndroidX 示例，编写一个支持本地点击状态切换与动画的 Remote Compose Widget Demo，对比传统 `RemoteViews` 的局限性。

---

## 四、定制版精选学习资料库

### 1. 协程与 Flow（精准速成，不贪多）
* [Kotlin Coroutines on Android 官方指南](https://developer.android.com/kotlin/coroutines)（精读主线程安全、作用域与最佳实践中关于 ViewModel 的部分）
* [Kotlin Flows on Android 官方指南](https://developer.android.com/kotlin/flow) & [StateFlow and SharedFlow](https://developer.android.com/kotlin/flow/stateflow-and-sharedflow)
* 重点关注 `collectAsStateWithLifecycle()` 背后的生命周期感知原理文章（Android Developers Blog: *Consuming flows safely in Jetpack Compose*）。

### 2. Jetpack Compose 核心与渐进迁移
* **官方文档（首选）**：[developer.android.com/develop/ui/compose](https://developer.android.com/develop/ui/compose/documentation)（中文直连站：[developer.android.google.cn/develop/ui/compose](https://developer.android.google.cn/develop/ui/compose)）
  * 必读章节：`Thinking in Compose`、`State`、`Side-effects`、`Interoperability APIs`（混编必读）、`Migration strategy`（迁移策略）、`Performance`。
* **官方 Codelabs 精选（只挑这 4 个敲）**：来自 [android/codelab-android-compose](https://github.com/android/codelab-android-compose)
  1. `State in Jetpack Compose`
  2. `Migrating to Jetpack Compose`（**渐进式迁移必敲**）
  3. `Animations in Jetpack Compose`
  4. `Performance in Jetpack Compose`
* **标杆源码参考**：[Now in Android](https://github.com/android/nowinandroid)（重点看 `StateFlow` + `UiState` 建模、Design System、Baseline Profiles）。
* **原理进阶书籍**：《Jetpack Compose Internals》（Jorge Castillo 著，建议第 6~7 周看）。

### 3. Remote Compose 专项资料（前沿稀缺，建议直接看源码与实战仓库）
* **AndroidX 官方文档与 AOSP 源码**：关注 Android Developers 官方的 Remote Compose 文档及 AOSP `androidx/compose/remote` 目录（API 演进较快，**源码和官方单元测试是最准确的文档**）。
* **交互式组件目录（强烈推荐）**：[Remote Compose Storybook](https://ardmn.github.io/remote-compose-storybook/) — 可视化查看 `@RemoteComposable` 组件、`RemoteStateLayout`、`RemoteFloat`/`RemoteColor` 表达式的 Kotlin 生成代码与输出结构。
* **实战开源参考项目**：
  * [armcha/remotecompose-android](https://github.com/armcha/remotecompose-android) — 纯 Android 端 Player 实战，演示用 OkHttp 拉取远程 `.rc` 二进制文档并原生渲染的完整链路。
  * [sobaya-0141/RemoteComposeSample](https://github.com/sobaya-0141/RemoteComposeSample) — AndroidX Remote Compose 实验版本的依赖配置与集成示例。

---

## 五、原生渐进迁移最常踩的 6 个坑

1. **Fragment 里用 `ComposeView` 漏设 `ViewCompositionStrategy`**：务必设置 `DisposeOnViewTreeLifecycleDestroyed`，否则 Fragment 视图销毁（进回退栈）后 Composition 不释放，导致内存泄漏或状态错乱。
2. **用 `collectAsState()` 替代了 `collectAsStateWithLifecycle()`**：前者在 App 退后台时依然活跃收集上游 Flow，白耗电量与资源。
3. **在 Debug 包下评判 Compose 滑动卡顿**：Compose 性能评估必须在 **Release + 开启 R8 + Baseline Profiles** 下进行。
4. **组合阶段直接读高频状态**：把 `scrollState.value` 直接传给 `Modifier.offset(y = ...)` 会导致每帧全量重组；改用 lambda 版本 `Modifier.offset { IntOffset(0, scrollState.value) }` 推迟到 Layout 阶段。
5. **在协程 `try-catch` 里无差别 `catch (e: Exception)`**：不小心吞掉 `CancellationException` 会导致 `LaunchedEffect` 或 `viewModelScope` 无法正常取消，引发隐蔽泄漏。
6. **用普通 Kotlin 思维写 Remote Compose 动态逻辑**：忘了 Remote Compose 是“录制期生成指令”，把端侧需要动态变化的条件写成普通 Kotlin `if/else`，结果下发后交互毫无反应。

---

## 六、阶段验收自检清单（Milestone Checklist）

- [ ] **第 1 周**：能独立用 `MutableStateFlow` + `combine` + `debounce` + `flatMapLatest` 写出带防抖搜索的 `ViewModel`，并能用 `Modifier` 写出复杂静态卡片。
- [ ] **第 2~3 周**：清晰区分 `LaunchedEffect` / `DisposableEffect` / `derivedStateOf` / `snapshotFlow`，并用 `collectAsStateWithLifecycle()` 跑通完整 UDF 页面。
- [ ] **第 4 周**：在现有原生项目中成功落地 1 个 `ComposeView` 局部组件（含正确 `ViewCompositionStrategy`）和 1 个 `AndroidView` 嵌入原生控件，无内存泄漏。
- [ ] **第 5~6 周**：完成含 `key`/`contentType` 的 `LazyColumn` + 共享元素动画，并手写 1 个自定义 `Layout` 或 `Modifier.Node`。
- [ ] **第 7 周**：用 Layout Inspector 排查并消除至少 1 处多余重组；跑通一次 Release + Baseline Profile 的滑动帧率验证。
- [ ] **第 8~9 周**：跑通 1 个端到端 Remote Compose Demo（生成 `.rc` 文档 → 传输 → 客户端 Player 原生渲染并支持本地状态交互）。
