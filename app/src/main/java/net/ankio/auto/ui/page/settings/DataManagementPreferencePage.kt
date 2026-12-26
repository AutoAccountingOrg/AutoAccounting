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

package net.ankio.auto.ui.page.settings

import android.content.Intent
import android.net.Uri
import android.os.Bundle
import androidx.activity.result.contract.ActivityResultContracts
import androidx.core.net.toUri
import androidx.lifecycle.lifecycleScope
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.launch
import net.ankio.auto.R
import net.ankio.auto.autoApp
import net.ankio.auto.export.BillExportFailure
import net.ankio.auto.export.BillExportScheduler
import net.ankio.auto.export.BillExporter
import net.ankio.auto.storage.Logger
import net.ankio.auto.storage.backup.BackupManager
import net.ankio.auto.storage.backup.BackupResult
import net.ankio.auto.storage.backup.RestoreManager
import net.ankio.auto.storage.backup.WebDAVManager
import net.ankio.auto.ui.activity.HomeActivity
import net.ankio.auto.ui.api.PrefsPage
import net.ankio.auto.ui.screen.prefs.DataManagementPrefs
import net.ankio.auto.ui.utils.ToastUtils
import net.ankio.auto.utils.PrefManager
import org.ezbook.server.constant.DefaultData
import java.time.LocalDate
import java.time.ZoneId

/** 数据管理设置：备份/恢复/WebDAV/账单导出 */
class DataManagementPreferencePage : PrefsPage() {
    override val titleRes = R.string.setting_title_data_management

    private val backupManager by lazy { BackupManager(requireContext()) }
    private val restoreManager by lazy { RestoreManager(requireContext()) }
    private var isBackupTriggered = false
    private var exportTesting = false

    private fun launchUi(block: suspend CoroutineScope.() -> Unit) = viewLifecycleOwner.lifecycleScope.launch(block = block)

    private fun toast(result: BackupResult<*>, okRes: Int) {
        when (result) {
            is BackupResult.Success<*> -> ToastUtils.info(getString(okRes))
            is BackupResult.Failure -> ToastUtils.error(result.message)
        }
        // 备份完成后立即刷新头部「上次备份」状态
        controller.invalidate()
    }

    private val restoreFileLauncher = registerForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        uri?.let { launchUi { toast(restoreManager.restoreFromLocal(it), R.string.restore_success) } }
    }

    private val backupFolderLauncher = registerForActivityResult(ActivityResultContracts.OpenDocumentTree()) { uri ->
        uri ?: return@registerForActivityResult
        saveBackupPath(uri)
        controller.invalidate()
        if (isBackupTriggered) {
            isBackupTriggered = false
            launchUi { toast(backupManager.createLocalBackup(), R.string.backup_success) }
        }
    }

    private val effects = object : DataManagementPrefs.Effects {
        override val exportTesting get() = this@DataManagementPreferencePage.exportTesting
        override fun backupLocal() {
            if (PrefManager.localBackupPath.isEmpty() || !hasAccessPermission()) {
                isBackupTriggered = true
                backupFolderLauncher.launch(null)
            } else launchUi { toast(backupManager.createLocalBackup(), R.string.backup_success) }
        }
        override fun restoreLocal() = restoreFileLauncher.launch(arrayOf("*/*"))
        override fun pickBackupFolder() = backupFolderLauncher.launch(null)
        override fun backupWebdav() {
            if (!DataManagementPrefs.isWebdavConfigured(DataManagementPrefs.store())) {
                ToastUtils.error(getString(R.string.setting_webdav_config_incomplete)); return
            }
            launchUi { toast(backupManager.createWebDAVBackup(), R.string.backup_success) }
        }
        override fun restoreWebdav() {
            if (!DataManagementPrefs.isWebdavConfigured(DataManagementPrefs.store())) {
                ToastUtils.error(getString(R.string.setting_webdav_config_incomplete)); return
            }
            launchUi {
                try {
                    val list = WebDAVManager().listLatest()
                    val latest = list.getOrNull()
                    when {
                        list.isFailure -> {
                            ToastUtils.error(DataManagementPrefs.webdavErrorMessage(requireContext(), list.exceptionOrNull()))
                            Logger.e("Failed to list WebDAV backups", list.exceptionOrNull())
                        }
                        latest != null -> toast(restoreManager.restoreFromWebDAV(requireActivity() as HomeActivity, latest), R.string.restore_success)
                        else -> ToastUtils.error(getString(R.string.backup_not_found))
                    }
                } catch (e: Exception) {
                    ToastUtils.error(DataManagementPrefs.webdavErrorMessage(requireContext(), e))
                    Logger.e("WebDAV restore failed", e)
                }
            }
        }
        override fun testExport() {
            this@DataManagementPreferencePage.exportTesting = true
            controller.invalidate()
            launchUi {
                try {
                    BillExporter.exportDay(LocalDate.now(ZoneId.of("Asia/Shanghai"))).fold(
                        onSuccess = { ToastUtils.info(getString(R.string.setting_bill_export_test_success, it.pulled, it.posted)) },
                        onFailure = {
                            val kind = (it as? BillExportFailure)?.kind ?: getString(R.string.unknown_error)
                            ToastUtils.error(getString(R.string.setting_bill_export_test_failed, kind))
                        },
                    )
                } finally {
                    this@DataManagementPreferencePage.exportTesting = false
                    controller.invalidate()
                }
            }
        }
        override fun exportToggled() = BillExportScheduler.configure(autoApp)
        override fun keepCountUpdated(count: Int) = ToastUtils.info(getString(R.string.setting_backup_keep_count_updated, count))
    }

    @androidx.compose.runtime.Composable
    override fun Header() {
        controller.version // 备份后刷新
        net.ankio.auto.ui.screen.prefs.BackupStatusCard(
            PrefManager.lastBackupTime, PrefManager.useWebdav,
            onLocal = effects::backupLocal,
            onNow = { if (PrefManager.useWebdav) effects.backupWebdav() else effects.backupLocal() },
        )
    }

    override fun createController() = DataManagementPrefs.controller(DataManagementPrefs.store(), effects)

    private fun saveBackupPath(uri: Uri) {
        PrefManager.localBackupPath = uri.toString()
        requireContext().contentResolver.takePersistableUriPermission(
            uri, Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_GRANT_WRITE_URI_PERMISSION)
    }

    private fun hasAccessPermission(): Boolean {
        val target = PrefManager.localBackupPath.ifEmpty { DefaultData.LOCAL_BACKUP_PATH }.toUri()
        return requireContext().contentResolver.persistedUriPermissions.any {
            it.uri == target && it.isReadPermission && it.isWritePermission
        }
    }
}
