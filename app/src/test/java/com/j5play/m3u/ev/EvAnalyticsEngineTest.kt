package com.j5play.m3u.ev

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test

class EvAnalyticsEngineTest {

    private val defaultProfile = EvVehicleProfile(
        vehicleName = "JAECOO 5 EV",
        batteryCapacityKwh = 60.9,
        reservePercent = 20,
        electricityRateBahtPerKwh = 4.5,
        currentSocPercent = 80,
        baselineKmPerPercent = 4.0
    )

    @Test
    fun computesBaselineRangeWithCustomizableReservePercent() {
        val est20 = EvAnalyticsEngine.computeRangeEstimate(defaultProfile, emptyList())
        assertFalse(est20.isLearnedFromTrips)
        assertEquals(60, est20.usablePercent)
        assertEquals(240, est20.usableRangeKm)
        assertEquals(320, est20.totalRangeKm)

        val est10 = EvAnalyticsEngine.computeRangeEstimate(
            defaultProfile.copy(reservePercent = 10),
            emptyList()
        )
        assertEquals(70, est10.usablePercent)
        assertEquals(280, est10.usableRangeKm)
    }

    @Test
    fun learnsRealWorldKmPerPercentFromLast30DaysTrips() {
        val now = 1_700_000_000_000L
        val trips = listOf(
            EvTripRecord(
                endedAtMillis = now - 3_600_000L,
                distanceKm = 36.0,
                startSocPercent = 90,
                endSocPercent = 80,
                avgSpeedKmh = 52.0,
                durationSeconds = 2500L
            ),
            EvTripRecord(
                endedAtMillis = now - 86_400_000L,
                distanceKm = 32.0,
                startSocPercent = 80,
                endSocPercent = 70,
                avgSpeedKmh = 68.0,
                durationSeconds = 1800L
            )
        )
        // Total: 68 km / 20% = 3.4 km per 1%
        val est = EvAnalyticsEngine.computeRangeEstimate(defaultProfile, trips, nowMillis = now)
        assertTrue(est.isLearnedFromTrips)
        assertEquals(3.4, est.learnedKmPerPercent, 0.01)
        // Usable 60% * 3.4 = 204 km
        assertEquals(204, est.usableRangeKm)
    }

    @Test
    fun computesDashboardSummarySpeedBandsAnd7dVs30dDelta() {
        val now = 1_700_000_000_000L
        val oldTrip = EvTripRecord(
            endedAtMillis = now - (15L * 24L * 3_600_000L),
            distanceKm = 30.0,
            startSocPercent = 80,
            endSocPercent = 70,
            avgSpeedKmh = 80.0,
            durationSeconds = 1400L,
            ecoScore = 82
        )
        val recentTrip = EvTripRecord(
            endedAtMillis = now - 1_000_000L,
            distanceKm = 36.0,
            startSocPercent = 90,
            endSocPercent = 80,
            avgSpeedKmh = 50.0,
            maxSpeedKmh = 78.0,
            durationSeconds = 2600L,
            hardBrakeCount = 1,
            hardAccelCount = 2,
            ecoScore = 90,
            speedBandSeconds = mapOf(EvSpeedBand.BAND_45_55.key to 2600L),
            speedBandKm = mapOf(EvSpeedBand.BAND_45_55.key to 36.0),
            costBaht = 27.4
        )

        val summary = EvAnalyticsEngine.computeDashboardSummary(
            profile = defaultProfile,
            trips = listOf(recentTrip, oldTrip),
            charges = emptyList(),
            nowMillis = now
        )

        assertTrue(defaultProfile.lightDashboardTheme)
        assertEquals(7, summary.daily7dPoints.size)
        assertEquals(1, summary.drivingDaysIn7d)
        assertEquals(36.0, summary.todayDistanceKm, 0.01)
        assertEquals(78.0, summary.todayMaxSpeedKmh, 0.01)
        assertEquals(10, summary.todaySocUsedPercent)
        assertEquals(90, summary.avgEcoScore)
        assertEquals(1, summary.totalHardBrakes7d)
        assertEquals(2, summary.totalHardAccels7d)
        val todayPoint = summary.daily7dPoints.last()
        assertTrue(todayPoint.isToday)
        assertEquals(3.6, todayPoint.kmPerPercent!!, 0.01)
        assertEquals(90, todayPoint.ecoScore)
        assertEquals(5, summary.speedZoneShares.size)
        assertTrue(summary.speedZoneShares.any { it.sharePercent > 0 && it.minutes > 0 })
        // 7d = 3.6 km/%, 30d = 66/20 = 3.3 km/% -> positive improvement (~+9.1%)
        assertNotNull(summary.efficiencyDeltaPercent)
        assertTrue(summary.efficiencyDeltaPercent!! > 5.0)
        val band45 = summary.speedBandMetrics.first { it.band == EvSpeedBand.BAND_45_55 }
        assertEquals(3.6, band45.kmPerPercent7d!!, 0.01)
    }

    @Test
    fun estimatesChargeTimeWithAbove80PercentDcTaperAndEcoScoreBounds() {
        val est20To80 = EvAnalyticsEngine.estimateCharge(
            startSocPercent = 20,
            targetSocPercent = 80,
            batteryCapacityKwh = 60.9,
            chargerPowerKw = 80.0,
            rateBahtPerKwh = 7.5
        )
        assertEquals(60, est20To80.socDeltaPercent)
        assertEquals(36.54, est20To80.energyKwh, 0.05)
        assertTrue(est20To80.estimatedMinutes in 25..36)
        assertEquals(274.05, est20To80.estimatedCostBaht, 0.5)

        // Charging 80% -> 100% takes noticeably longer per % on DC due to taper
        val est80To100 = EvAnalyticsEngine.estimateCharge(
            startSocPercent = 80,
            targetSocPercent = 100,
            batteryCapacityKwh = 60.9,
            chargerPowerKw = 80.0,
            rateBahtPerKwh = 7.5
        )
        assertTrue(est80To100.estimatedMinutes >= 18)

        assertEquals(100, EvAnalyticsEngine.computeEcoScore(0, 0, emptyMap(), 600L))
        assertEquals(40, EvAnalyticsEngine.computeEcoScore(25, 25, emptyMap(), 600L))
        assertEquals(EvSpeedBand.BAND_45_55, EvSpeedBand.forSpeedKmh(50.0))
        assertEquals(EvSpeedBand.BAND_95_PLUS, EvSpeedBand.forSpeedKmh(110.0))
    }
}
