---
title: 一木记账（6.7.4）无障碍自动记账技术分析
description: 基于反编译源码分析一木记账 6.7.4 的无障碍事件捕获、硬编码规则提取、本地词库分类、8 级资产匹配与无感入账实现。
tags: [一木记账, 无障碍, 自动记账, 规则匹配]
---

# 一木记账（6.7.4）无障碍自动记账技术分析

> 本文所有结论均来自 `一木记账_6.7.4.apk` 的 `jadx` 反编译源码与资源文件直接取证，推断部分均已显式标注。

## 1. 基础信息与无障碍声明

- **包名**：`com.wangc.bill`（`resources/AndroidManifest.xml:2-12`）
- **版本**：`versionName="6.7.4"`、`versionCode="482"`
- **SDK**：`minSdkVersion="26"`、`targetSdkVersion="36"`、`compileSdkVersion="36"`
- **加固与混淆**：无加固壳；中低度 ProGuard 混淆，四大组件、LitePal 实体类及业务包结构保留完整。

### 无障碍服务声明与动态包名覆写
- **服务类名**（`AndroidManifest.xml:1881-1896`）：
  `com.google.android.accessibility.selecttospeak.SelectToSpeakService`（伪装为 Google 官方「随选朗读」服务；*推断*：用于规避国产 ROM 杀后台或银行/支付 App 对第三方无障碍黑名单的检测）。
- **显示名**：`android:label="@string/accessibility_service_label"` → `"自动记账（一木记账）"`（`res/values/strings.xml:31`）。
- **关键属性**：`persistent="true"`、`stopWithTask="false"`、`isAccessibilityTool="true"`、`permission="android.permission.BIND_ACCESSIBILITY_SERVICE"`。
- **静态 XML 配置**（`res/xml/accessibility_service_config.xml:1-12`）：
  - `accessibilityEventTypes`：`typeWindowContentChanged|typeWindowStateChanged`
  - `notificationTimeout`：`10`
  - `accessibilityFlags`：`flagRetrieveInteractiveWindows|flagRequestEnhancedWebAccessibility|flagIncludeNotImportantViews|flagDefault`
  - `packageNames`：仅写 4 个默认包（`com.tencent.mm, com.eg.android.AlipayGphone, com.unionpay, com.xunmeng.pinduoduo`）。
- **运行时动态覆写**：在 `SelectToSpeakService.onServiceConnected()`（`SelectToSpeakService.java:1276-1295`）中查询本地 LitePal 数据库 `AutoApp` 表中 `enable = 1` 的记录（`com.wangc.bill.database.action.p.e()`），重写 `serviceInfo.packageNames` 并调用 `setServiceInfo()`。预置支持 **23 个 App**（`database/action/p.java:22`）：支付宝、微信、云闪付、京东金融/商城、拼多多、美团/大众点评/外卖、阿里巴巴、闲鱼、盒马、饿了么、华为钱包、建行生活、快手/极速版、抖音系 5 款、淘宝（抖音系与淘宝标注「官方限制，无法完整使用」）。

### 其他辅助通道
- **无 `NotificationListenerService`**，也无短信广播监听。
- **截屏监听 + 云端 AI 识图（VIP）**：`SelectToSpeakService.G()` 注册 `ContentObserver` 监听 `MediaStore.Images.Media.EXTERNAL_CONTENT_URI`（`SelectToSpeakService.java:194-207, 777-786, 981-1007`），匹配路径含 `/screenshot_` 或 `/screenshots/s` 后弹 `ScreenshotAddView` → Luban 压缩 → 上传云存储 → 调用 `HttpManager.recognizeImage(url)` → 构造 `BillInfo` 汇入统一记账入口 `SelectToSpeakService.m()`。
- **URL Scheme**：`com.wangc.bill.activity.SchemeAddActivity`（`yimu://api/addbill`）。
- **本地 MCP Server**：`com.wangc.bill.mcp.McpServerService`（前台服务 `specialUse`）。

---

## 2. 无障碍事件捕获与预处理

### 2.1 线程池背压模型
入口：`SelectToSpeakService.onAccessibilityEvent()`（`SelectToSpeakService.java:1181-1216`）：
1. 检查总开关 `f18203y`（通知栏可暂停/恢复），首次收到事件将通知栏状态从「待确认」切为「运行中」。
2. 仅提取 `packageName` 与 `className`，**不直接访问 `event.getSource()`**，投递给 `s3.j(...)` 异步执行 `B(packageName, className)`。
3. **核心限流队列**（`com.wangc.bill.utils.s3.java:118, 128-133`）：
   ```java
   new ThreadPoolExecutor(
       1, 1, 0L, TimeUnit.MILLISECONDS,
       new LinkedBlockingQueue<>(10),
       new ThreadPoolExecutor.DiscardOldestPolicy()
   )
   ```
   单线程串行确保单例解析器无并发竞争，有界队列 + `DiscardOldestPolicy` 直接丢弃积压的旧刷新事件。

### 2.2 节点树遍历策略
分发函数 `SelectToSpeakService.B()`（`SelectToSpeakService.java:456-717`）调用 `getRootInActiveWindow()`，按 23 个包名 `switch` 路由至 `com.wangc.bill.auto.action.*` 下的 16 个单例解析器（微信 `q`、支付宝 `b`、云闪付 `p`、京东 `i`、拼多多 `l`、美团系 `k`、抖音 `o`、抖省省 `n`、淘宝 `m` 等）。

通用提取基类 `com.wangc.bill.auto.action.c.b()`（`action/c.java:39-69, 211-237`）：
```java
// 仅收集叶子节点文本，带三重硬熔断
if (node == null || list.size() >= 100 || depth > 30 || visitedCount > maxVisitCount) return;
for (int i = 0; i < node.getChildCount(); i++) {
    AccessibilityNodeInfo child = node.getChild(i);
    if (child.getChildCount() <= 0) { // 仅叶子节点
        if (!TextUtils.isEmpty(child.getText())) list.add(child.getText().toString());
        else if (includeContentDesc && !TextUtils.isEmpty(child.getContentDescription()))
            list.add(child.getContentDescription().toString());
    } else if (child != node) {
        b(child, list, depth + 1, ...);
    }
}
```
- **零 `viewId` 依赖**：整个 `auto.action` 包未调用过 `findAccessibilityNodeInfosByViewId` 或 `getViewIdResourceName`。
- **保活微窗**：`OppoFloatTempLayout`（`auto/k3.java:62-102`）在屏幕右侧挂载 `2dp × 5dp` 的 `TYPE_APPLICATION_OVERLAY` 透明悬浮窗，用于 OPPO/ColorOS 等系统保活。

### 2.3 状态机、跨页缓存与防抖去重
- **页面状态机**：各解析器继承 `c`，维护状态码 `f49902a`（如微信 `1=实时支付/收款/红包, 3=账单详情, 4=群收款, 10=充值提现零钱通, 11=转账详情`；支付宝 `2=支付结果, 6=账单详情, 7=收款, 9=提现充值余额宝, 10=信用卡还款`），回到主界面或弹窗关闭回调时清空状态。
- **跨页预缓存**：
  - 微信（`action/q.java`）在收银台确认页提前缓存付款方式（`f50001i`）与时间戳（`f50006n`），跳到「支付成功」页时合并输出；
  - 淘宝/拼多多/快手等在下单页预缓存商品名、金额与付款方式，等「支付成功/购买成功」出现时触发。
- **全局内存防抖**（`SelectToSpeakService.m()`，`SelectToSpeakService.java:955-977`）：
  1. 金额合法性正则校验 `q3.L(number)`；
  2. 全局节流：距上次触发必须 `> 1000ms`；
  3. 指纹去重：`BillInfo.getAutoRepeatString()` 生成 `"BillInfo{number='<金额>', time=<timestamp>}"`（`BillInfo.java:64-69`），10 秒内同指纹丢弃。

---

## 3. 规则匹配引擎与数据结构

一木记账将识别拆分为**解耦的两层**：第一层为纯硬编码页面解析，第二层为本地数据库 + 词典 + 相似度映射引擎。

### 3.1 第一层：页面解析与字段提取（100% 硬编码）
- **存储形式**：完全硬编码在 `com.wangc.bill.auto.action.*` 的 18 个 Java 类中（其中支付宝 `b.java` 1307 行、微信 `q.java` 1074 行），无本地 JSON/正则文件，无远端规则下发。
- **页面判定**：Activity `className` 白名单 + 叶子文本 `HashSet<String>` 的正/反向关键字组合过滤（如微信支付成功页要求含 `支付成功/付款成功` 且不含 `当前状态/查看账单详情/常见问题/交易单号`）。
- **字段提取**：遍历叶子文本 `List<String>`，基于中文锚点词做相对索引偏移（`i+1` / `i+2` / `i-1`）：
  - **金额**：清洗 `¥/￥/,/元/+/-`，若符号与数字分列相邻节点则取 `list.get(i+1)`；
  - **收支/转账**：`+`/`收入¥`/`已收款`/`的红包` → 收入；`充值成功`/`零钱提现`/`转入零钱通`/`信用卡还款` → 转账；
  - **商户/备注**：锚点 `收款方`/`商品`/`商品名称`/`商户简称`/`付款备注` 的 `i+1`，或「支付成功」后一项、金额前一项；
  - **账户**：锚点 `付款方式`/`支付方式`/`支付工具`/`充值方式`/`到账银行卡` 相邻项，或跨页缓存（跳过 `"更改"` 按钮，`"零钱"` 归一化为 `"微信钱包"`）；
  - **优惠/手续费/时间**：锚点 `优惠`、`服务费`、`支付时间`/`交易时间` 等（多套 `SimpleDateFormat` 依次解析）。
- **中间数据结构**：`com.wangc.bill.http.entity.BillInfo`（`BillInfo.java:11-50`，Parcelable，26 个字段：`number`, `income`, `transfer`, `origin`, `shopName`, `remark`, `asset`, `assetGuessed`, `fromAsset`, `toAsset`, `discount`, `serviceCharge`, `time`, `parentCategoryId`, `childCategoryId`, `bookId`, `tagList` 等）。

### 3.2 第二层：商户 / 分类 / 资产映射引擎
在 `AutoAddLayout.q0()`（`auto/AutoAddLayout.java:1860-2030`）中执行：

1. **商户精确自学习规则 `AutoParameter`**（`database/entity/AutoParameter.java`、`database/action/r.java`）：
   - 按 `userId + remark(shopName)` 精确查询本地 LitePal 库（支持云同步），命中直接带出账本、一二级分类、账户、报销、标签、是否计入预算/收支及最近 3 条历史备注（`"SPLIT"` 拼接）。
   - 每次用户手动保存弹窗，`AutoAddLayout.S()`（`635-704`）自动回写学习。
2. **本地离线智能分类引擎**（`recognize/g.java` + `recognize/j.java` [126KB 词库] + `recognize/o.java` [90KB 打分器]）：
   - 未命中商户规则或收支方向冲突时触发，结合内置词库与用户自定义 `AiType` 关键词进行本地推理。
   - **餐饮时段细分**（`AutoAddLayout.f0()`，`1445-1473`）：命中泛餐饮分类时，按小时细分为 `早餐(04-10点)` / `午餐(10-15点)` / `晚餐(其余)`。
3. **8 级资产账户匹配引擎**（`manager/r2.java:736-964, 1460-1482, 1972-1984`、`AutoAddLayout.java:1913-2018`）：
   1. **记忆表 `AutoAssetMap`**（`database/action/q.java`）：用户手动改选账户时自动写入；内置**防污染守卫**（`recognize.c.E`），禁止将「零钱/余额」类关键词绑定到银行卡；
   2. **高置信度轮 `R0()`**（先当前账本，后全部账本）：4 位卡尾号精确匹配 `Q0()` → 43KB 银行/钱包词典别名匹配 `W0()` → 字符频次**余弦相似度** `q3.C() ≥ 0.79`；
   3. **低阈值兜底轮 `T0()`**：余弦相似度 `≥ 0.49`；
   4. **兜底链与防串台**：商家规则/自动记账默认账户 → `origin + asset` 模糊匹配(0.49) → 默认账户/上次账户 → **跨 App 冲突清空**（支付宝来源清掉含「微信」的账户，微信来源清掉含「支付宝/余额宝」的账户）→ `origin` 模糊匹配 → 当前账本最后一笔账单账户。

---

## 4. 后续记账流程

由 `SelectToSpeakService.y()`（`SelectToSpeakService.java:1158-1173`）在主线程分流：

1. **无感快捷入账模式**（`islandQuickAdd` 开启 + 有悬浮窗权限 + 非转账）：
   - 实例化未挂载的 `AutoAddLayout` 执行规则映射与 **DB 查重**（`database/action/z.java:2817-2832`：`time ∈ [t-60s, t+60s]` 且 `|cost - amount| ≤ 0.0001` 且同收支方向）。
   - 未重复：直接写库（`billType = 5`），在屏幕顶部弹出 3 秒自动消失的横幅（`layout_auto_bill_banner`，`auto/b2.java:186-260`），提供「撤销」直接删库、点击横幅进入编辑模式。
   - 疑似重复：若 5 秒内命中同一 `billId` 则静默吞掉，否则降级弹完整确认窗。
2. **悬浮窗确认模式**（默认 / 转账 / 疑似重复）：
   - 通过 `t2`（全屏 `TYPE_APPLICATION_OVERLAY`）展示 `AutoAddLayout` 或精简版 `FirstAddLayout`。
   - 支持 **5 秒倒计时自动保存**（命中 DB 重复时自动中止倒计时，手动保存弹 `RepeatTipPopupManager` 二次确认）。
   - 非 VIP 累计限制 20 次自动记账；另含反盗版校验（满足条件后调用 `disableSelf()` 自毁无障碍，`AutoAddLayout.java:2020-2026`）。

---

## 5. 架构评析

- **亮点**：
  - `1 线程 + 10 队列 + DiscardOldestPolicy` 极其简洁地解决了无障碍事件风暴与状态并发问题；
  - 彻底放弃 `viewIdResourceName`，规避了目标 App 发版混淆导致的规则雪崩；
  - 后半段本地映射闭环极强（商户记忆 + 账户记忆防污染 + 尾号/词典/余弦相似度 + 跨 App 防串台 + 离线词库分类）。
- **缺陷与脆弱点**：
  - **规则 100% 硬编码，无热更新能力**，大量 `list.get(i+1)` / `list.get(i-2)` 偏移极易被目标 App 插入的营销文案破坏；
  - **God Object 视图耦合**：`AutoAddLayout.java` 高达 2987 行，把规则引擎、DB 查重和写库塞进 `LinearLayout`，导致无感后台入账都要在内存里 `new AutoAddLayout()`；
  - **硬截断隐患**：`c.java` 限制最多 100 条叶子文本、30 层深度，在复杂电商/小程序页面存在提前截断漏记的风险；
  - **跨页缓存缺 TTL**：解析器单例的 `f50001i` 等字段若用户直接按 Home 退出而非回主页，存在残留污染下一笔账单的风险。
