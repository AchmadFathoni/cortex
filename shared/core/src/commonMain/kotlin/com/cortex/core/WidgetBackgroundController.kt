package com.cortex.core

import kotlinx.coroutines.flow.StateFlow

interface WidgetBackgroundController {
    val mode: StateFlow<WidgetBackgroundMode>
    val crop: StateFlow<WidgetCrop>

    /** Downscaled image as encoded bytes (JPEG/PNG), or null when no background is set. */
    val image: StateFlow<ByteArray?>

    /** Width/height ratio of the widget on the launcher, for previewing the crop. */
    val aspect: StateFlow<Float>

    val textPosition: StateFlow<WidgetTextPosition>

    fun chooseBackground()
    fun clearBackground()
    fun setBackgroundMode(mode: WidgetBackgroundMode)
    fun setBackgroundCrop(crop: WidgetCrop)
    fun setTextPosition(position: WidgetTextPosition)
}
