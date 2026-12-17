package net.ankio.auto.service.ocr

internal object OcrWindow {
    private val excluded = setOf(
        "net.ankio.auto", "com.oplus.safecenter", "com.coloros.safecenter",
        "com.miui.securitycenter", "com.huawei.systemmanager",
        "com.vivo.permissionmanager", "com.samsung.android.lool",
        "com.google.android.permissioncontroller",
    )

    private val launchers = listOf(
        "com.google.android.apps.nexuslauncher",   // Google Pixel (Pixel Launcher)
        "com.sec.android.app.launcher",             // 三星 (One UI Home)
        "com.miui.home",                            // 小米/红米 (MIUI/HyperOS)
        "com.huawei.android.launcher",              // 华为 (HarmonyOS/EMUI)
        "com.hihonor.android.launcher",             // 荣耀 (MagicOS)
        "com.oppo.launcher",                        // OPPO (ColorOS)
        "com.bbk.launcher2",                        // vivo/iQOO (OriginOS - 早期及核心)
        "com.vivo.launcher",                        // vivo (部分海外版或新机型)
        "net.oneplus.launcher",                     // 一加 (氢OS/早期氧OS)
        "com.meizu.flyme.launcher",                 // 魅族 (Flyme)
        "com.motorola.launcher3",                   // 摩托罗拉
        "com.sonyericsson.home",                    // 索尼 (Xperia Home)
        "com.android.launcher3",                    // AOSP/原生安卓/类原生
        "com.android.launcher2",                    // 极老旧安卓原生版本
        "com.htc.launcher",                         // HTC (Sense)
        "com.lge.launcher",                         // LG
        "com.transsion.hilauncher",                 // 传音 (Tecno/Infinix)
        "com.nothing.launcher"                      // Nothing Phone
    )

    fun accepts(pkg: String?, self: String): Boolean {
        if (pkg.isNullOrBlank() || pkg == self) return false
        val name = pkg.lowercase()
        return name !in excluded && name != "android" && !name.startsWith("com.android.") &&
                "systemui" !in name && "settings" !in name && launchers.none { name.contains(it) }
    }

    fun update(previous: PageSignature?, pkg: String, className: String?): PageSignature {
        val activity = className?.takeUnless {
            it.isBlank() || it.startsWith("android.widget.") || it.startsWith("android.view.") ||
                    it.startsWith("android.inputmethodservice.") || it.endsWith("Dialog") ||
                    it.endsWith("PopupWindow")
        }
        if (activity == null && previous?.packageName == pkg) return previous
        return PageSignature(pkg, activity.orEmpty())
    }
}
