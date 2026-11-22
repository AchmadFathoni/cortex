package com.cortex.core

const val WIDGET_MAX_ZOOM = 4f

/** Fallback aspect of the 4x1 default widget, used before the launcher reports a size. */
const val DEFAULT_WIDGET_ASPECT = 4f

data class WidgetCrop(
    val panX: Float = 0.5f,
    val panY: Float = 0.5f,
    val zoom: Float = 1f,
)

data class CropRect(val left: Int, val top: Int, val width: Int, val height: Int)

/** Moves the selection by [deltaX]/[deltaY] image pixels, clamped to the image. */
fun panBy(
    crop: WidgetCrop,
    imageWidth: Int,
    imageHeight: Int,
    aspect: Float,
    deltaX: Float,
    deltaY: Float,
): WidgetCrop {
    val rect = cropRect(imageWidth, imageHeight, aspect, crop)
    val slackX = (imageWidth - rect.width).coerceAtLeast(1)
    val slackY = (imageHeight - rect.height).coerceAtLeast(1)
    return crop.copy(
        panX = (crop.panX + deltaX / slackX).coerceIn(0f, 1f),
        panY = (crop.panY + deltaY / slackY).coerceIn(0f, 1f),
    )
}

/**
 * Resizes the selection by dragging one corner, keeping the opposite corner in place.
 * [handleX]/[handleY] are -1 for the top/left edge, +1 for the bottom/right edge.
 */
fun resizeBy(
    crop: WidgetCrop,
    imageWidth: Int,
    imageHeight: Int,
    aspect: Float,
    handleX: Int,
    handleY: Int,
    deltaX: Float,
    deltaY: Float,
): WidgetCrop {
    val baseWidth = baseWidth(imageWidth, imageHeight, aspect)
    val baseHeight = baseHeight(imageWidth, imageHeight, aspect)
    val zoom = crop.zoom.coerceIn(1f, WIDGET_MAX_ZOOM)
    val width = baseWidth / zoom
    val height = baseHeight / zoom
    val left = (imageWidth - width) * crop.panX.coerceIn(0f, 1f)
    val top = (imageHeight - height) * crop.panY.coerceIn(0f, 1f)

    val draggedWidth = width + handleX * deltaX
    val draggedHeight = height + handleY * deltaY
    val newWidth = maxOf(draggedWidth, draggedHeight * aspect)
        .coerceAtLeast(baseWidth / WIDGET_MAX_ZOOM)
    val newZoom = (baseWidth / newWidth).coerceIn(1f, WIDGET_MAX_ZOOM)
    val newWidthPx = baseWidth / newZoom
    val newHeightPx = baseHeight / newZoom

    val newLeft = if (handleX > 0) left else left + width - newWidthPx
    val newTop = if (handleY > 0) top else top + height - newHeightPx
    val clampedLeft = newLeft.coerceIn(0f, (imageWidth - newWidthPx).coerceAtLeast(0f))
    val clampedTop = newTop.coerceIn(0f, (imageHeight - newHeightPx).coerceAtLeast(0f))
    return WidgetCrop(
        panX = if (imageWidth > newWidthPx) clampedLeft / (imageWidth - newWidthPx) else 0f,
        panY = if (imageHeight > newHeightPx) clampedTop / (imageHeight - newHeightPx) else 0f,
        zoom = newZoom,
    )
}

fun cropRect(imageWidth: Int, imageHeight: Int, aspect: Float, crop: WidgetCrop): CropRect {
    val zoom = crop.zoom.coerceIn(1f, WIDGET_MAX_ZOOM)
    val width = (baseWidth(imageWidth, imageHeight, aspect) / zoom).toInt().coerceIn(1, imageWidth)
    val height = (baseHeight(imageWidth, imageHeight, aspect) / zoom)
        .toInt()
        .coerceIn(1, imageHeight)
    val left = ((imageWidth - width) * crop.panX.coerceIn(0f, 1f)).toInt()
    val top = ((imageHeight - height) * crop.panY.coerceIn(0f, 1f)).toInt()
    return CropRect(left, top, width, height)
}

private fun baseWidth(imageWidth: Int, imageHeight: Int, aspect: Float): Float =
    if (imageWidth.toFloat() / imageHeight > aspect) imageHeight * aspect else imageWidth.toFloat()

private fun baseHeight(imageWidth: Int, imageHeight: Int, aspect: Float): Float =
    if (imageWidth.toFloat() / imageHeight > aspect) imageHeight.toFloat() else imageWidth / aspect
