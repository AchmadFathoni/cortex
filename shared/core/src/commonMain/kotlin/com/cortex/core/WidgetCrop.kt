package com.cortex.core

const val WIDGET_MAX_ZOOM = 4f

data class WidgetCrop(
    val panX: Float = 0.5f,
    val panY: Float = 0.5f,
    val zoom: Float = 1f,
)

data class CropRect(val left: Int, val top: Int, val width: Int, val height: Int)

fun cropRect(imageWidth: Int, imageHeight: Int, aspect: Float, crop: WidgetCrop): CropRect {
    val wide = imageWidth.toFloat() / imageHeight > aspect
    val baseWidth = if (wide) imageHeight * aspect else imageWidth.toFloat()
    val baseHeight = if (wide) imageHeight.toFloat() else imageWidth / aspect
    val zoom = crop.zoom.coerceIn(1f, WIDGET_MAX_ZOOM)
    val width = (baseWidth / zoom).toInt().coerceIn(1, imageWidth)
    val height = (baseHeight / zoom).toInt().coerceIn(1, imageHeight)
    val left = ((imageWidth - width) * crop.panX.coerceIn(0f, 1f)).toInt()
    val top = ((imageHeight - height) * crop.panY.coerceIn(0f, 1f)).toInt()
    return CropRect(left, top, width, height)
}
