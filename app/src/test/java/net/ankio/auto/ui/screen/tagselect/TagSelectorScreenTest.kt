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
package net.ankio.auto.ui.screen.tagselect

import android.app.Application
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performSemanticsAction
import kotlinx.coroutines.runBlocking
import net.ankio.auto.testing.TestTheme
import org.ezbook.server.db.model.TagModel
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

private fun tag(n: String, g: String = "") = TagModel().apply { name = n; group = g }

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35], application = Application::class)
class TagSelectorScreenTest {
    @get:Rule val compose = createComposeRule()

    @Test fun groupsMergeUnknownTags() {
        val g = groupTags(listOf(tag("a", "G"), tag("b"), tag("c", "G")), listOf("a", "zz"))
        assertEquals(listOf("G" to listOf("a", "c"), "其他" to listOf("b", "zz")), g)
    }

    @Test fun limitEnforced() {
        var hit = 0
        val s = TagSelectorState((1..8).map { "t$it" }, { emptyList() }) { hit = it }
        s.toggle("x"); assertEquals(8, s.selected.size); assertEquals(8, hit)
        s.toggle("t1"); s.toggle("x"); assertEquals(true, "x" in s.selected)
    }

    @Test fun toggleAndConfirm() {
        val s = TagSelectorState(listOf("a"), { listOf(tag("a"), tag("b")) }).also { runBlocking { it.refresh() } }
        var got: List<String>? = null
        compose.setContent { TestTheme { TagSelector(s) { got = it } } }
        compose.onNodeWithTag(TagSelectorTags.tag("a")).performSemanticsAction(SemanticsActions.OnClick)
        compose.onNodeWithTag(TagSelectorTags.tag("b")).performSemanticsAction(SemanticsActions.OnClick)
        compose.onNodeWithTag(TagSelectorTags.OK).performSemanticsAction(SemanticsActions.OnClick)
        assertEquals(listOf("b"), got)
    }
}
