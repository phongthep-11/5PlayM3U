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
import org.json.JSONObject

internal data class GpsSegmentDelta(
    val deltaKm: Double,
    val deltaSec: Long,
    val speedKmh: Double,
    val hardBrakeDelta: Int,
    val hardAccelDelta: Int,
    val triggeredEvent: Boolean
)

/**
 * Pure-Kotlin GPS telemetry math helper for filtering GPS jitter, calculating driving segment
 * distance/speed bands, and detecting hard braking/acceleration events.
 */
internal object EvTripTelemetryMath {

    fun computeSegment(
        distanceMeters: Double,
        dtMillis: Long,
        reportedSpeedMps: Float?,
        previousSpeedKmh: Double?,
        millisSinceLastEvent: Long
    ): GpsSegmentDelta {
        val clampedDtMs = dtMillis.coerceIn(500L, 15_000L)
        val dtSecDouble = clampedDtMs / 1000.0
        val deltaSec = (clampedDtMs / 1000L).coerceAtLeast(1L)

        val impliedKmh = (distanceMeters.coerceAtLeast(0.0) / dtSecDouble) * 3.6
        val speedKmh = if (reportedSpeedMps != null && reportedSpeedMps >= 0f) {
            (reportedSpeedMps * 3.6).toDouble().coerceIn(0.0, 220.0)
        } else {
            impliedKmh.coerceIn(0.0, 220.0)
        }

        val deltaKm = if (distanceMeters >= 2.5 && impliedKmh <= 220.0) {
            distanceMeters / 1000.0
        } else {
            0.0
        }

        var hardBrakeDelta = 0
        var hardAccelDelta = 0
        var triggeredEvent = false
        if (previousSpeedKmh != null && millisSinceLastEvent >= 4_000L) {
            val accelKmhPerSec = (speedKmh - previousSpeedKmh) / dtSecDouble
            if (accelKmhPerSec <= -12.5 && previousSpeedKmh >= 20.0) {
                hardBrakeDelta = 1
                triggeredEvent = true
            } else if (accelKmhPerSec >= 11.5 && speedKmh >= 20.0) {
                hardAccelDelta = 1
                triggeredEvent = true
            }
        }

        return GpsSegmentDelta(
            deltaKm = deltaKm,
            deltaSec = deltaSec,
            speedKmh = speedKmh,
            hardBrakeDelta = hardBrakeDelta,
            hardAccelDelta = hardAccelDelta,
            triggeredEvent = triggeredEvent
        )
    }
}

/**
 * Application-scoped Android LocationManager GPS trip recorder (zero Play Services dependency).
 * Paired with [EvTripForegroundService] so GPS tracking continues uninterrupted when Android Auto
 * hides MainActivity upon shifting into Drive (D), and persists periodic recovery snapshots.
 */
class EvGpsTripTracker(private val context: Context) {

    private val locationManager = context.getSystemService(Context.LOCATION_SERVICE) as? LocationManager
    private val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
    private val _state = MutableStateFlow(LiveEvTripState())
    val state: StateFlow<LiveEvTripState> = _state.asStateFlow()

    private var lastLocation: Location? = null
    private var lastSpeedKmh: Double? = null
    private var lastEventTimeMs: Long = 0L
    private var lastPersistTimeMs: Long = 0L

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

    init {
        restorePendingSnapshotIfAny()
    }

    @SuppressLint("MissingPermission")
    fun start(startSocPercent: Int): Boolean {
        val lm = locationManager ?: return false
        stopLocationUpdatesOnly()

        val now = System.currentTimeMillis()
        lastLocation = null
        lastSpeedKmh = null
        lastEventTimeMs = 0L
        lastPersistTimeMs = now

        _state.value = LiveEvTripState(
            isTracking = true,
            isBackgroundServiceActive = _state.value.isBackgroundServiceActive,
            startedAtMillis = now,
            startSocPercent = startSocPercent.coerceIn(0, 100),
            gpsStatusText = "กำลังจับสัญญาณ GPS..."
        )

        val registered = registerLocationListener(lm)
        if (registered) {
            persistSnapshot(_state.value)
        } else {
            clearPersistedSnapshot()
            _state.update {
                it.copy(
                    isTracking = false,
                    isBackgroundServiceActive = false,
                    gpsStatusText = "ไม่สามารถเปิด GPS ได้ (ตรวจสอบสิทธิ์ตำแหน่ง)"
                )
            }
        }
        return registered
    }

    /**
     * Re-attaches LocationManager updates if a restored trip snapshot was active across process restart.
     */
    @SuppressLint("MissingPermission")
    fun ensureLocationListenerActive(): Boolean {
        val lm = locationManager ?: return false
        if (!_state.value.isTracking) return false
        stopLocationUpdatesOnly()
        return registerLocationListener(lm)
    }

    fun setBackgroundServiceActive(active: Boolean) {
        _state.update { cur ->
            if (cur.isBackgroundServiceActive == active) cur
            else cur.copy(isBackgroundServiceActive = active)
        }
    }

    /**
     * Smoothly advances elapsed trip duration while stopped at traffic lights or waiting for GPS fixes.
     */
    fun tickElapsedClock(nowMillis: Long = System.currentTimeMillis()) {
        val cur = _state.value
        if (!cur.isTracking || cur.startedAtMillis <= 0L) return
        val elapsedSec = ((nowMillis - cur.startedAtMillis) / 1000L).coerceAtLeast(cur.durationSeconds)
        if (elapsedSec != cur.durationSeconds) {
            _state.update { it.copy(durationSeconds = elapsedSec) }
        }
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

    @SuppressLint("MissingPermission")
    private fun registerLocationListener(lm: LocationManager): Boolean {
        val providers = buildList {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S && lm.allProviders.contains(LocationManager.FUSED_PROVIDER)) {
                add(LocationManager.FUSED_PROVIDER)
            }
            if (lm.allProviders.contains(LocationManager.GPS_PROVIDER)) {
                add(LocationManager.GPS_PROVIDER)
            }
        }
        if (providers.isEmpty()) {
            _state.update { it.copy(gpsStatusText = "ไม่พบตัวรับสัญญาณ GPS บนเครื่องนี้") }
            return false
        }

        for (provider in providers) {
            val ok = runCatching {
                lm.requestLocationUpdates(provider, 1_500L, 3f, listener, Looper.getMainLooper())
            }.isSuccess
            if (ok) return true
        }
        return false
    }

    private fun stopLocationUpdatesOnly() {
        runCatching { locationManager?.removeUpdates(listener) }
    }

    private fun stopInternal() {
        stopLocationUpdatesOnly()
        clearPersistedSnapshot()
        lastLocation = null
        lastSpeedKmh = null
        _state.value = LiveEvTripState(isTracking = false, isBackgroundServiceActive = false)
    }

    private fun processLocation(loc: Location) {
        if (!_state.value.isTracking) return
        if (loc.hasAccuracy() && loc.accuracy > 45f) return

        val prev = lastLocation
        val now = System.currentTimeMillis()

        val segment = if (prev != null) {
            EvTripTelemetryMath.computeSegment(
                distanceMeters = prev.distanceTo(loc).toDouble(),
                dtMillis = loc.time - prev.time,
                reportedSpeedMps = if (loc.hasSpeed()) loc.speed else null,
                previousSpeedKmh = lastSpeedKmh,
                millisSinceLastEvent = now - lastEventTimeMs
            )
        } else {
            val initialSpeed = if (loc.hasSpeed()) (loc.speed * 3.6).toDouble().coerceIn(0.0, 220.0) else 0.0
            GpsSegmentDelta(
                deltaKm = 0.0,
                deltaSec = 0L,
                speedKmh = initialSpeed,
                hardBrakeDelta = 0,
                hardAccelDelta = 0,
                triggeredEvent = false
            )
        }

        if (segment.triggeredEvent) {
            lastEventTimeMs = now
        }
        lastLocation = loc
        lastSpeedKmh = segment.speedKmh

        val bandKey = EvSpeedBand.forSpeedKmh(segment.speedKmh).key
        var updatedSnapshot: LiveEvTripState? = null
        _state.update { cur ->
            val nextBandSec = cur.speedBandSeconds.toMutableMap().apply {
                put(bandKey, (get(bandKey) ?: 0L) + segment.deltaSec)
            }
            val nextBandKm = cur.speedBandKm.toMutableMap().apply {
                put(bandKey, (get(bandKey) ?: 0.0) + segment.deltaKm)
            }
            val next = cur.copy(
                distanceKm = cur.distanceKm + segment.deltaKm,
                currentSpeedKmh = segment.speedKmh,
                maxSpeedKmh = maxOf(cur.maxSpeedKmh, segment.speedKmh),
                durationSeconds = ((now - cur.startedAtMillis) / 1000L).coerceAtLeast(cur.durationSeconds + segment.deltaSec),
                hardBrakeCount = cur.hardBrakeCount + segment.hardBrakeDelta,
                hardAccelCount = cur.hardAccelCount + segment.hardAccelDelta,
                speedBandSeconds = nextBandSec,
                speedBandKm = nextBandKm,
                gpsStatusText = "GPS จับสัญญาณแล้ว (±${loc.accuracy.toInt()} ม.)"
            )
            updatedSnapshot = next
            next
        }

        if (now - lastPersistTimeMs >= 15_000L) {
            updatedSnapshot?.let { persistSnapshot(it) }
            lastPersistTimeMs = now
        }
    }

    private fun persistSnapshot(snap: LiveEvTripState) {
        if (!snap.isTracking) return
        runCatching {
            val obj = JSONObject().apply {
                put("startedAt", snap.startedAtMillis)
                put("startSoc", snap.startSocPercent)
                put("distKm", snap.distanceKm)
                put("maxSpd", snap.maxSpeedKmh)
                put("durSec", snap.durationSeconds)
                put("brakes", snap.hardBrakeCount)
                put("accels", snap.hardAccelCount)
                val secMap = JSONObject()
                snap.speedBandSeconds.forEach { (k, v) -> secMap.put(k, v) }
                put("bandSec", secMap)
                val kmMap = JSONObject()
                snap.speedBandKm.forEach { (k, v) -> kmMap.put(k, v) }
                put("bandKm", kmMap)
            }
            prefs.edit().putString(KEY_ACTIVE_SNAPSHOT, obj.toString()).apply()
        }
    }

    private fun clearPersistedSnapshot() {
        prefs.edit().remove(KEY_ACTIVE_SNAPSHOT).apply()
    }

    private fun restorePendingSnapshotIfAny() {
        val raw = prefs.getString(KEY_ACTIVE_SNAPSHOT, null) ?: return
        runCatching {
            val obj = JSONObject(raw)
            val startedAt = obj.optLong("startedAt", 0L)
            val now = System.currentTimeMillis()
            // Expire stale snapshots older than 12 hours
            if (startedAt <= 0L || (now - startedAt) > 12L * 3_600_000L) {
                clearPersistedSnapshot()
                return
            }
            val bandSec = mutableMapOf<String, Long>()
            obj.optJSONObject("bandSec")?.let { secObj ->
                val keys = secObj.keys()
                while (keys.hasNext()) {
                    val k = keys.next()
                    bandSec[k] = secObj.optLong(k, 0L)
                }
            }
            val bandKm = mutableMapOf<String, Double>()
            obj.optJSONObject("bandKm")?.let { kmObj ->
                val keys = kmObj.keys()
                while (keys.hasNext()) {
                    val k = keys.next()
                    bandKm[k] = kmObj.optDouble(k, 0.0)
                }
            }
            _state.value = LiveEvTripState(
                isTracking = true,
                isBackgroundServiceActive = false,
                startedAtMillis = startedAt,
                startSocPercent = obj.optInt("startSoc", 80).coerceIn(0, 100),
                distanceKm = obj.optDouble("distKm", 0.0).coerceAtLeast(0.0),
                currentSpeedKmh = 0.0,
                maxSpeedKmh = obj.optDouble("maxSpd", 0.0).coerceAtLeast(0.0),
                durationSeconds = ((now - startedAt) / 1000L).coerceAtLeast(obj.optLong("durSec", 0L)),
                hardBrakeCount = obj.optInt("brakes", 0).coerceAtLeast(0),
                hardAccelCount = obj.optInt("accels", 0).coerceAtLeast(0),
                speedBandSeconds = bandSec,
                speedBandKm = bandKm,
                gpsStatusText = "กู้คืนทริปที่กำลังบันทึกแล้ว"
            )
        }.onFailure {
            clearPersistedSnapshot()
        }
    }

    companion object {
        private const val PREFS_NAME = "j5_ev_live_trip"
        private const val KEY_ACTIVE_SNAPSHOT = "active_trip_snapshot_v1"
    }
}
