package net.ankio.auto.export

import android.app.AlarmManager
import androidx.work.WorkInfo
import androidx.work.WorkManager
import androidx.work.testing.WorkManagerTestInitHelper
import kotlinx.coroutines.runBlocking
import net.ankio.auto.testing.AppServerTestBase
import net.ankio.auto.testing.TestApp
import net.ankio.auto.utils.PrefManager
import org.ezbook.server.constant.BillState
import org.ezbook.server.db.model.BillInfoModel
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config
import java.time.LocalDate
import java.time.ZoneId
import java.time.ZonedDateTime

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35], application = TestApp::class)
class BillExportTest : AppServerTestBase() {
    private val day = LocalDate.of(2026, 10, 16)
    private val zone = ZoneId.of("Asia/Shanghai")

    private fun kind(): String = (drive { BillExporter.exportDay(day) }.exceptionOrNull() as BillExportFailure).kind

    private fun enable(url: String = "https://127.0.0.1:1/ingest", token: String = "t") {
        PrefManager.billExportEnabled = true; PrefManager.billExportUrl = url; PrefManager.billExportToken = token
    }

    @Test fun preconditionsAreReportedAsShortKinds() {
        PrefManager.billExportEnabled = false
        assertEquals("disabled", kind())
        enable(url = "http://nas.local/ingest")
        assertEquals("endpoint_must_be_https", kind())
        enable(token = " ")
        assertEquals("token_missing", kind())
    }

    @Test fun emptyDaySucceedsWithoutPostingAndCountsEveryState() {
        enable()
        val r = drive { BillExporter.exportDay(day) }.getOrThrow()
        assertEquals(listOf("Synced", "Edited", "Wait2Edit"), r.stateCounts.keys.toList())
        assertEquals(0, r.pulled); assertEquals(0, r.posted)
    }

    @Test fun pullsOnlyThatDayAndAbortsOnNetworkFailureWithCounts() {
        enable() // https://127.0.0.1:1 不可达
        val inDay = day.atTime(12, 0).atZone(zone).toInstant().toEpochMilli()
        val nextDay = day.plusDays(1).atTime(0, 0, 1).atZone(zone).toInstant().toEpochMilli()
        runBlocking {
            db.billInfoDao().insert(BillInfoModel().apply { time = inDay; money = 1.0; state = BillState.Synced })
            db.billInfoDao().insert(BillInfoModel().apply { time = inDay; money = 2.0; state = BillState.Edited })
            db.billInfoDao().insert(BillInfoModel().apply { time = nextDay; money = 3.0; state = BillState.Synced })
        }
        val f = drive { BillExporter.exportDay(day) }.exceptionOrNull() as BillExportFailure
        assertEquals("network_io", f.kind)
        assertEquals(mapOf("Synced" to 1, "Edited" to 1, "Wait2Edit" to 0), f.stateCounts)
        assertEquals(0, f.posted)
    }

    @Test fun schedulerAlarmsAndWorkFollowTheSwitch() {
        WorkManagerTestInitHelper.initializeTestWorkManager(app)
        val alarms = shadowOf(app.getSystemService(AlarmManager::class.java))
        enable()
        BillExportScheduler.configure(app)
        val times = alarms.scheduledAlarms.map {
            ZonedDateTime.ofInstant(java.time.Instant.ofEpochMilli(it.triggerAtTime), zone).let { t -> t.hour to t.minute }
        }.toSet()
        assertEquals(setOf(21 to 20, 0 to 30), times)
        assertTrue(alarms.scheduledAlarms.all { it.triggerAtTime > System.currentTimeMillis() })
        val periodic = WorkManager.getInstance(app).getWorkInfosForUniqueWork("bill-export-hourly").get()
        assertTrue(periodic.single().state.toString(), periodic.single().state in setOf(WorkInfo.State.ENQUEUED, WorkInfo.State.RUNNING))

        BillExportScheduler.enqueueImmediate(app, -1)
        assertEquals(1, WorkManager.getInstance(app).getWorkInfosForUniqueWork("bill-export-immediate").get().size)

        PrefManager.billExportEnabled = false
        BillExportScheduler.configure(app)
        assertEquals(0, alarms.scheduledAlarms.size)
        assertEquals(WorkInfo.State.CANCELLED, WorkManager.getInstance(app).getWorkInfosForUniqueWork("bill-export-hourly").get().single().state)
    }
}
