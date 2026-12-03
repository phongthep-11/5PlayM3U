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
 * Car-friendly Web & YouTube bookmark selector with in-place pagination.
 * Avoids pushing extra pages onto Android Auto's 5-step stack and keeps indices exact
 * regardless of whether the pinned History shortcut row is visible on page 0.
 */
class BookmarkListScreen(
    carContext: CarContext
) : Screen(carContext) {

    private val app = J5Application.from(carContext)
    private val repository = app.repository
    private val carBridge = app.carBridge
    private var pageIndex: Int = 0

    override fun onGetTemplate(): Template {
        val bookmarks = repository.bookmarks.value
        val historyCount = repository.webHistory.value.size
        val maxItems = resolveMaxListItems()
        val listBuilder = ItemList.Builder()

        val hasHistoryShortcut = historyCount > 0
        val reservedSlots = if (hasHistoryShortcut) 1 else 0

        if (bookmarks.isEmpty() && !hasHistoryShortcut) {
            listBuilder.setNoItemsMessage("ยังไม่มี Bookmark กรุณาเพิ่มลิงก์เว็บในแอปบนมือถือ")
        } else {
            val slice = CarListPaginator.computePage(
                totalItems = bookmarks.size,
                pageIndex = pageIndex,
                maxListItems = maxItems,
                firstPageReservedSlots = reservedSlots
            )
            pageIndex = slice.pageIndex

            if (slice.pageIndex == 0 && hasHistoryShortcut) {
                listBuilder.addItem(
                    Row.Builder()
                        .setTitle("ประวัติการเข้าชมล่าสุด ($historyCount)")
                        .addText("เปิดเว็บหรือคลิป YouTube ที่เพิ่งดูไป")
                        .setBrowsable(true)
                        .setImage(carIcon(R.drawable.ic_car_history))
                        .setOnClickListener {
                            screenManager.push(HistoryListScreen(carContext))
                        }
                        .build()
                )
            }

            if (slice.hasPrev) {
                listBuilder.addItem(
                    Row.Builder()
                        .setTitle("← หน้าก่อนหน้า (หน้า ${slice.pageIndex})")
                        .setOnClickListener {
                            pageIndex = (slice.pageIndex - 1).coerceAtLeast(0)
                            invalidate()
                        }
                        .build()
                )
            }

            for (i in slice.startIndex until slice.endIndexExclusive) {
                val bm = bookmarks[i]
                val modeTag = if (bm.desktopMode) "Desktop" else "Mobile"
                listBuilder.addItem(
                    Row.Builder()
                        .setTitle(bm.title)
                        .addText("${bm.category} • $modeTag • ${bm.url.removePrefix("https://").removePrefix("http://")}")
                        .setImage(carIcon(R.drawable.ic_car_web))
                        .setOnClickListener {
                            carBridge.openUrl(bm.url, bm.desktopMode, titleHint = bm.title)
                            screenManager.popToRoot()
                        }
                        .build()
                )
            }

            if (slice.hasNext) {
                val remaining = bookmarks.size - slice.endIndexExclusive
                listBuilder.addItem(
                    Row.Builder()
                        .setTitle("ดูเว็บเพิ่มเติม ($remaining) →")
                        .setOnClickListener {
                            pageIndex = slice.pageIndex + 1
                            invalidate()
                        }
                        .build()
                )
            }
        }

        return ListTemplate.Builder()
            .setTitle("เว็บ / YouTube Bookmarks")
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
