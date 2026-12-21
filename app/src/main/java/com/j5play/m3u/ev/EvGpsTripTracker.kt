package com.j5play.m3u.ev

import android.annotation.SuppressLint
import android.content.Context
import android.location.Location
import android.location.LocationListener
import android.location.LocationManager
import android.os.Build
import android.os.Looper
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update

/**
 * Lightweight Android LocationManager GPS trip recorder (zero Play Services dependency).
 * Measures real trip distance, speed bands, and hard acceleration / braking events to compute
 * real-world EV efficiency and Eco Driving Score.
 */
class EvGpsTripTracker(private val context: Context) {

    private val locationManager = context.getSystemService(Context.LOCATION_SERVICE) as? LocationManager
    private val _state = MutableStateFlow(LiveEvTripState())
    val state: StateFlow<LiveEvTripState> = _state.asStateFlow()

    private var lastLocation: Location? = null
    private var lastSpeedKmh: Double? = null
    private var lastEventTimeMs: Long = 0L

    private val listener = object : LocationListener {
        override fun onLocationChanged(location: Location) {
            processLocation(location)
        }

        override fun onProviderDisabled(provider: String) {
            _state.update { it.copy(gpsStatusText = "กรุณาเปิด GPS ของมือถือ") }
        }

        override fun onProviderEnabled(provider: String) {
            _state.update { it.copy(gpsStatusText = "กำลังจับสัญญาณ GPS...") }
        }
    }

    @SuppressLint("MissingPermission")
    fun start(startSocPercent: Int): Boolean {
        val lm = locationManager ?: return false
        stopInternal()

        val now = System.currentTimeMillis()
        lastLocation = null
        lastSpeedKmh = null
        lastEventTimeMs = 0L

        _state.value = LiveEvTripState(
            isTracking = true,
            startedAtMillis = now,
            startSocPercent = startSocPercent.coerceIn(0, 100),
            gpsStatusText = "กำลังจับสัญญาณ GPS..."
        )

        val providers = buildList {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S && lm.allProviders.contains(LocationManager.FUSED_PROVIDER)) {
                add(LocationManager.FUSED_PROVIDER)
            }
            if (lm.allProviders.contains(LocationManager.GPS_PROVIDER)) {
                add(LocationManager.GPS_PROVIDER)
            }
        }
        if (providers.isEmpty()) {
            _state.update { it.copy(isTracking = false, gpsStatusText = "ไม่พบตัวรับสัญญาณ GPS บนเครื่องนี้") }
            return false
        }

        var registered = false
        for (provider in providers) {
            val ok = runCatching {
                lm.requestLocationUpdates(provider, 1_500L, 3f, listener, Looper.getMainLooper())
            }.isSuccess
            if (ok) {
                registered = true
                break
            }
        }

        if (!registered) {
            _state.update { it.copy(isTracking = false, gpsStatusText = "ไม่สามารถเปิด GPS ได้ (ตรวจสอบสิทธิ์ตำแหน่ง)") }
        }
        return registered
    }

    fun finishAndBuildTrip(endSocPercent: Int, profile: EvVehicleProfile): EvTripRecord? {
        val snap = _state.value
        stopInternal()
        if (!snap.isTracking) return null
        val now = System.currentTimeMillis()
        val durationSec = ((now - snap.startedAtMillis) / 1000L).coerceAtLeast(snap.durationSeconds)
        val clampedEnd = endSocPercent.coerceIn(0, 100)
        val socUsed = (snap.startSocPercent - clampedEnd).coerceAtLeast(0)
        val cost = EvAnalyticsEngine.computeTripCostBaht(socUsed, profile)
        val eco = EvAnalyticsEngine.computeEcoScore(
            hardBrakeCount = snap.hardBrakeCount,
            hardAccelCount = snap.hardAccelCount,
            speedBandSeconds = snap.speedBandSeconds,
            totalDurationSeconds = durationSec
        )
        return EvTripRecord(
            startedAtMillis = snap.startedAtMillis,
            endedAtMillis = now,
            distanceKm = snap.distanceKm,
            startSocPercent = snap.startSocPercent,
            endSocPercent = clampedEnd,
            avgSpeedKmh = if (durationSec >= 5L) (snap.distanceKm / (durationSec / 3600.0)).coerceIn(0.0, 220.0) else 0.0,
            maxSpeedKmh = snap.maxSpeedKmh,
            durationSeconds = durationSec,
            hardBrakeCount = snap.hardBrakeCount,
            hardAccelCount = snap.hardAccelCount,
            ecoScore = eco,
            speedBandSeconds = snap.speedBandSeconds,
            speedBandKm = snap.speedBandKm,
            costBaht = cost
        )
    }

    fun cancel() {
        stopInternal()
    }

    private fun stopInternal() {
        runCatching { locationManager?.removeUpdates(listener) }
        lastLocation = null
        lastSpeedKmh = null
        _state.value = LiveEvTripState(isTracking = false)
    }

    private fun processLocation(loc: Location) {
        if (!_state.value.isTracking) return
        if (loc.hasAccuracy() && loc.accuracy > 40f) return

        val prev = lastLocation
        val now = System.currentTimeMillis()
        val speedKmh = if (loc.hasSpeed()) {
            (loc.speed * 3.6).toDouble().coerceIn(0.0, 220.0)
        } else if (prev != null) {
            val dtSec = ((loc.time - prev.time) / 1000.0).coerceAtLeast(0.5)
            val distM = prev.distanceTo(loc).toDouble()
            ((distM / dtSec) * 3.6).coerceIn(0.0, 220.0)
        } else {
            0.0
        }

        var deltaKm = 0.0
        var deltaSec = 0L
        var hardBrakeDelta = 0
        var hardAccelDelta = 0

        if (prev != null) {
            val dtMs = (loc.time - prev.time).coerceIn(500L, 15_000L)
            deltaSec = (dtMs / 1000L).coerceAtLeast(1L)
            val distMeters = prev.distanceTo(loc).toDouble()
            val impliedKmh = (distMeters / (dtMs / 1000.0)) * 3.6
            if (distMeters >= 2.5 && impliedKmh <= 220.0) {
                deltaKm = distMeters / 1000.0
            }

            val prevSpeed = lastSpeedKmh
            if (prevSpeed != null && (now - lastEventTimeMs) >= 4_000L) {
                val accelKmhPerSec = (speedKmh - prevSpeed) / (dtMs / 1000.0)
                if (accelKmhPerSec <= -12.5 && prevSpeed >= 20.0) {
                    hardBrakeDelta = 1
                    lastEventTimeMs = now
                } else if (accelKmhPerSec >= 11.5 && speedKmh >= 20.0) {
                    hardAccelDelta = 1
                    lastEventTimeMs = now
                }
            }
        }

        lastLocation = loc
        lastSpeedKmh = speedKmh

        val bandKey = EvSpeedBand.forSpeedKmh(speedKmh).key
        _state.update { cur ->
            val nextBandSec = cur.speedBandSeconds.toMutableMap().apply {
                put(bandKey, (get(bandKey) ?: 0L) + deltaSec)
            }
            val nextBandKm = cur.speedBandKm.toMutableMap().apply {
                put(bandKey, (get(bandKey) ?: 0.0) + deltaKm)
            }
            cur.copy(
                distanceKm = cur.distanceKm + deltaKm,
                currentSpeedKmh = speedKmh,
                maxSpeedKmh = maxOf(cur.maxSpeedKmh, speedKmh),
                durationSeconds = ((now - cur.startedAtMillis) / 1000L).coerceAtLeast(cur.durationSeconds + deltaSec),
                hardBrakeCount = cur.hardBrakeCount + hardBrakeDelta,
                hardAccelCount = cur.hardAccelCount + hardAccelDelta,
                speedBandSeconds = nextBandSec,
                speedBandKm = nextBandKm,
                gpsStatusText = "GPS จับสัญญาณแล้ว (±${loc.accuracy.toInt()} ม.)"
            )
        }
    }
}
