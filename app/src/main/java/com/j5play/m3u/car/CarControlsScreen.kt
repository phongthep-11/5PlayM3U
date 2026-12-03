package com.j5play.m3u.car

import androidx.car.app.CarContext
import androidx.car.app.Screen
import androidx.car.app.model.Action
import androidx.car.app.model.ItemList
import androidx.car.app.model.ListTemplate
import androidx.car.app.model.Row
import androidx.car.app.model.Template
import com.j5play.m3u.J5Application
import com.j5play.m3u.data.CarDisplayMode

/**
 * Quick playback, zoom, mode switch, and display controls accessible from the car screen.
 */
class CarControlsScreen(carContext: CarContext) : Screen(carContext) {

    private val app = J5Application.from(carContext)
    private val carBridge = app.carBridge

    override fun onGetTemplate(): Template {
        val state = carBridge.state.value
        val settings = app.repository.settings.value
        val isM3u = state.mode == CarDisplayMode.M3U_PLAYER

        val listBuilder = ItemList.Builder()
            .addItem(
                Row.Builder()
                    .setTitle(if (isM3u) "สลับไปโหมดเว็บ / YouTube" else "สลับไปโหมดทีวี M3U")
                    .addText(if (isM3u) "เปิดเว็บล่าสุด: ${state.currentUrl}" else "เล่นช่อง M3U ล่าสุดหรือช่องแรก")
                    .setOnClickListener {
                        if (isM3u) carBridge.switchToWeb() else carBridge.switchToM3uOrFirst()
                        screenManager.popToRoot()
                    }
                    .build()
            )
            .addItem(
                Row.Builder()
                    .setTitle(if (state.isWebFullscreen) "ออกจากโหมดเต็มจอวิดีโอ" else "ขยายเต็มจอวิดีโอ (YouTube / Web)")
                    .addText("เต็มจออัตโนมัติ: ${if (settings.autoFullscreenVideo) "เปิดอยู่" else "ปิดอยู่"}")
                    .setOnClickListener {
                        carBridge.toggleWebFullscreen()
                        screenManager.popToRoot()
                    }
                    .build()
            )
            .addItem(
                Row.Builder()
                    .setTitle("ประวัติการเข้าชมล่าสุด (${app.repository.webHistory.value.size})")
                    .addText("เปิดเว็บหรือคลิป YouTube ที่เคยดู")
                    .setBrowsable(true)
                    .setOnClickListener {
                        screenManager.push(HistoryListScreen(carContext))
                    }
                    .build()
            )
            .addItem(
                Row.Builder()
                    .setTitle("ตัวกรองโฆษณาเว็บ: ${if (settings.adBlockEnabled) "เปิด (บล็อกแล้ว ${state.blockedAdsCount})" else "ปิด"}")
                    .addText("แตะเพื่อเปิด/ปิด ตัวบล็อกโฆษณาเว็บเบื้องต้น")
                    .setOnClickListener {
                        val next = !settings.adBlockEnabled
                        app.repository.updateSettings { it.copy(adBlockEnabled = next) }
                        carBridge.syncWebPreferences(next, settings.autoFullscreenVideo, settings.blockPopups)
                        invalidate()
                    }
                    .build()
            )
            .addItem(
                Row.Builder()
                    .setTitle("ซูมหน้าเว็บ (+15% / ปัจจุบัน ${state.webZoomPercent}%)")
                    .addText("แตะเพื่อขยายขนาดตัวอักษรบนจอรถ (รีเซ็ตเมื่อเกิน 200%)")
                    .setOnClickListener {
                        val delta = if (state.webZoomPercent >= 190) (100 - state.webZoomPercent) else 15
                        carBridge.adjustZoom(delta)
                        invalidate()
                    }
                    .build()
            )
            .addItem(
                Row.Builder()
                    .setTitle(
                        if (isM3u) "สัดส่วนวิดีโอ M3U: ${state.aspectMode.labelTh}"
                        else if (state.desktopMode) "สลับเป็นเว็บโหมดมือถือ (Mobile)"
                        else "สลับเป็นเว็บโหมดเดสก์ท็อป (Desktop)"
                    )
                    .addText("สำหรับใช้งานขณะจอดรถ / ชาร์จไฟเท่านั้น")
                    .setOnClickListener {
                        if (isM3u) {
                            carBridge.cycleAspectMode()
                            invalidate()
                        } else {
                            carBridge.openUrl(state.currentUrl, desktopMode = !state.desktopMode)
                            screenManager.popToRoot()
                        }
                    }
                    .build()
            )

        return ListTemplate.Builder()
            .setTitle("ตั้งค่าการแสดงผลบนรถ")
            .setHeaderAction(Action.BACK)
            .setSingleList(listBuilder.build())
            .build()
    }
}
