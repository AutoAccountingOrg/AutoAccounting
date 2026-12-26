# `xposed` 代码审计报告

## 修复状态（2026-12-26，全部未提交）

**结论：可以合并。** 25 条里 21 条已修，3 条部分处理，1 条是待确认边界。`xposed` 保持独立模块，宿主 `hook` 通过 `implementation(project(":xposed"))` 依赖它，Hook 框架和 `dex` 匹配都只有库里这一份。

| 条目 | 状态 | 处理 |
|---|---|---|
| 1 两份框架 | 已修 | 宿主删掉 11 个重复文件，全部改用库；`core` 只剩入口配置、日志、数据上报、颜色和读取记账服务设置 |
| 2、9 一次性 Hook | 已修 | 四份拷贝合成一个实现，键为「方法 + 时机」，用回调自身解绑 |
| 3 方法匹配 | 已修 | 反射匹配删除，全部条件在 dex 上判断；公开的 `findMethod` 保留并注明忽略的字段 |
| 4、6 噪音代码 | 已修 | |
| 5 空壳公开成员 | 部分 | 公开 API 不删；README 写明 `moduleSoPath` 要自行赋值 |
| 7 R8 删除入口类 | 已修 | consumer 规则加一行 |
| 8 `replace` 返回 `Unit` | 已修 | |
| 10、11、16 `regex`、`modifiers`、枚举 | 已修 | |
| 12、13 缓存指纹与重启循环 | 已修 | 指纹 = 规则全部字段 + APK 安装路径；Hook 抛异常不再清缓存 |
| 14 明文流量 | 已修 | 库不再自动放开 |
| 15 `applicationName` | 已修 | 统一走 `callApplicationOnCreate`；宿主删字段，库保留空字段 |
| 17、18、20 成功提示、规则重名、dex 占内存 | 已修 | |
| 19 错误处理与 README 不符 | 部分 | 日志和说明已改；未逐个列出不捕获的函数 |
| 21 待确认边界 | 未处理 | 微信大包内存、split APK、部分系统上的 `restart()` |
| 22、23 README、测试 | 已修 | 库从 0 个测试到 23 个 |
| 24 仓库卫生 | 部分 | 116 个构建产物取消跟踪；11 MB 钱迹 APK 被 demo 使用，去留由维护者决定 |
| 25 依赖 | 已修 | 删 `androidx.core.ktx`；`DexString.kt` 是公开 API，保留 |

**验证**

- 单测：库 23 个、`:hook` 25 个（框架用例已移到库）、`:server` 152 个、`:client` 24 个，以及 `:app` 全部通过。宿主和库 demo 的 debug、release 构建成功。
- 模拟器（Android 15，Magisk，Vector 2.2），宿主 release（R8）包，钱迹 4.7.0b2：显示库的适配弹窗，38/38，重启一次；再次冷启动直接读缓存。系统、短信、自动记账、钱迹四个进程都加载成功；「加载成功」提示默认不弹，打开设置后弹出。同版本重装后重新适配一次（这一项是在 `dex` 临时并入宿主的构建上测的，指纹代码相同）。
- 同一环境，库 demo 的 R8 包，钱迹 4.3.0b2：入口类正常加载，适配 38/38；4 个线程持续调用（约 338 万次），50 轮一次性 Hook 全部触发后解绑，没有残留或漏触发。

**观察到：** 在 Vector 2.2 上，作用域只有 `android` 时模块没有加载进 system_server，加上 `system` 并重启后正常。已修复：`hook/src/main/res/values/arrays.xml` 同时声明 `android` 和 `system`，库的 Gradle 插件遇到 `android` 也会自动补上 `system`。

**没有验证：** 微信和支付宝（没有安装包）、真实手机、宿主里记账保存与侧边栏等具体业务操作。

---

以下是修复前的审计原文，行号和「当前」描述都指修复前的代码。第 2 条建议删除 `hookMap` 是错的：宿主依赖「同一方法重复注册时，新的替换旧的」，注册表必须保留，只改键和线程安全。

审计基线：`xposed` 子模块 `5543886`（工作区干净），主仓库 `5d098336`，2026-12-26。范围为 `lib` 的 24 个 Kotlin 源文件（3150 行）、`xposed-plugin` 的 3 个源文件、demo、混淆规则、构建脚本和 README；另逐个对照了宿主 `hook` 模块里的同名文件，并查了规则字段和 `Hooker` 的全部调用点。以下是有证据的发现，不声称逐行形式化验证。本次仅生成报告，未修改业务代码。

标记含义：**已复现** = 实际跑出了错误结果；**代码路径明确** = 读代码可以确定，没有实跑；**待确认边界** = 有疑点，但缺少运行证据。

复现全部在 `/tmp` 的副本里做：借用 `hook` 的假 Xposed 运行时，加上 demo 自带的钱迹 APK，跑在 JVM 上；混淆问题用真实的 R8 release 构建验证。没有在真机或模拟器的 LSPosed 里跑。

## 需求理解

审计 `xposed` 这个 Xposed 模块开发库，找出重复实现、空转发、无效防御和真实 bug，并给出最小、兼容的修正顺序。

## 核心判断

**值得做。** 这个库是从宿主 `hook/core` 拷出来的，之后宿主继续修 bug，库没有跟上。结果是 README 当卖点写的功能里，有四项实际不工作：`replace` 设置返回值、`modifiers` 匹配、`regex` 匹配、开启混淆「无需额外配置」。

## 关键问题

* **数据结构：** 同一套 Hook 框架有两份，`xposed/lib/.../hook` 和 `hook/.../core`，共 13 对同名文件。宿主只引用库的 `dex` 包，库的 `hook/` 目录（15 个文件，2192 行）在本仓库里只有 demo 在用。
* **复杂度：** `Hooker.kt` 692 行，占库的 22%，其中四个 `once*` 是近似拷贝。
* **最大风险：** 第三方模块开启 R8 后，入口类被整个删除，构建照样成功，模块完全失效。对本项目的用户，最大的风险是第 13 条：一个 Hook 持续抛异常，目标应用就会反复重扫、反复重启。

## 详细发现

### 一、重复实现，优先处理

1. **[P1，已复现后果] 整套 Hook 框架有两份，修复只进了一份。**
   库：[`hook/`](xposed/lib/src/main/java/net/ankio/xposed/lib/hook/App.kt#L56)；宿主：[`core/`](hook/src/main/java/net/ankio/auto/xposed/core/App.kt#L44)。13 对同名文件：`App`、`Hooker`、`HookerManifest`、`HookerClazz`、`PartHooker`、`AdaptationUtils`、`AppRuntime`、`CoroutineUtils`、`DataUtils`、`MessageUtils`、`NetSecurityUtils`、`VersionUtils`、`ViewUtils`。

   已经分叉的修复：

   | 问题 | 宿主修复提交 | 库 |
   |---|---|---|
   | `once*` 键冲突 | `44dea968`（2026-09-30） | 仍有 |
   | `replace` 返回 `kotlin.Unit` | `f9dbae98`（2026-10-16） | 仍有 |

   库在 2026-12-13 还发过一次改名提交，这两个修复都没带上。
   - 最小方案：先把这两个修复和宿主的 `HookerTest` 搬进库。
   - 不要现在就让宿主整体切到库的 `Hooker`：它依赖库自己的 `AppRuntime.classLoader`，只换一个文件会读到未初始化的单例。要切就整个 `core` 一起切，那是单独的任务。

2. **[P2] `Hooker` 的四个一次性 Hook 是近似拷贝。** [`onceAfter`](xposed/lib/src/main/java/net/ankio/xposed/lib/hook/hook/Hooker.kt#L187)、[`onceBefore`](xposed/lib/src/main/java/net/ankio/xposed/lib/hook/hook/Hooker.kt#L222)、[`onceBeforeNoParams`](xposed/lib/src/main/java/net/ankio/xposed/lib/hook/hook/Hooker.kt#L480)、[`onceAfterNoParams`](xposed/lib/src/main/java/net/ankio/xposed/lib/hook/hook/Hooker.kt#L521)。前两个手拼键，后两个用 `generateHookKey`，内容相同。
   - 最小方案：在修第 9 条时，让四处都直接用 `Unhook` 对象，键和 `hookMap` 一起删掉。
   - 不要抽基类或策略对象。

3. **[P2] 方法匹配写了三遍，语义还不一样。** [`matchesDexMethodRule`](xposed/lib/src/main/java/net/ankio/xposed/lib/dex/DexMatch.kt#L121)、[`findMethod`](xposed/lib/src/main/java/net/ankio/xposed/lib/dex/Dex.kt#L255)、[`findMethodIsExist`](xposed/lib/src/main/java/net/ankio/xposed/lib/dex/Dex.kt#L288)。

   | 条件 | dex 路径 | `findMethod` | `findMethodIsExist` |
   |---|---|---|---|
   | `name` | 用 | **不用** | 用 |
   | `regex` | **不用** | 用 | **不用** |
   | `modifiers` | 不用 | 用 | 用 |
   | `strings` | 用 | **不用** | 用 |
   | 空规则 | 命中第一个方法 | 命中第一个方法 | 不命中 |

   - 最小方案：先补齐 dex 路径的 `regex`（第 7 条）。`findMethod` 在仓库内零调用，但它是公开 API，保留，并在注释里写明忽略哪些字段。

4. **[P3] `ViewUtils` 两个重载函数体相同。** [`ViewUtils.kt`](xposed/lib/src/main/java/net/ankio/xposed/lib/hook/ui/ViewUtils.kt#L38) 的 `View` 版和 `Activity` 版只差参数类型，而且都用反射去调 `findViewById` 这个公开方法。
   - 最小方案：各自直接写 `obj.findViewById(resourceId)`，保留两个签名。

### 二、单行包装与空层

5. **[P3] 没有作用的公开成员。** 仓库内零调用，但都是公开 API，不建议直接删：
   - [`moduleSoPath`](xposed/lib/src/main/java/net/ankio/xposed/lib/hook/utils/AppRuntime.kt#L80) 从未赋值，因此 [`load()`](xposed/lib/src/main/java/net/ankio/xposed/lib/hook/utils/AppRuntime.kt#L168) 传给 `System.load` 的是相对路径，除非使用者自己赋值，否则必然失败，而 README 没说要赋值。
   - [`isDebugMode()`](xposed/lib/src/main/java/net/ankio/xposed/lib/hook/utils/AppRuntime.kt#L51) 只返回同名属性；[`configString()`](xposed/lib/src/main/java/net/ankio/xposed/lib/hook/utils/DataUtils.kt#L75) 等于 `get()`。在宿主那边它们各有真实逻辑，拷过来就成了空壳。
   - [`permissions`](xposed/lib/src/main/java/net/ankio/xposed/lib/hook/api/HookerManifest.kt#L77) 声明了没人读；[`rule`](xposed/lib/src/main/java/net/ankio/xposed/lib/hook/api/HookerClazz.kt#L30) 是必须实现的抽象成员，库内也不读。
   - [`NoOpLogger`](xposed/lib/src/main/java/net/ankio/xposed/lib/log/NoOpLogger.kt#L26) 名不副实，它会写 logcat。
   - 最小方案：标 `@Deprecated`，下个大版本再删。`moduleSoPath` 在 README 里写明需要自行赋值。

### 三、无效防御及吞错

6. **[P3] 噪音判空和分类 `catch`。**
   - `this::class.java.name ?: error(...)`（[`HookerClazz.kt` L55、L67](xposed/lib/src/main/java/net/ankio/xposed/lib/hook/api/HookerClazz.kt#L55)）：Java 类名不会为空。
   - [`loader()`](xposed/lib/src/main/java/net/ankio/xposed/lib/hook/hook/Hooker.kt#L47) 的 `classloader?.loadClass(clazz) ?: …`：找不到时是抛异常，不会返回 null，所以并不存在看上去的「回退到默认加载器」。应写成 `(classloader ?: AppRuntime.classLoader).loadClass(clazz)`。
   - 字符串版 `after`、`before`、`replace` 分两到三类 `catch`，只是换一句日志，异常对象本身已经说明了原因。
   - [`clazzOrNull`](xposed/lib/src/main/java/net/ankio/xposed/lib/hook/api/HookerClazz.kt#L43) 吞掉 `ClassNotFoundException`，「没有适配结果」和「类加载失败」报同一句错误，排查时分不清。
   - [`DataUtils`](xposed/lib/src/main/java/net/ankio/xposed/lib/hook/utils/DataUtils.kt#L50) 先判 `application == null`，`prefs()` 里又判一次。
   - 最小方案：只改 `clazzOrNull`，让加载异常直接抛出。其余改到该文件时顺手删。

### 四、可能存在的 bug（P1 为第 7、8、13 条）

7. **[P1，已复现] 开启 R8 后入口类被删除，模块整体失效。** 入口类只写在 [`assets/xposed_init`](xposed/xposed-plugin/src/main/kotlin/net/ankio/xposed/gradle/GenerateXposedTask.kt#L47) 里，R8 看不到引用；[`consumer-rules.pro`](xposed/lib/consumer-rules.pro#L7) 只保留库自己的包。README 第 659 行却说「通常无需额外配置」。
   - 复现：demo 开启 `isMinifyEnabled`，构建照样成功；`usage.txt` 列出 `DemoXposedEntry` 已删除，而 `xposed_init` 仍指向它。
   - 影响：使用库的第三方模块。宿主有 `-keep class net.ankio.** { *; }`，不受影响。
   - 最小方案：`consumer-rules.pro` 加一行 `-keep class * extends net.ankio.xposed.lib.hook.App { <init>(); }`。已在副本中验证，入口类保留。
   - 不要让 Gradle 插件去生成规则文件，一行 consumer 规则就够。

8. **[P1，已复现] `Hooker.replace` 把 `kotlin.Unit` 当返回值塞给目标应用。** [`Hooker.kt` L398](xposed/lib/src/main/java/net/ankio/xposed/lib/hook/hook/Hooker.kt#L398) 没有返回值，框架拿到的是 `Unit`，并用它覆盖回调里设置的 `param.result`。
   - 复现：替换 `String` 方法并设 `result = "replaced"`，实际得到 `kotlin.Unit`；`boolean` 方法设 `true`，同样得到 `Unit`。目标应用里会表现为类型转换异常。README 第 320 行的示例正是这种写法。
   - 最小方案：照搬宿主的修法，`hook(param); return param.result`。已验证。

9. **[P2，已复现] 一次性 Hook 会互相顶掉、异常时不解绑。** [`Hooker.kt` L194](xposed/lib/src/main/java/net/ankio/xposed/lib/hook/hook/Hooker.kt#L194) 与 [L229](xposed/lib/src/main/java/net/ankio/xposed/lib/hook/hook/Hooker.kt#L229) 用同一个键。
   - 复现一：同一方法先 `onceBefore` 再 `onceAfter`，before 执行 0 次。宿主的 [`AutoHooker.kt` L225、L240](hook/src/main/java/net/ankio/auto/xposed/hooks/qianji/hooks/AutoHooker.kt#L225) 就是这种用法，所以宿主才修了它。
   - 复现二：`onceBeforeNoParams` 的回调抛异常，调用 3 次就执行 3 次。
   - 复现三：`NoParams` 遇到两个重载，回调执行 2 次。README 写「执行一次后 unhook」，实际是每个重载一次。
   - 代码路径明确：`hookMap` 是普通 `HashMap`，回调可能来自任意线程；方法在 `hookMap[key] = unhook` 之前就被触发时，永远不会解绑。
   - 宿主只修了前两个函数，它的两个 `NoParams` 版仍共用一个键。目前宿主只有一处调用 `onceAfterNoParams`，暂时踩不到。
   - 最小方案：先照搬宿主的 `before-`/`after-` 前缀，已验证；`NoParams` 用 `try/finally` 解绑。

10. **[P2，已复现] `regex` 被静默忽略，会 Hook 到错误的方法。** `findClazz` 全程不读 [`ClazzMethod.regex`](xposed/lib/src/main/java/net/ankio/xposed/lib/dex/model/ClazzMethod.kt#L37)，README 第 423、454 行却把它当匹配条件教。
    - 复现：`regex = "^THIS_CANNOT_MATCH$"` 照样命中 `u0`；只写 `regex = "^onResume$"` 时命中的是 `<init>`，也就是构造函数。
    - 对本项目：[`AddBillIntentAct.kt` L46、L56](hook/src/main/java/net/ankio/auto/xposed/hooks/qianji/activity/AddBillIntentAct.kt#L46) 用了它。目前靠参数类型和字符串选中了正确的方法，但作者以为存在的那道约束并不存在。
    - 最小方案：`matchesDexMethodRule` 加一行 `if (rule.regex.isNotEmpty() && !Regex(rule.regex).matches(name)) return false`。
    - 兼容性：已用 demo 的 38 条钱迹规则对比，修改前后结果逐条相同。微信规则没有样本 APK，未验证；它们没有使用 `regex`。

11. **[P2，已复现] 写了 `modifiers` 的规则永远匹配不到。** [`DexMatch.kt` L159](xposed/lib/src/main/java/net/ankio/xposed/lib/dex/DexMatch.kt#L159) 的预检要求 `method.modifiers.isEmpty()`，而反射路径正是为非空的 `modifiers` 准备的，两个条件互斥。
    - 复现：加上 `modifiers = "4"` 后结果为空，`loadClass` 调用 0 次。
    - 影响：适配永远失败。宿主没有使用，只影响第三方。
    - 最小方案：删掉 `method.modifiers.isEmpty() &&`。已验证能进入反射路径。

12. **[P2，已复现] 改规则后旧缓存不失效。** [`computeRulesHash`](xposed/lib/src/main/java/net/ankio/xposed/lib/hook/utils/AdaptationUtils.kt#L166) 只算 `name` 和 `methods`，改 `nameRule`、`type`、`strings`、`fields`，指纹都不变。宿主的 [`AdaptationUtils.kt` L143](hook/src/main/java/net/ankio/auto/xposed/core/utils/AdaptationUtils.kt#L143) 有同样的问题。
    - 后果：旧规则匹配到了**错误**的类，发版只修 `nameRule`，用户的目标应用版本没变，就会一直用旧的错误结果。旧规则如果是**没匹配到**，则不受影响，因为失败时版本号已被置 0。
    - 这类改动真实发生过：`053c4bd4`（2025-09-02）只改了一行 `nameRule`。
    - 最小方案：指纹改为 `rules.joinToString(",")`，`Clazz` 是 data class，自带全部字段。升级后用户会重新适配一次，这是预期代价。库和宿主都要改。

13. **[P1，代码路径明确] 一个 Hook 持续抛异常，目标应用就会反复重启。** [`App.kt` L253](xposed/lib/src/main/java/net/ankio/xposed/lib/hook/App.kt#L253) 在 `PartHooker` 抛异常时把 `adaptation_version` 置 0。宿主的 [`App.kt` L198](hook/src/main/java/net/ankio/auto/xposed/core/App.kt#L198) 相同，**影响线上用户**。
    - 过程：抛异常 → 缓存作废 → 下次启动重新扫描 → 杀进程重启 → 读缓存 → 同一处再抛异常 → 缓存又作废。用户看到的是每次冷启动都弹「适配中」并重启一次。
    - 版本和规则都没变，重新扫描得到的结果必然相同，所以这个「自愈」没有任何收益。README 第 281、675 行还把它写成了特性。
    - 最小方案：删掉这一行，库和宿主各一处。规则修好后，由第 12 条的指纹触发重新适配，所以这两条要一起改。

14. **[P2，代码路径明确] 对所有目标应用放开明文流量。** [`App.kt` L138](xposed/lib/src/main/java/net/ankio/xposed/lib/hook/App.kt#L138) 无条件调用 [`allowCleartextTraffic()`](xposed/lib/src/main/java/net/ankio/xposed/lib/hook/utils/NetSecurityUtils.kt#L33)，包括 `android` 系统进程，没有开关。库本身没有任何网络请求，这是宿主访问本地服务的残留。调用也没有 `catch`，一旦抛异常，后面的 Hook 全都不执行。
    - 最小方案：从 `App` 里删掉调用，保留公开的工具方法，需要的模块自己在 `hookLoadPackage` 里调用，并写进升级说明。
    - 不要加开关属性。宿主用的是自己那份 `App`，不受影响。

15. **[P2，代码路径明确] `applicationName = ""` 会让 Hook 不生效。** [`App.kt` L166](xposed/lib/src/main/java/net/ankio/xposed/lib/hook/App.kt#L166) 在 `handleLoadPackage` 里立刻取 `currentApplication()`，此时应用的 `Application` 通常还没创建，得到 null：有规则时 [`application!!`](xposed/lib/src/main/java/net/ankio/xposed/lib/hook/utils/AdaptationUtils.kt#L112) 抛空指针，设了 `minVersion` 时版本读成 0 直接失败。README 第 681 行却推荐普通应用写 `""`。
    - 非空的 `applicationName` 除了写日志没有别的作用，填什么都一样。
    - 宿主只有 `AndroidHooker` 设为空，它走的是 `android` 分支，不受影响。
    - 最小方案：删掉这个分支，空值也走 `callApplicationOnCreate`。没有在真机上验证时序。

16. **[P2，已复现] 枚举常量规则在混淆后的应用里基本失效。** 预检按 dex 字段名匹配，反射才按枚举常量名匹配，前者不通过就到不了后者。钱迹 APK 的 144 个枚举里，至少 86 个的字段名和常量名不同；取其中一个用真实常量名查找，结果为空，`loadClass` 调用 0 次。另外，[命中后直接返回](xposed/lib/src/main/java/net/ankio/xposed/lib/dex/Dex.kt#L188)，会丢掉方法结果。仓库内没有人使用枚举规则。
    - 最小方案：预检对 `type == "enum"` 跳过 `fields`；命中后不要提前返回，继续匹配方法。

17. **[P2，代码路径明确] Hook 全部失败也提示「加载成功」。** [`startHooker`](xposed/lib/src/main/java/net/ankio/xposed/lib/hook/App.kt#L237) 吞掉每个异常，然后无条件打印 `Hook init success` 并弹提示。宿主相同。
    - 最小方案：记录一个 `failed` 布尔值，有失败就不弹成功提示。

18. **[P2，已复现] 规则重名会让适配永远失败，且日志看不出原因。** 结果按 `name` 存入 map，[`hashMap.size == rules.size`](xposed/lib/src/main/java/net/ankio/xposed/lib/hook/utils/AdaptationUtils.kt#L125) 永远不成立，而「未找到的规则」列表是空的。`Clazz.name` 默认是空字符串，漏写两个就会触发。
    - 最小方案：`findClazz` 开头加 `require(rules.distinctBy { it.name }.size == rules.size)`。

19. **[P3] `Hooker` 的错误处理与 README 不符。** README 第 287 行说「失败时自动 catch」，但 [`replace(Class)`](xposed/lib/src/main/java/net/ankio/xposed/lib/hook/hook/Hooker.kt#L387)、[`replaceReturn(Class)`](xposed/lib/src/main/java/net/ankio/xposed/lib/hook/hook/Hooker.kt#L438)、[`allMethodsEqBefore/After`](xposed/lib/src/main/java/net/ankio/xposed/lib/hook/hook/Hooker.kt#L300) 都不捕获。另外 [`after` 的错误日志](xposed/lib/src/main/java/net/ankio/xposed/lib/hook/hook/Hooker.kt#L124)写成了 `before`。
    - 最小方案：改正日志，并在 README 里列出哪些不捕获。

20. **[P3，已复现] 失败后 dex 一直占着目标应用的内存。** [`dexCache`](xposed/lib/src/main/java/net/ankio/xposed/lib/dex/Dex.kt#L39) 从不清理，`AdaptationUtils` 也没调用 `clearDexCache()`。钱迹的两个 dex 共 9.7 MB；成功时会重启，失败时就一直留着。
    - 最小方案：`findClazz` 不再缓存。自动适配一个进程只扫描一次，缓存没有收益。

21. **[待确认边界]**
    - 微信这类大应用一次性把全部 dex 读进堆，是否会 OOM，没有样本，未测。
    - 只扫描 `sourceDir`，不含 split APK；目标应用若把代码放进 split，规则会找不到。
    - [`restart()`](xposed/lib/src/main/java/net/ankio/xposed/lib/hook/utils/AppRuntime.kt#L152) 先启动 Activity 再立刻杀进程，在部分系统上可能只杀不启。

### 五、文档与仓库卫生

22. **[P2，已复现] README 示例编译不过。** 第 97 行在 `build.gradle.kts` 里用 `BuildConfig.APPLICATION_ID`，报 `Unresolved reference`；第 624 行的 `"com.target.app.R$id"` 在 Kotlin 里会被当成字符串模板，应写成 `R\$id`。

23. **[P2] 库没有任何测试。** `:lib:testDebugUnitTest` 的结果是 `NO-SOURCE`，demo 里只有模板测试。上面多数问题，一个几行的单测就能拦住。

24. **[P2] 仓库里混入了不该有的文件。**
    - `xposed-plugin/build/` 下有 116 个构建产物被跟踪，因为 [`.gitignore`](xposed/.gitignore) 的 `/build` 只匹配根目录。构建一次就会弄脏工作区，本次审计已遇到并恢复。
    - `qianji_430b2_1096_beta.apk`（11 MB）是第三方应用安装包，公开分发有版权风险。
    - 最小方案：`git rm -r --cached xposed-plugin/build`，`.gitignore` 改为 `build/`；APK 移出仓库，由使用者自备。不要为此改写 git 历史。

25. **[P3] 依赖声明。** `androidx.core.ktx` 在库里零引用，可以删。[`DexString.kt`](xposed/lib/src/main/java/net/ankio/xposed/lib/dex/DexString.kt#L31) 的三个公开扩展函数暴露 dexlib2 类型，但[独立工程](xposed/lib/build.gradle.kts)用的是 `implementation`，第三方调用不了；它们只在库内使用。

已排除的疑点：Gradle 插件的多个变体共用一个生成任务，同时构建 debug 和 release，两个 APK 的 `xposed_init` 和 4 项元数据都正确。

## Linus 式方案

1. **先止血，都是一两行：** 第 7 条的 keep 规则、第 8 条的返回值、第 9 条的键前缀、第 10 条的 `regex`、第 11 条的 `modifiers`。
2. **修线上问题：** 第 12 和第 13 条，库和宿主各改一处，必须一起发。
3. **用测试钉住：** 把宿主的假 Xposed 运行时和 `HookerTest` 搬进库，再为 `Dex.findClazz` 写规则测试。
4. **清理：** README、构建产物、APK。
5. **最后再决定两份框架怎么合并。** 要么宿主整体切到库，要么库只保留 `dex` 包。继续放着两份，下一个修复还会漏。

## 代码检查

**语法：** ✅ 宿主 `:xposed` 编译通过，独立工程 `:lib`、`:app` 的 debug 和 release 都构建成功。

**逻辑：** ❌ 适配缓存的失效条件不完整，异常路径会形成重启循环，README 承诺的四项功能不工作。

**兼容性：** ⚠️ 本次未改代码。修复时必须保持：公开类名与方法签名、`adaptation_*` 与 `clazz` 三个缓存键、Maven 坐标。会改变行为的有三处，要写进升级说明：`regex` 开始生效、不再自动放开明文流量、规则指纹变化导致重新适配一次。

验证记录：宿主 `:hook:testDebugUnitTest` 36 个全部通过；库 0 个测试。副本中应用第 7、8、9（键前缀）、10、11 条的修法后，对应复现全部转为正确，38 条钱迹规则的匹配结果与修改前逐条相同。没有在真机上验证 LSPosed 加载、适配重启和 `Application` 时序。

## 过度设计

**🟡 可接受**

分层本身不多。问题不是抽象过度，而是整套拷贝之后没人维护，留下一批空壳成员。

## 冗余

* **无意义函数：** `isDebugMode()`、`configString()`。
* **无意义类：** 未发现；`NoOpLogger` 只是命名错误。
* **无意义抽象：** `HookerManifest.permissions`、`HookerClazz.rule` 库内不读。
* **无意义判空：** `HookerClazz` 两处、`loader()` 一处、`DataUtils` 两处。
* **无意义转换：** 未发现。
* **无意义异常处理：** 字符串版 `after`、`before`、`replace`、`replaceReturn` 的分类 `catch`。
* **可删除代码：** 库内约 100 行。两份框架合并后，还能再减少约 2000 行，但那是独立任务。

## 致命问题

对使用这个库的第三方：照 README 开启混淆，构建成功，装上后模块没有任何反应，因为入口类已经被删了。

对自动记账的用户：钱迹或微信更新后，只要有一个 Hook 初始化时持续抛异常，就会每次冷启动都弹「适配中」并重启一次，直到我们发新版。

## 最终结论

**需要修改**

顺序：第 7、8、12、13 条 → 补测试 → 第 9、10、11 条和其余 P2 → 文档与仓库清理 → 决定两份框架如何合并。`dex` 包的主体设计没有问题，38 条规则在本机 JVM 上约 0.1 秒扫完，不需要重写。
