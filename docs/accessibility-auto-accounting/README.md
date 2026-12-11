---
title: 主流记账 App 无障碍自动记账与规则匹配方案调研
description: 对一木记账（6.7.4）、轻记账/一羽记账（8.8.5）、钱迹（4.7.0b2）、小星记账（4.0.8）四款 Android 应用的无障碍自动记账核心逻辑与规则匹配方案的反编译对比分析。
tags: [无障碍, 自动记账, 规则引擎, 竞品调研]
---

# 主流记账 App 无障碍自动记账与规则匹配方案调研

> 基于本调研的引擎设计见 [无障碍页面规则引擎设计](../rule-engine-design.md)。

本文基于对四款主流 Android 记账软件 APK 的反编译（`jadx`；小星记账经 `frida-dexdump` 运行期脱壳），系统提取其基于 `AccessibilityService`（无障碍服务）实现自动记账的完整链路与规则匹配架构，并给出横向对比与工程启示。

> **分析范围与边界声明**：
> - **一木记账 (`6.7.4`)**、**轻记账 / 一羽记账 (`8.8.5`)**、**钱迹 (`4.7.0b2`)** 均未加壳，DEX 代码已完整反编译，所有结论均有源码类名、方法与行号直接佐证。
> - **小星记账 (`4.0.8`)** 采用百度加固壳，已通过 **frida-dexdump 在 root 模拟器上运行期脱壳**（dump 出 82 个解密 dex），业务源码完整可见；`assets/s` 短信规则库另经 AES/CBC 离线解密验证（921 条规则）。

## 文档导航

- [一木记账（6.7.4）深度分析](./yimu.md)
- [轻记账 / 一羽记账（8.8.5）深度分析](./lightbookkeeping.md)
- [钱迹（4.7.0b2）深度分析](./qianji.md)
- [小星记账（4.0.8）脱壳深度分析](./xiaoxing.md)
- [规则采集细节——各字段识别的代码级对比](./rule-extraction.md)
- [小星短信规则库明文（921 条，AES 解密产物）](./assets-s-decrypted.json)

---

## 一、四款应用核心架构横向对比

| 维度 | 一木记账 (`com.wangc.bill` 6.7.4) | 轻记账 / 一羽记账 (`kylec.me.lightbookkeeping` 8.8.5) | 钱迹 (`com.mutangtech.qianji` 4.7.0b2) | 小星记账 (`com.cxincx.xxjz` 4.0.8) |
| --- | --- | --- | --- | --- |
| **加固与混淆** | 无壳；中低度 ProGuard | 无壳；R8 视觉混淆 (`D/O/0/o`, `M/N/V/W`) | 无壳；标准 R8 短名混淆 | **百度加固**，已 frida-dexdump 脱壳还原全部源码 |
| **无障碍服务类名** | `com.google.android.accessibility.selecttospeak.SelectToSpeakService` | `com.google.android.accessibility.selecttospeak.SelectToSpeakService` | `com.google.android.accessibility.selecttospeak.SelectToSpeakService` | `com.google.android.accessibility.selecttospeak.SelectToSpeakService` |
| **订阅事件类型** | `WINDOW_CONTENT_CHANGED \| WINDOW_STATE_CHANGED` | `WINDOW_CONTENT_CHANGED \| WINDOW_STATE_CHANGED` | `WINDOW_CONTENT_CHANGED \| WINDOW_STATE_CHANGED` | `WINDOW_CONTENT_CHANGED \| WINDOW_STATE_CHANGED` |
| **包名过滤方式** | XML 4 个基础包，运行时按 DB 动态覆写（23 个 App） | 运行时动态覆写（16 个 App；全关时填 `my.foo.app`） | XML 声明 12 个，代码注册 9 个 | XML 不写死，运行时动态过滤（支持自定义微信分身包名） |
| **NotificationListener** | 无 | 无 | 无 | 无 |
| **其他辅助通道** | 截屏监听 + 云端 AI 识图、URL Scheme、本地 MCP | URL Scheme、图片分享 OCR、本地 MCP、一句话 AI | ML Kit 离线 OCR + 云端解析、URL Scheme、无障碍截图（仅作凭证） | 短信广播 + 剪贴板短信、URL Scheme |
| **并发与防抖机制** | 单线程线程池（队列 10 + `DiscardOldestPolicy`） | 同页 `2048` 合并 + 分析中 pending 补跑 + `[250, 750, 1500]ms` 阶梯重试 | 单线程 + 差异化延迟（**支付宝 160ms fast / 450ms fallback 双通道**、微信 150ms、其他 300ms） | 单线程 + **按事件类型合并最新帧**（SparseArray）+ 差异化延迟（支付宝 300ms / 抖音 500ms / 其他 120ms） |
| **节点树提取策略** | DFS **仅取叶子节点**（硬截断：≤100 文本、深度 ≤30） | DFS 展平全节点文本 + 相邻去重 | DFS 展平 + `windowId` 隔离 + 空白节点剪枝 | DFS 仅叶子节点（text→contentDescription 回退；≤200 文本、云闪付 2000、访问 ≤2000 熔断） |
| **是否依赖 `viewId`** | **完全不用**（纯文本锚点） | **完全不用**（纯文本锚点） | **极少使用**（主文本锚点 + 个别关键 ViewID） | **完全不用**（纯文本锚点） |
| **页面解析规则存储** | **100% 客户端硬编码**（18 个 Java 单例类） | **100% 客户端硬编码**（16 个 Kotlin Analyzer） | **100% 客户端硬编码**（60 个声明式 DSL 解析器） | 无障碍侧硬编码（`a4` 包，巨类 33,305 行）；**短信规则数据化**（`assets/s` AES/CBC 加密 921 条 + 云端热更） |
| **跨页状态缓存** | 微信收银台预缓存付款方式；电商下单页预缓存商品 | 微信收银台正则预缓存付款方式 | 微信/云闪付维护 `isInMainUI` 主页屏蔽状态 | 微信零钱通、支付宝「交易方式」、**淘宝确认页整页暂存**三处缓存 |
| **本地分类映射** | 商户记忆表 + 内置大词库打分器 + 三餐时段细分 | `auto_map` 自学习 + Emoji 清洗 + **Jieba 分词** + 三餐时段细分 | **本地不做分类匹配**（交由云端 AI 或手动选择） | 商户历史记忆自动填充（离线文档证实） |
| **本地资产映射** | 8 级匹配：记忆表(防污染) → 4位尾号 → 词典 → 余弦相似度(0.79/0.49) → 跨App防串台 | `auto_map` 自学习 → 默认资产 | 6 级 Matcher：精确 → 4~6位尾号 → 银行简称+LCS+2-gram Jaccard → 场景 → 默认 | 商户记忆 + 默认账户回落（离线文档证实） |
| **云端 AI 参与方式** | 仅截屏识图通道走云端 AI | **本地先秒弹 + 云端 AI 异步热更新**（脱敏文本 POST `ai/bill-analyze/v2`） | **本地提取字段 + 云端 AI 填分类/资产/备注**（脱敏+SHA256缓存 POST `emmav2/a11y2billv2`） | **无 AI 通道**（四家唯一）；独有银行短信 AI 前规则引擎 |
| **多级去重机制** | 1s 节流 + 10s 指纹 + DB ±60s 同金额同方向 | 2.5s 快照 + 8s 关窗冷却 + 20s 跨App去重 + DB 查重（支持删旧重存） | 10s 无时间同金额 + 120s LRU(20) 指纹 + DB ±60s（3 模式可配） | **整页文本指纹**公共前缀相似度 ≥0.5 + DB ±1 分钟同金额（含手续费双值比对） |
| **入账交互与浮窗类型** | 支持无感直接入账(3s横幅可撤) / 5s倒计时 / 弹窗；`TYPE_APPLICATION_OVERLAY` + `2dp×5dp` 保活窗 | 仅弹窗确认/暂存箱；优先 **`TYPE_ACCESSIBILITY_OVERLAY (2032)`** | 仅弹窗确认；`TYPE_APPLICATION_OVERLAY` + `1×1` `TYPE_ACCESSIBILITY_OVERLAY` 保活窗 | 悬浮窗确认/草稿箱；`SYSTEM_ALERT_WINDOW` |

---

## 二、交付要点速查

### 2.1 采集哪些 APP

#### 一木记账 `com.wangc.bill` 6.7.4 — 预置 23 个 App（`database/action/p.java:22`，运行时按 DB `enable=1` 动态覆写 `packageNames`）

| 包名 | App | 采集范围（App 内置描述） |
| --- | --- | --- |
| `com.eg.android.AlipayGphone` | 支付宝 | 扫码付款、转账、红包、提现、账单详情 |
| `com.tencent.mm` | 微信 | 扫码付款、转账、红包、提现、账单详情 |
| `com.unionpay` | 云闪付 | 扫码付款、转账、账单详情 |
| `com.jd.jrapp` | 京东金融 | 扫码付款、我的账单-账单详情 |
| `com.jingdong.app.mall` | 京东商城 | 购物、我的钱包-账单详情 |
| `com.xunmeng.pinduoduo` | 拼多多 | 购物 |
| `com.sankuai.meituan` | 美团 | 团购、点外卖 |
| `com.dianping.v1` | 大众点评 | 团购、点外卖 |
| `com.sankuai.meituan.takeoutnew` | 美团外卖 | 点外卖 |
| `com.alibaba.wireless` | 阿里巴巴 | 购物 |
| `com.taobao.idlefish` | 闲鱼 | 购物 |
| `com.wudaokou.hippo` | 盒马 | 付款码付款 |
| `me.ele` | 饿了么 | 点外卖 |
| `com.huawei.wallet` | 华为钱包 | 付款、账单详情 |
| `com.ccb.longjiLife` | 建行生活 | 付款、钱包-支付记录 |
| `com.smile.gifmaker` | 快手 | 直播购物 |
| `com.kuaishou.nebula` | 快手极速版 | 直播购物 |
| `com.ss.android.ugc.lifeservices` | 抖省省 | 团购 |
| `com.ss.android.ugc.aweme` | 抖音 | 直播购物（官方限制，无法完整使用） |
| `com.ss.android.ugc.livelite` | 抖音商城 | 购物（官方限制，无法完整使用） |
| `com.ss.android.ugc.aweme.lite` | 抖音极速版 | 直播购物（官方限制，无法完整使用） |
| `com.ss.android.yumme.video` | 抖音精选 | 直播购物（官方限制，无法完整使用） |
| `com.taobao.taobao` | 淘宝 | 购物（官方限制，无法完整使用） |

#### 轻记账 / 一羽记账 `kylec.me.lightbookkeeping` 8.8.5 — 注册 16 个 App（`DDOOo0DOOD0D00DOOO.java`；全部关闭时填占位 `my.foo.app` 停收事件）

| 包名 | App | 采集范围 |
| --- | --- | --- |
| `com.eg.android.AlipayGphone` | 支付宝 | 支付成功、账单明细、余额宝/余额明细、联系人转账/红包、信用卡还款 |
| `com.tencent.mm` | 微信 | 支付成功、「账单」明细（暂不支持零钱/零钱通明细）、联系人转账/红包、还款/提现/转账 |
| `com.unionpay` | 云闪付 | 支付/转账成功、账单明细、交易明细 |
| `cn.gov.pbc.dcep` | 数字人民币 | 钱包交易记录明细、存银行、充钱包 |
| `com.xunmeng.pinduoduo` | 拼多多 | 多多钱包交易记录、订单界面「查看更多订单和优惠信息」 |
| `com.jingdong.app.mall` | 京东 | 支付成功、钱包账单收支明细 |
| `com.jd.jrapp` | 京东金融 | 钱包账单收支明细 |
| `com.ss.android.ugc.aweme` | 抖音 | 我的钱包账单明细、商城支付、月付还款 |
| `com.ss.android.ugc.livelite` | 抖音商城 | 同上 |
| `com.ss.android.ugc.live` | 抖音火山版 | 同上 |
| `com.ss.android.ugc.aweme.lite` | 抖音极速版 | 同上 |
| `com.sankuai.meituan` | 美团 | 钱包账单收支明细、美团支付 |
| `com.sankuai.youxuan` | 美团优选 | 同上 |
| `com.sankuai.meituan.takeoutnew` | 美团外卖 | 同上 |
| `com.dianping.v1` | 大众点评 | 同上 |
| `com.miui.tsmclient` | 小米智能卡 | 「即将上线」（`enableForUser=false`，默认不启用） |

#### 钱迹 `com.mutangtech.qianji` 4.7.0b2 — 代码注册 9 个 App（`r9/b.java`），XML 声明 12 个（数字人民币、淘宝、饿了么未接线）

代码实际注册：支付宝 `com.eg.android.AlipayGphone`、微信 `com.tencent.mm`、云闪付 `com.unionpay`、拼多多 `com.xunmeng.pinduoduo`、京东 `com.jingdong.app.mall`、美团 `com.sankuai.meituan`、美团外卖 `com.sankuai.meituan.takeoutnew`、抖音 `com.ss.android.ugc.aweme`、网商银行 `com.mybank.android.phone`。

#### 小星记账 `com.cxincx.xxjz` 4.0.8 — 运行时动态过滤（百度加固，业务 DEX 加密）

- XML 不写死 `packageNames`，运行时按用户配置动态过滤，**支持用户自定义微信分身包名**。
- 内置离线文档（`assets/support/auto/`）证实支持范围：支付宝、微信（含分身与商家助手）、云闪付、美团系（含外卖/优选/大众点评）、京东系（含金融/外卖）、淘宝/天猫、抖音系（含极速版/火山版/商城/抖省省）、拼多多、数字人民币、网商银行及**银行短信**（不支持银行 App / 手机钱包，仅简体中文界面）。

### 2.2 采集规则如何编写

四家均为 **100% 客户端硬编码**（无 JSON/JS 规则热更新），共同管线为四步：

```
① 包名门禁 → ② 页面判定 → ③ 字段提取 → ④ 映射与入账
```

1. **包名门禁**：`accessibility_service_config.xml` 声明基础 `packageNames`，服务启动时按本地 DB / 用户配置动态 `setServiceInfo()` 覆写（一木、轻记账、小星），只收目标 App 的 `WINDOW_CONTENT_CHANGED | WINDOW_STATE_CHANGED` 事件。
2. **页面判定**：`Activity className 白名单` + 文本关键词组合。正向条件（如含「支付成功」）AND 反向排除（如不含「查看账单详情/常见问题/交易单号」、排除密码键盘、排除「取餐码」）。钱迹进一步把判定写成声明式规则 DSL（`TextMatcher` 六种匹配模式 + `ForbiddenAnyMatcher` 排除 + `OrMatcher`），按有序 `List` 短路匹配返回 `pageType`。
3. **字段提取**：DFS 把节点树拍平为一维文本列表（`text` 空回退 `contentDescription`），再以中文锚点词定位下标做相对偏移：
   - **一木**：`HashSet<String>` 关键字过滤 + `list.get(i+1)` / `list.get(i-1)` 锚点取值，18 个 Java 单例解析器；
   - **轻记账**：文本列表转 `LinkedHashMap<文本, 索引>` 后按锚点词查索引取值，16 个 Kotlin Analyzer；
   - **钱迹**：声明式提取规则 `ContentExtractRule(trigger: Matcher, target, extractor)`，靶点定位支持 `Current(i) / Next(i+1) / Previous(i-1) / NextMatch(matcher, maxSteps)` 等 8 种模式，60 个解析器。
4. **映射与入账**：先查**商户记忆表**（用户手动保存后回写自学习，一木 `AutoParameter`、轻记账 `auto_map`）；未命中则本地分类引擎（一木 126KB 词库打分器 / 轻记账 Jieba 分词 + 三餐时段修正）；资产走相似度匹配（一木尾号+词典+余弦相似度 0.79/0.49，钱迹 6 级 Matcher）；钱迹与轻记账另加**云端 AI 异步补全**分类。

### 2.3 采集哪些页面

**钱迹最完整**——60 个声明式页面规则（`f9/d.java` 注册），按 App 分组：

| App | pageType（页面） |
| --- | --- |
| 微信（12） | 支付成功 `WeChatPaySuccess`、账单详情 `WeChatBillDetail`、转账详情 `WeChatTransferDetail`（含 Waiting 待确认态）、收款详情 `WeChatTransferInDetail`、个人红包发送/接收（含第二种收款样式）、群红包详情 `WechatGroupRedPacketDetail`、提现成功 `WechatWithdrawSuccess`、提现详情 `WechatWithdrawDetail`、充值详情 `WechatChargeDetail` |
| 支付宝（16） | 支付成功 `AlipayPaySuccess`、账单详情 `AlipayBillDetail`、转账 `AlipayTransfer`（转出/转入）、收款码收款详情 `AlipayQRCodeReceiveDetail`、发红包 `AlipaySendRedPacket`、充值 `AlipayCharge`（含详情）、提现 `AlipayWithdraw`（含详情）、信用卡还款、余额宝收益/转出（成功+详情）/转入（成功+详情） |
| 云闪付（5） | 支付成功 `UnionpayPaySuccess`、账单详情 `UnionpayBillDetail`、转账成功/详情、消息订单详情 |
| 拼多多（3） | 订单详情 `PddOrderDetail`、先用后付弹窗 `PddPayFirstDialog`、多多钱包账单详情 `PddWalletBillDetail` |
| 京东（6） | 订单详情（App + Web）、支付成功、钱包账单详情（新旧两版）、爱回收订单详情 |
| 美团（10） | 支付成功、钱包账单详情、订单详情、券码详情（含核销成功态）、团购详情、电影详情、外卖配送详情、跑腿详情、充电订单详情、骑行订单详情 |
| 美团外卖（1） | 外卖订单详情 `MeiTuanWMOrderDetail`（另有 `MeiTuanWMPaySuccess` / `MeiTuanWMPinHaoFan` pageType 未接线） |
| 抖音（4） | 支付成功 `DouyingPaySuccess`、转账待确认/已收款、钱包账单详情 |
| 网商银行（1） | 账单详情 `MYBankBillDetail` |
| 淘宝（2，死代码） | 话费充值订单、订单成功页——解析器已写但未注册入口 |

**一木记账**以微信/支付宝解析器为主，按 Activity 白名单 + 状态机采集：微信覆盖扫码收银台（`MspContainerActivity` 类比的 `BaseScanUI`）、转账/收款（`RemittanceUI/RemittanceBusiUI/RemittanceDetailUI`）、红包（`LuckyMoneyPrepare/Detail/NewDetail/NotHookReceive`）、AA 收款（`PaylistAAUI`）、钱包品牌页与付款码离线收款（`WalletBrandUI/WalletOfflineCoinPurseUI`）、账单详情（`WalletOrderInfoNewUI`）、小程序（`AppBrandPluginUI/WxaLiteApp*`）；支付宝覆盖收银台、支付结果、账单详情、收款、提现/充值/余额宝、信用卡还款；京东覆盖商详/购物车/收银台/支付完成；美团系覆盖团单/酒店/电影选座/MRN 容器；淘宝覆盖商详/SKU/下单/搜索。

**轻记账**微信覆盖支付成功页、账单明细、转账/红包、提现/还款；支付宝覆盖支付成功、账单明细、余额宝/余额明细、转账/红包、信用卡还款；其余按各自「钱包账单明细 + 支付成功」两态为主（见 2.1 采集范围列）。

**小星记账**（加固不可见）：离线文档证实为「支付成功页识别 + 同商户记忆 + 银行短信解析」，去重规则为「金额相同 + 1 分钟内」。

---

## 三、行业级共性发现

### 1. 四家 100% 采用了同一套「类名伪装」手法
四款应用无一例外地将自己的无障碍服务声明为：
```xml
android:name="com.google.android.accessibility.selecttospeak.SelectToSpeakService"
android:isAccessibilityTool="true"
```
这是国内无障碍自动记账生态中对抗银行 App 风控弹窗、部分国产 ROM 杀后台的通用工程潜规则（伪装为 Google 官方「随选朗读」服务）。同时，三家未加固应用（以及小星）全部放弃了 `NotificationListenerService`，说明在当前主流商业记账软件中，**无障碍读屏已完全取代通知栏监听成为主力采集通道**。

### 2. 「无障碍页面解析」三家全员硬编码，无一使用远程脚本/JSON 规则引擎
令人意外的是，一木、轻记账、钱迹三款成熟商业软件，在第一层「从无障碍节点树提取账单原始字段」上**全部选择了客户端硬编码**，而非下发 JSON/正则/JS 规则脚本：
- **一木记账**：18 个过程式 Java 单例类 + 叶子文本列表 + `i+1 / i-1` 偏移。
- **轻记账 / 一羽记账**：16 个 Kotlin Analyzer + `LinkedHashMap<文本, 索引>` + 锚点偏移。
- **钱迹**：工程抽象最好，做了「阶段一页面匹配 DSL (`q9.*`) + 阶段二声明式提取规则 (`f9.b`)」，但 60 个页面规则依然全部写死在 Kotlin 源码里。

共同原因很现实：**无障碍页面解析高度依赖多条件组合（正/反向词共存、排除广告/密码键盘、跨页状态暂存）**，纯正则难以表达；但硬编码的代价同样惨重——目标 App 一改版就必须发版救火，轻记账甚至不得不硬编码微信的混淆类名（`dialog.l3` / `r3` / `yj4.i3`）。

### 3. 放弃 `viewIdResourceName`，统一转向「DFS 展平文本 + 锚点偏移」
微信、支付宝等超级 App 每次发版都会重新混淆资源 ID，依赖 `findAccessibilityNodeInfosByViewId` 极易大面积雪崩。因此：
- 一木与轻记账**彻底零使用 `viewId`**；
- 钱迹仅在极个别稳定 ID（如支付宝 `selected_channel`）上辅用，主体仍是文本锚点；
- 三家在提取文本时都遵循统一兜底：`node.text` 为空时回退 `node.contentDescription`。

### 4. 核心工程难题与各家解法对比

```mermaid
flowchart TD
    E["高频无障碍事件风暴<br/>WINDOW_CONTENT_CHANGED"] --> D["背压/防抖调度"]
    D --> T["DFS 展平节点树提取文本"]
    T --> P["阶段一：页面识别 & 噪声排除"]
    P --> X["阶段二：锚点偏移提取原始字段<br/>(金额/类型/商户/账户/时间)"]
    X --> C["跨页状态回填<br/>(如微信收银台付款方式)"]
    C --> M["多级去重<br/>(内存窗口 + DB ±60s)"]
    M --> L["阶段三：本地记忆/相似度映射"]
    L --> AI["可选：脱敏文本异步请求云端 AI<br/>热更新分类/资产/备注"]
    L --> UI["悬浮窗确认 / 快捷入账"]
    AI -.->|未手动编辑时热更新| UI
```

针对行业内最典型的 5 个痛点，四家各自沉淀了不同的最佳实践：
1. **支付成功页一闪而过（支付宝）**：钱迹的 **160ms fast（仅匹配 `AlipayPaySuccess`）+ 450ms fallback（全页兜底）双通道调度**最为精准；轻记账采用 `[250ms, 750ms, 1500ms]` 阶梯重试并在 Android 13+ 调用 `clearCache()` 解决节点缓存陈旧问题。
2. **微信支付成功页不显示付款方式**：一木和轻记账都在前置「收银台页」提前提取并缓存付款方式，跳转「支付成功页」后回填（但两家都存在用户取消支付后旧缓存串台的风险，缺超时 TTL 清理）。
3. **跨 App 重复触发（如微信付完跳回美团）**：轻记账引入了 **20 秒跨 App 同类型同金额去重**；三家均落地了 **DB 层 ±60 秒同金额同方向查重**，并提供可交互冲突处理（一木弹二次确认、轻记账支持「删旧重存」、钱迹弹三选一悬浮条）。
4. **本地资产/分类模糊匹配**：
   - 资产匹配：一木（4位尾号 + 词典 + 余弦相似度 + 跨App防串台 + 余额不绑卡守卫）与钱迹（6 级 Matcher + 银行简称归一化 + LCS/2-gram Jaccard）最扎实。
   - 分类匹配：轻记账（`auto_map` + Jieba 分词 + 三餐时段修正 + 云端 AI 异步热刷）体验最流畅；一木靠本地 126KB 词库 + 打分器实现零延迟离线推理。
5. **悬浮窗权限摩擦**：轻记账在无障碍上下文下优先使用 **`TYPE_ACCESSIBILITY_OVERLAY (2032)`**，免去单独申请 `SYSTEM_ALERT_WINDOW` 权限即可弹确认窗。

---

## 四、对 AutoAccounting 无障碍方案的设计启示

如果要在 AutoAccounting 中设计或重构基于无障碍的自动记账体系，结合上述四款商业产品的得失，应坚持以下原则：

1. **采用「钱迹的声明式两阶段模型 + 规则数据化（JSON/JS 热更新）」**：
   - 借鉴钱迹将「页面判定」与「字段提取」拆分为声明式 DSL（`TextMatcher` / `ForbiddenAny` / `NextMatch(maxSteps)` / `NextTextExcludeText`），但**绝不硬编码在客户端代码里**——将其序列化为可远程热更新的 JSON 规则集，同时保留 AutoAccounting 现有的 JS 规则引擎兜底复杂页面。
2. **保留结构/空间信息，避免盲目拍平**：
   - 三家全员拍平为一维数组后，被迫写满屏脆弱的 `i+1 / i-2` 和广告黑名单。保留轻量的节点树层级或 `boundsInScreen`（同行/相邻坐标），可大幅降低目标 App 插入营销文案导致的错位率。
3. **跨页缓存必须带 TTL 与会话隔离**：
   - 微信收银台预缓存付款方式是刚需，但必须绑定 `(packageName, timestamp)` 并设置硬超时（如 30s），在息屏、切主页或超时后强制清空，彻底消灭串台 Bug。
4. **事件调度借鉴「单线程 + 差异化防抖 + API 33 `clearCache()` 重试」**：
   - 结合一木的 `DiscardOldest` 背压、钱迹的快慢双通道与轻记账的 API 33 `clearCache()` 重试，兼顾低功耗与支付成功页的高捕获率。
5. **UI 与业务逻辑彻底解耦**：
   - 反面教材是一木 2987 行的 `AutoAddLayout`（为了后台无感入账居然要在内存里实例化 View）。采集、去重、规则提取、映射推理应全部收敛在纯 Service/Engine 层，悬浮窗仅消费最终的 `BillModel`。
6. **避免灰色合规与安全漏洞**：
   - 不在跨组件广播中暴露无权限保护的 `exported="true"` Receiver（钱迹漏洞），也不把整页 `nodeList` 直接塞进 Intent Binder（防 `TransactionTooLargeException`）。
