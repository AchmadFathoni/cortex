package com.cortex.widget

import android.content.Context
import com.cortex.core.DEFAULT_WIDGET_ASPECT
import com.cortex.core.WidgetBackgroundMode
import com.cortex.core.WidgetCrop
import com.cortex.core.WidgetTextPosition

object WidgetBackgroundSettings {
    private const val PREFS = "cortex_widget"
    private const val KEY_MODE = "background_mode"
    private const val KEY_PAN_X = "background_pan_x"
    private const val KEY_PAN_Y = "background_pan_y"
    private const val KEY_ZOOM = "background_zoom"
    private const val KEY_ASPECT = "background_aspect"
    private const val KEY_TEXT_POSITION = "text_position"

    fun mode(context: Context): WidgetBackgroundMode {
        val stored = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
            .getString(KEY_MODE, null)
        return WidgetBackgroundMode.entries.firstOrNull { it.name == stored }
            ?: WidgetBackgroundMode.FIT_CENTER
    }

    fun setMode(context: Context, mode: WidgetBackgroundMode) {
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
            .edit()
            .putString(KEY_MODE, mode.name)
            .apply()
    }

    fun crop(context: Context): WidgetCrop {
        val prefs = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
        val default = WidgetCrop()
        return WidgetCrop(
            panX = prefs.getFloat(KEY_PAN_X, default.panX),
            panY = prefs.getFloat(KEY_PAN_Y, default.panY),
            zoom = prefs.getFloat(KEY_ZOOM, default.zoom),
        )
    }

    fun setCrop(context: Context, crop: WidgetCrop) {
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
            .edit()
            .putFloat(KEY_PAN_X, crop.panX)
            .putFloat(KEY_PAN_Y, crop.panY)
            .putFloat(KEY_ZOOM, crop.zoom)
            .apply()
    }

    /** Aspect of the widget as last reported by the launcher, so the app can preview the crop. */
    fun aspect(context: Context): Float = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
        .getFloat(KEY_ASPECT, DEFAULT_WIDGET_ASPECT)

    fun setAspect(context: Context, aspect: Float) {
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
            .edit()
            .putFloat(KEY_ASPECT, aspect)
            .apply()
    }

    fun textPosition(context: Context): WidgetTextPosition {
        val stored = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
            .getString(KEY_TEXT_POSITION, null)
        return WidgetTextPosition.entries.firstOrNull { it.name == stored }
            ?: WidgetTextPosition.MIDDLE
    }

    fun setTextPosition(context: Context, position: WidgetTextPosition) {
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
            .edit()
            .putString(KEY_TEXT_POSITION, position.name)
            .apply()
    }
}
