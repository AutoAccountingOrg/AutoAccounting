package net.ankio.auto.utils

import android.app.UiModeManager
import org.junit.Assert.assertEquals
import org.junit.Test

class NightModeTest {
    @Test fun mapsThemeSettingsToUiModeManager() {
        assertEquals(UiModeManager.MODE_NIGHT_YES, NightMode.toUiMode(2))
        assertEquals(UiModeManager.MODE_NIGHT_NO, NightMode.toUiMode(1))
        assertEquals(UiModeManager.MODE_NIGHT_AUTO, NightMode.toUiMode(-1))
    }
}
