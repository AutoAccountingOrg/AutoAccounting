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

package net.ankio.auto.ui.screen.tagedit

import net.ankio.auto.R
import net.ankio.auto.testing.MainDispatcherRule
import org.ezbook.server.db.model.TagModel
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test

class FakeTagEditRepository(var tag: TagModel? = null) : TagEditRepository {
    var groups = listOf("自定义")
    var taken = setOf<String>()
    var saveError: String? = null
    val saved = mutableListOf<TagModel>()
    override suspend fun get(id: Long) = tag
    override suspend fun groups() = groups
    override suspend fun nameAvailable(name: String, id: Long) = name !in taken
    override suspend fun save(tag: TagModel): String? { if (saveError == null) saved += tag; return saveError }
}

class TagEditViewModelTest {
    @get:Rule val main = MainDispatcherRule()

    @Test fun validation() {
        assertEquals(R.string.tag_name_required, validateTagName("  "))
        assertEquals(R.string.tag_name_too_long, validateTagName("x".repeat(51)))
        assertNull(validateTagName("ok"))
    }

    @Test fun suggestionsFilterAndDedupe() {
        val all = groupSuggestions(listOf("场景", "新组"), "")
        assertEquals(PREDEFINED_TAG_GROUPS + "新组", all)
        assertEquals(listOf("新组"), groupSuggestions(listOf("新组"), "新"))
        assertEquals(all, groupSuggestions(listOf("场景", "新组"), "场景"))
    }

    @Test fun createFlow() {
        val repo = FakeTagEditRepository().apply { taken = setOf("dup") }
        val events = mutableListOf<TagEditEvent>()
        val vm = TagEditViewModel(0, repo, events::add)
        assertFalse(vm.canSave)
        vm.updateName("dup")
        assertEquals(R.string.tag_name_exists, vm.nameError)
        vm.updateName(" 午餐 "); vm.updateGroup("餐饮")
        assertTrue(vm.canSave)
        vm.save()
        assertEquals("午餐", repo.saved.single().name)
        assertEquals(TagEditEvent.Saved(true), events.single())
    }

    @Test fun editLoadsAndErrors() {
        val t = TagModel().apply { id = 3; name = "a"; group = "g" }
        val repo = FakeTagEditRepository(t).apply { saveError = "boom" }
        val events = mutableListOf<TagEditEvent>()
        val vm = TagEditViewModel(3, repo, events::add)
        assertEquals("a", vm.name); assertEquals("g", vm.group)
        vm.save()
        assertEquals(TagEditEvent.Error("boom"), events.single())
        val missing = mutableListOf<TagEditEvent>()
        TagEditViewModel(9, FakeTagEditRepository(null), missing::add)
        assertEquals(TagEditEvent.LoadFailed, missing.single())
    }
}
