package com.j5play.m3u.car

import androidx.car.app.CarContext
import androidx.car.app.Screen
import androidx.car.app.constraints.ConstraintManager
import androidx.car.app.model.Action
import androidx.car.app.model.CarIcon
import androidx.car.app.model.ItemList
import androidx.car.app.model.ListTemplate
import androidx.car.app.model.Row
import androidx.car.app.model.Template
import androidx.core.graphics.drawable.IconCompat
import com.j5play.m3u.J5Application
import com.j5play.m3u.R

/**
 * Car-friendly recent web & YouTube browsing history screen with safe list pagination.
 */
class HistoryListScreen(
    carContext: CarContext,
    private val pageIndex: Int = 0
) : Screen(carContext) {

    private val app = J5Application.from(carContext)
    private val repository = app.repository
    private val carBridge = app.carBridge

    override fun onGetTemplate(): Template {
        val history = repository.webHistory.value
        val maxItems = resolveMaxListItems()
        val listBuilder = ItemList.Builder()

        if (history.isEmpty()) {
            listBuilder.setNoItemsMessage("ยังไม่มีประวัติการเข้าชมเว็บหรือ YouTube")
        } else {
            val pageSize = (maxItems - 1).coerceAtLeast(1)
            val start = (pageIndex * pageSize).coerceAtMost(history.size)
            val end = (start + pageSize).coerceAtMost(history.size)

            for (i in start until end) {
                val item = history[i]
                listBuilder.addItem(
                    Row.Builder()
                        .setTitle(item.title)
                        .addText(item.url.removePrefix("https://").removePrefix("http://"))
                        .setImage(carIcon(R.drawable.ic_car_history))
                        .setOnClickListener {
                            carBridge.openUrl(item.url, item.desktopMode, titleHint = item.title)
                            screenManager.popToRoot()
                        }
                        .build()
                )
            }

            if (end < history.size) {
                listBuilder.addItem(
                    Row.Builder()
                        .setTitle("ดูประวัติเพิ่มเติม (${history.size - end})...")
                        .setBrowsable(true)
                        .setOnClickListener {
                            screenManager.push(HistoryListScreen(carContext, pageIndex = pageIndex + 1))
                        }
                        .build()
                )
            }
        }

        return ListTemplate.Builder()
            .setTitle("ประวัติการเข้าชมล่าสุด")
            .setHeaderAction(Action.BACK)
            .setSingleList(listBuilder.build())
            .build()
    }

    private fun resolveMaxListItems(): Int {
        return if (carContext.carAppApiLevel >= 2) {
            try {
                carContext.getCarService(ConstraintManager::class.java)
                    .getContentLimit(ConstraintManager.CONTENT_LIMIT_TYPE_LIST)
                    .coerceAtLeast(6)
            } catch (_: Exception) {
                6
            }
        } else {
            6
        }
    }

    private fun carIcon(resId: Int): CarIcon {
        return CarIcon.Builder(IconCompat.createWithResource(carContext, resId)).build()
    }
}
