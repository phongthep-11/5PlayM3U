package com.j5play.m3u.car

/**
 * Pure pagination helper for Android Auto ListTemplate screens.
 * Keeps every rendered page strictly within [maxListItems] without pushing extra
 * Screens onto Android Auto's 5-step task stack.
 */
data class CarPageSlice(
    val pageIndex: Int,
    val startIndex: Int,
    val endIndexExclusive: Int,
    val hasPrev: Boolean,
    val hasNext: Boolean
)

object CarListPaginator {

    /**
     * Computes a safe item slice for [pageIndex] given [totalItems], [maxListItems],
     * and [firstPageReservedSlots] (e.g. a pinned "History" row shown only on page 0).
     *
     * Guarantees:
     *   (reservedSlots on page) + (if (hasPrev) 1 else 0) + (end - start) + (if (hasNext) 1 else 0) <= maxListItems
     */
    fun computePage(
        totalItems: Int,
        pageIndex: Int,
        maxListItems: Int,
        firstPageReservedSlots: Int = 0
    ): CarPageSlice {
        val safeMax = maxListItems.coerceAtLeast(3)
        val safeReserved = firstPageReservedSlots.coerceIn(0, safeMax - 2)
        if (totalItems <= 0) {
            return CarPageSlice(0, 0, 0, hasPrev = false, hasNext = false)
        }

        val targetPage = pageIndex.coerceAtLeast(0)
        var currentPage = 0
        var offset = 0

        while (true) {
            val reserved = if (currentPage == 0) safeReserved else 0
            val hasPrev = currentPage > 0
            val fixedSlots = reserved + if (hasPrev) 1 else 0
            val availableWithoutNext = (safeMax - fixedSlots).coerceAtLeast(1)
            val remaining = totalItems - offset

            val needsNext = remaining > availableWithoutNext
            val count = if (needsNext) {
                (availableWithoutNext - 1).coerceAtLeast(1)
            } else {
                remaining
            }
            val end = (offset + count).coerceAtMost(totalItems)
            val hasNext = end < totalItems

            if (currentPage == targetPage || !hasNext) {
                return CarPageSlice(
                    pageIndex = currentPage,
                    startIndex = offset,
                    endIndexExclusive = end,
                    hasPrev = hasPrev,
                    hasNext = hasNext
                )
            }

            offset = end
            currentPage++
        }
    }
}
