package com.cortex.widget

import android.content.Context
import android.net.Uri
import com.cortex.core.WidgetBackgroundController
import com.cortex.core.WidgetBackgroundMode
import com.cortex.core.WidgetCrop
import com.cortex.core.WidgetUpdater
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.launch

class AndroidWidgetBackgroundController(
    private val context: Context,
    private val widgetUpdater: WidgetUpdater,
) : WidgetBackgroundController {
    var picker: (() -> Unit)? = null
    private val _mode = MutableStateFlow(WidgetBackgroundSettings.mode(context))
    private val _crop = MutableStateFlow(WidgetBackgroundSettings.crop(context))

    override val mode: StateFlow<WidgetBackgroundMode> = _mode
    override val crop: StateFlow<WidgetCrop> = _crop

    override fun chooseBackground() {
        picker?.invoke()
    }

    override fun clearBackground() {
        CoroutineScope(Dispatchers.IO).launch {
            WidgetBackgroundStore.clear(context)
            widgetUpdater.notifyDataChanged()
        }
    }

    override fun setBackgroundMode(mode: WidgetBackgroundMode) {
        WidgetBackgroundSettings.setMode(context, mode)
        _mode.value = mode
        widgetUpdater.notifyDataChanged()
    }

    override fun setBackgroundCrop(crop: WidgetCrop) {
        WidgetBackgroundSettings.setCrop(context, crop)
        _crop.value = crop
        widgetUpdater.notifyDataChanged()
    }

    fun saveImage(uri: Uri) {
        CoroutineScope(Dispatchers.IO).launch {
            WidgetBackgroundStore.save(context, uri)
            widgetUpdater.notifyDataChanged()
        }
    }
}
