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
 * Car-friendly Web & YouTube bookmark selector with safe list pagination.
 */
class BookmarkListScreen(
    carContext: CarContext,
    private val pageIndex: Int = 0
) : Screen(carContext) {

    private val app = J5Application.from(carContext)
    private val repository = app.repository
    private val carBridge = app.carBridge

    override fun onGetTemplate(): Template {
        val bookmarks = repository.bookmarks.value
        val historyCount = repository.webHistory.value.size
        val maxItems = resolveMaxListItems()
        val listBuilder = ItemList.Builder()

        var usedSlots = 0
        if (pageIndex == 0 && historyCount > 0) {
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
            usedSlots = 1
        }

        if (bookmarks.isEmpty() && usedSlots == 0) {
            listBuilder.setNoItemsMessage("ยังไม่มี Bookmark กรุณาเพิ่มลิงก์เว็บในแอปบนมือถือ")
        } else if (bookmarks.isNotEmpty()) {
            val pageSize = (maxItems - 1 - usedSlots).coerceAtLeast(1)
            val start = if (pageIndex == 0) 0 else ((maxItems - 2).coerceAtLeast(1) + (pageIndex - 1) * (maxItems - 1).coerceAtLeast(1)).coerceAtMost(bookmarks.size)
            val end = (start + pageSize).coerceAtMost(bookmarks.size)

            for (i in start until end) {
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

            if (end < bookmarks.size) {
                listBuilder.addItem(
                    Row.Builder()
                        .setTitle("ดูเว็บเพิ่มเติม (${bookmarks.size - end})...")
                        .setBrowsable(true)
                        .setOnClickListener {
                            screenManager.push(BookmarkListScreen(carContext, pageIndex = pageIndex + 1))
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
