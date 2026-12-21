package com.j5play.m3u.ev

import android.Manifest
import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.content.pm.ServiceInfo
import android.os.Build
import android.os.IBinder
import android.os.PowerManager
import androidx.core.app.NotificationCompat
import androidx.core.app.ServiceCompat
import androidx.core.content.ContextCompat
import com.j5play.m3u.J5Application
import com.j5play.m3u.MainActivity
import com.j5play.m3u.R
import com.j5play.m3u.data.CinemaTimeFormat
import kotlin.math.roundToInt
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch

/**
 * Android 14/15/16-compliant Location Foreground Service that keeps EV GPS trip tracking alive
 * even after shifting into Drive (D) when Android Auto hides MainActivity on the car display.
 *
 * Displays a quiet live notification with distance, speed, Eco Score, and 1-tap actions to
 * open the Finish Trip confirmation or cancel tracking.
 */
class EvTripForegroundService : Service() {

    private val serviceScope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
    private var monitorJob: Job? = null
    private var wakeLock: PowerManager.WakeLock? = null

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onCreate() {
        super.onCreate()
        ensureNotificationChannel()
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        val app = J5Application.from(this)
        val tracker = app.gpsTripTracker

        when (intent?.action) {
            ACTION_CANCEL_TRIP -> {
                tracker.cancel()
                stopServiceCleanly()
                return START_NOT_STICKY
            }

            ACTION_STOP_SERVICE -> {
                tracker.setBackgroundServiceActive(false)
                stopServiceCleanly()
                return START_NOT_STICKY
            }
        }

        if (!hasLocationPermission(this)) {
            tracker.setBackgroundServiceActive(false)
            stopSelf()
            return START_NOT_STICKY
        }

        val startSoc = intent?.getIntExtra(EXTRA_START_SOC, -1) ?: -1
        if (!tracker.state.value.isTracking) {
            val initialSoc = if (startSoc in 0..100) startSoc else app.repository.evProfile.value.currentSocPercent
            val started = tracker.start(initialSoc)
            if (!started) {
                stopSelf()
                return START_NOT_STICKY
            }
        } else {
            // Re-ensure GPS listener is active (e.g., if process restored a snapshot)
            tracker.ensureLocationListenerActive()
        }

        val fgStarted = runCatching {
            val fgsType = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                ServiceInfo.FOREGROUND_SERVICE_TYPE_LOCATION
            } else {
                0
            }
            ServiceCompat.startForeground(
                this,
                NOTIFICATION_ID,
                buildNotification(tracker.state.value),
                fgsType
            )
        }.isSuccess

        if (!fgStarted) {
            tracker.setBackgroundServiceActive(false)
            stopSelf()
            return START_NOT_STICKY
        }

        tracker.setBackgroundServiceActive(true)
        acquirePartialWakeLock()
        startLiveNotificationLoop(tracker)
        return START_STICKY
    }

    override fun onDestroy() {
        monitorJob?.cancel()
        monitorJob = null
        releaseWakeLock()
        runCatching {
            J5Application.from(this).gpsTripTracker.setBackgroundServiceActive(false)
        }
        serviceScope.cancel()
        super.onDestroy()
    }

    private fun startLiveNotificationLoop(tracker: EvGpsTripTracker) {
        if (monitorJob?.isActive == true) return
        val nm = getSystemService(Context.NOTIFICATION_SERVICE) as? NotificationManager
        monitorJob = serviceScope.launch {
            while (isActive) {
                val snap = tracker.state.value
                if (!snap.isTracking) {
                    stopServiceCleanly()
                    break
                }
                tracker.tickElapsedClock()
                runCatching {
                    nm?.notify(NOTIFICATION_ID, buildNotification(tracker.state.value))
                }
                delay(2_500L)
            }
        }
    }

    private fun stopServiceCleanly() {
        monitorJob?.cancel()
        monitorJob = null
        releaseWakeLock()
        runCatching {
            ServiceCompat.stopForeground(this, ServiceCompat.STOP_FOREGROUND_REMOVE)
        }
        stopSelf()
    }

    private fun acquirePartialWakeLock() {
        if (wakeLock?.isHeld == true) return
        val pm = getSystemService(Context.POWER_SERVICE) as? PowerManager ?: return
        wakeLock = pm.newWakeLock(PowerManager.PARTIAL_WAKE_LOCK, "J5PlayM3U:EvGpsTripLock").apply {
            setReferenceCounted(false)
            // Safety cap: 6 hours max so WakeLock can never leak indefinitely
            acquire(6L * 60L * 60L * 1000L)
        }
    }

    private fun releaseWakeLock() {
        runCatching {
            if (wakeLock?.isHeld == true) {
                wakeLock?.release()
            }
        }
        wakeLock = null
    }

    private fun ensureNotificationChannel() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val nm = getSystemService(Context.NOTIFICATION_SERVICE) as? NotificationManager ?: return
            if (nm.getNotificationChannel(CHANNEL_ID) != null) return
            val channel = NotificationChannel(
                CHANNEL_ID,
                "บันทึกทริป EV ด้วย GPS เบื้องหลัง",
                NotificationManager.IMPORTANCE_LOW
            ).apply {
                description = "รักษาสัญญาณ GPS ต่อเนื่องขณะขับเกียร์ D เพื่อคำนวณระยะทางจริงและ Eco Score"
                setShowBadge(false)
                enableVibration(false)
                setSound(null, null)
            }
            nm.createNotificationChannel(channel)
        }
    }

    private fun buildNotification(state: LiveEvTripState): Notification {
        val openAppIntent = Intent(this, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP
            putExtra(EXTRA_OPEN_EV_DASHBOARD, true)
        }
        val openPending = PendingIntent.getActivity(
            this,
            101,
            openAppIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val finishIntent = Intent(this, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP
            putExtra(EXTRA_OPEN_EV_DASHBOARD, true)
            putExtra(EXTRA_OPEN_FINISH_TRIP_DIALOG, true)
        }
        val finishPending = PendingIntent.getActivity(
            this,
            102,
            finishIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val cancelIntent = Intent(this, EvTripForegroundService::class.java).apply {
            action = ACTION_CANCEL_TRIP
        }
        val cancelPending = PendingIntent.getService(
            this,
            103,
            cancelIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val title = "กำลังจับทริป EV • ${"%.1f".format(state.distanceKm)} กม. • ${state.currentSpeedKmh.roundToInt()} กม./ชม."
        val elapsed = CinemaTimeFormat.formatTimestamp(state.durationSeconds)
        val content = "เวลา $elapsed • Eco ${state.liveEcoScore} • แบตเริ่ม ${state.startSocPercent}% (ทำงานต่อเนื่องตอนขับเกียร์ D)"

        return NotificationCompat.Builder(this, CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_ev_gps_notif)
            .setContentTitle(title)
            .setContentText(content)
            .setStyle(NotificationCompat.BigTextStyle().bigText(content))
            .setOngoing(true)
            .setOnlyAlertOnce(true)
            .setSilent(true)
            .setCategory(NotificationCompat.CATEGORY_NAVIGATION)
            .setVisibility(NotificationCompat.VISIBILITY_PUBLIC)
            .setContentIntent(openPending)
            .addAction(0, "จบทริป & บันทึก", finishPending)
            .addAction(0, "ยกเลิก", cancelPending)
            .build()
    }

    companion object {
        const val CHANNEL_ID = "j5_ev_trip_gps_v1"
        const val NOTIFICATION_ID = 21301
        const val ACTION_START_TRIP = "com.j5play.m3u.ev.ACTION_START_TRIP"
        const val ACTION_STOP_SERVICE = "com.j5play.m3u.ev.ACTION_STOP_SERVICE"
        const val ACTION_CANCEL_TRIP = "com.j5play.m3u.ev.ACTION_CANCEL_TRIP"
        const val EXTRA_START_SOC = "extra_start_soc"
        const val EXTRA_OPEN_EV_DASHBOARD = "extra_open_ev_dashboard"
        const val EXTRA_OPEN_FINISH_TRIP_DIALOG = "extra_open_finish_trip_dialog"

        fun hasLocationPermission(context: Context): Boolean {
            return ContextCompat.checkSelfPermission(context, Manifest.permission.ACCESS_FINE_LOCATION) ==
                PackageManager.PERMISSION_GRANTED ||
                ContextCompat.checkSelfPermission(context, Manifest.permission.ACCESS_COARSE_LOCATION) ==
                PackageManager.PERMISSION_GRANTED
        }

        fun startTracking(context: Context, startSocPercent: Int): Boolean {
            if (!hasLocationPermission(context)) return false
            val intent = Intent(context, EvTripForegroundService::class.java).apply {
                action = ACTION_START_TRIP
                putExtra(EXTRA_START_SOC, startSocPercent.coerceIn(0, 100))
            }
            return runCatching {
                ContextCompat.startForegroundService(context, intent)
                true
            }.getOrDefault(false)
        }

        fun stopService(context: Context) {
            val intent = Intent(context, EvTripForegroundService::class.java).apply {
                action = ACTION_STOP_SERVICE
            }
            runCatching {
                context.stopService(intent)
            }
        }
    }
}
