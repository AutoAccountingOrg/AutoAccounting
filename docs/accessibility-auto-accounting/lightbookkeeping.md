---
title: 轻记账 / 一羽记账（8.8.5）无障碍自动记账技术分析
description: 基于反编译源码分析轻记账 / 一羽记账（kylec.me.lightbookkeeping 8.8.5）的无障碍事件合并与重试、硬编码文本锚点规则、auto_map 自学习与云端 AI 异步热更新方案。
tags: [轻记账, 一羽记账, 无障碍, 自动记账, 规则匹配]
---

# 轻记账 / 一羽记账（8.8.5）无障碍自动记账技术分析

> 目标 APK 包名为 `kylec.me.lightbookkeeping`，产品实际品牌为**一羽记账**（`YiYuApp`、`yyjz://`、`wiki.yiyujizhang.cn`）。以下所有结论均来自 `jadx` 反编译源码与资源文件的直接取证。

## 1. 基础信息与无障碍声明

- **包名**：`kylec.me.lightbookkeeping`（`resources/AndroidManifest.xml:1-112`）
- **版本**：`versionName="8.8.5"`、`versionCode="261129"`，渠道 `xiaomi`
- **SDK**：`minSdkVersion="26"`、`targetSdkVersion="35"`、`compileSdkVersion="36"`
- **加固与混淆**：无加固壳；中等强度 R8 视觉混淆（使用 `D/O/0/o`、`M/N/V/W/v/w`、`I/J/L/1` 字典并启用 R8 类合并），但组件类、Room Entity 与部分 Kotlin 元数据清晰可读。

### 无障碍服务声明与配置
- **服务类名**（`AndroidManifest.xml:165-185`、`SelectToSpeakService.java:1-9`）：
  `com.google.android.accessibility.selecttospeak.SelectToSpeakService`（空壳子类，直接继承 `kylec.me.bookkeeping.ui.auto.accessibility.service.AutoBillAccessibilityService`），声明 `isAccessibilityTool="true"`、`persistent="true"`、`stopWithTask="false"`、`foregroundServiceType="specialUse"`（`business`）。
- **XML 与运行时配置**（`res/xml/accessibility_service_config.xml:1-12`、`AutoBillAccessibilityService.java:759-803`）：
  - `eventTypes`：`TYPE_WINDOW_STATE_CHANGED (32) | TYPE_WINDOW_CONTENT_CHANGED (2048)`
  - `flags`：`0x5B`（`DEFAULT | INCLUDE_NOT_IMPORTANT_VIEWS | REQUEST_FILTER_KEY_EVENTS | REPORT_VIEW_IDS | RETRIEVE_INTERACTIVE_WINDOWS`）
  - `notificationTimeout`：运行时覆写为 `50L`
  - **动态 `packageNames`**：按用户配置表动态设置；**全部关闭时填入占位数组 `["my.foo.app"]`** 以停止接收任何系统事件；锁屏启动时先填全量支持包名，待 `USER_PRESENT` 广播到达后刷新。
  - 初始化时加载 **Jieba 分词器**，并注册常驻前台通知栏（支持暂停/启动切换与「记一笔」）。

### 其他辅助通道
- **无 `NotificationListenerService`**。
- **其他入口**：URL Scheme（`yyjz://addbill`，限频 2 秒/次、100 次/天）、图片分享 OCR 导入（`OcrIn`）、本地 MCP 前台服务（`LocalMcpForegroundService`）、快捷磁贴、云端一句话 AI 记账（`ai/sentence-analyze`）。

---

## 2. 无障碍事件捕获与预处理

核心类：`kylec.me.bookkeeping.ui.auto.accessibility.service.AutoBillAccessibilityService`。

### 2.1 窗口归属校验与页面上下文状态机
1. **息屏与开关门禁**：拦截息屏状态及通知栏暂停状态；忽略 `com.android.systemui` 的 `2048` 事件（`L268`）。
2. **严格的 Root 归属校验**（`L169-L175, L282-L332`）：强制校验 `node.packageName == eventPackage && node.windowId == eventWindowId`。优先取 `getRootInActiveWindow()`，不匹配时回退 `event.getSource()`，仍不匹配则丢弃或触发重试。
3. **非页面容器过滤**（`L213-L218`）：识别 `android.*`、`androidx.*` 及支付宝 `com.alipay.mywebview.sdk.WebView`，避免局部控件刷新覆盖当前缓存的真实 Activity 类名；同时兼容微信部分 `2048` 事件 `className` 为空的情况。
4. **悬浮窗互斥**：若已弹出 tag 为 `"AUTO_BILL"` 或 `"AUTO_BILL_DND"` 的悬浮窗，直接跳过分析（`L516, L677`）。

### 2.2 节点树遍历与文本提取
证据：`MVvvWMVwNvVWWNMMW.java:7-22`、`vWvwVvNMM.java:86-106`、`oD0D0o000.java:130-142`
```kotlin
// 1. DFS 遍历所有节点（可选调用 node.refresh()）
// 2. 文本提取：优先 node.text，空则回退 node.contentDescription，正则剔除控制字符 \p{C}+
// 3. 相邻去重：连续相同文本只保留一条，封装为 ParsedContent(packageName, className, content)
```
- **完全不使用 `viewIdResourceName` 与 `boundsInScreen`**。

### 2.3 防抖合并、阶梯重试与 API 33 缓存清理
1. **同页 `2048` 合并队列**（`L667-L700`）：仅保留最新事件到 `queuedContentEvent` 延迟批处理；若当前 `analyzeJob` 正在执行，不取消旧任务而是记录 `hasPendingAnalyzeEvent`，结束后补跑。
2. **页面未就绪阶梯重试**（`vVvMMMwNVwNvVv.java:11`、`AutoBillAccessibilityService.java:596-610`）：
   - 当解析器返回 `awaitingPageContent = true` 时，按 **`[250ms, 750ms, 1500ms]`** 进行阶梯重试。
   - 重试时在 **Android 13+（API 33+）先调用 `clearCache()`** 再取 `getRootInActiveWindow()`，低版本则递归 `node.refresh()`，有效规避系统无障碍节点缓存过期问题。
3. **息屏重置**：收到 `ACTION_SCREEN_OFF` 取消全部协程并清空页面上下文及各 Analyzer 缓存。

---

## 3. 规则匹配引擎与数据结构

### 3.1 规则存储与支持范围
- **100% 客户端硬编码（Kotlin 子类）**，无 `assets`/`res/raw` 规则文件，无远端规则下发或脚本引擎。
- 在 `ui/auto/accessibility/DDOOo0DOOD0D00DOOO.java:24-26` 注册 **16 个 App** 的 `vWvwVvNMM` 子类：
  支付宝（1376 行）、微信（1207 行）、云闪付（728 行）、数字人民币、拼多多、京东、京东金融、抖音系 4 款（共享基类）、美团系 4 款（共享基类）、小米智能卡（`enableForUser=false`）。

### 3.2 核心数据结构
- **`ParsedContent`**（`IJJJLiijIilLj1jL1IjILli`）：`packageName`、`className`、`content: List<CharSequence>`。
- **`AutoBillLocalAnalyzeResult`**（`vVWVvNvVMMMWvMVM`）：`autoBillInfo`、`supportPage`、`awaitingPageContent`。
- **`AutoBillInfo`**（`MwMWvMWMWvWWNVNwM`）：`app`、`billType (0支出/1收入/2转账)`、`category`、`remarks: List<String>`、`date`、`money`、`discountOrFee`、`refund`、`asset1`、`asset2`、`location`、`ai`、`originalSource`、`originalMappingKeys`、`aiMappingKeys`、`preferCategoryKey`。

### 3.3 匹配引擎执行流程
所有 Analyzer 继承 `vWvwVvNMM`：**Activity 白名单 → 扁平文本转 `LinkedHashMap<文本, 索引>` → 关键词组合判型 → 锚点下标偏移提取**。

1. **页面白名单与噪声排除**：
   - 微信白名单涵盖 `LauncherUI`、`MMWebViewUI`、`AppBrandPluginUI`、`UIPageFragmentActivity`、`WxaLiteApp*UI`、`LuckyMoney*DetailUI`、`RemittanceDetailUI`、`PaylistAAUI`，甚至**直接硬编码了微信混淆弹窗类名** `com.tencent.mm.ui.widget.dialog.l3`、`r3`、`yj4.i3`（`vm1.java:27, 507, 623`）。
   - 排除误触：微信排除含 `"取餐码"` 或同时含 `"0"~"9"` 密码键盘的页面；美团排除 `"暂无待还"/"可取现金"/"付款设置"`。
2. **金额与优惠/手续费**：
   - 清洗 `￥/¥/,/金额/元` 后用正则 `^[-+]?((0|[1-9]\d*)(\.\d+)?|\.\d+)$` 提取；开启优惠记录时查找 `"订单金额"/"原价"/"优惠"/"手续费"` 用 `BigDecimal` 反推原价与优惠额。
3. **收支类型**：优先看金额正负号，其次看业务关键词（如支付宝 `"转账成功"/"蚂蚁财富-xxx-买入"` → 转账，`"亲情卡"` 强制改支出；微信 `"你已收款"` → 收入，`"发起提现申请"+"到账银行卡"` → 转账）。
4. **商户与备注优选**：
   - 商户取金额前 `i-1`（支付宝向前探 `i-1..i-4`）；详情备注按锚点词表取 `index + 1`；
   - 默认备注优选（`MwMWvMWMWvWWNVNwM.java:440-498`）：过滤噪声黑名单、含 `"单号"` 文本及末尾 >13 位数字的订单号后，取**最长候选串**。
5. **微信支付方式跨页缓存**：
   - 微信（`vm1.java:47, 352-364`）在前置收银台页用正则 `(?:付款方式|付款码|优先付款方式)[，,：:\s]*(?:已选择)?(.+?)[，,：:\s]*更改` 预捕获支付方式并缓存在成员变量 `DD000o0OOD0DO0`，跳转「支付成功」页时直接回填，兜底填 `"微信"`。

---

## 4. 后续记账流程与 AI 异步增强

### 4.1 悬浮窗确认（`TYPE_ACCESSIBILITY_OVERLAY`）
- **无全自动静默入账**，识别后统一弹出底部确认悬浮窗（`auto_add_bill_url_scheme_confirm_bottom_sheet`）。
- **低摩擦权限策略**：在无障碍服务上下文中优先使用 **`TYPE_ACCESSIBILITY_OVERLAY (2032)`**，否则降级 `TYPE_APPLICATION_OVERLAY (2038)`（`mnNNmNMMnnMnmnMnNnMm.java:1581-1592`）。
- 支持**免打扰模式**（`AUTO_BILL_DND`）和**暂存箱**（序列化后进 `AutoBillTempActivity` 集中入账）。

### 4.2 云端 AI 异步热更新（本地优先 + AI 补全）
证据：`wvwMNwMWNWVvNWMV.java:40-55`、`wWNVVwVMv.java`、`wWWwVNwVVVWNW.java`
1. 本地规则先秒弹悬浮窗，避免用户等待网络延迟；
2. 若开启 `AIMode`（需会员），后台协程将去噪并脱敏的页面文本（13 位以上单号脱敏为 `前4****后4`，超 1000 字放弃）连同当前账本的收支分类列表，POST 至 **`ai/bill-analyze/v2`**；
3. AI 返回结果后，若用户尚未手动编辑，直接热更新悬浮窗上的分类、账户与备注，并将角标从「本地」切换为「AI」。

### 4.3 四层去重机制
1. **2.5 秒快照去重**：同 `windowId` 同 `ParsedContent`；
2. **8 秒关窗冷却**：悬浮窗关闭后 8 秒内不重弹；
3. **20 秒跨 App 联动去重**：如美团系比对上一笔已识别账单，20 秒内不同 App 出现同类型同金额直接丢弃（防止支付宝/微信支付完跳回美团收银台重复弹框，`o0DDODDoO00.java:565-587`）；
4. **DB 级查重与「删旧重存」**：按 `AutoBillSource(type, money, date)` 异步查本地库，命中后标题变红提示「此账单已保存过」，并提供「删除原账单并重新保存」按钮。

### 4.4 `auto_map` 自学习与分类/资产映射
证据：`VWvWMwWWNNwMNwVVVwV.java`、`MwwwMWWNwvMMwwwM.java`、`WwwWVVvNMwvwvV.java`
- **闭环自学习**：每次点击保存，将原始/AI 映射键与最终选定的分类和资产写入 `auto_map` 表（支持云同步）。
- **分类匹配优先级**：`auto_map` 精确映射 → 去除 Emoji 与数字键帽符号后与分类名精确比对 → **Jieba 分词 (`SegMode.SEARCH`)** 匹配 → **三餐时段自适应修正**（`[5,11)` 早 / `[11,16)` 午 / 其余 晚）→ 回退本地原始结果映射 → 默认分类。
- **资产匹配优先级**：`auto_map` 精确映射 → 默认资产。

---

## 5. 架构评析

- **亮点**：
  - 「本地秒弹 + 云端 AI 异步热更新」是极佳的体验折中，把 LLM 延迟完全隐藏在用户的确认间隙里；
  - `TYPE_ACCESSIBILITY_OVERLAY`、API 33 `clearCache()` 阶梯重试、20 秒跨 App 联动去重、DB 查重「删旧重存」都是极务实的工程细节。
- **缺陷与脆弱点**：
  - **硬编码混淆类名**：微信 Analyzer 直接写死 `com.tencent.mm.ui.widget.dialog.l3`、`r3`、`yj4.i3`，微信任意版本重映射混淆字典即失效；
  - **规则零热更新 + 巨型过程式函数**：仅微信与支付宝两类就超 2500 行，支付宝主解析单方法 2645 指令单元，悬浮窗主函数串联 25 个闭包状态变量，维护成本极高；
  - **拍平树结构导致魔法偏移膨胀**：丢失父子层级与坐标后只能靠 `i-1 / i+1 / i+2` 和不断膨胀的噪声黑名单打补丁；
  - **微信收银台缓存竞态**：取消支付后若紧接着发生免密/扫码支付，旧付款方式缓存可能串台。
