---
title: 钱迹（4.7.0b2）无障碍自动记账技术分析
description: 基于反编译源码分析钱迹 4.7.0b2 的两阶段声明式规则 DSL、支付宝 160ms/450ms 双通道调度、6 级资产相似度匹配与云端 AI 填充架构。
tags: [钱迹, 无障碍, 自动记账, 规则匹配, DSL]
---

# 钱迹（4.7.0b2）无障碍自动记账技术分析

> 本文所有结论均来自 `qianji_470b2_1285_beta.apk` 的 `jadx` 反编译源码与资源文件直接取证。

## 1. 基础信息与无障碍声明

- **包名**：`com.mutangtech.qianji`（`resources/AndroidManifest.xml:7`）
- **版本**：`versionName="4.7.0b2"`、`versionCode="1285"`（`beta`）
- **SDK**：`minSdkVersion="26"`、`targetSdkVersion="35"`、`compileSdkVersion="35"`
- **加固与混淆**：无加固壳；标准 R8 短名混淆（`r9.*`, `f9.*`, `q9.*`, `ba.*`, `bd.*`, `vc.*`），但保留了四大组件、`BillInfo` 模型与大量中文调试日志。

### 无障碍服务声明与配置
- **服务类名**（`AndroidManifest.xml:1066-1085`）：
  `com.google.android.accessibility.selecttospeak.SelectToSpeakService`，显示名 `"❤️钱迹-自动记账"`，`priority="1000"`、`isAccessibilityTool="true"`、`persistent="true"`、`stopWithTask="false"`、`foregroundServiceType="specialUse"`（`business`）。
- **XML 配置**（`res/xml/accessibility_service_config.xml:1-11`）：
  - `accessibilityEventTypes`：`typeWindowContentChanged|typeWindowStateChanged`
  - `notificationTimeout`：`10`
  - `accessibilityFlags`：`flagRetrieveInteractiveWindows|flagReportViewIds|flagRequestEnhancedWebAccessibility|flagIncludeNotImportantViews|flagDefault`
  - 启用 `canTakeScreenshot="true"`
  - `packageNames` 静态声明 **12 个包名**（`strings.xml:315`）：支付宝、微信、数字人民币、云闪付、抖音、美团、美团外卖、拼多多、京东、淘宝、饿了么、网商银行（但代码实际仅注册了其中 9 个，数字人民币/淘宝/饿了么被直接忽略）。

### 其他辅助通道
- **无 `NotificationListenerService`**。
- **截图/分享 OCR 通道**：`ScreenshotBillTileService` + `OcrShareActivity`，内置 Google ML Kit 中文离线 OCR 模型（`assets/mlkit-google-ocr-models`），本地识字后发云端 `emmav2/ocr2bill`。
- **外部 API**：DeepLink `qianji://publicapi/addbill`（`AddBillIntentAct`）。
- **无障碍截屏**：API 30+ 开启「自动截图」时调用 `AccessibilityService.takeScreenshot()` 存图写入 `BillInfo.screenshotFilePath`，**仅作为账单图片凭证，不参与 OCR**。

---

## 2. 无障碍事件捕获与预处理

核心实现位于 `com.google.android.accessibility.selecttospeak.SelectToSpeakService`。

### 2.1 事件过滤、根节点溯源与主页屏蔽
`onAccessibilityEvent()`（`SelectToSpeakService.java:672-742`）：
1. **全局门禁**：检查关闭标志、总开关与会员权益（带 15 秒内存缓存，`b9/a.java:56-70`）。
2. **包名与页面级前置过滤**：
   - `r9.b` 仅放行已注册的 9 个 App；
   - **微信（`ba/j.java:26-55`）**与**云闪付（`ba/i.java:24-55`）**维护 `isInMainUI` 状态：进入主页（`LauncherUI` / `UPActivityMain`）时置 `true` 屏蔽后续事件，直到同包名非主页 Activity 出现才恢复。
3. **根节点溯源**（`SelectToSpeakService.java:501-522`）：优先 `getRootInActiveWindow()` 并校验 `windowId` 一致，否则沿 `source.getParent()` 向上爬升至顶层。

### 2.2 差异化延迟与支付宝双通道调度
`SelectToSpeakService.java:524-605, 729-737`：
- 以 `windowId + "_" + passName` 为 key 合并同窗口高频事件，派发至单线程 `ExecutorService("BillProcessThread")`；若正在执行则置 `hasPending = true`，执行完毕后自动补跑一轮。
- **差异化延迟**：
  - **支付宝双通道**：
    - `alipay_fast`（**160ms**）：仅匹配 `pageType == "AlipayPaySuccess"`，其他页面直接跳过（`L443-446`），专抢一闪而过的支付成功页；
    - `alipay_fallback`（**450ms**）：全页面兜底解析。
  - **微信**：**150ms**（`passName="wx"`）。
  - **其他 App**：**300ms**（`passName="default"`）。

### 2.3 节点树遍历剪枝与保活
- `ca.d.b()`（`ca/d.java:23-84`）：DFS 前序展平为 `ArrayList<AccessibilityNodeInfo>`，按 `windowId` 隔离剪枝，过滤掉无文本/无 `contentDescription`/无子节点（及 `View` 无 `viewId`）的空白节点。
- 保活：`t5.a`（`t5/a.java:61-93`）在 `onServiceConnected` 时添加 `1×1` 透明 `TYPE_ACCESSIBILITY_OVERLAY (2032)` 窗口保活。

---

## 3. 规则匹配引擎与数据结构（两阶段声明式 DSL）

钱迹同样采用 **100% 客户端硬编码（无远端规则下发）**，但其内部引擎抽象是四家中最清晰的**两阶段声明式 DSL**：

### 3.1 阶段一：页面识别引擎（`r9.*` + `q9.*`）
- `r9.b` 按包名映射至对应 App 的 `ba.h`，遍历其有序 `List<r9.a>` 短路匹配，首个全命中的规则返回 `pageType` 字符串。
- `r9.a.b(rootNode, allNodes)`（`r9/a.java:32-79`）要求规则内所有 Matcher **全部 AND 命中**，DSL 组件（`sources/q9/`）包括：
  - `TextMatcher`（`q9/l.java`）：支持 `EXACT` / `CONTAINS` / `STARTS_WITH` / `ENDS_WITH` / `REGEX`（lazy 编译） / `ID_MATCH` 6 种模式；优先 `text`、回退 `contentDescription`；默认限定 `TextView`, `ImageView`, `Image`, `Button`, `View`, `FlattenUIText`（兼容抖音 Lynx）。
  - `IDMatcher`（`q9/e.java`）：精确匹配 `viewIdResourceName`。
  - `OrMatcher`（`q9/i.java`）：多条件逻辑或。
  - `SpecialViewMatcher`（`q9/j.java`）：按控件 `className` 匹配。
  - `TextSequenceMatcher`（`q9/m.java`）：校验 DFS 展平列表中连续相邻节点的文本序列。
  - `ForbiddenAnyMatcher`（`q9/b.java`）/ `ForbiddenCoexistAllMatcher`（`q9/c.java`）：反向排除条件。

### 3.2 阶段二：声明式字段提取引擎（`f9.*`）
- `f9.d`（`f9/d.java:18-77`）注册了 **60 个** `pageType → f9.c` 解析器（微信 12、支付宝 16、拼多多 3、云闪付 5、淘宝 2[未接线死代码]、京东 6、美团 10、外卖 1、抖音 4、网商银行 1）。
- 声明式基类 `f9.b`（`f9/b.java:48-273`）支持两类规则：
  1. **`ContentExtractRule`**（`f9/f.java`）：`(trigger: Matcher, target: Target, valueExtractor: Extractor, key, sourceKey)`，按顺序遍历 `allNodes`，**先命中先占坑**。
  2. **`ConditionalExtractRule`**（`f9/e.java`）：全树满足条件即写入常量（常用于判定 `billType`）。
- **8 种基于 DFS 下标 `i` 的相对靶点定位（`f9/g.java`）**：
  - `Current (i)`、`Next (i+1)`、`Previous (i-1)`
  - `NextByType(elementType)`
  - `NextTextNotEmpty` / `PreviousTextNotEmpty`
  - `NextTextExcludeText(excludeText)`（如跳过支付宝账单详情的 `"帮助"`）
  - `NextMatch(matcher, elementType, maxSteps)`（如在 `"支付成功"` 后 5 步内找金额）
- **字段提取**：
  - 金额 `f9.a`：正则提取并 `Math.abs()`；
  - 备注 `f9.h`：过滤超 20 位纯字母数字（防单号污染备注）；
  - 账户：锚点标签 + 相对定位，少量辅以 ViewID（如 `com.alipay.mobile.onsitepay:id/selected_channel`）；
  - 优惠：微信将立减以负值写入 `feeAmount`；
  - **分类**：**无障碍引擎完全不提取分类**，留待云端 AI 或用户手动选择。
- **输出结构**：`com.litangtech.qianji.auto.model.BillInfo`（Parcelable），额外携带整页非空节点快照 `List<AutoViewNode> nodeList`。

---

## 4. 后续记账流程、资产相似度与云端 AI

### 4.1 广播投递与三级防重
1. **内存级去重**（`SelectToSpeakService.java:454-485, 831-884`）：
   - 无时间同金额 **10 秒**防抖（`sourceApp_billType_amount`）；
   - 容量 20 的 LRU 指纹表（`windowId_from_type_[timeStr]amount`），**120 秒**内去重。
2. **跨组件广播投递**：发送 `com.mutangtech.qianji.auto.GET_BILL_INFO`（附 `BillInfo`）给 `AutoRecordGetBillInfoReceiver` → 拉起前台服务 `AutoBillFloatingService`。
3. **DB 级查重**（`AutoBillFloatingService.java:468-484, 577-596`）：查 **±60 秒同金额同类型**，按 `duplicate_check_mode` 分支：
   - `0`：Toast 提示并退出；
   - `1`（默认）：弹 `DuplicateBillPromptView` 悬浮条（「继续记账」/「编辑已有账单」/「跳过」）；
   - `2`：跳过查重直接弹确认窗（`TYPE_APPLICATION_OVERLAY`，非静默，须用户点保存，写库标记 `platform = 122`）。

### 4.2 双模式填充：本地 6 级资产匹配 + 云端 AI 补全
`AutoBillFloatingView` 协程依次执行（`AutoBillFloatingView.java:1055-1166, 2555-2680`）：

1. **本地资产匹配引擎（仅匹配资产，不匹配分类）**（`zc/a.java:85-90`、`zc/c.java:49-89`）：
   - `UserMappingMatcher`（priority=110）：当前版本 `h()` 直接返回 `emptyList()`（未启用空壳）；
   - `ExactNameMatcher`（100）：忽略大小写精确匹配；
   - `BankCardMatcher`（80）：正则提取 4~6 位卡尾号匹配资产名或备注；
   - `TextSimilarityMatcher`（70）：银行简称归一化 + `0.5×LCS + 0.5×2-gram Jaccard` + 尾号(`+0.30`)/银行名(`+0.25`)加权 + 动态阈值（`0.60~0.90`）；
   - `SceneMatcher`（65）：微信/支付宝场景词匹配，取最短名；
   - `DefaultMatcher`（60）：兜底钱包账户（带 `canFallbackToWallet` 校验，防止银行卡误落回钱包）。
2. **云端 AI 智能匹配（`AiBillFillMode` + `vc.h` EmmaAiClient）**：
   - 对 `BillInfo.nodeList` 提取去重行文本 → 噪声过滤 → **隐私脱敏**（`ca/q.java`：手机号/身份证/银行卡/16位单号/邮箱/地址等）→ 截断至 4096 字符；
   - 查本地 SHA-256 缓存（`vc/b.java`），未命中则附带账本完整分类树和资产列表，以 HMAC-SHA256 签名 POST 至 **`{host}/emmav2/a11y2billv2`**，返回分类、支出/转入资产与备注回填 UI。

---

## 5. 架构评析

- **亮点**：
  - **两阶段声明式 DSL**（页面识别与字段提取完全解耦）可读性与可扩展性在四家中最高；
  - **支付宝 160ms fast + 450ms fallback 双通道**精准命中支付成功页闪退痛点；
  - 三级防重 + 6 级资产相似度算法 + AI 上报前统一隐私脱敏，工程考虑周全。
- **缺陷与风险**：
  - **规则仍全硬编码**：60 个解析器全部编进 DEX，无法热更新；DFS 下标寻址（`Next`/`Previous`）依然对目标 App 插入营销节点敏感；
  - **安全漏洞**：`AutoRecordGetBillInfoReceiver` 声明了 `android:exported="true"` 且无 `android:permission` 保护（`AndroidManifest.xml:275-281`），任意第三方 App 可伪造广播唤起钱迹记账窗；且 `vc/h.java:257` 硬编码了云端 AI 的 `X-Api-Key` 与 64 位 HMAC 密钥；
  - **Binder 过大风险**：`BillInfo` 携带整页 `List<AutoViewNode>` 通过 Intent 广播跨组件传递，在复杂电商页面存在触发 `TransactionTooLargeException` 的风险；
  - **死代码残留**：XML 声明 12 包但只注册 9 包、淘宝 2 个解析器无入口、`UserMappingMatcher` 返回空列表。
