/*
 * Copyright (C) 2026 ankio(ankio@ankio.net)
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

package net.ankio.auto.ui.screen.bookedit

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import android.util.Base64
import androidx.core.graphics.scale
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.ByteArrayOutputStream

/** 账本图标编码：缩放到 [maxSize] 内并转为 JPEG data URI */
object BookIconEncoder {
    const val MAX_SIZE = 512

    /** 按比例缩放后的尺寸；不放大 */
    fun scaledSize(w: Int, h: Int, maxSize: Int = MAX_SIZE): Pair<Int, Int> {
        val ratio = (maxSize.toFloat() / w).coerceAtMost(maxSize.toFloat() / h)
        return if (ratio < 1) (w * ratio).toInt() to (h * ratio).toInt() else w to h
    }

    /** 返回 data URI；图片无法解码时返回 null */
    suspend fun encode(context: Context, uri: Uri): String? = withContext(Dispatchers.IO) {
        val bitmap = context.contentResolver.openInputStream(uri)?.use { BitmapFactory.decodeStream(it) } ?: return@withContext null
        val (w, h) = scaledSize(bitmap.width, bitmap.height)
        val scaled = if (w != bitmap.width) bitmap.scale(w, h) else bitmap
        val out = ByteArrayOutputStream()
        scaled.compress(Bitmap.CompressFormat.JPEG, 80, out)
        "data:image/jpeg;base64," + Base64.encodeToString(out.toByteArray(), Base64.DEFAULT)
    }
}
