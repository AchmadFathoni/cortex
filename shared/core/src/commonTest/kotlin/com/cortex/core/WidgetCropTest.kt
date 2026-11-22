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
    fun panByMovesAndClampsToEdges() {
        // At zoom 2 the selection is 100x50 inside a 400x100 image: 300x50 px of slack.
        assertEquals(
            CropRect(100, 25, 100, 50),
            cropRect(
                400,
                100,
                2f,
                panBy(WidgetCrop(0f, 0f, 2f), 400, 100, 2f, 100f, 25f),
            ),
        )
        assertEquals(
            WidgetCrop(1f, 1f),
            panBy(WidgetCrop(), 400, 100, 2f, 10_000f, 10_000f),
        )
        assertEquals(
            WidgetCrop(0f, 0f),
            panBy(WidgetCrop(), 400, 100, 2f, -10_000f, -10_000f),
        )
    }

    @Test
    fun resizeByKeepsOppositeCornerInPlace() {
        // Zoom 2: 100x50 selection at (150, 25); dragging the bottom-right corner grows it.
        val grown = resizeBy(WidgetCrop(0.5f, 0.5f, 2f), 400, 100, 2f, 1, 1, 50f, 25f)
        assertEquals(200f / 150f, grown.zoom, 0.0001f)
        assertEquals(150f / 250f, grown.panX, 0.0001f)
        assertEquals(1f, grown.panY, 0.0001f)

        // Dragging the top-left corner outwards keeps the bottom-right corner fixed.
        val fromTopLeft = resizeBy(WidgetCrop(0.5f, 0.5f, 2f), 400, 100, 2f, -1, -1, -50f, -25f)
        assertEquals(200f / 150f, fromTopLeft.zoom, 0.0001f)
        assertEquals(100f / 250f, fromTopLeft.panX, 0.0001f)
        assertEquals(0f, fromTopLeft.panY, 0.0001f)
    }

    @Test
    fun resizeByClampsZoom() {
        // Growing past the image stops at zoom 1.
        val grown = resizeBy(WidgetCrop(0.5f, 0.5f, 2f), 400, 100, 2f, 1, 1, 10_000f, 10_000f)
        assertEquals(1f, grown.zoom, 0.0001f)
        assertEquals(150f / 200f, grown.panX, 0.0001f)

        // Shrinking past the limit stops at the max zoom instead of inverting.
        val shrunk = resizeBy(WidgetCrop(0.5f, 0.5f, 2f), 400, 100, 2f, 1, 1, -10_000f, -10_000f)
        assertEquals(WIDGET_MAX_ZOOM, shrunk.zoom, 0.0001f)
        assertEquals(150f / 350f, shrunk.panX, 0.0001f)
    }

    @Test
    fun zoomIsClamped() {
        assertEquals(
            cropRect(400, 100, 2f, WidgetCrop(zoom = WIDGET_MAX_ZOOM)),
            cropRect(400, 100, 2f, WidgetCrop(zoom = 10f)),
        )
    }
}
