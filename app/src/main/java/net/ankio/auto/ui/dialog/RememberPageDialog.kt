/*
 * Copyright (C) 2025 ankio(ankio@ankio.net)
 * Licensed under the Apache License, Version 3.0 (the "License");
 * you may not use this file except in compliance with the License.
 * You may obtain a copy of the License at
 *
 *         http://www.apache.org/licenses/LICENSE-3.0
 *
 *  Unless required by applicable law or agreed to in writing, software
 *  distributed under the License is distributed on an "AS IS" BASIS,
 *  WITHOUT WARRANTIES OR CONDITIONS OF ANY KIND, either express or implied.
 *  See the License for the specific language governing permissions and
 *   limitations under the License.
 */

package net.ankio.auto.ui.dialog

import android.content.Context
import net.ankio.auto.R
import net.ankio.auto.service.ocr.PageSignature
import net.ankio.auto.service.ocr.PageSignatureManager
import net.ankio.auto.ui.api.BaseSheetDialog
import net.ankio.auto.ui.utils.ToastUtils

/** OCR 识别后询问是否记住当前页面（Compose 弹窗，经 BottomSheetDialogBuilder 渲染） */
object RememberPageDialog {

    /** 无包名时不弹；活动名为空时用占位文本 */
    fun displayName(activityName: String, unknown: String) = activityName.ifBlank { unknown }

    fun signature(packageName: String, activityName: String, fingerprint: String) =
        PageSignature(packageName = packageName, activityName = activityName, structureFingerprint = fingerprint)

    fun show(context: Context, packageName: String, activityName: String, structureFingerprint: String = "") {
        if (packageName.isBlank()) return
        val name = displayName(activityName, context.getString(R.string.ocr_remember_page_activity_unknown))
        BaseSheetDialog.create<BottomSheetDialogBuilder>(context)
            .setTitleInt(R.string.ocr_remember_page_title)
            .setMessage(context.getString(R.string.ocr_remember_page_message, name))
            .setPositiveButton(R.string.ocr_remember_page_confirm) { _, _ ->
                PageSignatureManager.add(signature(packageName, activityName, structureFingerprint))
                ToastUtils.info(context.getString(R.string.ocr_remember_page_success))
            }
            .setNegativeButton(android.R.string.cancel, null)
            .show()
    }
}
