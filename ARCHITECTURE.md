# AutoAccounting 架构设计文档

> 版本：4.0.2 | 最后更新：2026-11-16

---

## 1. 系统概述

AutoAccounting 是一个基于 Xposed 的自动化记账模块，通过规则引擎 + AI 辅助从任意 App 捕获账单信息，并同步至第三方记账软件（钱迹、一羽记账等）。

**三种工作模式：**

| 模式 | 条件 | 能力 |
|------|------|------|
| LSPosed（Xposed） | Root + LSPosed | 系统级 Hook，直接获取应用原始数据，功能最完整 |
| LSPatch | 未 Root，可接受修改应用 | 通过 LSPatch 修改应用，功能接近 Xposed |
| OCR 模式（无 Root） | 无障碍 / Shizuku | 屏幕截图 + OCR / AI 解析任意 App |

---

## 2. 模块架构

```
┌──────────────────────────────────────────────────────────────────┐
│                         :app (APK)                               │
│  UI (40+ Compose Screens) + 业务编排 + 服务管理                   │
│  依赖: :server :client :hook :theme :shell :ocr :tap             │
└────────────────────────┬─────────────────────────────────────────┘
                         │ HTTP (127.0.0.1:52045)
┌────────────────────────┴─────────────────────────────────────────┐
│                     :server (Ktor Server)                        │
│  Room DB + 规则引擎(QuickJS) + AI集成 + 本地 HTTP Server         │
└──────┬───────────────────────┬───────────────────────────────────┘
       │ api()                 │
┌──────┴──────────┐   ┌────────┴───────────────────────────────────┐
│  :client        │   │              :hook (Xposed)                 │
│ HTTP Client     │   │ Xposed Hooks: 微信/支付宝/短信/通知/蓝牙    │
│ 共享模型         │   │ 记账适配: 钱迹/一羽/一木/小星               │
└─────────────────┘   └────────────────────────────────────────────┘
                        ┌──────────────┐  ┌──────────────┐
                        │     :ocr     │  │     :tap     │
                        │ PaddleOCR   │  │ Columbus/    │
                        │ Samsung 手势 │  │ Samsung      │
                        └──────────────┘  └──────────────┘
```

### 2.1 模块列表

| 模块 | Namespace | 类型 | 最小 SDK | 职责 |
|------|-----------|------|----------|------|
| `:app` | net.ankio.auto | Application | 29 | UI + 业务编排 + 服务管理 |
| `:server` | org.ezbook.server | Library | 24 | 核心数据层 + 规则引擎 + 本地 HTTP Server |
| `:client` | net.ankio.auto.client | Library | 29 | HTTP Client + 共享数据模型 |
| `:hook` | net.ankio.auto.hook | Library | 29 | Xposed 钩子 + 记账 App 适配 |
| `:ocr` | net.ankio.ocr | Library | 29 | PaddleOCR 封装 |
| `:ai` | net.ankio.ai | Library (Git 子模块) | 30 | LLM provider 注册表（在线） |
| `:tap` | net.ankio.tap | Library | 29 | 手势点击 (Columbus/Samsung) |
| `:test` | (java-library) | JVM Library | - | 纯 JVM 测试共享库 |
| `:theme` | (Git 子模块) | Library | - | UI 主题封装 |
| `:shell` | (Git 子模块) | Library | - | Shell 命令工具 |
| `:xposed` | (Git 子模块) | Library | - | Hook 框架 + Dex 类查找 |

---

## 3. 数据流

### 3.1 账单采集管道

```
┌─────────────┐    ┌─────────────┐    ┌─────────────┐
│ Hook 原始数据 │    │  通知推送    │    │  短信 Intent  │
│ (微信/支付宝) │    │ (系统通知)   │    │ (银行/支付)   │
└──────┬──────┘    └──────┬──────┘    └──────┬──────┘
       │                  │                  │
       └──────────────────┼──────────────────┘
                          ▼
                  ┌─────────────┐
                  │  :client API │
                  │  HTTP POST   │
                  └──────┬──────┘
                         │
                         ▼
                  ┌─────────────┐
                  │  :server    │
                  │  /js/analysis│
                  │  规则引擎匹配 │
                  └──────┬──────┘
                         │
              ┌──────────┼──────────┐
              ▼          ▼          ▼
        ┌─────────┐ ┌───────┐ ┌─────────┐
        │ Room DB  │ │  AI   │ │钱迹 API │
        │ 持久化   │ │ 补全  │ │ 同步    │
        └─────────┘ └───────┘ └─────────┘
```

### 3.2 Server-Client 通信

- **协议：** HTTP / JSON
- **地址：** 127.0.0.1:52045（本地回环）
- **调用方：** `:app`（UI）、`:hook`（Xposed）、`:ocr`（OCR 识别后提交）
- **响应格式：** `ResultModel(code, message, data?)`

### 3.3 数据库存储路径

| 模式 | 路径 |
|------|------|
| 无障碍模式 | `/data/data/net.ankio.auto.helper/database/` |
| Xposed 模式 | `/data/data/android/database/` |
| Debug 版本 | `/data/data/net.ankio.auto.helper/database/` |

---

## 4. 核心子系统

### 4.1 规则引擎 (`:server/engine`)

- **技术栈：** QuickJS (quickjs.android)
- **能力：** 用户自定义 JS 规则匹配账单，支持关键词/正则/金额提取
- **管理 API：** `:server/server/RuleRoutes.kt`

### 4.2 本地 HTTP Server (`:server/server`)

- **技术栈：** Ktor (Netty)
- **路由模块：**

| 路由文件 | 功能 |
|----------|------|
| `BaseRoutes.kt` | 健康检查 |
| `JsRoutes.kt` | **核心**：JS 执行 + 智能账单分析 |
| `BillRoutes.kt` | 账单 CRUD + 生命周期 |
| `DataRoutes.kt` | 原始数据管理 |
| `SettingRoutes.kt` | 系统设置 |
| `DatabaseRoutes.kt` | DB 备份/恢复 |
| `LogRoutes.kt` | 系统日志 |
| `CategoryRoutes.kt` | 收支分类管理 |
| `CategoryRuleRoutes.kt` | 自动分类规则 |
| `CategoryMapRoutes.kt` | 分类名称映射 |
| `AssetsRoutes.kt` | 资产账户管理 |
| `AssetsMapRoutes.kt` | 资产名称映射 |
| `BookRoutes.kt` | 记账账本管理 |
| `AiApiRoutes.kt` | AI 服务集成 |

### 4.3 AI 集成 (`:server/ai`)

- **路由：** `AiApiRoutes.kt`
- **能力：** 智能账单补全、自动分类建议、智能纠错
- **配置：** `USE_AI` 设置项控制开关

### 4.4 数据库 (`:server/db`)

- **技术栈：** Room + KSP
- **模型：**

| 模型 | 职责 |
|------|------|
| `AppDataModel` | 原始 App 数据 / 通知 |
| `BillInfoModel` | 识别到的账单 |
| `AssetsModel` | 资产信息 |
| `LogModel` | 系统日志 |
| `SettingModel` | 系统设置 |
| `RuleModel` | 规则（用户规则 + 云规则） |

### 4.5 Xposed Hooks (`:hook`)

**Hook 体系：**

```
HookerManifest (入口)
├── Apps: 注册目标 App
├── partHookers: 注册 PartHooker 实现
└── Hooks:
    ├── wechat/     — 微信数据库 Hook
    ├── alipay/     — 支付宝消息盒子/红包/WebView
    ├── sms/        — 短信 Intent Hook
    ├── android/    — 通知/权限/DynamicHook
    ├── bluetooth/  — 蓝牙数据
    ├── auto/       — 自动记账服务控制
    └── qianji/     — 钱迹侧边栏/自动记账适配
```

**开发规范：**
- 动态变化的 class → 使用 class 查找规则自动适配
- 最小化 class 引用，优先使用反射
- 实现 `HookerManifest` 接口注册
- 功能代码实现 `PartHooker` 接口

### 4.6 OCR 模块 (`:ocr`)

- **技术栈：** paddleocr4android
- **ABI 限制：** arm64-v8a（仅 Android 设备）
- **用途：** 屏幕截图 + OCR 文本提取 + AI 解析

### 4.7 Tap 模块 (`:tap`)

- **技术栈：** Google Columbus + LiteRT (ML Runtime) + Samsung 手势
- **用途：** 屏幕手势点击自动化

---

## 5. 依赖关系

### 5.1 编译依赖

```
:app
├── implementation(:server, :client, :hook, :theme, :shell, :ocr, :tap)
├── Compose BOM (Material3)
├── Miuix UI
├── OkHttp, Gson, MMKV, Zip4j, Coil
├── Bugly (崩溃上报)
└── LeakCanary (debug 内存泄漏检测)

:server
├── Room (KSP) + KTX
├── Ktor Server (Netty + Gson)
├── QuickJS
├── OkHttp, Gson
└── Kotlin Reflect

:client
├── api(:server) ← 共享模型，暴露 Server 全部实现 ⚠️
├── OkHttp, Gson
└── Coroutines

:hook
├── implementation(:client, :server, :theme)
├── :xposed (Git 子模块) ← Hook 框架，本模块只保留业务 Hook
├── legacyCompileOnly(de.robv.android.xposed:api) / modernCompileOnly(io.github.libxposed:api)
└── OkHttp, Gson, xmltojson

:ocr
├── paddleocr4android
└── Core KTX

:tap
├── LiteRT (ML Runtime)
└── AppCompat, Core KTX
```

### 5.2 外部依赖 (Git 子模块)

| 子模块 | 仓库 | 职责 |
|--------|------|------|
| `:theme` | android-kotlin-ui/theme | UI 主题封装 + 组件库 |
| `:shell` | android-kotlin-ui/shell | Shell 命令工具 |
| `:xposed` | android-kotlin-ui/xposed | Hook 框架 + Dex 类查找 |
| `:ai` | android-kotlin-ui/ai | LLM provider 注册表（在线） |

---

## 6. 构建配置

### 6.1 版本信息

| 配置 | 值 |
|------|-----|
| 版本号 | 4.0.2 |
| 版本码 | 动态生成 `YYYYMMDD` |
| ApplicationId | net.ankio.auto |
| Compile SDK | 36 (Android 16) |
| Min SDK | 29 (Android 10) |
| Java 版本 | 21 |
| Kotlin JVM Target | 21 |

### 6.2 ABI 过滤

| 模块 | Debug | Release |
|------|-------|---------|
| :app | arm64-v8a + x86_64 | arm64-v8a |
| :ocr | arm64-v8a | arm64-v8a |
| :hook | — | — |

### 6.3 Xposed API 变体

`:app`、`:hook`、`:xposed` 有 flavor 维度 `xposed`，差异只在 `:xposed` 的 `net.ankio.xposed.lib.bridge` 包和 `:hook` 的入口声明里。

| Flavor | Xposed API | 入口声明 | 发布文件 |
|--------|-----------|----------|----------|
| `legacy`（默认） | de.robv.android.xposed 82 | `hook/src/legacy`：Manifest meta-data、`assets/xposed_init` | `{tag}-release.apk` |
| `modern` | libxposed 102（最低 101） | `hook/src/modern`：`META-INF/xposed/*` | `{tag}-modern.apk` |

### 6.4 测试覆盖率

- **工具：** JaCoCo
- **覆盖模块：** `:app`, `:hook`, `:client`, `:server`, `:theme`, `:ocr`, `:shell`, `:tap`
- **聚合命令：** `./gradlew jacocoAggregateReport`
- **测试框架：** JUnit + Robolectric + Mockito
- **UI 测试：** Compose UI Test (debug 变体)

---

## 7. 已知架构问题

### 7.1 ⚠️ `:client` 的 `api(:server)` 暴露过宽

**问题：** `client/build.gradle.kts:30` 使用 `api()` 而非 `implementation()` 引用 `:server`，导致整个 Server 实现（Room DAO、Ktor Server、QuickJS 引擎、AI Provider）都暴露给调用方。

**影响：** `:hook` 模块理论上可以直接访问数据库 DAO 和 Server 内部逻辑，违反分层隔离原则。

**建议：** 将共享模型提取到独立模块（如 `:shared-models`），`:client` 仅 `implementation(:server)`。

### 7.2 ⚠️ `:app` 测试依赖膨胀

**问题：** `app/build.gradle.kts:196-205` 的 `testImplementation` 包含 Ktor Server、Room、WorkManager 测试库等与 App UI 无关的依赖。

**影响：** 增加编译时间、APK 体积风险、依赖冲突概率。

### 7.3 `:ocr` 和 `:tap` 源码待完善

两个模块的 `src/main/java` 目录为空或仅有占位结构，功能可能未完全实现。

### 7.4 `:shell` 和 `:theme` 构建脚本跨文件引用

子模块的 `build.gradle.kts` 仅声明 `apply false`，实际构建脚本位于 `gradle/submodules/` 下，跨项目引用增加维护成本。

---

## 8. UI 结构 (`:app`)

- **技术栈：** Jetpack Compose + Miuix UI 组件库
- **Screen 数量：** 40+
- **主要页面分类：**

| 页面 | 说明 |
|------|------|
| Home | 首页（账单卡片） |
| Bill | 账单列表/详情 |
| Book | 账本管理 |
| Category | 分类管理 |
| Analysis | 统计分析 |
| Setting | 设置页 |
| ... | 其他业务页面 |

---

## 9. 扩展性

### 9.1 新增 Hook 目标 App

1. 在 `:hook/hooks/` 下创建文件夹（包名与 App 英文一致）
2. 实现 `HookerManifest` 接口
3. 功能代码实现 `PartHooker` 接口
4. 在 `Apps` 中添加实例化
5. 在 `res/values/arrays.xml` 添加包名
6. 更新 `hooks/README.md`

### 9.2 新增 Rule 路由

1. 创建 `NewFeatureRoutes.kt`
2. 定义路由扩展函数
3. 在 `ServerApplication.kt` 注册
4. 使用统一 `ResultModel` 响应格式
5. 添加完整文档注释

### 9.3 新增记账软件适配

1. 在 `:app/adapter/` 下创建适配类
2. 在 `:hook/hooks/qianji/` 参考现有适配模式
3. 实现数据同步接口

---

## 10. 安全与隐私

- **数据本地化：** 所有账单数据处理在设备端完成，不联网上传
- **API 隔离：** 本地回环 127.0.0.1，不暴露给其他 App
- **Lint 检查：** 开启 `MissingPermission`、`WrongConstant` 等严格检查
- **ProGuard：** Release 开启 R8 优化（禁用混淆 `-dontobfuscate`）
