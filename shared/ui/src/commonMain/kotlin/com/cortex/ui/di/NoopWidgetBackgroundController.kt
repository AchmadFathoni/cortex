package com.cortex.ui.di

import com.cortex.core.DEFAULT_WIDGET_ASPECT
import com.cortex.core.WidgetBackgroundController
import com.cortex.core.WidgetBackgroundMode
import com.cortex.core.WidgetCrop
import com.cortex.core.WidgetTextPosition
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow

class NoopWidgetBackgroundController : WidgetBackgroundController {
    private val _mode = MutableStateFlow(WidgetBackgroundMode.FIT_CENTER)
    private val _crop = MutableStateFlow(WidgetCrop())
    private val _image = MutableStateFlow<ByteArray?>(null)
    private val _aspect = MutableStateFlow(DEFAULT_WIDGET_ASPECT)
    private val _textPosition = MutableStateFlow(WidgetTextPosition.MIDDLE)

    override val mode: StateFlow<WidgetBackgroundMode> = _mode
    override val crop: StateFlow<WidgetCrop> = _crop
    override val image: StateFlow<ByteArray?> = _image
    override val aspect: StateFlow<Float> = _aspect
    override val textPosition: StateFlow<WidgetTextPosition> = _textPosition

    override fun chooseBackground() {}

    override fun clearBackground() {}

    override fun setBackgroundMode(mode: WidgetBackgroundMode) {
        _mode.value = mode
    }

    override fun setBackgroundCrop(crop: WidgetCrop) {
        _crop.value = crop
    }

    override fun setTextPosition(position: WidgetTextPosition) {
        _textPosition.value = position
    }
}
