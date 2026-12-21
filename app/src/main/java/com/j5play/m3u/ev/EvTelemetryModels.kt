package com.j5play.m3u.ev

import java.util.UUID

enum class EvSpeedBand(
    val key: String,
    val label: String,
    val minKmh: Double,
    val maxKmh: Double
) {
    BAND_0_30("0_30", "0-30", 0.0, 30.0),
    BAND_30_45("30_45", "30-45", 30.0, 45.0),
    BAND_45_55("45_55", "45-55", 45.0, 55.0),
    BAND_55_65("55_65", "55-65", 55.0, 65.0),
    BAND_65_75("65_75", "65-75", 65.0, 75.0),
    BAND_75_85("75_85", "75-85", 75.0, 85.0),
    BAND_85_95("85_95", "85-95", 85.0, 95.0),
    BAND_95_PLUS("95_plus", "95+", 95.0, Double.MAX_VALUE);

    companion object {
        fun forSpeedKmh(speedKmh: Double): EvSpeedBand {
            val safe = speedKmh.coerceAtLeast(0.0)
            return entries.firstOrNull { safe >= it.minKmh && safe < it.maxKmh } ?: BAND_95_PLUS
        }

        val highwayDisplayBands: List<EvSpeedBand> = listOf(
            BAND_30_45,
            BAND_45_55,
            BAND_55_65,
            BAND_65_75,
            BAND_75_85,
            BAND_85_95,
            BAND_95_PLUS
        )
    }
}

data class EvVehicleProfile(
    val vehicleName: String = "JAECOO 5 EV",
    val batteryCapacityKwh: Double = 60.9,
    val reservePercent: Int = 20,
    val electricityRateBahtPerKwh: Double = 4.5,
    val currentSocPercent: Int = 80,
    val baselineKmPerPercent: Double = 4.0,
    val lightDashboardTheme: Boolean = true
)

data class EvTripRecord(
    val id: String = UUID.randomUUID().toString(),
    val startedAtMillis: Long = System.currentTimeMillis(),
    val endedAtMillis: Long = System.currentTimeMillis(),
    val distanceKm: Double,
    val startSocPercent: Int,
    val endSocPercent: Int,
    val avgSpeedKmh: Double = 0.0,
    val maxSpeedKmh: Double = 0.0,
    val durationSeconds: Long = 0L,
    val hardBrakeCount: Int = 0,
    val hardAccelCount: Int = 0,
    val ecoScore: Int = 92,
    val speedBandSeconds: Map<String, Long> = emptyMap(),
    val speedBandKm: Map<String, Double> = emptyMap(),
    val costBaht: Double = 0.0
) {
    val socUsedPercent: Int
        get() = (startSocPercent - endSocPercent).coerceAtLeast(0)
}

data class EvChargeRecord(
    val id: String = UUID.randomUUID().toString(),
    val timestampMillis: Long = System.currentTimeMillis(),
    val stationName: String = "ชาร์จไฟบ้าน / DC",
    val startSocPercent: Int,
    val endSocPercent: Int,
    val energyKwh: Double,
    val costBaht: Double,
    val rateBahtPerKwh: Double
)

data class LiveEvTripState(
    val isTracking: Boolean = false,
    val isBackgroundServiceActive: Boolean = false,
    val startedAtMillis: Long = 0L,
    val startSocPercent: Int = 80,
    val distanceKm: Double = 0.0,
    val currentSpeedKmh: Double = 0.0,
    val maxSpeedKmh: Double = 0.0,
    val durationSeconds: Long = 0L,
    val hardBrakeCount: Int = 0,
    val hardAccelCount: Int = 0,
    val speedBandSeconds: Map<String, Long> = emptyMap(),
    val speedBandKm: Map<String, Double> = emptyMap(),
    val gpsStatusText: String = "พร้อมเริ่มจับทริป"
) {
    val avgSpeedKmh: Double
        get() = if (durationSeconds >= 5L) (distanceKm / (durationSeconds / 3600.0)).coerceIn(0.0, 220.0) else 0.0

    val liveEcoScore: Int
        get() = EvAnalyticsEngine.computeEcoScore(
            hardBrakeCount = hardBrakeCount,
            hardAccelCount = hardAccelCount,
            speedBandSeconds = speedBandSeconds,
            totalDurationSeconds = durationSeconds
        )
}

data class EvRangeEstimate(
    val currentSocPercent: Int,
    val reservePercent: Int,
    val usablePercent: Int,
    val usableRangeKm: Int,
    val totalRangeKm: Int,
    val remainingKwh: Double,
    val learnedKmPerPercent: Double,
    val isLearnedFromTrips: Boolean
)

data class EvDailyDistancePoint(
    val dayLabel: String,
    val distanceKm: Double,
    val kmPerPercent: Double?,
    val ecoScore: Int?,
    val isToday: Boolean
)

data class EvSpeedZoneShare(
    val label: String,
    val sharePercent: Int,
    val minutes: Int
)

data class EvSpeedBandEfficiency(
    val band: EvSpeedBand,
    val kmPerPercent7d: Double?,
    val kmPerPercent30d: Double?,
    val timeSharePercent: Int
)

data class EvChargeEstimate(
    val socDeltaPercent: Int,
    val energyKwh: Double,
    val estimatedMinutes: Int,
    val estimatedCostBaht: Double
)

data class EvDashboardSummary(
    val range: EvRangeEstimate,
    val todayDistanceKm: Double,
    val todaySocUsedPercent: Int,
    val todayCostBaht: Double,
    val todayDurationSeconds: Long,
    val todayAvgSpeedKmh: Double,
    val avgCostPerKmBaht: Double,
    val kmPerPercent7d: Double,
    val kmPerPercent30d: Double,
    val efficiencyDeltaPercent: Double?,
    val avgEcoScore: Int,
    val ecoGradeLabel: String,
    val totalHardBrakes7d: Int,
    val totalHardAccels7d: Int,
    val todayMaxSpeedKmh: Double,
    val drivingDaysIn7d: Int,
    val daily7dPoints: List<EvDailyDistancePoint>,
    val totalDistance7dKm: Double,
    val speedBandMetrics: List<EvSpeedBandEfficiency>,
    val speedZoneShares: List<EvSpeedZoneShare>,
    val latestCharge: EvChargeRecord?
)

enum class EvTripSpeedProfile(
    val label: String,
    val speedRangeLabel: String,
    val efficiencyMultiplier: Double,
    val assumedAvgKmh: Double
) {
    ECO("ประหยัด", "60-80", 1.00, 72.0),
    HIGHWAY("ทางหลวง", "90-100", 0.90, 92.0),
    EXPRESS("ทางด่วน", "110+", 0.80, 110.0)
}

data class EvRoutePreset(
    val name: String,
    val oneWayKm: Double
)

data class EvTripPlanInput(
    val destinationName: String = "พัทยา",
    val oneWayDistanceKm: Double = 150.0,
    val roundTrip: Boolean = true,
    val startSocPercent: Int = 80,
    val reservePercent: Int = 20,
    val speedProfile: EvTripSpeedProfile = EvTripSpeedProfile.HIGHWAY,
    val chargerPowerKw: Double = 80.0,
    val publicChargerRateBahtPerKwh: Double = 7.5,
    val chargeStopTargetSoc: Int = 80
)

data class EvPlannedChargeStop(
    val stopNumber: Int,
    val legLabel: String,
    val atDistanceKm: Int,
    val arrivalSocPercent: Int,
    val chargeToSocPercent: Int,
    val energyKwh: Double,
    val estimatedMinutes: Int,
    val estimatedCostBaht: Double
)

data class EvTripPlanResult(
    val destinationName: String,
    val oneWayDistanceKm: Double,
    val totalDistanceKm: Double,
    val roundTrip: Boolean,
    val speedProfile: EvTripSpeedProfile,
    val effectiveKmPerPercent: Double,
    val isUsingLearnedData: Boolean,
    val startSocPercent: Int,
    val reservePercent: Int,
    val socNeededOneWayPercent: Int,
    val socNeededTotalPercent: Int,
    val rawArrivalOneWaySocPercent: Int,
    val rawArrivalFinalSocPercent: Int,
    val simulatedArrivalOneWaySocPercent: Int,
    val simulatedFinalSocPercent: Int,
    val canReachOneWayWithoutCharge: Boolean,
    val canCompleteWithoutCharge: Boolean,
    val chargeStops: List<EvPlannedChargeStop>,
    val totalChargeMinutes: Int,
    val estimatedDrivingMinutes: Int,
    val totalEnergyKwh: Double,
    val totalElectricityCostBaht: Double,
    val costPerKmBaht: Double,
    val estimatedSavingsVsGasBaht: Double
)
