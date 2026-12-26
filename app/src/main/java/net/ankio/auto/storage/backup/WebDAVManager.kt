/*
 * Copyright (C) 2025 ankio(ankio@ankio.net)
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

package net.ankio.auto.storage.backup

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import net.ankio.auto.http.RequestsUtils
import net.ankio.auto.storage.Logger
import net.ankio.auto.utils.PrefManager
import okhttp3.Credentials
import org.ezbook.server.tools.runCatchingExceptCancel
import java.io.File

/**
 * WebDAV 管理器 - Linus式简化：一行代码搞定 URL
 * 只做一件事：上传/下载文件，不管UI，不管Toast
 */
class WebDAVManager {

    private val requestUtils = RequestsUtils()
    private val backupUrl: String

    init {
        // 一行搞定，没有特殊情况，没有条件判断
        backupUrl = "${PrefManager.webdavUrl.trim('/')}/AutoAccounting"

        // 设置认证
        requestUtils.addHeader(
            "Authorization",
            Credentials.basic(PrefManager.webdavUser, PrefManager.webdavPassword)
        )
    }

    /**
     * 上传文件，上传成功后自动清理旧备份
     */
    suspend fun upload(file: File, filename: String): Result<Unit> = withContext(Dispatchers.IO) {

        runCatchingExceptCancel {
            Logger.d("Backup url: $backupUrl")
            requestUtils.mkcol(backupUrl).getOrNull()
            requestUtils.put("$backupUrl/$filename", file).getOrThrow()
            Logger.d("Upload finished: $filename")
            // 上传成功后自动清理旧备份，保持用户配置的文件数量
            cleanupOldBackups()
            Unit
        }.onFailure {
            Logger.e("Upload failed: ${it.message}", it)
        }
    }

    /**
     * 下载文件，只管下载，不管其他
     * @return Result<Unit> 成功或失败
     */
    suspend fun download(filename: String, targetFile: File): Result<Unit> =
        withContext(Dispatchers.IO) {
            runCatchingExceptCancel {
                requestUtils.download("$backupUrl/$filename", targetFile).getOrThrow()
                Logger.d("Download finished: $filename")
            }.onFailure { Logger.e("Download failed: ${it.message}", it) }
        }

    /**
     * 列举最近一个备份文件
     * @return 最新的备份文件名，没有则返回null
     */
    suspend fun listLatest(): Result<String?> = withContext(Dispatchers.IO) {
        runCatchingExceptCancel {
            val files = requestUtils.dir(backupUrl).getOrThrow()
            files.filter { it.endsWith("." + BackupFileManager.SUFFIX) }
                .maxByOrNull { it }
        }.onFailure { Logger.w("Failed to get latest backup: ${it.message}") }
    }

    /**
     * 清理旧备份，只保留用户配置数量的文件
     * Linus式简化：上传后自动清理，用户无感知
     */
    private suspend fun cleanupOldBackups(): Result<Unit> = withContext(Dispatchers.IO) {
        runCatchingExceptCancel {
            val keepCount = PrefManager.backupKeepCount
            val files = requestUtils.dir(backupUrl).getOrThrow()
            val backupFiles = files.filter { it.endsWith("." + BackupFileManager.SUFFIX) }
                .sortedDescending()
            if (backupFiles.size > keepCount) {
                val filesToDelete = backupFiles.drop(keepCount)
                Logger.d("Clean WebDAV backups: keep=${keepCount}, delete=${filesToDelete.size}")
                var deletedCount = 0
                filesToDelete.forEach { filename -> if (deleteFile(filename).isSuccess) deletedCount++ }
                Logger.d("WebDAV backups cleaned: deleted=${deletedCount}")
            }
            Unit
        }.onFailure { Logger.w("Failed to clean old backups: ${it.message}") }
    }

    /**
     * 删除单个文件
     * @return 是否删除成功
     */
    private suspend fun deleteFile(filename: String): Result<Unit> = withContext(Dispatchers.IO) {
        runCatchingExceptCancel {
            requestUtils.delete("$backupUrl/$filename").getOrThrow()
            Unit
        }.onFailure { Logger.w("Failed to delete file: $filename - ${it.message}") }
    }
}
