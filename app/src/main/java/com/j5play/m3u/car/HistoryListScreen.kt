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
 * Car-friendly recent web & YouTube browsing history screen with in-place pagination.
 */
class HistoryListScreen(
    carContext: CarContext
) : Screen(carContext) {

    private val app = J5Application.from(carContext)
    private val repository = app.repository
    private val carBridge = app.carBridge
    private var pageIndex: Int = 0

    override fun onGetTemplate(): Template {
        val history = repository.webHistory.value
        val maxItems = resolveMaxListItems()
        val listBuilder = ItemList.Builder()

        if (history.isEmpty()) {
            listBuilder.setNoItemsMessage("ยังไม่มีประวัติการเข้าชมเว็บหรือ YouTube")
        } else {
            val slice = CarListPaginator.computePage(
                totalItems = history.size,
                pageIndex = pageIndex,
                maxListItems = maxItems
            )
            pageIndex = slice.pageIndex

            if (slice.hasPrev) {
                listBuilder.addItem(
                    Row.Builder()
                        .setTitle("← ประวัติก่อนหน้า (หน้า ${slice.pageIndex})")
                        .setOnClickListener {
                            pageIndex = (slice.pageIndex - 1).coerceAtLeast(0)
                            invalidate()
                        }
                        .build()
                )
            }

            for (i in slice.startIndex until slice.endIndexExclusive) {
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

            if (slice.hasNext) {
                val remaining = history.size - slice.endIndexExclusive
                listBuilder.addItem(
                    Row.Builder()
                        .setTitle("ดูประวัติเพิ่มเติม ($remaining) →")
                        .setOnClickListener {
                            pageIndex = slice.pageIndex + 1
                            invalidate()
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
                val limit = carContext.getCarService(ConstraintManager::class.java)
                    .getContentLimit(ConstraintManager.CONTENT_LIMIT_TYPE_LIST)
                if (limit > 0) limit else 6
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
