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
 * Car-friendly M3U channel picker with automatic group browsing and in-place pagination.
 * Uses mutable pageIndex + invalidate() so large playlists never hit Android Auto's 5-step stack limit.
 */
class ChannelListScreen(
    carContext: CarContext,
    private val selectedGroup: String? = null
) : Screen(carContext) {

    private val app = J5Application.from(carContext)
    private val repository = app.repository
    private val carBridge = app.carBridge
    private var pageIndex: Int = 0

    override fun onGetTemplate(): Template {
        val allChannels = repository.channels.value
        val maxItems = resolveMaxListItems()
        val listBuilder = ItemList.Builder()

        if (allChannels.isEmpty()) {
            listBuilder.setNoItemsMessage("ยังไม่มีช่อง M3U กรุณาเพิ่มลิงก์หรือไฟล์ .m3u บนมือถือ")
            return ListTemplate.Builder()
                .setTitle("ช่อง M3U")
                .setHeaderAction(Action.BACK)
                .setSingleList(listBuilder.build())
                .build()
        }

        val groups = allChannels.groupBy { it.group.ifBlank { "ทั่วไป" } }
        val shouldShowGroups = selectedGroup == null && groups.size > 1

        if (shouldShowGroups) {
            val groupEntries = groups.entries.toList()
            val slice = CarListPaginator.computePage(
                totalItems = groupEntries.size,
                pageIndex = pageIndex,
                maxListItems = maxItems
            )
            pageIndex = slice.pageIndex

            if (slice.hasPrev) {
                listBuilder.addItem(
                    Row.Builder()
                        .setTitle("← หมวดหมู่ก่อนหน้า (หน้า ${slice.pageIndex})")
                        .setOnClickListener {
                            pageIndex = (slice.pageIndex - 1).coerceAtLeast(0)
                            invalidate()
                        }
                        .build()
                )
            }

            for (i in slice.startIndex until slice.endIndexExclusive) {
                val (groupName, items) = groupEntries[i]
                listBuilder.addItem(
                    Row.Builder()
                        .setTitle(groupName)
                        .addText("${items.size} ช่อง")
                        .setBrowsable(true)
                        .setImage(carIcon(R.drawable.ic_car_tv))
                        .setOnClickListener {
                            screenManager.push(ChannelListScreen(carContext, selectedGroup = groupName))
                        }
                        .build()
                )
            }

            if (slice.hasNext) {
                val remaining = groupEntries.size - slice.endIndexExclusive
                listBuilder.addItem(
                    Row.Builder()
                        .setTitle("หมวดหมู่ถัดไป (เหลือ $remaining หมวด) →")
                        .setOnClickListener {
                            pageIndex = slice.pageIndex + 1
                            invalidate()
                        }
                        .build()
                )
            }

            return ListTemplate.Builder()
                .setTitle("หมวดหมู่ช่อง M3U (${allChannels.size})")
                .setHeaderAction(Action.BACK)
                .setSingleList(listBuilder.build())
                .build()
        }

        val filtered = if (selectedGroup != null) {
            groups[selectedGroup].orEmpty()
        } else {
            allChannels
        }
        val activeChannelId = carBridge.state.value.currentChannel?.id

        if (filtered.isEmpty()) {
            listBuilder.setNoItemsMessage("ไม่มีช่องในหมวดหมู่นี้แล้ว")
        } else {
            val slice = CarListPaginator.computePage(
                totalItems = filtered.size,
                pageIndex = pageIndex,
                maxListItems = maxItems
            )
            pageIndex = slice.pageIndex

            if (slice.hasPrev) {
                listBuilder.addItem(
                    Row.Builder()
                        .setTitle("← ช่องก่อนหน้า (หน้า ${slice.pageIndex})")
                        .setOnClickListener {
                            pageIndex = (slice.pageIndex - 1).coerceAtLeast(0)
                            invalidate()
                        }
                        .build()
                )
            }

            for (i in slice.startIndex until slice.endIndexExclusive) {
                val ch = filtered[i]
                val subtitle = if (ch.id == activeChannelId) "กำลังเล่น • ${ch.group}" else ch.group
                listBuilder.addItem(
                    Row.Builder()
                        .setTitle(ch.name)
                        .addText(subtitle)
                        .setImage(carIcon(R.drawable.ic_car_play))
                        .setOnClickListener {
                            carBridge.playChannel(ch)
                            screenManager.popToRoot()
                        }
                        .build()
                )
            }

            if (slice.hasNext) {
                val remaining = filtered.size - slice.endIndexExclusive
                listBuilder.addItem(
                    Row.Builder()
                        .setTitle("ช่องถัดไป (เหลืออีก $remaining ช่อง) →")
                        .setOnClickListener {
                            pageIndex = slice.pageIndex + 1
                            invalidate()
                        }
                        .build()
                )
            }
        }

        val headerTitle = selectedGroup ?: "ช่อง M3U (${filtered.size})"
        return ListTemplate.Builder()
            .setTitle(headerTitle)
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
