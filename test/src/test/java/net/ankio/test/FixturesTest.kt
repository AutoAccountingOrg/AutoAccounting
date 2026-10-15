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

package net.ankio.test

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.text.SimpleDateFormat
import java.util.Locale

/**
 * 校验 src/main/resources 下的场景数据：能被 BaseTest 正确加载，且同一场景的通知
 * 落在服务端转账识别（120s）/ 去重（300s）的默认时间窗口内，否则端到端测试必然失败。
 */
class FixturesTest {

    /** 复用 BaseTest.loadTestData 的加载逻辑 */
    private class Loader(private val file: String) : BaseTest() {
        override fun getConfig() = TestConfig(title = file, description = "", dataFile = file)
        fun load() = loadTestData(file)
    }

    private val scenarios = listOf(
        TransferTest().getConfig(),
        TransferAccountTest().getConfig(),
        MergeAccountTest().getConfig(),
        ConcurrentBillTest().getConfig(),
    )

    private val format = SimpleDateFormat("yyyy-MM-dd HH:mm:ss.SSS", Locale.CHINA)

    @Test
    fun everyScenarioFixtureLoads() {
        scenarios.forEach { config ->
            val items = Loader(config.dataFile).load()
            assertTrue("${config.dataFile} 为空", items.isNotEmpty())
            items.forEach { item ->
                assertTrue("${item.name} 缺少 app", item.app.isNotBlank())
                assertTrue("${item.name} type 非法: ${item.type}", item.type in setOf("DATA", "NOTICE"))
                assertTrue("${item.name} 缺少 data", item.data.size() > 0)
            }
        }
    }

    @Test
    fun transferScenariosFitTransferWindow() {
        listOf("test_data_transfer.json", "test_data_transfer_account.json").forEach { file ->
            assertTrue("$file 超出 120s 转账识别窗口", spanSeconds(file) <= 120)
        }
    }

    @Test
    fun mergeScenariosFitDedupWindow() {
        listOf("test_data_merge_account.json", "test_data_meituan.json", "test_data_didi.json").forEach { file ->
            assertTrue("$file 超出 300s 去重窗口", spanSeconds(file) <= 300)
        }
    }

    @Test
    fun transferFixtureHasThreeNotifications() {
        // 交行支出 + 招行还款 + 云闪付通知 → 期望合并为 1 条 Transfer
        assertEquals(3, Loader("test_data_transfer.json").load().size)
    }

    private fun spanSeconds(file: String): Long {
        val times = Loader(file).load().map { format.parse(it.timestamp)!!.time }
        return (times.max() - times.min()) / 1000
    }
}
