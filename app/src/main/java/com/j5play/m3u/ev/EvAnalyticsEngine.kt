package com.j5play.m3u.ev

import java.net.URLEncoder
import java.util.Calendar
import kotlin.math.ceil
import kotlin.math.roundToInt

/**
 * Pure-Kotlin EV driving telemetry & range analytics engine.
 * Computes real-world range with customizable reserve buffer, learned km/%, 7d vs 30d efficiency,
 * per-speed-band efficiency, Eco Driving Score, and EV charge time/cost estimates.
 */
object EvAnalyticsEngine {

    private const val DAY_MS = 24L * 60L * 60L * 1000L
    private const val PETROL_SUV_COST_PER_KM_BAHT = 3.0

    val thaiRoutePresets: List<EvRoutePreset> = listOf(
        EvRoutePreset("พัทยา", 150.0),
        EvRoutePreset("หัวหิน", 200.0),
        EvRoutePreset("เขาใหญ่", 190.0),
        EvRoutePreset("กาญจนบุรี", 135.0),
        EvRoutePreset("ระยอง", 185.0),
        EvRoutePreset("อยุธยา", 80.0),
        EvRoutePreset("ขอนแก่น", 450.0),
        EvRoutePreset("เชียงใหม่", 690.0),
        EvRoutePreset("ภูเก็ต", 840.0)
    )

    fun computeEcoScore(
        hardBrakeCount: Int,
        hardAccelCount: Int,
        speedBandSeconds: Map<String, Long>,
        totalDurationSeconds: Long
    ): Int {
        var score = 100
        score -= (hardBrakeCount.coerceAtLeast(0) * 4)
        score -= (hardAccelCount.coerceAtLeast(0) * 3)
        if (totalDurationSeconds >= 60L) {
            val highSpeedSec = speedBandSeconds[EvSpeedBand.BAND_95_PLUS.key] ?: 0L
            val highSpeedRatio = highSpeedSec.toDouble() / totalDurationSeconds.toDouble()
            if (highSpeedRatio > 0.35) {
                score -= ((highSpeedRatio - 0.35) * 20.0).roundToInt()
            }
        }
        return score.coerceIn(40, 100)
    }

    fun ecoGradeLabel(score: Int): String = when {
        score >= 90 -> "ขับประหยัดดีเยี่ยม"
        score >= 80 -> "ขับนุ่มนวลประหยัดดี"
        score >= 68 -> "ปานกลาง"
        else -> "เร่ง/เบรกค่อนข้างแรง"
    }

    fun computeTripCostBaht(
        socUsedPercent: Int,
        profile: EvVehicleProfile
    ): Double {
        if (socUsedPercent <= 0) return 0.0
        val kwhUsed = (socUsedPercent / 100.0) * profile.batteryCapacityKwh.coerceIn(10.0, 150.0)
        return (kwhUsed * profile.electricityRateBahtPerKwh.coerceAtLeast(0.0)).coerceAtLeast(0.0)
    }

    fun computeRangeEstimate(
        profile: EvVehicleProfile,
        trips: List<EvTripRecord>,
        nowMillis: Long = System.currentTimeMillis()
    ): EvRangeEstimate {
        val cutoff30d = nowMillis - (30L * DAY_MS)
        val valid30d = trips.filter { it.endedAtMillis >= cutoff30d && it.socUsedPercent >= 2 && it.distanceKm >= 1.0 }
        val totalDist = valid30d.sumOf { it.distanceKm }
        val totalSoc = valid30d.sumOf { it.socUsedPercent }
        val isLearned = totalSoc >= 4 && totalDist >= 5.0
        val learnedKmPerPct = if (isLearned) {
            (totalDist / totalSoc.toDouble()).coerceIn(1.2, 8.5)
        } else {
            profile.baselineKmPerPercent.coerceIn(1.5, 8.0)
        }

        val soc = profile.currentSocPercent.coerceIn(0, 100)
        val reserve = profile.reservePercent.coerceIn(0, 40)
        val usablePct = (soc - reserve).coerceAtLeast(0)
        val usableRange = (usablePct * learnedKmPerPct).roundToInt()
        val totalRange = (soc * learnedKmPerPct).roundToInt()
        val remainingKwh = (soc / 100.0) * profile.batteryCapacityKwh.coerceIn(10.0, 150.0)

        return EvRangeEstimate(
            currentSocPercent = soc,
            reservePercent = reserve,
            usablePercent = usablePct,
            usableRangeKm = usableRange,
            totalRangeKm = totalRange,
            remainingKwh = remainingKwh,
            learnedKmPerPercent = learnedKmPerPct,
            isLearnedFromTrips = isLearned
        )
    }

    fun estimateCharge(
        startSocPercent: Int,
        targetSocPercent: Int,
        batteryCapacityKwh: Double,
        chargerPowerKw: Double,
        rateBahtPerKwh: Double
    ): EvChargeEstimate {
        val start = startSocPercent.coerceIn(0, 100)
        val target = targetSocPercent.coerceIn(start, 100)
        val delta = target - start
        if (delta <= 0 || chargerPowerKw <= 0.5 || batteryCapacityKwh <= 5.0) {
            return EvChargeEstimate(0, 0.0, 0, 0.0)
        }

        val kwhNeeded = (delta / 100.0) * batteryCapacityKwh
        // Account for realistic DC charging taper above 80% SoC
        val below80Pct = (minOf(target, 80) - minOf(start, 80)).coerceAtLeast(0)
        val above80Pct = (target - maxOf(start, 80)).coerceAtLeast(0)
        val kwhBelow80 = (below80Pct / 100.0) * batteryCapacityKwh
        val kwhAbove80 = (above80Pct / 100.0) * batteryCapacityKwh

        val effectivePowerLow = chargerPowerKw * 0.92
        val effectivePowerHigh = if (chargerPowerKw > 22.0) chargerPowerKw * 0.45 else chargerPowerKw * 0.88
        val hours = (kwhBelow80 / effectivePowerLow) + (kwhAbove80 / effectivePowerHigh)
        val minutes = (hours * 60.0).roundToInt().coerceAtLeast(1)
        val cost = kwhNeeded * rateBahtPerKwh.coerceAtLeast(0.0)

        return EvChargeEstimate(
            socDeltaPercent = delta,
            energyKwh = kwhNeeded,
            estimatedMinutes = minutes,
            estimatedCostBaht = cost
        )
    }

    fun computeDashboardSummary(
        profile: EvVehicleProfile,
        trips: List<EvTripRecord>,
        charges: List<EvChargeRecord>,
        nowMillis: Long = System.currentTimeMillis()
    ): EvDashboardSummary {
        val range = computeRangeEstimate(profile, trips, nowMillis)
        val startOfToday = startOfDayMillis(nowMillis)
        val cutoff7d = startOfToday - (6L * DAY_MS)
        val cutoff30d = startOfToday - (29L * DAY_MS)

        val todayTrips = trips.filter { it.endedAtMillis >= startOfToday }
        val trips7d = trips.filter { it.endedAtMillis >= cutoff7d }
        val trips30d = trips.filter { it.endedAtMillis >= cutoff30d }

        val todayDist = todayTrips.sumOf { it.distanceKm }
        val todaySoc = todayTrips.sumOf { it.socUsedPercent }
        val todayCost = todayTrips.sumOf { trip ->
            if (trip.costBaht > 0.0) trip.costBaht else computeTripCostBaht(trip.socUsedPercent, profile)
        }
        val todayDur = todayTrips.sumOf { it.durationSeconds }
        val todayAvgSpeed = if (todayDur >= 10L) {
            (todayDist / (todayDur / 3600.0)).coerceIn(0.0, 200.0)
        } else {
            todayTrips.map { it.avgSpeedKmh }.filter { it > 0.0 }.average().takeIf { !it.isNaN() } ?: 0.0
        }

        val eff7d = computeWeightedKmPerPct(trips7d)
        val eff30d = computeWeightedKmPerPct(trips30d)
        val kmPerPct7d = eff7d ?: range.learnedKmPerPercent
        val kmPerPct30d = eff30d ?: range.learnedKmPerPercent
        val deltaPct = if (eff7d != null && eff30d != null && eff30d > 0.1) {
            ((eff7d - eff30d) / eff30d) * 100.0
        } else {
            null
        }

        val totalCost30d = trips30d.sumOf { trip ->
            if (trip.costBaht > 0.0) trip.costBaht else computeTripCostBaht(trip.socUsedPercent, profile)
        }
        val totalDist30d = trips30d.sumOf { it.distanceKm }
        val avgCostPerKm = when {
            todayDist >= 1.0 && todayCost > 0.0 -> todayCost / todayDist
            totalDist30d >= 1.0 && totalCost30d > 0.0 -> totalCost30d / totalDist30d
            range.learnedKmPerPercent > 0.1 -> {
                val costPer1Pct = (profile.batteryCapacityKwh / 100.0) * profile.electricityRateBahtPerKwh
                costPer1Pct / range.learnedKmPerPercent
            }
            else -> 0.0
        }

        val ecoScore = if (trips7d.isNotEmpty()) {
            trips7d.map { it.ecoScore }.average().roundToInt().coerceIn(40, 100)
        } else if (trips30d.isNotEmpty()) {
            trips30d.map { it.ecoScore }.average().roundToInt().coerceIn(40, 100)
        } else {
            95
        }

        val daily7d = (6 downTo 0).map { daysAgo ->
            val dayStart = startOfToday - (daysAgo.toLong() * DAY_MS)
            val dayEnd = dayStart + DAY_MS
            val dayTrips = trips.filter { it.endedAtMillis in dayStart until dayEnd }
            val km = dayTrips.sumOf { it.distanceKm }
            val dayEff = computeWeightedKmPerPct(dayTrips)
            val dayEco = if (dayTrips.isNotEmpty()) {
                dayTrips.map { it.ecoScore }.average().roundToInt().coerceIn(40, 100)
            } else {
                null
            }
            EvDailyDistancePoint(
                dayLabel = thaiDayShort(dayStart),
                distanceKm = km,
                kmPerPercent = dayEff,
                ecoScore = dayEco,
                isToday = daysAgo == 0
            )
        }

        val speedBandMetrics = computeSpeedBandMetrics(trips7d, trips30d)
        val speedZoneShares = computeSpeedZoneShares(trips30d)
        val todayMaxSpeed = todayTrips.maxOfOrNull { it.maxSpeedKmh } ?: 0.0
        val drivingDays7d = daily7d.count { it.distanceKm >= 0.2 }

        return EvDashboardSummary(
            range = range,
            todayDistanceKm = todayDist,
            todaySocUsedPercent = todaySoc,
            todayCostBaht = todayCost,
            todayDurationSeconds = todayDur,
            todayAvgSpeedKmh = todayAvgSpeed,
            avgCostPerKmBaht = avgCostPerKm,
            kmPerPercent7d = kmPerPct7d,
            kmPerPercent30d = kmPerPct30d,
            efficiencyDeltaPercent = deltaPct,
            avgEcoScore = ecoScore,
            ecoGradeLabel = ecoGradeLabel(ecoScore),
            totalHardBrakes7d = trips7d.sumOf { it.hardBrakeCount },
            totalHardAccels7d = trips7d.sumOf { it.hardAccelCount },
            todayMaxSpeedKmh = todayMaxSpeed,
            drivingDaysIn7d = drivingDays7d,
            daily7dPoints = daily7d,
            totalDistance7dKm = daily7d.sumOf { it.distanceKm },
            speedBandMetrics = speedBandMetrics,
            speedZoneShares = speedZoneShares,
            latestCharge = charges.maxByOrNull { it.timestampMillis }
        )
    }

    private fun computeSpeedZoneShares(trips: List<EvTripRecord>): List<EvSpeedZoneShare> {
        fun secFor(vararg bands: EvSpeedBand): Long {
            val keys = bands.map { it.key }.toSet()
            return trips.sumOf { trip ->
                if (trip.speedBandSeconds.isNotEmpty()) {
                    keys.sumOf { trip.speedBandSeconds[it] ?: 0L }
                } else if (EvSpeedBand.forSpeedKmh(trip.avgSpeedKmh) in bands) {
                    trip.durationSeconds
                } else {
                    0L
                }
            }
        }

        val zone0 = secFor(EvSpeedBand.BAND_0_30)
        val zone1 = secFor(EvSpeedBand.BAND_30_45, EvSpeedBand.BAND_45_55)
        val zone2 = secFor(EvSpeedBand.BAND_55_65, EvSpeedBand.BAND_65_75, EvSpeedBand.BAND_75_85)
        val zone3 = secFor(EvSpeedBand.BAND_85_95)
        val zone4 = secFor(EvSpeedBand.BAND_95_PLUS)
        val total = (zone0 + zone1 + zone2 + zone3 + zone4).coerceAtLeast(1L)

        fun toShare(label: String, sec: Long): EvSpeedZoneShare {
            val pct = if (sec <= 0L) 0 else ((sec.toDouble() / total.toDouble()) * 100.0).roundToInt().coerceIn(0, 100)
            val mins = (sec / 60L).toInt()
            return EvSpeedZoneShare(label = label, sharePercent = pct, minutes = mins)
        }

        return listOf(
            toShare("จอด/รถติด 0-30", zone0),
            toShare("ในเมือง 30-55", zone1),
            toShare("ทางหลัก 55-85", zone2),
            toShare("เร็ว 85-95", zone3),
            toShare("ทางด่วน 95+", zone4)
        )
    }

    private fun computeWeightedKmPerPct(trips: List<EvTripRecord>): Double? {
        val valid = trips.filter { it.socUsedPercent >= 2 && it.distanceKm >= 1.0 }
        val soc = valid.sumOf { it.socUsedPercent }
        val dist = valid.sumOf { it.distanceKm }
        if (soc < 2 || dist < 1.0) return null
        return (dist / soc.toDouble()).coerceIn(1.2, 8.5)
    }

    private fun computeSpeedBandMetrics(
        trips7d: List<EvTripRecord>,
        trips30d: List<EvTripRecord>
    ): List<EvSpeedBandEfficiency> {
        val totalSeconds30d = trips30d.sumOf { t ->
            t.speedBandSeconds.values.sum().takeIf { it > 0L } ?: t.durationSeconds
        }.coerceAtLeast(1L)

        return EvSpeedBand.highwayDisplayBands.map { band ->
            val secInBand = trips30d.sumOf { t ->
                t.speedBandSeconds[band.key]
                    ?: if (t.speedBandSeconds.isEmpty() && EvSpeedBand.forSpeedKmh(t.avgSpeedKmh) == band) {
                        t.durationSeconds
                    } else {
                        0L
                    }
            }
            val timeShare = ((secInBand.toDouble() / totalSeconds30d.toDouble()) * 100.0).roundToInt().coerceIn(0, 100)
            val eff7 = bandEfficiency(trips7d, band)
            val eff30 = bandEfficiency(trips30d, band)
            EvSpeedBandEfficiency(
                band = band,
                kmPerPercent7d = eff7,
                kmPerPercent30d = eff30,
                timeSharePercent = timeShare
            )
        }
    }

    private fun bandEfficiency(trips: List<EvTripRecord>, band: EvSpeedBand): Double? {
        var weightedKm = 0.0
        var weightedSoc = 0.0
        trips.filter { it.socUsedPercent >= 2 && it.distanceKm >= 1.0 }.forEach { trip ->
            val bandKm = trip.speedBandKm[band.key]
            if (bandKm != null && bandKm > 0.2) {
                val share = (bandKm / trip.distanceKm).coerceIn(0.0, 1.0)
                weightedKm += bandKm
                weightedSoc += trip.socUsedPercent * share
            } else if (trip.speedBandKm.isEmpty() && EvSpeedBand.forSpeedKmh(trip.avgSpeedKmh) == band) {
                weightedKm += trip.distanceKm
                weightedSoc += trip.socUsedPercent
            }
        }
        if (weightedSoc < 0.8 || weightedKm < 1.0) return null
        return (weightedKm / weightedSoc).coerceIn(1.2, 8.5)
    }

    /**
     * Plans an out-of-province EV trip using the driver's real learned 30-day efficiency (km per 1% SoC)
     * plus speed-profile adjustment and customizable reserve buffer. Simulates leg-by-leg battery SoC,
     * places DC charging stops before dipping below reserve, estimates total charge time & cost,
     * and computes savings compared to a typical petrol SUV.
     */
    fun planTrip(
        profile: EvVehicleProfile,
        trips: List<EvTripRecord>,
        input: EvTripPlanInput,
        nowMillis: Long = System.currentTimeMillis()
    ): EvTripPlanResult {
        val range = computeRangeEstimate(profile, trips, nowMillis)
        val oneWayKm = input.oneWayDistanceKm.coerceIn(5.0, 3000.0)
        val totalKm = if (input.roundTrip) oneWayKm * 2.0 else oneWayKm
        val startSoc = input.startSocPercent.coerceIn(5, 100)
        val reserve = input.reservePercent.coerceIn(5, 40)
        val targetStopSoc = input.chargeStopTargetSoc.coerceIn((reserve + 15).coerceAtMost(95), 100)
        val batteryKwh = profile.batteryCapacityKwh.coerceIn(10.0, 150.0)
        val homeRate = profile.electricityRateBahtPerKwh.coerceAtLeast(0.0)
        val publicRate = input.publicChargerRateBahtPerKwh.coerceAtLeast(0.0)

        // Blend learned speed-band efficiency when available for Highway / Express driving
        val cutoff30d = nowMillis - (30L * DAY_MS)
        val trips30d = trips.filter { it.endedAtMillis >= cutoff30d }
        val learnedHighwayBand = when (input.speedProfile) {
            EvTripSpeedProfile.ECO -> null
            EvTripSpeedProfile.HIGHWAY -> bandEfficiency(trips30d, EvSpeedBand.BAND_85_95)
            EvTripSpeedProfile.EXPRESS -> bandEfficiency(trips30d, EvSpeedBand.BAND_95_PLUS)
        }
        val effectiveKmPerPct = (learnedHighwayBand ?: (range.learnedKmPerPercent * input.speedProfile.efficiencyMultiplier))
            .coerceIn(1.2, 8.5)

        val socNeededOneWay = ceil(oneWayKm / effectiveKmPerPct).toInt().coerceAtLeast(1)
        val socNeededTotal = ceil(totalKm / effectiveKmPerPct).toInt().coerceAtLeast(1)
        val rawOneWayArrival = startSoc - socNeededOneWay
        val rawFinalArrival = startSoc - socNeededTotal
        val canReachOneWay = rawOneWayArrival >= reserve
        val canCompleteNoCharge = rawFinalArrival >= reserve

        // Simulate leg-by-leg travel & place optimal charge stops before dipping below reserve %
        val stops = mutableListOf<EvPlannedChargeStop>()
        var currentKm = 0.0
        var currentSoc = startSoc.toDouble()
        var simOneWayArrival: Int? = null

        val maxUsableLegSoc = (targetStopSoc - reserve).coerceAtLeast(15).toDouble()
        val maxUsableLegKm = maxUsableLegSoc * effectiveKmPerPct

        var guard = 0
        while (currentKm < totalKm - 0.05 && guard < 15) {
            guard++
            val remainingKm = totalKm - currentKm
            val safeKmOnCurrentBattery = ((currentSoc - reserve).coerceAtLeast(0.0)) * effectiveKmPerPct

            // Check if destination (one-way waypoint) is reached within this driving segment
            if (simOneWayArrival == null && currentKm + safeKmOnCurrentBattery >= oneWayKm - 0.05) {
                val distToDest = (oneWayKm - currentKm).coerceAtLeast(0.0)
                val socAtDest = (currentSoc - (distToDest / effectiveKmPerPct)).roundToInt()
                simOneWayArrival = socAtDest.coerceIn(0, 100)
            }

            if (safeKmOnCurrentBattery >= remainingKm - 0.05) {
                // Reach final destination without needing another charge!
                currentSoc -= (remainingKm / effectiveKmPerPct)
                currentKm = totalKm
                break
            }

            // Advance until battery reaches the reserve threshold, then charge
            if (safeKmOnCurrentBattery > 0.5) {
                currentKm += safeKmOnCurrentBattery
                currentSoc = reserve.toDouble()
            }

            val remAfterAdvanceKm = (totalKm - currentKm).coerceAtLeast(0.0)
            val remSocNeeded = ceil(remAfterAdvanceKm / effectiveKmPerPct).toInt()
            val arriveSocInt = currentSoc.roundToInt().coerceIn(0, 100)

            // On the last charge stop, only top up what's needed (+5% buffer, min +10% practical stop) up to targetStopSoc
            val desiredToSoc = if (remAfterAdvanceKm <= maxUsableLegKm) {
                (reserve + remSocNeeded + 5).coerceIn((arriveSocInt + 10).coerceAtMost(targetStopSoc), targetStopSoc)
            } else {
                targetStopSoc
            }

            val chargeEst = estimateCharge(
                startSocPercent = arriveSocInt,
                targetSocPercent = desiredToSoc,
                batteryCapacityKwh = batteryKwh,
                chargerPowerKw = input.chargerPowerKw,
                rateBahtPerKwh = publicRate
            )

            val legLabel = if (input.roundTrip && currentKm > oneWayKm + 1.0) "ขากลับ" else "ขาไป"
            stops.add(
                EvPlannedChargeStop(
                    stopNumber = stops.size + 1,
                    legLabel = legLabel,
                    atDistanceKm = currentKm.roundToInt(),
                    arrivalSocPercent = arriveSocInt,
                    chargeToSocPercent = desiredToSoc,
                    energyKwh = chargeEst.energyKwh,
                    estimatedMinutes = chargeEst.estimatedMinutes,
                    estimatedCostBaht = chargeEst.estimatedCostBaht
                )
            )
            currentSoc = desiredToSoc.toDouble()
        }

        val simFinalArrival = currentSoc.roundToInt().coerceIn(0, 100)
        val finalOneWayArrival = simOneWayArrival ?: rawOneWayArrival.coerceIn(0, 100)

        val totalEnergyKwh = (socNeededTotal / 100.0) * batteryKwh
        val publicChargeKwh = stops.sumOf { it.energyKwh }
        val publicChargeCost = stops.sumOf { it.estimatedCostBaht }
        val homeBatteryUsedKwh = (totalEnergyKwh - publicChargeKwh).coerceAtLeast(0.0)
        val totalCostBaht = (homeBatteryUsedKwh * homeRate) + publicChargeCost
        val costPerKm = if (totalKm > 0.1) totalCostBaht / totalKm else 0.0
        val petrolCost = totalKm * PETROL_SUV_COST_PER_KM_BAHT
        val savingsVsGas = (petrolCost - totalCostBaht).coerceAtLeast(0.0)
        val totalChargeMin = stops.sumOf { it.estimatedMinutes }
        val drivingMin = ((totalKm / input.speedProfile.assumedAvgKmh) * 60.0).roundToInt().coerceAtLeast(5)

        return EvTripPlanResult(
            destinationName = input.destinationName.trim().ifBlank { "ปลายทาง" },
            oneWayDistanceKm = oneWayKm,
            totalDistanceKm = totalKm,
            roundTrip = input.roundTrip,
            speedProfile = input.speedProfile,
            effectiveKmPerPercent = effectiveKmPerPct,
            isUsingLearnedData = range.isLearnedFromTrips || learnedHighwayBand != null,
            startSocPercent = startSoc,
            reservePercent = reserve,
            socNeededOneWayPercent = socNeededOneWay,
            socNeededTotalPercent = socNeededTotal,
            rawArrivalOneWaySocPercent = rawOneWayArrival,
            rawArrivalFinalSocPercent = rawFinalArrival,
            simulatedArrivalOneWaySocPercent = finalOneWayArrival,
            simulatedFinalSocPercent = simFinalArrival,
            canReachOneWayWithoutCharge = canReachOneWay,
            canCompleteWithoutCharge = canCompleteNoCharge,
            chargeStops = stops,
            totalChargeMinutes = totalChargeMin,
            estimatedDrivingMinutes = drivingMin,
            totalEnergyKwh = totalEnergyKwh,
            totalElectricityCostBaht = totalCostBaht,
            costPerKmBaht = costPerKm,
            estimatedSavingsVsGasBaht = savingsVsGas
        )
    }

    fun buildEvChargersMapsUrl(destinationName: String): String {
        val clean = destinationName.trim()
        val query = if (clean.isBlank() || clean == "ปลายทาง" || clean == "ทริปของฉัน") {
            "EV charging station"
        } else {
            "EV charging station $clean"
        }
        val encoded = URLEncoder.encode(query, "UTF-8")
        return "https://www.google.com/maps/search/?api=1&query=$encoded"
    }

    fun buildRouteDirectionsMapsUrl(destinationName: String): String {
        val clean = destinationName.trim().ifBlank { "EV charging station" }
        val encoded = URLEncoder.encode(clean, "UTF-8")
        return "https://www.google.com/maps/dir/?api=1&destination=$encoded&travelmode=driving"
    }

    private fun startOfDayMillis(timeMillis: Long): Long {
        val cal = Calendar.getInstance().apply {
            timeInMillis = timeMillis
            set(Calendar.HOUR_OF_DAY, 0)
            set(Calendar.MINUTE, 0)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }
        return cal.timeInMillis
    }

    private fun thaiDayShort(timeMillis: Long): String {
        val cal = Calendar.getInstance().apply { timeInMillis = timeMillis }
        return when (cal.get(Calendar.DAY_OF_WEEK)) {
            Calendar.MONDAY -> "จ"
            Calendar.TUESDAY -> "อ"
            Calendar.WEDNESDAY -> "พ"
            Calendar.THURSDAY -> "พฤ"
            Calendar.FRIDAY -> "ศ"
            Calendar.SATURDAY -> "ส"
            else -> "อา"
        }
    }
}
