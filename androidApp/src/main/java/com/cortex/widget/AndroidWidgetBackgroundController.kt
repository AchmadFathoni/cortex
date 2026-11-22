package com.cortex.widget

import android.content.Context
import android.graphics.Bitmap
import android.net.Uri
import com.cortex.core.WidgetBackgroundController
import com.cortex.core.WidgetBackgroundMode
import com.cortex.core.WidgetCrop
import com.cortex.core.WidgetTextPosition
import com.cortex.core.WidgetUpdater
import java.io.ByteArrayOutputStream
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
    private val _image = MutableStateFlow<ByteArray?>(null)
    private val _aspect = MutableStateFlow(WidgetBackgroundSettings.aspect(context))
    private val _textPosition = MutableStateFlow(WidgetBackgroundSettings.textPosition(context))

    override val mode: StateFlow<WidgetBackgroundMode> = _mode
    override val crop: StateFlow<WidgetCrop> = _crop
    override val image: StateFlow<ByteArray?> = _image
    override val aspect: StateFlow<Float> = _aspect
    override val textPosition: StateFlow<WidgetTextPosition> = _textPosition

    init {
        loadImagePreview()
    }

    /** Picks up the widget size the launcher reported while the app was in the background. */
    fun refreshWidgetAspect() {
        _aspect.value = WidgetBackgroundSettings.aspect(context)
    }

    override fun chooseBackground() {
        picker?.invoke()
    }

    override fun clearBackground() {
        CoroutineScope(Dispatchers.IO).launch {
            WidgetBackgroundStore.clear(context)
            _image.value = null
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

    override fun setTextPosition(position: WidgetTextPosition) {
        WidgetBackgroundSettings.setTextPosition(context, position)
        _textPosition.value = position
        widgetUpdater.notifyDataChanged()
    }

    fun saveImage(uri: Uri) {
        CoroutineScope(Dispatchers.IO).launch {
            WidgetBackgroundStore.save(context, uri)
            loadImagePreview()
            widgetUpdater.notifyDataChanged()
        }
    }

    // The preview must match exactly what the widget crops, so encode the downscaled bitmap.
    private fun loadImagePreview() {
        CoroutineScope(Dispatchers.IO).launch {
            val bitmap = WidgetBackgroundStore.load(context)?.bitmap ?: return@launch
            _image.value = ByteArrayOutputStream().use { out ->
                if (bitmap.compress(Bitmap.CompressFormat.JPEG, 85, out)) out.toByteArray() else null
            }
        }
    }
}
