# `shell/` 代码审计报告

审计基线：`0a827c9`，2026-12-13。范围为 `shell/lib/src/main` 的 4 个 Kotlin 源文件 + 1 个 AIDL，约 420 行（另含 demo app 与测试）；检查了 Shell 门面 → RootShell/ShizukuShell 两条执行链路的完整数据流与调用点。以下是有证据的发现，不声称逐行形式化验证。本次仅生成报告，未修改业务代码。未运行任何测试（root/Shizuku 路径需真机或已授权环境，本机不具备）。

## 需求理解

找出 shell 子模块里的重复实现、单行转发、无效防御代码和可能破坏现有行为的 bug，并给出最小、兼容的修正顺序。重点关注用户问到的「垃圾代码」与「性能问题」。

## 核心判断

**值得做。** 最严重的真实问题不是风格：`RootShell` 每次权限探测/执行都重新 spawn 一个 `su` 进程且从不关闭旧的（资源泄漏 + 每次都付一次 su 启动开销）；并且整条链路把命令失败吞成空串 `""`，调用方无法区分「命令成功但无输出」和「命令失败」——对依赖命令输出做规则解析的 AutoAccounting 是直接的正确性风险。

## 关键问题

* **数据结构：** `Shell` 同时持有 `RootShell`（持久 su 进程的 `process`/`writer` 状态）与 `ShizukuShell`（`companion` 静态 `mUserService` + 每实例 `serviceReady`）。root 侧的「持久 shell」状态被「每次调用重新 openShell」彻底破坏：同一份事实（当前 su 进程）被反复覆盖，旧进程无人持有也无人关闭。
* **复杂度：** 主要来自 `Shell.exec()` 的冗余分支 + 两条后端各自为政的错误/输出处理（root  trim、Shizuku 不 trim；root 有超时、Shizuku 无超时）。
* **最大风险：** 用户能踩到的最坏结果：① 长时间反复 exec 后 su 进程堆积（泄漏），设备越用越卡；② 一条失败的命令静默返回 `""`，上层把它当「成功且无输出」继续解析，产生错误结果。

## 详细发现

### 一、重复实现，优先处理

未发现逐字/结构性重复。RootShell 与 ShizukuShell 是同一职责（执行命令取输出）的两种**不同机制**（持久 su shell + EOF 标记轮询 vs `sh -c` + BufferedReader），属必要适配，不算重复。但二者对「输出格式」和「错误处理」的语义已分叉，见第四节。

### 二、单行包装与空层

4. **[P3] `Shell.rootExecCommand` / `shizukuExecCommand`（Shell.kt:61-66、74-79）**：仅 `Log.d` + `val data = xxx.execute(command); return data` + 一行被注释的 `// Log.d("命令执行结果",data)`。`val data = …; return data` 是纯搬运，应直接 `return …`；注释掉的是死代码。包装本身只多了一行日志，可保留日志但去掉冗余中间变量与注释。
5. **[P3] 死方法（全仓零调用，已搜调用点确认）**：`Shell.runAsRoot`（Shell.kt:141-144）、`Shell.runAsShizuku`（146-149）、`Shell.requestShizukuPermission`（94-96，纯转发）、`ShizukuShell.runCommand`（ShizukuShell.kt:78-85，执行后丢弃返回值）、`ShizukuShell.isReady`（93-94，与 `Shell.shizukuPermission` 逻辑重复）。主仓只用 `exec/rootPermission/shizukuPermission/checkPermission/requestPermission`。**注意**：这些是 JitPack 发布库的 public API，删除属破坏性变更——建议 `@Deprecated` 或确认无外部使用者后再删，不要默默删。

### 三、无效防御及吞错

6. **[P1] 全链路把失败吞成 `""`**：`RootShell.execute` 未 open 时 `return ""`（RootShell.kt:33）、catch 后 `return ""`（61-64）、超时返回半截输出且不报错（47-57）；`ShizukuShell.runAndGetOutput` 服务不可用 `?: return ""`、catch 后 `""`（ShizukuShell.kt:66、69-72）；`UserService.execCommand` catch 后返回半截/空（UserService.kt:50-54）。契约后果：su 启动失败、命令报错、Shizuku 未授权……对调用方全部表现为「成功且输出为空」。对要解析命令输出的上层是正确性 bug。最小修法：失败路径抛异常或返回带错误信号的结果，至少让「失败」与「空输出」可区分；`UserService.execCommand:31` 的 `isNullOrBlank` 是必要检查（AIDL 可空入参），保留。
7. **[P3] `ShizukuShell.isSupported`（ShizukuShell.kt:97）**：`getVersion() >= 11 && !Shizuku.isPreV11()` 中 `!isPreV11()` 与 `getVersion() >= 11` 语义重叠，冗余判断，删一个即可。

### 四、可能存在的 bug，按影响排序

8. **[P1，代码路径明确] `Shell.exec()` 在无 root 无 Shizuku 时挂起约 30s 并返回 `""`，而非文档所述抛异常**（Shell.kt:129-138）：`else if (!shizukuPermission())` 分支先 `requestPermission()`（异步、需用户交互授权）后**立即** `shizukuExecCommand`；后者 `ensureUserService` 绑定 Shizuku 服务，未安装/未授权时 `withTimeout(30_000)` 干等 30s 再返回 null→`""`。且 `else if (shizukuPermission())` 与其互斥穷尽，末尾 `error("no any shell permission")`（137）**不可达**。文档（29 行）说「否则抛出异常」，实现却挂起+吞错。最小修法：无能力时直接 `error(...)`（让 137 可达），去掉「先请求立即执行」分支；授权应交给调用方在异步回调后再 exec。
9. **[P2，代码路径明确] su 进程泄漏 + 每次调用重复 spawn**（RootShell.kt:14-26；Shell.kt:85、130、107-109）：`openShell()` 每次 `process = builder.start()` 覆盖旧引用，**不关闭旧 su 进程**；而 `rootPermission()`（=openShell）被 `exec()` 和 `checkPermission()` 每次调用。结果：每次 exec/探测都新 spawn 一个 su（fork+exec+授权检查，开销大），旧进程泄漏堆积。`RootShell` 的 `process`/`writer` 持久化设计被完全架空。最小修法：`openShell()` 幂等（已 open 且存活则复用）；或把「探测 root」与「打开持久 shell」分离，探测不应 spawn 持久进程。
10. **[P2] `RootShell.execute` 读取循环 O(n²)**（RootShell.kt:47-57）：每读 1024 字节就 `output.toString().contains(eofMarker)`（52 行），大输出下反复全量转字符串 → O(n²)；外加 `Thread.sleep(50)` 轮询。最小修法：在字节缓冲上找 EOF 标记，或记录已读位置增量匹配，避免每轮 `toString()`。
11. **[P2] Shizuku 执行路径无超时**（UserService.kt:30-55）：`ProcessBuilder.start()` + 读流 + `waitFor()` 全程无超时（对比 RootShell 有 10s）。一条挂起的命令会永久阻塞 Shizuku 服务线程与 AIDL 调用。最小修法：给读取/`waitFor` 加超时（与 root 侧对齐）。
12. **[P3] root 与 Shizuku 输出格式不一致**：`RootShell.execute` 末尾 `trim()`（RootShell.kt:60），`UserService.execCommand` 用 `appendLine` 保留行尾换行（UserService.kt:44）。同一个 `Shell.exec()` 契约，走 root 与走 Shizuku 的返回文本尾 whitespace 不同，依赖精确输出的调用方会踩坑。
13. **[P3] `ShizukuShell` 静态服务引用 + 无解绑**（ShizukuShell.kt:119-121、103-117）：`mUserService` 是 `companion`（跨实例共享，可能与别的 packageName 绑定混用），`serviceReady` 却是每实例；且全程无 `unbindService`/close，UserService 绑定后不释放。
14. **[P3] `ensureUserService` 一次失败永久失效**（ShizukuShell.kt:38-60、104-116）：`onServiceConnected` 中 `pingBinder()==false` 时 `serviceReady.complete(null)`；此后 `serviceReady.isCompleted` 为 true 跳过重绑，`await()` 永远返回 null（除非触发 `onServiceDisconnected`，但未连上就不会触发）。一次瞬时绑定失败即让该实例的 Shizuku 路径永久不可用。
15. **[P3] `RootShell.close()` 异常时跳过 destroy**（RootShell.kt:70-82）：`writer?.write("exit")` 抛异常会跳过后面的 `process?.destroy()`，进程泄漏。最小修法：`destroy` 放 `finally`。
16. **[P3] 垃圾测试**：`ShellTest.kt`（**未跟踪**、类名 `ShellPermissionTest` 与文件名不符）对返回 `Boolean` 的 `checkPermission()/rootPermission()` 做 `assertNotNull`——Kotlin 非空 Boolean 恒非 null，断言恒真、无意义；`ExampleUnitTest`（`2+2=4`）与 `ExampleInstrumentedTest` 为 IDE 样板。建议要么删样板，要么写真能钉住行为的测试（如 EOF 标记解析、超时路径）。

## Linus 式方案

1. 先修 P1 正确性：① `Shell.exec()` 无能力时直接抛异常（让末尾 `error` 可达），删掉「请求权限后立即执行」分支；② 让命令失败可被调用方识别（抛异常或返回带错误信号的结果），不再一律 `""`。
2. 再修 P2 资源/性能：① `openShell()` 幂等复用，杜绝 su 进程重复 spawn 与泄漏；② `RootShell.execute` 去掉循环内 `toString()`（改在字节流上找 EOF 标记）；③ Shizuku 执行路径补超时，与 root 对齐。
3. 最后清理 P3：统一两条后端的输出 trim 语义；`openShell`/`close` 用 `finally` 保证释放；删除或 `@Deprecated` 零调用死方法（注意 public API 兼容性）；删冗余 `isPreV11` 判断；清理样板/无效测试。不要为去重引入新的 Manager/Factory。

## 代码检查

**语法：** ⚠️ 未编译验证（报告阶段只读）。所有发现均基于源码静态阅读与全仓调用点 grep。

**逻辑：** ⚠️ `Shell.exec()` 的不可达 `error` 与「请求后立即执行」分支为明确逻辑缺陷（路径可达）；其余吞错/泄漏为路径审计结论，未做故障注入复现。

**兼容性：** ✅ 本次未改代码。修复时必须保持：`Shell.exec/runAsRoot/runAsShizuku/checkPermission/requestPermission/rootPermission/shizukuPermission/close` 的公开签名、`IUserService.aidl` 的事务号（`destroy=16777114`、`execCommand=1`）、以及「优先 root 其次 Shizuku」的既有调度顺序。

验证记录：未运行测试（root/Shizuku 需真机或已授权环境）。死代码结论来自全仓 grep（`runAsRoot/runAsShizuku/runCommand/requestShizukuPermission/isReady` 在主仓与 shell 内均 0 调用）。

## 过度设计

**🟡 可接受。** 双后端（root/Shizuku）抽象本身合理，不是过度设计；但 `RootShell` 的「持久 shell」状态设计意图与「每次重新 openShell」的实际用法互相矛盾，属设计与实现脱节，而非堆砌。整体代码量克制，无明显过度封装。
