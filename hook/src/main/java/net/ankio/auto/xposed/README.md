# 说明

## hooks文件夹


所有的hook逻辑均在这里。

### 新增Hook
每一个文件夹代表一个App的hook，例如：`微信`的hook，就写到`wechat`文件夹下，文件夹（包）的命名尽可能与App的英文名称一致。

每一个App的Hook必须实现`HookerManifest`接口，用于注册hook的入口。并在`Apps`中添加实例化代码。

对于App功能的hook代码，则需要继承`core/api/PartHooker`（带日志和 `analysisData`），并在`HookerManifest`中的`partHookers`注册。

> [!IMPORTANT]
> 1. 注意在`Apps`添加对应App的hook入口；
> 2. 在`res/values/arrays.xml` 添加对应需要hook的App的包名及注释；
> 3. 最后，请更新`hooks`文件夹中的`README.md`文件，简要说明每个hook的功能。

### Hook

Hook 框架（`HookerManifest`、`Hooker`、`AppRuntime`、Dex 适配等）全部来自 `:xposed` 子模块，用法见 `xposed/README.md`，不要在本模块里再写一份。`core` 目录只放自动记账自己的部分：入口配置、日志、数据上报、读取记账服务的设置。

所有Hook相关的操作建议使用`net.ankio.xposed.lib.hook.hook.Hooker`内的方法处理（包括loadClass)。

和字段/属性/反射相关的操作建议使用`XposedHelpers`处理。

> [!IMPORTANT]
> 本模块打 `legacy`（Xposed API 82）和 `modern`（libxposed API 102）两个包，业务代码共用一份。`XposedHelpers`、`XposedBridge`、`MethodHook`、`MethodHookParam` 一律从 `net.ankio.xposed.lib.bridge` 引入，**不要引 `de.robv.android.xposed`**，否则 modern 编译失败。
>
> 入口声明各放各的：`src/legacy`（Manifest meta-data、`assets/xposed_init`）、`src/modern`（`META-INF/xposed`）。新增要 Hook 的 App 时，`arrays.xml` 和 `src/modern/resources/META-INF/xposed/scope.list` 都要加。

### 日志

日志建议使用 `HookerManifest` 中的 `log` 方法，这样可以避免添加`TAG`。

日志一律用英文：首字母大写，半角标点，变量写成 `key=value`，不加 emoji 和前导空格，例如 `Sync bills, count=3`。Toast 等界面文案不受此限制。

## utils文件夹

工具类

## Apps

需要hook的实例