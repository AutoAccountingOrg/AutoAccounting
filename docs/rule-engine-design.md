---
title: 无障碍页面规则引擎设计
description: 基于四款竞品调研数据，设计 AutoAccounting 的无障碍自动记账规则引擎：任意 UI 可用、节点反馈与截图反馈双通道学习、声明式 JSON 规则 + 空间提取 + JS/AI 兜底。
tags: [设计, 规则引擎, 无障碍, 自动记账]
---

# 无障碍页面规则引擎设计

> 依据：[四款竞品调研](./accessibility-auto-accounting/README.md)。四家商业 App 的共同痛点是**规则 100% 硬编码、无法热更**、**拍平文本后 `i±1` 偏移脆弱**、**跨页缓存无 TTL**；共同亮点是**纯文本锚点**、**差异化防抖**、**多级去重**与**记忆自学习**。本设计针对这些痛点给出方案。

## 1. 目标与非目标

**目标**
1. **任意无障碍 UI 可用**：未配置规则的 App 也能出结果——结构指纹记忆 + AI 兜底保证「总能记上一笔」；
2. **用户反馈双通道**：
   - **节点反馈**：用户对着页面节点树标注字段 → 自动生成结构化规则（精确、零网络、可离线复用）；
   - **截图反馈**：截图 + AI 视觉解析 → 形成「页面快照 → 账单」训练对，同类页面下次直接命中；
3. **规则数据化**：系统规则以 JSON 下发（对标 921 条短信规则的数据化形态），彻底告别「App 改版就得发版」。

**非目标**
- 不替换现有通知/Xposed/OCR 通道，只管无障碍页面解析这一段；
- 不做云端模型训练（AI 只做推理与训练对收集）。

## 2. 现状盘点（本设计复用什么）

| 已有能力 | 位置 | 复用方式 |
| --- | --- | --- |
| 无障碍服务 + topPackage/topActivity 跟踪 + 500ms 防抖 | `app/.../SelectToSpeakService.kt` | 升级为分层调度（§6） |
| 结构指纹 `collectStructureFingerprint()`（class+id+contentDescription 骨架） | 同上 | 直接作为 L1 页面匹配键（§5） |
| 内容指纹 `generateFingerprint()`（数字归一 `#`） | 同上 | 去重指纹（§7） |
| `PageSignature` / `PageSignatureManager`（记住页面→触发 OCR） | `service/ocr/` | 扩展为「页面签名 → 绑定规则」 |
| `takeScreenshot()`（API 30+） | `service/ocr/OcrTools.kt` | 截图反馈通道（§8.2） |
| QuickJS 引擎 + `RuleModel`（js/struct/autoRecord，system/user 双来源） | `server/.../engine/JsExecutor.kt`、`db/model/RuleModel.kt` | JS 规则继续运行；`struct` 字段改存本设计的声明式 JSON 规则 |
| 921 条短信规则明文 | `docs/accessibility-auto-accounting/assets-s-decrypted.json` | 短信引擎种子库（§9） |

**关键发现**：`RuleModel.struct` 字段注释写着「类似 3.0 版本的自定义规则，存储数据结构规则」——声明式结构规则有历史 precedent，本设计是把它正式化。

## 3. 总体架构

```mermaid
flowchart TD
    EVT["无障碍事件\nWINDOW_CONTENT/STATE_CHANGED"] --> SCH["调度层\n按事件类型合并最新帧\n+ 按包差异化防抖\n+ 单线程执行"]
    SCH --> SNAP["快照层 NodeSnapshot\n保留层级/bounds/viewId 的节点树"]
    SNAP --> MATCH{"页面识别 三级"}
    MATCH -- "L1 结构指纹命中" --> R1["绑定规则（用户记忆页）"]
    MATCH -- "L2 Activity白名单 + 声明式匹配器" --> R2["系统/用户 PageRule(JSON)"]
    MATCH -- "L3 未知页面" --> AI["AI 兜底（文本+截图）"]
    R1 --> EX["提取层"]
    R2 --> EX
    AI --> EX
    EX --> CACHE["跨页缓存（带 TTL）\n付款方式/商品/确认页暂存"]
    CACHE --> DEDUP["去重：合并帧→指纹→DB ±60s"]
    DEDUP --> MAP["映射层\n商户记忆 auto_map → 分类 → 资产相似度"]
    MAP --> UI["入账：悬浮窗确认 / 无感入账"]
    UI -- "用户修改分类/账户" --> LEARN1["自学习：写 auto_map"]
    UI -- "识别失败/错误" --> FB{"用户反馈"}
    FB -- "节点标注" --> GEN["生成 PageRule 草稿"] --> R2
    FB -- "截图" --> TRAIN["训练对（截图+节点树+结果）"] --> AI
```

## 4. 核心数据模型

### 4.1 节点快照（区别于四家的「拍平即弃」）

```kotlin
data class FlatNode(
    val text: String,          // text 空回退 contentDescription（四家共识）
    val viewId: String?,       // 保留！钱迹证明个别稳定 ID 值得用
    val className: String?,
    val bounds: Rect,          // 保留！空间提取的基础
    val depth: Int,
)
data class NodeSnapshot(
    val packageName: String,
    val activityName: String,
    val nodes: List<FlatNode>,       // DFS 前序
    val structFingerprint: String,   // 复用现有 collectStructureFingerprint
    val screenshotPath: String?,     // 可选：AI 兜底与训练对
    val capturedAt: Long,
)
```

> 竞品教训：一木/轻记账/小星拍平后被迫写满屏 `i+1` 与噪声黑名单；钱迹靠 `maxSteps` 缓解。**保留 bounds 即可用空间关系代替下标偏移**，这是本引擎相对四家的核心优势，且实现成本极低（bounds 本来就在节点上）。

### 4.2 页面规则 `PageRule`（JSON，存 `RuleModel.struct`）

对标钱迹两阶段 DSL，但**数据化可下发**：

```json
{
  "id": "wechat.pay-success",
  "name": "微信支付成功",
  "creator": "system",
  "enabled": true,
  "match": {
    "activity": ["com.tencent.mm.plugin.wallet_balance.*"],
    "contains": ["支付成功"],
    "forbidden": ["当前状态", "查看账单详情"],
    "structFp": ""
  },
  "billType": { "default": "expense",
    "byText": { "你已收款": "income", "已收款": "pending", "充值成功": "transfer" } },
  "fields": [
    { "key": "amount",
      "anchor": { "text": ["支付成功", "付款成功"] },
      "extract": { "spatial": "nextTextWithCurrency", "fallback": "regex",
                   "regex": "^[¥￥]?\\d+(\\.\\d{1,2})?$", "clean": "stripCurrency" } },
    { "key": "payMethod",
      "anchor": { "text": ["付款方式", "支付方式", "支付工具", "资金渠道"] },
      "extract": { "spatial": "next", "skip": ["更改", "按钮"], "stripPrefix": true },
      "cache": "payMethod" },
    { "key": "merchant",
      "anchor": { "text": ["商品", "商品名称", "收款方"] },
      "extract": { "spatial": "next" } }
  ],
  "cacheTtlMs": 30000
}
```

**提取原语（`extract.spatial`）**——空间语义取代下标偏移：

| 原语 | 语义 | 替代的竞品写法 |
| --- | --- | --- |
| `next` | 锚点右侧/后一项 | `list.get(i+1)` |
| `nextTextWithCurrency` | 最近的含 ¥/￥ 的同行或相邻节点 | 小星「下一项含 ¥ 则跳过」特判 |
| `previous` | 锚点前一项 | `list.indexOf(...)-1`（「优先使用此支付方式付款」取前项） |
| `withinRow(right/left)` | 同一水平线内 | 四家都做不到 |
| `below` | 正下方节点 | 四家都做不到 |
| `nextMatch(regex, maxSteps)` | N 步内首个正则命中 | 钱迹 `NextMatch` |
| `skip` | 跳过按钮噪声词（更改/按钮/单指双击…） | 一木三级「更改」跳过链、小星 `,按钮` 剥离 |

### 4.3 规则来源优先级

```
用户节点规则 (creator=user, 节点反馈生成)
  > 用户记忆页绑定规则 (structFp 命中, PageSignature 扩展)
  > 系统规则 (creator=system, 云端下发 JSON)
  > AI 兜底 (脱敏文本 + 截图)
```

## 5. 页面识别：三级策略（保证「任意 UI」）

| 级别 | 条件 | 行为 | 数据来源 |
| --- | --- | --- | --- |
| **L1 结构指纹** | `structFingerprint` 命中 `PageSignatureManager` | 直接执行绑定的用户规则（含节点反馈生成的规则） | 用户反馈 / 自动记忆 |
| **L2 声明式匹配** | Activity 白名单 + contains/forbidden 命中系统规则 | 按 `PageRule` 提取 | 系统种子库（18 个 App，按竞品调研初始化） |
| **L3 AI 兜底** | 前两级都未命中，但页面有金额特征 | 脱敏文本（+可选截图）交 AI；结果弹确认窗，用户确认后**询问「记住这个页面？」**→ 写入 L1 | 云端 AI |

> 「任意 UI」的关键在 L3 → L1 的转化：AI 第一次认出页面后，只要用户确认一次，该页面从此走本地零网络快路径。这是四家都没有的闭环（它们连热更新都没有）。

## 6. 调度层设计（吸收四家最佳实践）

1. **按事件类型合并最新帧**（小星）：`SparseArray` 缓存 + `removeMessages` 重投递，天然丢弃过期帧；
2. **按包差异化防抖**（小星/钱迹）：默认 120–300ms；支付成功页类页面加 **fast 通道**（钱迹 160ms 专抢一闪而过页）；Android 13+ 重试前 `clearCache()`（轻记账）；
3. **单线程执行 + 有界队列**（一木 `DiscardOldestPolicy`）；
4. **跨页缓存带 TTL**（四家公共缺陷的修复）：缓存绑定 `(packageName, timestamp)`，30s 硬超时 + 息屏/切包/回主页即清；
5. **保活微窗**：`1×1 TYPE_ACCESSIBILITY_OVERLAY`（钱迹/小星同款）。

## 7. 去重与映射

- **三层去重**：合并帧（调度层天然完成）→ 内容指纹（现有 `generateFingerprint`，数字归一）→ DB ±60s 同金额同方向（四家共识）；可选加轻记账的 **20s 跨 App 去重**（防支付完跳回收银台重复弹）。
- **映射层**（识别出原始字段后）：
  1. **商户记忆 `auto_map`**（轻记账闭环）：用户每次确认/修改后写 `(shopName → category, account)`，下次直接命中；
  2. **分类**：记忆未命中 → 本地词库/分词（可选）→ AI 兜底；
  3. **资产**：4 位尾号 → 词典 → 相似度（钱迹 6 级 Matcher 或一木余弦相似度，二选一实现）。

## 8. 用户反馈设计（本引擎的差异化核心）

### 8.1 节点反馈 → 生成规则

入口：识别失败/识别错误的确认悬浮窗上提供「标注此页面」。

流程：
1. `takeAccessibilitySnapshot()` 导出完整 `NodeSnapshot`（树 + bounds + text + viewId）；
2. 调试面板渲染节点树（可折叠、显示 text/bounds）；
3. 用户点选节点并赋角色：金额 / 商户 / 付款方式 / 收支类型 / 时间；
4. 引擎从标注反推 `PageRule` 草稿：
   - 角色节点 → `anchor`（其文本即锚点词）；
   - 值节点 → 按空间关系选原语（同行右侧 → `next`；下方 → `below`）；
   - 页面标题词 → `match.contains`；
5. 存为 `RuleModel(creator="user", struct=<PageRule JSON>, autoRecord=true)`。

> 本质是**把四家写在 Java/Kotlin 里的锚点逻辑，变成用户点两下的产物**——一木 18 个解析器、轻记账 16 个 Analyzer、小星 33,305 行巨类，在这套机制下都是「可生成的数据」而非代码。

### 8.2 截图反馈 → 训练对

1. 确认窗/调试面板「截图反馈」→ `OcrTools.takeScreenshot()`；
2. 异步把 `(screenshot, NodeSnapshot, 最终账单)` 存训练对（本地队列，联网批量上报）；
3. AI 侧用截图做视觉解析，返回结构对齐 `BillModel`；
4. **规则提升**：同一 `structFingerprint` 的 AI 结果连续 N 次（如 3 次）与用户确认一致 → 提示「此页面已稳定，生成规则？」→ 自动写入用户规则，从此离线可用。

### 8.3 确认窗修改 → 自学习

用户改分类/账户不点「保存」也生效：写 `auto_map`（轻记账模式），并支持「删旧重存」（DB 查重命中时可交互处理，钱迹三选一悬浮条）。

## 9. 系统规则种子库

用调研数据初始化 18 个 App 的 `PageRule`（支付宝/微信/云闪付/拼多多/京东系/美团系/抖音系/淘宝/数字人民币/网商银行/华为钱包/建行生活等，取四家并集）：

- **微信/支付宝**：以钱迹 60 个 pageType 的判定条件为 `match`，以各家锚点并集为 `fields`（微信付款方式六级锚点链 → `anchor.text` 数组天然表达）；
- **长尾 App**：只铺 L2 判定 + AI 兜底，等用户反馈长出规则；
- **短信**：921 条 `assets-s-decrypted.json` 直接导入短信引擎（有序子序列匹配 + `#x;` 通配段），带云端热更时间戳字段。

## 10. 与现有代码的落点

| 组件 | 改动 |
| --- | --- |
| `SelectToSpeakService` | 事件入口接入调度层（合并帧 + 差异化防抖）；`filterPkg` 改为动态 `packageNames` |
| `PageSignatureManager` | `PageSignature` 增加 `ruleRef`（绑定 PageRule id） |
| 新增 `RuleEngine`（server 模块） | 解析 `RuleModel.struct` JSON；空间提取原语实现；JS 规则走现有 `JsExecutor` 兜底 |
| `RuleGenerator` | 新增 `PageRule → JS` 编译路径（声明式规则也可编译成现有 `obj.get(data)` JS，保持单执行器） |
| 确认悬浮窗 | 加「标注此页面」「截图反馈」入口 |
| `RuleModel` | `struct` 正式启用为 PageRule JSON；`creator` 增加 `ai-promoted` 语义 |

## 11. Hook 替代：系统框架层的高级无障碍能力

> 现状：部分页面/数据依赖 Xposed hook（`hook/.../hooks/`：android Notification、alipay MessageBox/RedPackage/WebView、wechat DataBase/PayTools/Transfer/RedPackage/WebView、sms SmsIntent、qianji SideBar/Auto）。hook 的代价是**每个目标 App 每次改版都可能断**，且要求 root/LSPosed 环境。框架层的无障碍 API 在近年已大幅进化，多数 hook 有了原生替代。

### 11.1 框架能力清单（按 API level）

| 能力 | API | 说明 | 对本引擎的价值 |
| --- | --- | --- | --- |
| `getWindows()` + `FLAG_RETRIEVE_INTERACTIVE_WINDOWS` | 21 | 枚举**所有**可交互窗口（含弹窗、半屏面板），不限于 active window | **微信半屏收银台/弹出式红包面板常是独立 window**，只读 active window 会漏；本配置已开启该 flag，引擎应遍历 `getWindows()` 而非仅 `rootInActiveWindow` |
| `canPerformGestures` + `dispatchGesture(GestureDescription)` | 24 | 向目标 App 派发点击/滑动轨迹 | 自动点「查看账单」「确认收款」；「一键去支付成功页」采集；用户反馈面板里直接代点 |
| `canRequestFilterKeyEvents` + `onKeyEvent` | 26 | 观察按键（30 起弃用，改 `onGesture(AccessibilityGestureEvent)`） | 读输入框逐字内容（比 `TYPE_VIEW_TEXT_CHANGED` 更早介入）；探索式手势事件 |
| `node.isVisibleToUser()` | 26 | 节点可见性判定 | 比 `FLAG_INCLUDE_NOT_IMPORTANT_VIEWS` 更准的噪声过滤 |
| `node.refresh()` | 23 | 强刷节点缓存 | Android 13 前节点缓存陈旧的解法（轻记账同款）；30 后可用 `FLAG_INCLUDE_NOT_IMPORTANT_VIEWS` + refresh 组合 |
| `takeScreenshot()`（含异步 `TakeScreenshotCallback`） | 30 | 后台截屏（无需前台） | 截图反馈通道（已用）；异步回调版不阻塞解析线程 |
| `AccessibilityButtonController` | 30 | 无障碍按钮状态监听 | 辅助功能快捷键启停服务（小星的音量键快捷方式同类） |
| `SoftKeyboardController` | 26 | 查询/控制软键盘 | 手动补记时自动弹键盘 |
| `event.getChangeFeedback()` | 33 | 区分 content/structure/click 变化 | 精准过滤 2048 事件，减少无效解析（比小星的容器类名黑名单更系统） |
| `FLAG_REQUEST_TOUCH_EXPLORATION_MODE` + `passthroughRegion` | 34 | 触摸探索模式下指定区域透传手势 | 与本引擎共存时不干扰 TalkBack 用户 |
| `onAccessibilitySessionStarted(AccessibilitySessionInfo)` | 34 | 按会话感知服务生命周期（含 displayId） | 多屏/分屏场景正确绑定 display |

### 11.2 现有 hook 的替代映射

| Hook | 现在拿什么 | 无障碍替代 | 结论 |
| --- | --- | --- | --- |
| `alipay/WebViewHooker`（账单 WebView） | WebView 内数据 | `FLAG_REQUEST_ENHANCED_WEB_ACCESSIBILITY`（已开启）→ WebView 子树整体可读 | **可去 hook** |
| `alipay/MessageBoxHooker`、`RedPackageHooker` | 消息盒子/红包页数据 | 纯页面读取（它们本就是 Activity/Fragment 页面） | **可去 hook** |
| `wechat/WebViewHooker`、`PayToolsHooker`、`TransferHooker`、`RedPackageHooker` | 各页面数据 | 页面读取；半屏收银台需 `getWindows()` 全窗口枚举 | **可去 hook** |
| `android/NotificationHooker`（system_server 层拿完整 Notification） | 通知标题+内容+extras | `TYPE_NOTIFICATION_STATE_CHANGED` 事件（订阅后拿 title+text） | **大部分可去**；仅依赖 extras 深数据的场景保留 hook |
| `sms/SmsIntentHooker` | 短信 Intent | App 内 `SmsBroadcastReceiver` 已存在 | **可去 hook** |
| `wechat/DatabaseHooker`（后台读消息卡片 DB 推送） | 微信数据库变更 | 前台页面可读节点树；后台落库无等价物 → **模式 B 降级为通知事件覆盖**，完整 DB 通道仅模式 A 保留 | B 模式去 hook，A 模式保留 |
| `qianji/SideBar`、`Auto` | 钱迹自身 UI 增强 | 非采集场景 | 保留 |

### 11.3 设计落点

1. **快照层遍历 `getWindows()`**：`NodeSnapshot.windows: List<WindowSnapshot>`，每个 window 独立做结构指纹与规则匹配（微信半屏收银台 = 独立 window）；
2. **订阅 `TYPE_NOTIFICATION_STATE_CHANGED`**：作为通知通道的无障碍实现，进同一调度层（与窗口事件共用防抖与去重）；
3. **`canPerformGestures` + 动作原语**：`PageRule` 增加可选 `actions`（如 `{"onEnter": "click:查看账单"}`），采集引擎可自动导航到下一采集页；
4. **事件过滤用 `getChangeFeedback()`（API 33+）优先，低版本回退容器类名黑名单**；
5. **hook 模块降级为可选增强**：模式 B 下目标 App 内部零 hook（微信完全不 hook），hook 只剩系统级职责（保活/权限/通知）；纯无障碍（模式 C）即可完整记账，仅模式 A 保留微信 DB 等深度数据通道。

## 12. 三种运行模式与保活设计

> 用户按设备条件自选运行模式：

| 模式 | 前提 | 页面采集 | 数据通道 | 保活手段 |
| --- | --- | --- | --- | --- |
| **A. Xposed + hook** | LSPosed | hook 目标页 | hook（微信 DB、支付宝消息盒子…）+ 无障碍 | Xposed 层保活（§12.1） |
| **B. Xposed + 无障碍** | LSPosed | **无障碍**（不 hook 页面，**微信完全不 hook**） | 无障碍（页面节点树）+ 通知事件 + 短信；微信后台消息卡片降级为通知覆盖 | Xposed 层保活（§12.1，此时 hook 仅剩系统级：Notification/权限/保活） |
| **C. 无障碍（ADB 增强）** | 无 LSPosed | 无障碍 | 无障碍 + 通知 + 短信；ADB 补授权/免杀 | **纯框架层保活**（§12.2） |

模式 B 的意义：有 LSPosed 的用户也不必 hook 微信/支付宝——页面解析统一走规则引擎（热更、可反馈学习），**微信数据库通道整个让位**：前台页面靠节点树读取，后台消息卡片靠 `TYPE_NOTIFICATION_STATE_CHANGED` 通知事件覆盖（覆盖不了的深度数据留给模式 A）。Xposed 在 B 中只承担系统级职责（保活、权限、通知），不再深入目标 App 内部。

### 12.1 Xposed 层保活（模式 A/B：新增 hook 模块 `hooks/alive`）

LSPosed 模块的作用域在 **system_server**，恰好握有「谁被杀、谁被冻结」的全部决策点，可在框架内部直接替用户解决保活——用户无需手动加白、无需电池豁免弹窗：

| Hook 点 | 拦截对象 | 效果 |
| --- | --- | --- |
| `ActivityManagerService.killAppProcesses` / `killAppProcessesByName` / `killUid` | 「一键清理全部后台」「ROM 后台回收」的统一入口 | 过滤自身包名 → **划掉任务/清理内存都杀不掉** |
| `OomAdjuster.updateOomAdj*`（computeOomAdj 系列） | 进程优先级计算 | 给自身进程强设 foreground/persistent 级 adj → LMK 最后才轮到它 |
| `DeviceIdleController.isPowerSaveWhiteNative`（或白名单判定） | Doze 深度休眠 | 免冻结：息屏期间无障碍事件与看门狗照常工作 |
| `ActiveServices.scheduleServiceRestartLocked` + `START_STICKY` | 服务被拆后的重启 | 配合 manifest `persistent="true"`，进程被 LMK 杀掉后 AMS 自动拉起 |
| ROM 专有清理器（MIUI `PowerKeeperService`、ColorOS `AuraManager`、HarmonyOS `GameAssist` 等） | 各厂商私有查杀 | 它们的底层同样收敛到 `killUid`/adj 计算，上面两行已覆盖；个别 ROM 直接 hook 其清理入口兜底 |

**结论**：模式 A/B 下保活完全在 Xposed 层闭环——用户只需要开一次无障碍；模式 C（无 LSPosed）退回 12.2 的框架层保活栈。

### 12.2 框架层保活栈（模式 C 的兜底，四家竞品全用）

按「框架保证强度」从高到低：

1. **`android:persistent="true"`**（Manifest）：进程标记为持久进程——开机即由 framework 拉起，被杀（含 LMK）后 `ActivityManager` **自动重启进程**。这是最强保证，一木/轻记账/钱迹/小星四家全部声明。
2. **`android:stopWithTask="false"`**：任务卡片划掉不连带杀服务（四家同款）。
3. **`android:isAccessibilityTool="true"`**：声明为「无障碍工具」（TalkBack/随选朗读同级）。系统按工具类服务对待：不因「最近任务清除」卸载绑定，设置界面归入工具组，部分 ROM 的清理策略对其豁免。
4. **前台服务 `foregroundServiceType="specialUse"` + `startForeground()`**：常驻通知把进程 importance 提到 FGS 级；Android 14+ 需声明 `specialUse` 并给 `PROPERTY_SPECIAL_USE_FGS_SUBTYPE` 说明。四家全部如此。
5. **`BIND_ACCESSIBILITY_SERVICE` 系统绑定**：服务由 `AccessibilityManagerService`（system_server）绑定，进程 importance 天然高于普通后台进程——原生 Android 几乎不杀；被杀的元凶是国产 ROM（MIUI/ColorOS/HarmonyOS）的激进清理，靠上面 1–4 层对抗。
6. **1×1 保活微窗**（`TYPE_ACCESSIBILITY_OVERLAY`）：进程持有可见窗口 → 窗口侧提升调度优先级（钱迹/小星/一木同款；轻记账用 `TYPE_ACCESSIBILITY_OVERLAY` 确认窗顺带达成）。
7. **重启钩子**：
   - `onUnbind()` 返回 `true`（保留服务不销毁绑定记录）+ 自投递重启 Intent；
   - `onDestroy()` → `AlarmManager` 精确闹钟 5–10s 后 `startService` 自救；
   - `onTimeout(int)`：系统检测到长时间收不到事件的信号（小星用它上报 `service_timeout`），触发重连；
   - **开机自启**：`BOOT_COMPLETED` Receiver（项目已有）→ 拉起服务并恢复启用状态。
8. **看门狗**：`WorkManager` 周期任务（15 min）校验 `getEnabledAccessibilityServiceList` 中自身仍在列且 `instance != null`，否则重启/提示。应对「用户在设置里误关服务」。
9. **Doze 豁免**：`REQUEST_IGNORE_BATTERY_OPTIMIZATIONS`（模式 C 下也可由 ADB 授予，见 12.2），否则深度 Doze 会冻结进程（冻结非杀，亮屏恢复，但事件延迟明显）。

### 12.3 ADB 增强清单（模式 C 一次性执行）

| 命令 | 作用 |
| --- | --- |
| `adb shell cmd deviceidle whitelist +net.ankio.auto` | Doze 白名单（免冻结） |
| `adb shell pm grant net.ankio.auto android.permission.POST_NOTIFICATIONS` | 通知权限（FGS 通知可见） |
| `adb shell cmd appops set net.ankio.auto android:auto_start allow` | 厂商自启动放行（MIUI/ColorOS 系） |
| `adb shell settings put secure enabled_accessibility_services <pkg>/<svc>` | 免进设置页直接启用无障碍 |
| `adb shell dumpsys power \| grep mWakefulness`（诊断） | 确认息屏策略未冻结进程 |

### 12.4 当前 Manifest 差距（需补）

现有 `SelectToSpeakService` 声明**缺少** `persistent` / `stopWithTask` / `isAccessibilityTool` / `foregroundServiceType`，且服务内未调用 `startForeground`。补齐后模式 C 即具备与四家竞品同级的常驻能力；模式 B 在此基础上由 §12.1 的 Xposed hook 提供进程级免杀。

## 13. 实施路线

| 阶段 | 内容 | 验收 |
| --- | --- | --- |
| **P0** | NodeSnapshot + 声明式提取原语（含空间提取）+ 微信/支付宝/云闪付种子规则 + 跨页缓存 TTL | 三个头部 App 支付成功页识别率 ≥ 竞品 |
| **P1** | 确认窗自学习 `auto_map` + 节点反馈标注生成规则（L1 闭环） | 用户标注 2 步内产出可用规则 |
| **P2** | 截图反馈训练对 + AI 兜底 + 规则稳定提升（L3 → L1） | 任意新 App 首次识别后经 AI 可离线复用 |
| **P3** | 系统规则云端下发通道 + 18 App 种子库全量导入 + 921 短信规则上线 | 规则零发版热更 |