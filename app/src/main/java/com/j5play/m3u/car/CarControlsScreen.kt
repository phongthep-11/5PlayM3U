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
                    .setTitle("รีโหลดหน้าเว็บ / เชื่อมต่อสตรีมใหม่")
                    .addText("รีเฟรชเนื้อหาปัจจุบันบนจอรถ")
                    .setOnClickListener {
                        carBridge.webReload()
                        screenManager.popToRoot()
                    }
                    .build()
            )
            .addItem(
                Row.Builder()
                    .setTitle("สัดส่วนวิดีโอ M3U: ${state.aspectMode.labelTh}")
                    .addText("แตะเพื่อสลับ Fit / Zoom / Fill")
                    .setOnClickListener {
                        carBridge.cycleAspectMode()
                        invalidate()
                    }
                    .build()
            )
            .addItem(
                Row.Builder()
                    .setTitle("ซูมหน้าเว็บเพิ่มขึ้น (+15%)")
                    .addText("ขนาดปัจจุบัน: ${state.webZoomPercent}%")
                    .setOnClickListener {
                        carBridge.adjustZoom(+15)
                        invalidate()
                    }
                    .build()
            )
            .addItem(
                Row.Builder()
                    .setTitle("ซูมหน้าเว็บลดลง (-15%)")
                    .addText("ขนาดปัจจุบัน: ${state.webZoomPercent}%")
                    .setOnClickListener {
                        carBridge.adjustZoom(-15)
                        invalidate()
                    }
                    .build()
            )
            .addItem(
                Row.Builder()
                    .setTitle(if (state.desktopMode) "เปลี่ยนเป็นเว็บโหมดมือถือ (Mobile)" else "เปลี่ยนเป็นเว็บโหมดเดสก์ท็อป (Desktop)")
                    .addText("สำหรับใช้งานขณะจอดรถ / ชาร์จไฟเท่านั้น")
                    .setOnClickListener {
                        carBridge.openUrl(state.currentUrl, desktopMode = !state.desktopMode)
                        screenManager.popToRoot()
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
