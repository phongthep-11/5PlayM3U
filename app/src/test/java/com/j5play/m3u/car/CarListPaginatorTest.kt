package com.j5play.m3u.car

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class CarListPaginatorTest {

    @Test
    fun paginatesBookmarksWithoutDuplicatesWhenHistoryIsEmpty() {
        val total = 8
        val maxItems = 6

        val page0 = CarListPaginator.computePage(total, pageIndex = 0, maxListItems = maxItems, firstPageReservedSlots = 0)
        assertEquals(0, page0.startIndex)
        assertEquals(5, page0.endIndexExclusive) // 5 items + Next = 6 rows
        assertFalse(page0.hasPrev)
        assertTrue(page0.hasNext)

        val page1 = CarListPaginator.computePage(total, pageIndex = 1, maxListItems = maxItems, firstPageReservedSlots = 0)
        assertEquals(5, page1.startIndex) // Starts exactly where page 0 ended (no duplicate index 4)
        assertEquals(8, page1.endIndexExclusive) // Prev + 3 items = 4 rows
        assertTrue(page1.hasPrev)
        assertFalse(page1.hasNext)
    }

    @Test
    fun paginatesBookmarksCleanlyWithPinnedHistoryRowOnFirstPage() {
        val total = 12
        val maxItems = 6
        val seen = mutableListOf<Int>()

        var page = 0
        while (true) {
            val slice = CarListPaginator.computePage(
                totalItems = total,
                pageIndex = page,
                maxListItems = maxItems,
                firstPageReservedSlots = 1
            )
            val reserved = if (slice.pageIndex == 0) 1 else 0
            val rowsRendered = reserved +
                (if (slice.hasPrev) 1 else 0) +
                (slice.endIndexExclusive - slice.startIndex) +
                (if (slice.hasNext) 1 else 0)
            assertTrue("Rendered rows ($rowsRendered) exceeded maxItems ($maxItems)", rowsRendered <= maxItems)

            for (i in slice.startIndex until slice.endIndexExclusive) {
                seen.add(i)
            }
            if (!slice.hasNext) break
            page++
        }

        assertEquals((0 until total).toList(), seen)
    }

    @Test
    fun handlesLargeIptvPlaylistsWithinLimitAndClampsOutOfRangePages() {
        val total = 100
        val maxItems = 6
        val seen = mutableListOf<Int>()

        var page = 0
        while (true) {
            val slice = CarListPaginator.computePage(total, page, maxItems)
            val rows = (if (slice.hasPrev) 1 else 0) +
                (slice.endIndexExclusive - slice.startIndex) +
                (if (slice.hasNext) 1 else 0)
            assertTrue(rows <= maxItems)
            for (i in slice.startIndex until slice.endIndexExclusive) {
                seen.add(i)
            }
            if (!slice.hasNext) break
            page++
        }

        assertEquals((0 until total).toList(), seen)

        // Requesting a page past the end clamps gracefully to the last valid page
        val clamped = CarListPaginator.computePage(total, pageIndex = 999, maxListItems = maxItems)
        assertEquals(total, clamped.endIndexExclusive)
        assertFalse(clamped.hasNext)
    }

    @Test
    fun handlesEmptyAndExactFitLists() {
        val empty = CarListPaginator.computePage(0, 0, 6)
        assertEquals(0, empty.startIndex)
        assertEquals(0, empty.endIndexExclusive)
        assertFalse(empty.hasPrev)
        assertFalse(empty.hasNext)

        val exact = CarListPaginator.computePage(6, 0, 6)
        assertEquals(0, exact.startIndex)
        assertEquals(6, exact.endIndexExclusive)
        assertFalse(exact.hasPrev)
        assertFalse(exact.hasNext)
    }
}
