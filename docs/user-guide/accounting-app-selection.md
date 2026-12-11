---
publish_time: '2026-08-01 16:26'
title: 记账软件选择
description: AutoAccounting 支持的钱迹、一羽、一木、小星等记账软件适配情况与功能对比。
tags: [指南, 快速开始]
---

AutoAccounting 是账单信息采集插件，需要配合专业记账软件使用。

## 已支持软件

| 软件 | 兼容版本 | 下载 | 说明 |
|------|---------|------|------|
| [钱迹记账](https://qianjiapp.com/){target="_blank"} | 4.1.0+ | [应用宝](https://sj.qq.com/appdetail/com.mutangtech.qianji){target="_blank"} | [自动化接口](https://docs.qianjiapp.com/plugin/auto_tasker.html){target="_blank"} |
| [一羽记账](https://www.yiyujizhang.cn/){target="_blank"} | v6.3.2+ | [小米应用商店](https://m.app.mi.com/details?id=kylec.me.lightbookkeeping){target="_blank"} | [URL Scheme](https://doc.yiyujizhang.cn/#/doc/func/url-scheme){target="_blank"} |
| [一木记账](https://www.yimuapp.com/doc/index.html){target="_blank"} | — | [官网](https://www.pgyer.com/fqeh){target="_blank"} | [URL Scheme](https://www.yimuapp.com/doc/import/scheme-url.html){target="_blank"} |
| [小星记账](https://cxincx.com/){target="_blank"} | v3.5.0+ | [小米应用商店](https://m.app.mi.com/details?id=com.cxincx.xxjz){target="_blank"} | 需在扩展功能中开启 URL Scheme |

## 功能支持对比

| 功能 | 钱迹 OCR | 钱迹 Xposed | 一木 | 一羽 | 小星 |
|------|:------:|:------:|:------:|:------:|:------:|
| 多账本 | ✅ | ✅ | ✅ | ✅ | ✅ |
| 手续费 | ✅ | ✅ | ❌ | ✅ | ✅ |
| 优惠 | ✅ | ✅ | ❌ | ✅ | ❌ |
| 标签 | ❌ | ❌ | ✅ | ✅ | ✅ |
| 资产管理 | ✅ | ✅ | ✅ | ✅ | ✅ |
| 债务管理 | ❌ | ✅ | ❌ | ❌ | ❌ |
| 多币种 | ❌ | ❌ | ❌ | ❌ | ✅ |
| 支出计作报销 | ✅ | ✅ | ❌ | ✅ | ❌ |
| 收入报销 | ❌ | ✅ | ❌ | ❌ | ❌ |
| 退款 | ❌ | ✅ | ❌ | ❌ | ❌ |
| 同步资产/账本/分类 | ❌ | ✅ | ❌ | ❌ | ❌ |

::: tip 开发者
适配指南见 [工作原理](/developer-guide/architecture/principles)。已适配欢迎联系 ankio@ankio.net 加入列表。
:::
