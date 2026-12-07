package com.j5play.m3u.data

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class CarUiScaleTest {

    @Test
    fun carUiScaleMultipliersAndDefaultZoomsAreOrdered() {
        assertTrue(CarUiScale.STANDARD.uiMultiplier < CarUiScale.LARGE.uiMultiplier)
        assertTrue(CarUiScale.LARGE.uiMultiplier < CarUiScale.EXTRA_LARGE.uiMultiplier)
        assertTrue(CarUiScale.STANDARD.defaultWebZoom < CarUiScale.LARGE.defaultWebZoom)
        assertTrue(CarUiScale.LARGE.defaultWebZoom < CarUiScale.EXTRA_LARGE.defaultWebZoom)
    }

    @Test
    fun videoAspectModeCyclesCleanly() {
        assertEquals(VideoAspectMode.ZOOM, VideoAspectMode.FIT.next())
        assertEquals(VideoAspectMode.FILL, VideoAspectMode.ZOOM.next())
        assertEquals(VideoAspectMode.FIT, VideoAspectMode.FILL.next())
    }

    @Test
    fun splitPaneRatioCyclesCleanlyAndSumsToOne() {
        assertEquals(SplitPaneRatio.BALANCED, SplitPaneRatio.COMPACT_TOP.next())
        assertEquals(SplitPaneRatio.LARGE_TOP, SplitPaneRatio.BALANCED.next())
        assertEquals(SplitPaneRatio.COMPACT_TOP, SplitPaneRatio.LARGE_TOP.next())

        SplitPaneRatio.entries.forEach { ratio ->
            assertEquals(1.0f, ratio.topWeight + ratio.bottomWeight, 0.001f)
            assertTrue(ratio.topWeight > 0.3f && ratio.bottomWeight > 0.3f)
        }
    }

    @Test
    fun defaultAppSettingsHaveSafeSplitViewDefaults() {
        val defaults = AppSettings()
        assertEquals(SplitPaneRatio.COMPACT_TOP, defaults.splitPaneRatio)
        assertEquals(SecondaryPaneMode.WEB2, defaults.secondaryPaneMode)
        assertEquals("https://www.google.com/maps", defaults.secondaryWebUrl)
    }
}
