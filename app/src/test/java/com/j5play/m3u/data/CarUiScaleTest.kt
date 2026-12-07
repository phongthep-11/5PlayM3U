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
}
