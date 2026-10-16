package net.ankio.auto.storage.backup

import kotlinx.coroutines.runBlocking
import net.ankio.auto.exceptions.RestoreBackupException
import net.ankio.auto.storage.ZipUtils
import net.ankio.auto.testing.AppServerTestBase
import net.ankio.auto.testing.TestApp
import net.ankio.auto.utils.PrefManager
import okhttp3.mockwebserver.Dispatcher
import okhttp3.mockwebserver.MockResponse
import okhttp3.mockwebserver.RecordedRequest
import org.ezbook.server.db.Db
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Assert.fail
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.io.File

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35], application = TestApp::class)
class BackupRoundTripTest : AppServerTestBase() {

    private fun setting(k: String) = runBlocking { Db.get().settingDao().query(k)?.value }

    @Test fun packThenRestoreBringsDatabaseBack() = runBlocking {
        db.settingDao().set("marker", "before-backup")
        val out = File(app.cacheDir, "b.pk").apply { delete() }
        drive { BackupFileManager(app).packData(out.absolutePath) }

        val unz = File(app.cacheDir, "chk").apply { deleteRecursively() }
        ZipUtils.unzip(out.absolutePath, unz.absolutePath)
        val index = unz.resolve("auto.index").readText()
        assertTrue(index, index.contains("\"version\":${BackupFileManager.SUPPORT_VERSION}"))
        assertTrue(unz.resolve("auto.db").length() > 0)

        db.settingDao().set("marker", "after-backup")
        drive { BackupFileManager(app).unpackData(out) }
        assertEquals("before-backup", setting("marker"))
        assertTrue("source archive consumed", !out.exists())
    }

    @Test fun rejectsTooOldBackup() = runBlocking {
        val dir = File(app.cacheDir, "old").apply { deleteRecursively(); mkdirs() }
        dir.resolve("auto.index").writeText("""{"version":100,"versionName":"1.0"}""")
        val zip = File(app.cacheDir, "old.pk").apply { delete() }
        ZipUtils.zipAll(dir, zip.absolutePath, excludeRootDir = true)
        try {
            drive { BackupFileManager(app).unpackData(zip) }; fail("expected rejection")
        } catch (e: RestoreBackupException) {
            assertTrue(e.message!!, e.message!!.contains("1.0"))
        }
    }

    @Test fun webdavBackupUploadsAndMapsAuthErrors() = runBlocking {
        val puts = mutableListOf<String>()
        var auth = true
        license.dispatcher = object : Dispatcher() {
            override fun dispatch(request: RecordedRequest): MockResponse {
                if (!auth) return MockResponse().setResponseCode(401)
                if (request.method == "PUT") puts += request.path!!
                return MockResponse().setResponseCode(if (request.method == "PROPFIND") 207 else 201)
                    .setBody("<d:multistatus xmlns:d=\"DAV:\"></d:multistatus>")
            }
        }
        PrefManager.webdavUrl = license.url("/dav").toString()
        PrefManager.webdavUser = "u"; PrefManager.webdavPassword = "p"
        val ok = drive { BackupManager(app).createWebDAVBackup() }
        assertTrue(ok.toString(), ok is BackupResult.Success)
        assertTrue(puts.toString(), puts.any { it.endsWith(".pk") })

        auth = false
        val bad = drive { BackupManager(app).createWebDAVBackup() }
        assertTrue(bad.toString(), bad is BackupResult.Failure && bad.message.contains("401"))
    }

    @Test fun localBackupWithoutPermissionFailsFast() = runBlocking {
        PrefManager.localBackupPath = "content://x/tree/none"
        val r = drive { BackupManager(app).createLocalBackup() }
        assertTrue(r is BackupResult.Failure)
    }
}
