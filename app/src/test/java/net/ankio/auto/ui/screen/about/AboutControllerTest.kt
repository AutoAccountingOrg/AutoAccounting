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

package net.ankio.auto.ui.screen.about

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class RecordingEffects : AboutEffects {
    val log = mutableListOf<String>()
    override fun openUrl(url: String) { log += "url:$url" }
    override fun sendMail(uri: String) { log += "mail:$uri" }
    override fun copy(text: String) { log += "copy:$text" }
    override fun markHelpRead() { log += "help" }
}

class AboutControllerTest {
    private fun entry(key: String) = AboutController.sections.flatMap { it.entries }.first { it.key == key }
    private val fx = RecordingEffects()
    private val c = AboutController({ "s$it" }, fx)

    @Test fun keysUniqueAndComplete() {
        val keys = AboutController.sections.flatMap { it.entries }.map { it.key }
        assertEquals(13, keys.size)
        assertEquals(keys.size, keys.toSet().size)
    }

    @Test fun officialWebsiteMarksHelpThenOpens() {
        c.onClick(entry("officialWebsite"))
        assertEquals("help", fx.log[0])
        assertTrue(fx.log[1].startsWith("url:"))
    }

    @Test fun wechatCopiesAndContactMails() {
        c.onClick(entry("authorWechat")); c.onClick(entry("authorContact"))
        assertTrue(fx.log[0].startsWith("copy:"))
        assertTrue(fx.log[1].startsWith("mail:"))
    }
}
