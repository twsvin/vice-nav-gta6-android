package com.vicenav.gta6

import com.vicenav.gta6.data.MapDayNightMode
import com.vicenav.gta6.data.UserSettings
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class DayNightModeTest {

    @Test
    fun defaultSettingIsAuto() {
        assertEquals(MapDayNightMode.AUTO, UserSettings().mapDayNightMode)
    }

    @Test
    fun testA_manualDayOverridesSystemDark() {
        assertTrue(MapDayNightMode.DAY.resolveIsDay(isSystemInDarkTheme = true))
        assertTrue(MapDayNightMode.DAY.resolveIsDay(isSystemInDarkTheme = false))
    }

    @Test
    fun testB_manualNightOverridesSystemLight() {
        assertFalse(MapDayNightMode.NIGHT.resolveIsDay(isSystemInDarkTheme = false))
        assertFalse(MapDayNightMode.NIGHT.resolveIsDay(isSystemInDarkTheme = true))
    }

    @Test
    fun testC_autoFollowsSystemDarkAndLightImmediately() {
        assertTrue(MapDayNightMode.AUTO.resolveIsDay(isSystemInDarkTheme = false))
        assertFalse(MapDayNightMode.AUTO.resolveIsDay(isSystemInDarkTheme = true))
    }
}
