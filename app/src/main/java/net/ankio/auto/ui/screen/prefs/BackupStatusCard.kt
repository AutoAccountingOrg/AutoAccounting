package net.ankio.auto.ui.screen.prefs

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import net.ankio.auto.R
import net.ankio.auto.ui.screen.common.DesignCard
import net.ankio.auto.ui.screen.common.StatusDot
import net.ankio.theme.AnkioTheme
import net.ankio.theme.compat.ThemePrimaryButton
import net.ankio.theme.compat.ThemeSecondaryButton
import net.ankio.theme.compat.ThemeText
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

object BackupStatusTags {
    const val CARD = "backup_status"
    const val LOCAL = "backup_status_local"
    const val NOW = "backup_status_now"
}

/** 设计稿「备份与恢复」头部：上次备份状态 + 本地备份 / 立即备份 两个按钮 */
@Composable
fun BackupStatusCard(lastBackup: Long, webdav: Boolean, onLocal: () -> Unit, onNow: () -> Unit) {
    val d = AnkioTheme.design
    Column(Modifier.padding(horizontal = d.dimens.pageMargin, vertical = 8.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        DesignCard(Modifier.fillMaxWidth().testTag(BackupStatusTags.CARD)) {
            Row(Modifier.padding(d.dimens.cardPadding), verticalAlignment = Alignment.CenterVertically) {
                StatusDot(if (lastBackup > 0) d.colors.success else d.colors.warning)
                Spacer(Modifier.width(10.dp))
                Column {
                    val title = if (lastBackup > 0) stringResource(R.string.backup_status_last,
                        SimpleDateFormat("yyyy-MM-dd HH:mm", Locale.getDefault()).format(Date(lastBackup)))
                    else stringResource(R.string.backup_status_never)
                    ThemeText(title, d.type.rowTitle, d.colors.text)
                    ThemeText(if (webdav) "WebDAV" else stringResource(R.string.backup_status_local_only), d.type.rowSub, d.colors.muted)
                }
            }
        }
        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            ThemeSecondaryButton(onClick = onLocal, text = stringResource(R.string.setting_backup_to_local),
                modifier = Modifier.weight(1f).testTag(BackupStatusTags.LOCAL))
            ThemePrimaryButton(onClick = onNow, text = stringResource(R.string.backup_status_now),
                modifier = Modifier.weight(1f).testTag(BackupStatusTags.NOW))
        }
    }
}
