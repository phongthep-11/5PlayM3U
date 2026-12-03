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
 * Car-friendly M3U channel picker with automatic group browsing and host-limit pagination
 * (respecting ConstraintManager.CONTENT_LIMIT_TYPE_LIST so large playlists never crash Android Auto).
 */
class ChannelListScreen(
    carContext: CarContext,
    private val selectedGroup: String? = null,
    private val pageIndex: Int = 0
) : Screen(carContext) {

    private val app = J5Application.from(carContext)
    private val repository = app.repository
    private val carBridge = app.carBridge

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
            val pageSize = (maxItems - 1).coerceAtLeast(1)
            val start = (pageIndex * pageSize).coerceAtMost(groupEntries.size)
            val end = (start + pageSize).coerceAtMost(groupEntries.size)

            for (i in start until end) {
                val (groupName, items) = groupEntries[i]
                listBuilder.addItem(
                    Row.Builder()
                        .setTitle(groupName)
                        .addText("${items.size} ช่อง")
                        .setBrowsable(true)
                        .setImage(carIcon(R.drawable.ic_car_tv))
                        .setOnClickListener {
                            screenManager.push(ChannelListScreen(carContext, selectedGroup = groupName, pageIndex = 0))
                        }
                        .build()
                )
            }

            if (end < groupEntries.size) {
                listBuilder.addItem(
                    Row.Builder()
                        .setTitle("ดูหมวดหมู่ถัดไป (${groupEntries.size - end} หมวด)...")
                        .setBrowsable(true)
                        .setOnClickListener {
                            screenManager.push(ChannelListScreen(carContext, selectedGroup = null, pageIndex = pageIndex + 1))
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

        val pageSize = (maxItems - 1).coerceAtLeast(1)
        val start = (pageIndex * pageSize).coerceAtMost(filtered.size)
        val end = (start + pageSize).coerceAtMost(filtered.size)

        for (i in start until end) {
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

        if (end < filtered.size) {
            listBuilder.addItem(
                Row.Builder()
                    .setTitle("ช่องถัดไป (เหลืออีก ${filtered.size - end} ช่อง)...")
                    .setBrowsable(true)
                    .setOnClickListener {
                        screenManager.push(
                            ChannelListScreen(
                                carContext = carContext,
                                selectedGroup = selectedGroup,
                                pageIndex = pageIndex + 1
                            )
                        )
                    }
                    .build()
            )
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
