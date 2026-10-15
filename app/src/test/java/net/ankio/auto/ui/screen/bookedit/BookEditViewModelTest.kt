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

import net.ankio.auto.R
import net.ankio.auto.testing.MainDispatcherRule
import org.ezbook.server.db.model.BookNameModel
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Rule
import org.junit.Test

class FakeBookEditRepository : BookEditRepository {
    val added = mutableListOf<BookNameModel>()
    val updated = mutableListOf<BookNameModel>()
    var fail = false
    override suspend fun add(book: BookNameModel) { if (fail) error("x"); added += book }
    override suspend fun update(book: BookNameModel) { if (fail) error("x"); updated += book }
}

class BookEditViewModelTest {
    @get:Rule val main = MainDispatcherRule()

    @Test fun validationAndScaling() {
        assertEquals(R.string.book_name_required, validateBookName(" "))
        assertEquals(R.string.book_name_too_long, validateBookName("x".repeat(21)))
        assertNull(validateBookName("日常"))
        assertEquals(512 to 256, BookIconEncoder.scaledSize(1024, 512))
        assertEquals(100 to 50, BookIconEncoder.scaledSize(100, 50))
    }

    @Test fun createRequiresName() {
        val repo = FakeBookEditRepository()
        val results = mutableListOf<BookEditResult>()
        val vm = BookEditViewModel(null, repo, results::add)
        vm.save()
        assertEquals(R.string.book_name_required, vm.nameError)
        vm.updateName(" 旅行 "); vm.updateIcon("data:x")
        assertNull(vm.nameError)
        vm.save()
        assertEquals("旅行", repo.added.single().name)
        assertEquals("data:x", repo.added.single().icon)
        assertEquals(BookEditResult(true, R.string.book_created_success), results.single())
    }

    @Test fun editFailure() {
        val repo = FakeBookEditRepository().apply { fail = true }
        val results = mutableListOf<BookEditResult>()
        val vm = BookEditViewModel(BookNameModel().apply { id = 2; name = "a" }, repo, results::add)
        assertEquals("a", vm.name)
        vm.save()
        assertEquals(BookEditResult(false, R.string.book_update_failed), results.single())
    }
}
