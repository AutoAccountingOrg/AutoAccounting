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

package net.ankio.auto.ui.screen.pagesig

import android.graphics.drawable.Drawable
import net.ankio.auto.service.ocr.PageSignature

/** 内存版仓库 */
class FakePageSignatureRepository(vararg initial: PageSignature) : PageSignatureRepository {
    val items = initial.toMutableList()
    override fun all() = items.toList()
    override fun remove(sig: PageSignature) { items.removeAll { it.key() == sig.key() } }
    override fun appLabel(packageName: String): Pair<String, Drawable?>? =
        if (packageName == "com.tencent.mm") "微信" to null else null
}
