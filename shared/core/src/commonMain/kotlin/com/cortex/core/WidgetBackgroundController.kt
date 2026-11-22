package com.cortex.core

import kotlinx.coroutines.flow.StateFlow

interface WidgetBackgroundController {
    val mode: StateFlow<WidgetBackgroundMode>
    val crop: StateFlow<WidgetCrop>

    fun chooseBackground()
    fun clearBackground()
    fun setBackgroundMode(mode: WidgetBackgroundMode)
    fun setBackgroundCrop(crop: WidgetCrop)
}
