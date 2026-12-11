---
title: 小星记账（4.0.8）无障碍自动记账技术分析（frida-dexdump 脱壳版）
description: 基于 frida-dexdump 运行期脱壳 + jadx 反编译，完整还原小星记账 4.0.8 的无障碍服务状态机、四大解析器、商户记忆、DB 去重，以及 AES 加密的 921 条银行短信规则库。
tags: [小星记账, 百度加固, 脱壳, 自动记账, 无障碍]
---

# 小星记账（4.0.8）无障碍自动记账技术分析（frida-dexdump 脱壳版）

> **脱壳方法**：原版 APK 为百度加固（业务 DEX 全部加密）。在已 root 的 Android 模拟器（Magisk，arm64）上安装 frida-server 17.31.0，启动 App 后运行 `frida-dexdump -U -p <pid>`，成功 dump 出 **82 个解密 dex（96MB）**，再交 jadx 反编译，业务源码 100% 可见。`assets/s` 短信规则库另用 Python AES/CBC 离线解密验证。

## 1. 基础信息与百度加固特征

- **包名**：`com.cxincx.xxjz`；**版本**：`versionName="4.0.8"`、`versionCode="4080"`；`minSdkVersion="23"`、`targetSdkVersion="36"`
- **加固证据**：`Application` 替换为 `com.sagittarius.v6.StubApplication`（含 `Debug.isDebuggerConnected()` 反调试），经 `libbaiduprotect.so` 运行期解密 `assets/baiduprotect1~3.jar/i.dex`；未加密的 `classes.dex` 仅剩 `R` 类与 8 行无障碍服务空壳。
- **本地存储**：ObjectBox（`libobjectbox-jni.so`，仅 arm64-v8a）。
- **签名反盗用**：`x9/l.u()` 内置签名指纹比对，不匹配直接 `throw RuntimeException("非法盗用绝不姑息…")`。

## 2. 无障碍服务与包名门禁

### 2.1 服务声明（`AutoService`，417 行）

- 服务类名伪装为 `com.google.android.accessibility.selecttospeak.SelectToSpeakService`（继承 `com.cxincx.xxjz.setting.auto.service.AutoService`），`persistent="true"`、`isAccessibilityTool="true"`、`foregroundServiceType="specialUse"`。
- **VIP 门禁**：`onAccessibilityEvent`/`onServiceConnected` 检查会员状态（`o1.a`），过期或非会员直接 `disableSelf()` 自毁服务并弹 VIP 引导。
- **动态 `packageNames`**（`AutoConfig.getSupportPackages()`）：按用户配置表动态拼装，**微信分身包名列表 `pkgWx` 随微信开关一并加入**。预置 18 类：
  - `com.tencent.mm`（+用户自定义分身包）、`com.eg.android.AlipayGphone`、`com.mybank.android.phone`（网商银行）、`com.unionpay`、`com.xunmeng.pinduoduo`、`com.sankuai.meituan`、`com.sankuai.meituan.takeoutnew`、`com.sankuai.youxuan`、`com.dianping.v1`、`com.jingdong.app.mall`、`com.jd.jrapp`、`com.jd.waimai`、`com.ss.android.ugc.aweme`、`com.ss.android.ugc.aweme.lite`、`com.ss.android.ugc.live`（火山版）、`com.ss.android.ugc.livelite`（抖音商城）、`com.ss.android.ugc.lifeservices`（抖省省）、`cn.gov.pbc.dcep`（数字人民币）
  - **注意**：`AutoConfig` 有 `tb`/`tm`（淘宝/天猫）布尔开关与图标/名称映射，且解析器 `a4.f` 含淘宝支付页判定（`f.K`/`f.J`），但 `getSupportPackages()` **未加入** `com.taobao.taobao`/`com.tmall.wireless`——淘宝通道处于「代码就绪、门禁未放」的半上线状态。
- **保活**：`onServiceConnected` 挂 `1×1` 透明 `TYPE_ACCESSIBILITY_OVERLAY (2032)` 微窗。
- **通知超时**：`serviceInfo.notificationTimeout = 0`（全量事件）。

### 2.2 其他辅助通道

- **银行短信通道**：`SmsBroadcastReceiver`（`SMS_RECEIVED`，priority=1000）+ `SmsDialogReceiver`；支持免权限读剪贴板短信；`SmsFilterActivity` 关键字过滤。
- **URL Scheme**：`xxjz://api/create`（直接写库）、`xxjz://api/dialog`（弹悬浮窗，复用商户/账户记忆）。
- **控制广播**：`AutoServiceReceiver`（CLOSE / PAUSE / UPDATE / SCHEME）。
- **无 `NotificationListenerService`**。

## 3. 事件捕获与预处理（脱壳后完整还原）

### 3.1 事件合并防抖（`AutoService.onAccessibilityEvent`）

1. 总开关/暂停/VIP 三重门禁。
2. **按事件类型合并最新帧**：`SparseArray<AccessibilityEvent>` 缓存每种 `eventType` 的最后一帧，`Handler.sendMessageDelayed(event, f2482n)`——同类事件在延迟窗口内 `removeMessages` 后重新投递，只处理最新一帧。
3. **差异化防抖延迟**（`k8.b.handleMessage`）：
   - 支付宝及 `f.D()` 命中包：**300ms**；
   - 抖音系 `f.E()`：**500ms**；
   - 其他 App：**120ms**（默认）。
4. **差异化文本上限**：云闪付允许 **2000** 条叶子文本，其他 App **200** 条。
5. **仅微信直接用 `event.getSource()`**（带 try/catch），其他 App 由工作线程 `getRootInActiveWindow()` 取根。
6. **容器类事件过滤**：`FrameLayout/SeekBar/LinearLayout/RecyclerView/ViewGroup/Button/ProgressBar/EditText/ViewPager/RelativeLayout/ImageView` 及抖音首页/直播/搜索等容器 className 直接跳过。
7. 派发至**单线程 `ExecutorService`** 执行 `b4.c.run()`（447 行状态机）。

### 3.2 节点树遍历（`AutoService.k()`）

```java
// DFS 仅收集叶子节点文本，带三重硬熔断
if (visited >= 2000) return;                       // 访问次数熔断
for (child : node.getChild(i)) {
    if (child.getChildCount() > 0) k(child);        // 递归
    else {
        text = child.getText();                      // text 优先
        if (empty) text = child.getContentDescription();  // 回退 contentDescription
        if (!empty) list.add(text.trim());
    }
}
// 文本条数熔断：list.size() < f2483o（一般 200 / 云闪付 2000）
```

- **零 `viewId` 依赖**（`accessibilityFlags` 未开 `REPORT_VIEW_IDS`），纯文本锚点方案。

### 3.3 页面状态机（`b4.c.run()` 的 18 路判定链）

| 状态码 | 页面 | 判定方式 |
| --- | --- | --- |
| 1 | 微信支付界面 | `i.z()`：14 个微信 Activity 白名单（`RemittanceUI`、`WalletBrandUI`、`LuckyMoney*`、`PaylistAAUI`、`WalletBalanceResultUI` 等）**或** 文本含（支付方式/付款方式/支付工具/资金渠道）AND（使用密码/使用指纹/更改/请输入支付密码） |
| 2 | 支付宝支付界面 | `a4.a.A()`；另有 `a4.a.z()` 识别「碰一下」NFC 支付（`NfcPayActivity`/「碰一下」+「安全支付中」），**未命中时 sleep 后重取根节点重试一次** |
| 3 / 11 | 微信账单详情（新旧两版） | `i.v()`（含「零钱提现」+「到账成功」）/ `i.w()`（排除「支付金额」「退款金额」「账单+常见问题」「零钱通明细」噪声） |
| 4 / 5 | 云闪付支付 / 账单详情 | `a4.f.H()` / `a4.f.C()` |
| 6 | 支付宝账单详情 | `a4.a.w()`；含「添加照片/筛选」判为无效账单详情直接复位 |
| 7 / 8 / 9 | 美团账单 / 京东账单 / 京东支付 | `a4.f.z/y/F()`；京东支付要求「查看订单」+「订单编号」AND（收银台完成 Activity 或「付款成功/支付成功/下单成功」） |
| 10 | 拼多多账单详情 | `a4.f.A()` |
| 12 | 微信收款详情 | `i.B()`：含「收款详情」且非「群收款」 |
| 14 / 15 | 抖音账单 / 支付 | `a4.f.x/G()`；抖音支付要求 `com.ss.android.ugc*` 前缀且含「¥」 |
| 16 | 淘宝支付结束页 | **跨页缓存**：`f.K()`（确认交易/确认付款页）先暂存整页文本 `f2481m`，待 `f.J()`（支付成功/查看订单/人脸检测中/正在付款）出现后用暂存页解析 `f(5).S()` |
| 17 / 18 | 数字人民币支付 / 账单详情 | `a4.f.I/B()` |
| — | 退出 | `a4.e.h()` 命中则复位全部状态 |

**跨页缓存两处**：
- **微信零钱通**：`i.A()/i.x()` 识别零钱通存入/明细页，把金额缓存到 `f2478j`，后续解析以「零钱通」为账户回填；
- **淘宝确认交易页**：整页文本暂存 `f2481m`，等支付结束页合并解析（与其他三家「付款方式预缓存」同类手法，同样缺 TTL）。

### 3.4 全局指纹去重（内存层）

```java
// AutoService.g()：把整页文本列表拼成指纹串
// >5 条时截掉最后 2 条；单条 >20 字符或纯 ASCII 串丢弃
for (item : list) sb.append("#").append(item);
// AutoService.f()：新旧指纹按公共前缀长度 / min(len) 计算相似度，≥ 0.5 判定为同一画面 → 丢弃
```

另有 `AutoService.v`（上一次解析结果串）完全相等时丢弃、`AutoWidget.sShowing`（确认窗已弹）时丢弃、`q2.d.x(500)` 500ms 处理中节流。

## 4. 规则匹配引擎（四大解析器 + 短信规则库）

### 4.1 解析器组织（`a4` 包，全部硬编码）

| 解析器 | 职责 | 规模 |
| --- | --- | --- |
| `a4.i`（WxDetailParser） | 微信：支付成功（4 种子类型）、收款详情、零钱通 | 846 行 |
| `a4.a`（AlipayDetailParser） | 支付宝：支付/账单（`E()`，4804 指令单元）、转账（`F()`）、网商银行（`G()`）、小荷包（`H()`） | 394 行 |
| `a4.f`（多路复用巨类） | 构造参数选 App：0=抖音、1=京东、2=美团、3=拼多多、4=数字人民币、5=淘宝、6=云闪付；`M(list, billType)` 统一入口 | **33,305 行** |
| `a4.h`（红包解析器） | 支付宝/微信红包（含「已存入零钱」特例） | 199 行 |

**统一提取范式**（与一木、轻记账同款「拍平文本 + 锚点遍历」）：单次 `while (i < list.size())` 扫描，逐条匹配中文锚点词（`equals`/`startsWith`/`contains`），取 `list.get(i+1)` 为字段值。

### 4.2 字段识别细节（代码级例证）

**金额**——先剥符号再校验，多锚点冗余：
```java
// 微信「支付成功」页：金额可能内嵌标题行或独立成行
str = list.get(i).replace("￥","").replace("¥","").replace("元","").replace(",","");
if (e.t(str)) m(entity, str);                 // e.t() = 金额合法性校验
// 「支付成功」下一项若含 ¥ 则视为标题内嵌金额跳过，否则取 i+2 项更新金额
String next = list.get(i+1);
if (next.contains("¥")) { /* 跳过 */ }
else { amount = list.get(i+2).replace("￥","")...; }   // "wx update amount"
```

**付款方式（微信）**——`i.E()` 六级锚点链，四家中最冗长的兜底：
1. 整行模式 `split("，")`：「付款方式，已选择XX」→ 取 `[1]` 并剥「已选择」；
2. `indexOf("支付方式")+1`、`indexOf("优先使用此支付方式付款")-1`（**取前一项**）、`indexOf("优先使用此付款方式")-1`；
3. 逗号后缀模式 `"支付方式,"` / `"付款方式,"` 剥前缀、剥 `,按钮`；
4. 裸锚点 `indexOf("付款方式")+1`；
5. 值为「更改」时（按钮文本被拍进列表）再向后取一项；
6. 依次尝试「资金渠道」「支付工具」。

**支付宝付款方式**——优先锚点「交易方式」（`indexOf+1`），回退「付款方式」，结果缓存 `f2479k` 跨页带到支付成功页。

**商户/备注**：
- 支付宝转账：`"收款方".equals(str)` → `"转账给" + list.get(i+1)`；
- 微信收款：`"转账说明"` → `"微信收款-" + list.get(i+1)`，缺省兜底「微信收款」；
- 微信群收款：`"发起的群收款"` + `"已收齐"` → 金额 `replace("收到¥","")`；
- 商家收款（类型 4）：`"商品名称"` → 备注，账户固定「微信商家账户」。

**收支方向**：状态码 + 文本双重判定——「你已收款/已收款/资金待入账」→ 收入；「已收款/提醒对方收款」→ 待确认收款；「转账成功」→ 转账；「充值成功」→ 转账（account2=微信钱包）；`+` 号开头 → 收入；「原价」差额 → 优惠额/手续费（`preferentialAmount`/`handlingFee`）。

**账户归一化**：「账户余额/余额」→「支付宝」；「已退款到XX」→ 账户；「已转入」→（缓存账户, 零钱通）；拼多多 `+` 号 → 账户「多多钱包」；「信用卡还款」→ detailType=2。

**账单类型细分**（支付宝转账解析 `F()`）：「账户余额/余额」账户名归一为「支付宝」；网商银行解析 `G()` 按「交易类型」（还信用卡/结息/存入）改写 detailType 与 shop，「余利宝」特殊账户回填。

### 4.3 银行短信规则库 `assets/s`（脱壳后新增发现）

- **加密**：单行 Base64 密文，**AES/CBC/PKCS5Padding**，密钥 = IV = `l.u(8).substring(1,15) + "01"`（`l.u(8)` 为代码内置常量 `"p^&ov3FE4^fAj1S-"`）→ 实际密钥 `^&ov3FE4^fAj1S01`，离线解密验证成功，明文 **64.5KB JSON**。
- **明文已提取**：完整 921 条规则存于 [assets-s-decrypted.json](./assets-s-decrypted.json)（美化排版），可直接作为 AutoAccounting 短信规则引擎的初始种子库。
- **规则规模**：**921 条**（877 条解析规则 + 44 条纯跳过规则——营销/征信/额度类短信直接忽略），带云端下发时间戳 `t`，支持线上热更覆盖本地。
- **规则库构成统计**（对明文 JSON 的直接统计）：
  - **收支类型**：支出 492 条、收入 290 条、转账 137 条（另有 2 条类型 3）；
  - **账户类型**：储蓄卡 222、信用卡 180、ETC 20、公积金 23，其余为各银行/农信/网商银行等；
  - **银行覆盖 Top**：招商银行 76、交通银行 52、建设银行 48、中国银行 38、农信系 38、工商银行 36、农业银行 32、公积金 23、浦发 19、光大 17、中信 15……共覆盖 **40+ 家银行与机构**（含汇丰、网商银行、京东金融等）；
  - **765 条带默认账户名**（如「建设银行储蓄卡」），156 条无默认账户（纯跳过或依赖捕获段）；
  - **捕获段类型码使用频次**：`i`（忽略段）1308、`a`（金额）876、`d`（时间）780、`1`（支出账户）720、`b`（银行名）155、`2`（转入账户）97。
- **规则格式**（`SmsModel.Item`）：
  ```json
  {
    "s": "您#x;的储蓄卡#x;支出人民币#x;元#x;[建设银行]",
    "r": "1;d;a;i",
    "d": 0,
    "b": "建设银行储蓄卡"
  }
  ```
  - `s`：匹配模板，`#x;` 为通配段；
  - `r`：捕获段类型序列；
  - `d`：detailType（0=支出 1=收入 2=转账）；
  - `b`：默认账户名。
- **匹配算法**（`a.u(str, item)`）：模板按 `#x;` 切段后做**有序子序列扫描**——短信正文须按顺序逐段命中，全部命中即规则命中；另支持「】前置旋转」容错（银行名在句首/句尾两种短信格式）。
- **捕获段类型码**（`a.w()` 的 switch）：`1`=支出账户、`2`=转入账户（转账第二账户）、`a`=金额、`d`=时间、`b`=银行名（与默认账户拼接成完整账户名）、`i`=忽略段。
- **预处理**：非数字间逗号 → 全角（保留千分位）、`[...]`→`【…】`、6 组银行称谓归一（农信/信合/信用卡/农商行/农金/农商 → 银行）。
- **加载优先级**：线上缓存（按年月分桶）→ 未命中或过期回落本地 `assets/s`。

## 5. 后续记账流程

1. **DB 查重**（`c3/q.java` `Q()/P()`）：ObjectBox 查同金额（转账含手续费增减双值比对）且 `|时间差| ≤ 1 分钟` 的未删账单；命中返回旧账单 id → 提示「该账单已添加」。
2. **确认悬浮窗**：`AutoWidget`（底部弹层 `BaseBottomSheetDialog`）供用户确认；`isSamePay` 重复支付直接吞掉。
3. **草稿箱**：`AutoDraftActivity` 解析结果序列化暂存、集中入账。
4. **商户记忆**：同商户记忆上次分类/备注/标签（离线文档与 `xxjz://api/dialog` 参数证实），未识别账户回落默认账户。
5. **时间修正**：短信解析出的时间年份 < 2000 视为异常，回落短信接收时间或当前时间。

## 6. 架构评析

- **亮点**：
  - **短信 + 无障碍双通道**为四家独有：921 条数据化短信规则（AES 加密 + 云端热更）覆盖银行 App 触达不到的短信记账场景；
  - **按 App 差异化防抖**（支付宝 300ms / 抖音 500ms / 其他 120ms）与**差异化文本上限**（云闪付 2000 条）是四家中最细的调度参数化；
  - **按事件类型合并最新帧**（SparseArray + 重投递）比简单节流更精准；
  - 「碰一下」NFC 支付页未命中时 **sleep 后重取根节点重试**，显式补偿节点树未就绪。
- **缺陷与脆弱点**：
  - **`a4.f` 巨类 33,305 行**：7 个 App 解析塞进一个类，四家中最严重的 God Object；
  - **微信付款方式六级锚点链**：靠枚举微信历史版本措辞兜底，脆弱且持续膨胀；
  - **淘宝半上线**：解析器/图标/名称齐备但 `getSupportPackages()` 未放行；
  - **跨页缓存缺 TTL**：`f2478j`（零钱通）与 `f2481m`（淘宝）存在残留串台风险；
  - **无云端 AI 通道**：四家中唯一没有 LLM 异步补全，分类完全依赖商户记忆与手选。
