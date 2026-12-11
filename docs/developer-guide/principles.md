---
publish_time: '2026-08-01 16:26'
title: 工作原理
description: 了解 AutoAccounting 的整体架构、服务层与应用层职责划分，以及 API 通信机制。
tags: [原理, 开发者]
---

AutoAccounting 分为==应用层==与==服务层==：前者负责界面交互，后者负责账单采集与分析。

```mermaid
flowchart LR
    A[微信/支付宝/SMS/通知] --> B[服务层采集]
    B --> C[规则/AI分析]
    C --> D[生成账单弹窗]
    D --> E[同步至记账软件]
    F[第三方应用] -.->|API 调用| B
```

## 整体架构

| 层级 | 职责 | 运行进程 |
| ---- | ---- | -------- |
| 应用层 | 向用户提供界面与交互 | 普通 App 进程 |
| 服务层 | 采集与分析账单数据 | Xposed：`com.android.phone` / `com.android.bluetooth`；LSPatch/OCR：`net.ankio.auto` |

## 服务层

服务层是一个本地 Web 服务，默认监听端口 `52045`。第三方应用通过该端口调用 API。

> [!TIP]
> 调试模式下，服务层允许局域网内任意 IP 访问。

| 模式 | 地址 |
| ---- | ---- |
| 本地 | `http://127.0.0.1:52045` |
| 局域网（调试） | `http://<设备IP>:52045` |

完整接口见 [API 接口列表](/developer-guide/api/_index)。

## 下一步

若要开发记账应用并接入 AutoAccounting，请阅读 [开发者接入指南](/developer-guide/architecture/implementation-guide)。
