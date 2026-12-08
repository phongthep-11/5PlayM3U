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
        assertEquals(0.42f, defaults.splitTopFraction, 0.001f)
        assertEquals(SecondaryPaneMode.WEB2, defaults.secondaryPaneMode)
        assertEquals("https://www.google.com/maps", defaults.secondaryWebUrl)
    }

    @Test
    fun splitLayoutMathClampsDragsAndFormatsRatioLabels() {
        assertEquals(SplitLayoutMath.MIN_FRACTION, SplitLayoutMath.clampFraction(0.05f), 0.001f)
        assertEquals(SplitLayoutMath.MAX_FRACTION, SplitLayoutMath.clampFraction(0.95f), 0.001f)
        assertEquals(SplitPaneRatio.COMPACT_TOP.topWeight, SplitLayoutMath.clampFraction(Float.NaN), 0.001f)

        // Dragging down 100px on a 1000px portrait screen increases top fraction by +0.10
        assertEquals(0.52f, SplitLayoutMath.applyDragDelta(0.42f, deltaPx = 100f, totalSizePx = 1000f), 0.001f)
        // Dragging up beyond min clamps cleanly at 0.25
        assertEquals(0.25f, SplitLayoutMath.applyDragDelta(0.30f, deltaPx = -200f, totalSizePx = 1000f), 0.001f)
        // Zero/invalid container height returns safely clamped fraction
        assertEquals(0.50f, SplitLayoutMath.applyDragDelta(0.50f, deltaPx = 100f, totalSizePx = 0f), 0.001f)

        assertEquals("42:58", SplitLayoutMath.formatRatioLabel(0.42f))
        assertEquals("50:50", SplitLayoutMath.formatRatioLabel(0.50f))
        assertEquals("75:25", SplitLayoutMath.formatRatioLabel(0.99f))
    }

    @Test
    fun nightDimmerLevelCyclesAndCapsAlphaSafely() {
        assertEquals(NightDimmerLevel.LOW, NightDimmerLevel.OFF.next())
        assertEquals(NightDimmerLevel.MEDIUM, NightDimmerLevel.LOW.next())
        assertEquals(NightDimmerLevel.DEEP, NightDimmerLevel.MEDIUM.next())
        assertEquals(NightDimmerLevel.OFF, NightDimmerLevel.DEEP.next())

        assertEquals(0.0f, NightDimmerLevel.OFF.overlayAlpha, 0.001f)
        NightDimmerLevel.entries.forEach { level ->
            assertTrue("Dimmer alpha must stay <= 0.70 so screen remains readable", level.overlayAlpha in 0f..0.70f)
        }
        assertEquals(NightDimmerLevel.OFF, AppSettings().nightDimmerLevel)
    }

    @Test
    fun cinemaTimeFormatAndFitModesBehaveSafely() {
        assertEquals("0:00", CinemaTimeFormat.formatTimestamp(0L))
        assertEquals("0:00", CinemaTimeFormat.formatTimestamp(-15L))
        assertEquals("42:15", CinemaTimeFormat.formatTimestamp(42L * 60L + 15L))
        assertEquals("1:05:09", CinemaTimeFormat.formatTimestamp(3600L + 300L + 9L))

        assertEquals(0f, CinemaTimeFormat.progressFraction(0L, 0L), 0.001f)
        assertEquals(0.5f, CinemaTimeFormat.progressFraction(600L, 1200L), 0.001f)
        assertEquals(1.0f, CinemaTimeFormat.progressFraction(9999L, 1200L), 0.001f)

        assertEquals(WebCinemaFitMode.ZOOM, WebCinemaFitMode.FIT.next())
        assertEquals(WebCinemaFitMode.FILL, WebCinemaFitMode.ZOOM.next())
        assertEquals(WebCinemaFitMode.FIT, WebCinemaFitMode.FILL.next())
        assertTrue(AppSettings().redirectShieldEnabled)
    }
}
