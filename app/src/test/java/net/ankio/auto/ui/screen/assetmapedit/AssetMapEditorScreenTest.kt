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
package net.ankio.auto.ui.screen.assetmapedit

import android.app.Application
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performSemanticsAction
import androidx.compose.ui.test.performTextReplacement
import net.ankio.auto.testing.TestTheme
import net.ankio.auto.testing.field
import org.ezbook.server.db.model.AssetsMapModel
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35], application = Application::class)
class AssetMapEditorScreenTest {
    @get:Rule val compose = createComposeRule()

    @Test fun commitValidates() {
        val s = AssetMapEditorState(AssetsMapModel())
        s.raw = "x"; assertNull(s.commit())
        s.target = "Card"; s.regex = true
        val m = s.commit()!!
        assertEquals(listOf("x", "Card"), listOf(m.name, m.mapName)); assertTrue(m.regex)
    }

    @Test fun uiEditsAndCallbacks() {
        val s = AssetMapEditorState(AssetsMapModel().apply { name = "a"; mapName = "B" })
        val log = mutableListOf<String>()
        compose.setContent { TestTheme { AssetMapEditor(s, { log += "pick" }, { log += "cancel" }, { log += "save" }) } }
        compose.field(AssetMapEditorTags.RAW).performTextReplacement("raw2")
        compose.onNodeWithTag(AssetMapEditorTags.TARGET).performSemanticsAction(SemanticsActions.OnClick)
        compose.onNodeWithTag(AssetMapEditorTags.SAVE).performSemanticsAction(SemanticsActions.OnClick)
        assertEquals("raw2", s.raw)
        assertEquals(listOf("pick", "save"), log)
    }
}
