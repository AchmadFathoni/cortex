package com.cortex.core

import kotlin.test.Test
import kotlin.test.assertEquals

class WidgetCropTest {
    @Test
    fun matchingAspectKeepsWholeImage() {
        assertEquals(CropRect(0, 0, 320, 160), cropRect(320, 160, 2f, WidgetCrop()))
    }

    @Test
    fun tallImageCentersVertically() {
        assertEquals(CropRect(0, 175, 100, 50), cropRect(100, 400, 2f, WidgetCrop()))
    }

    @Test
    fun wideImageCentersHorizontally() {
        assertEquals(CropRect(100, 0, 200, 100), cropRect(400, 100, 2f, WidgetCrop()))
    }

    @Test
    fun zoomShrinksWindowAndPanMovesIt() {
        assertEquals(CropRect(0, 0, 100, 50), cropRect(400, 100, 2f, WidgetCrop(0f, 0f, 2f)))
        assertEquals(CropRect(300, 50, 100, 50), cropRect(400, 100, 2f, WidgetCrop(1f, 1f, 2f)))
    }

    @Test
    fun zoomIsClamped() {
        assertEquals(
            cropRect(400, 100, 2f, WidgetCrop(zoom = WIDGET_MAX_ZOOM)),
            cropRect(400, 100, 2f, WidgetCrop(zoom = 10f)),
        )
    }
}
