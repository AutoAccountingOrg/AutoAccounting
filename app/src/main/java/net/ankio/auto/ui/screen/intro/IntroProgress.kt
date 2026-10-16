package net.ankio.auto.ui.screen.intro

import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import net.ankio.auto.R
import net.ankio.theme.AnkioTheme
import net.ankio.theme.compat.ThemeText

/** 设计稿：引导步骤计数「第 N 步 / 共 M 步」与完成页摘要 */
object IntroProgress {
    const val STEP_TAG = "intro_step"
    const val SUMMARY_TAG = "intro_summary"

    /** 计数的步骤：首尾（欢迎/完成）不计 */
    val total: Int get() = IntroPage.entries.size - 2

    fun step(page: IntroPage): Int? =
        if (page == IntroPage.HOME || page == IntroPage.SUCCESS) null else page.ordinal

    fun summary(mode: String, app: String?, ai: String): String =
        listOfNotNull(mode, app?.takeIf { it.isNotBlank() }, ai).joinToString(" · ")
}

@Composable
fun IntroStepCounter(page: IntroPage) {
    val n = IntroProgress.step(page) ?: return
    ThemeText(
        stringResource(R.string.intro_step, n, IntroProgress.total),
        AnkioTheme.textStyles.body2, AnkioTheme.colorScheme.onSurfaceVariant,
        modifier = Modifier.fillMaxWidth().statusBarsPadding().padding(start = 24.dp, top = 8.dp).testTag(IntroProgress.STEP_TAG),
    )
}
