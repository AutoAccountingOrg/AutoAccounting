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
package net.ankio.auto.ui.screen.common

import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.dimensionResource
import androidx.compose.ui.unit.dp
import coil3.compose.AsyncImage
import net.ankio.auto.R

const val IMAGE_PREVIEW_TAG = "image_preview"

/** 图片预览：宽度撑满、高度受限、等比适配（data:base64 / URL 均可） */
@Composable
fun ImagePreview(src: String?, modifier: Modifier = Modifier) {
    AsyncImage(
        model = src?.ifBlank { null },
        contentDescription = null,
        contentScale = ContentScale.Fit,
        modifier = modifier.testTag(IMAGE_PREVIEW_TAG).fillMaxWidth()
            .heightIn(max = dimensionResource(R.dimen.image_preview_max_height))
            .clip(RoundedCornerShape(12.dp)),
    )
}
