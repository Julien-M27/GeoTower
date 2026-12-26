package fr.geotower.ui.screens.emitters

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class PhotoCarouselPagingTest {

    @Test
    fun disabledLoopUsesDirectIndicesAndCount() {
        assertEquals(11, photoCarouselPageCount(itemCount = 11, infiniteLoop = false))
        assertEquals(10, photoCarouselInitialPage(initialIndex = 10, itemCount = 11, infiniteLoop = false))
        assertEquals(10, photoCarouselRealIndex(page = 10, itemCount = 11, infiniteLoop = false))
        assertEquals(0, photoCarouselTargetPage(currentPage = 10, targetIndex = 0, itemCount = 11, infiniteLoop = false))
    }

    @Test
    fun singlePhotoNeverLoops() {
        assertEquals(1, photoCarouselPageCount(itemCount = 1, infiniteLoop = true))
        assertEquals(0, photoCarouselInitialPage(initialIndex = 0, itemCount = 1, infiniteLoop = true))
        assertEquals(0, photoCarouselRealIndex(page = 0, itemCount = 1, infiniteLoop = true))
        assertEquals(0, photoCarouselTargetPage(currentPage = 0, targetIndex = 0, itemCount = 1, infiniteLoop = true))
    }

    @Test
    fun emptyCarouselReturnsZero() {
        assertEquals(0, photoCarouselPageCount(itemCount = 0, infiniteLoop = true))
        assertEquals(0, photoCarouselInitialPage(initialIndex = 0, itemCount = 0, infiniteLoop = true))
        assertEquals(0, photoCarouselRealIndex(page = 0, itemCount = 0, infiniteLoop = true))
        assertEquals(0, photoCarouselTargetPage(currentPage = 0, targetIndex = 0, itemCount = 0, infiniteLoop = true))
    }

    @Test
    fun infiniteLoopWrapsForwardFromLastPhotoToFirst() {
        val count = 11
        val totalPages = photoCarouselPageCount(itemCount = count, infiniteLoop = true)
        assertTrue(totalPages > count * 10)
        assertEquals(0, totalPages % count)

        val lastPhotoPage = photoCarouselInitialPage(initialIndex = 10, itemCount = count, infiniteLoop = true)
        assertEquals(10, photoCarouselRealIndex(page = lastPhotoPage, itemCount = count, infiniteLoop = true))
        assertEquals(0, photoCarouselRealIndex(page = lastPhotoPage + 1, itemCount = count, infiniteLoop = true))
        assertEquals(9, photoCarouselRealIndex(page = lastPhotoPage - 1, itemCount = count, infiniteLoop = true))
    }

    @Test
    fun infiniteLoopWrapsBackwardFromFirstPhotoToLast() {
        val count = 11
        val firstPhotoPage = photoCarouselInitialPage(initialIndex = 0, itemCount = count, infiniteLoop = true)
        assertEquals(0, photoCarouselRealIndex(page = firstPhotoPage, itemCount = count, infiniteLoop = true))
        assertEquals(10, photoCarouselRealIndex(page = firstPhotoPage - 1, itemCount = count, infiniteLoop = true))
    }

    @Test
    fun infiniteLoopTargetPageTakesShortestCircularPath() {
        val count = 11
        val lastPhotoPage = photoCarouselInitialPage(initialIndex = 10, itemCount = count, infiniteLoop = true)
        assertEquals(
            lastPhotoPage + 1,
            photoCarouselTargetPage(currentPage = lastPhotoPage, targetIndex = 0, itemCount = count, infiniteLoop = true)
        )

        val firstPhotoPage = photoCarouselInitialPage(initialIndex = 0, itemCount = count, infiniteLoop = true)
        assertEquals(
            firstPhotoPage - 1,
            photoCarouselTargetPage(currentPage = firstPhotoPage, targetIndex = 10, itemCount = count, infiniteLoop = true)
        )
    }
}
