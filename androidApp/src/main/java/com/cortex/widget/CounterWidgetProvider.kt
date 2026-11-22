package com.cortex.widget

import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.util.TypedValue
import android.view.Gravity
import android.view.View
import android.widget.RemoteViews
import com.cortex.R
import com.cortex.app.MainActivity
import com.cortex.core.DEFAULT_WIDGET_ASPECT
import com.cortex.core.WidgetBackgroundMode
import com.cortex.core.WidgetCrop
import com.cortex.core.WidgetTextPosition
import com.cortex.core.elapsedBreakdown
import com.cortex.core.elapsedClockZoneId
import com.cortex.core.nowMillis
import com.cortex.data.database.CounterEntity
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

class CounterWidgetProvider : AppWidgetProvider() {
    override fun onUpdate(
        context: Context,
        appWidgetManager: AppWidgetManager,
        appWidgetIds: IntArray,
    ) {
        val pendingResult = goAsync()
        CoroutineScope(Dispatchers.IO).launch {
            try {
                updateAll(context, appWidgetManager, appWidgetIds)
            } finally {
                pendingResult.finish()
            }
        }
    }

    companion object {
        fun refreshAllAsync(context: Context) {
            val appContext = context.applicationContext
            CoroutineScope(Dispatchers.IO).launch {
                refreshNow(appContext)
            }
        }

        suspend fun refreshNow(context: Context) {
            val appContext = context.applicationContext
            val manager = AppWidgetManager.getInstance(appContext)
            val ids = manager.getAppWidgetIds(
                ComponentName(appContext, CounterWidgetProvider::class.java),
            )
            if (ids.isNotEmpty()) {
                updateAll(appContext, manager, ids)
            }
        }

        private suspend fun updateAll(
            context: Context,
            manager: AppWidgetManager,
            appWidgetIds: IntArray,
        ) {
            val counter = getDatabase(context).counterDao().getCounter()
            val background = WidgetBackgroundStore.load(context)
            val mode = WidgetBackgroundSettings.mode(context)
            val crop = WidgetBackgroundSettings.crop(context)
            val textPosition = WidgetBackgroundSettings.textPosition(context)
            val now = nowMillis()
            for (appWidgetId in appWidgetIds) {
                val options = manager.getAppWidgetOptions(appWidgetId)
                val widgetHeight = options
                    .getInt(AppWidgetManager.OPTION_APPWIDGET_MIN_HEIGHT)
                    .takeIf { it > 0 }
                    ?: options.getInt(AppWidgetManager.OPTION_APPWIDGET_MAX_HEIGHT)
                val widgetWidth = options
                    .getInt(AppWidgetManager.OPTION_APPWIDGET_MIN_WIDTH)
                    .takeIf { it > 0 }
                    ?: options.getInt(AppWidgetManager.OPTION_APPWIDGET_MAX_WIDTH)
                val fillHeightDp = if (widgetHeight > 0) widgetHeight / 2f + 12f else 80f
                val aspect = if (widgetWidth > 0 && widgetHeight > 0) {
                    widgetWidth.toFloat() / widgetHeight
                } else {
                    DEFAULT_WIDGET_ASPECT
                }
                if (WidgetBackgroundSettings.aspect(context) != aspect) {
                    WidgetBackgroundSettings.setAspect(context, aspect)
                }
                manager.updateAppWidget(
                    appWidgetId,
                    buildViews(
                        context = context,
                        appWidgetId = appWidgetId,
                        counter = counter,
                        background = background,
                        backgroundMode = mode,
                        backgroundCrop = crop,
                        textPosition = textPosition,
                        aspect = aspect,
                        fillHeightDp = fillHeightDp,
                        nowMillis = now,
                    ),
                )
            }
            if (counter != null) {
                WidgetRefreshReceiver.scheduleNext(context, counter.startEpochMillis)
            }
        }

        private fun buildViews(
            context: Context,
            appWidgetId: Int,
            counter: CounterEntity?,
            background: WidgetBackground?,
            backgroundMode: WidgetBackgroundMode,
            backgroundCrop: WidgetCrop,
            textPosition: WidgetTextPosition,
            aspect: Float,
            fillHeightDp: Float,
            nowMillis: Long,
        ): RemoteViews {
            val views = RemoteViews(context.packageName, R.layout.widget_counter)
            views.setInt(
                R.id.widget_text_block,
                "setGravity",
                when (textPosition) {
                    WidgetTextPosition.TOP -> Gravity.TOP or Gravity.CENTER_HORIZONTAL
                    WidgetTextPosition.MIDDLE -> Gravity.CENTER
                    WidgetTextPosition.BOTTOM -> Gravity.BOTTOM or Gravity.CENTER_HORIZONTAL
                },
            )

            val openIntent = Intent(context, MainActivity::class.java)
            val openPendingIntent = PendingIntent.getActivity(
                context,
                appWidgetId,
                openIntent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
            )
            views.setOnClickPendingIntent(R.id.widget_root, openPendingIntent)

            if (background != null) {
                val fit = backgroundMode == WidgetBackgroundMode.FIT_CENTER
                if (fit) {
                    views.setImageViewBitmap(
                        R.id.widget_background_image_fit,
                        background.bitmap,
                    )
                    views.setInt(
                        R.id.widget_top_fill,
                        "setBackgroundColor",
                        background.topColor,
                    )
                    views.setInt(
                        R.id.widget_bottom_fill,
                        "setBackgroundColor",
                        background.bottomColor,
                    )
                    views.setViewLayoutHeight(
                        R.id.widget_top_fill,
                        fillHeightDp,
                        TypedValue.COMPLEX_UNIT_DIP,
                    )
                    views.setViewLayoutHeight(
                        R.id.widget_bottom_fill,
                        fillHeightDp,
                        TypedValue.COMPLEX_UNIT_DIP,
                    )
                    views.setViewVisibility(R.id.widget_top_fill, View.VISIBLE)
                    views.setViewVisibility(R.id.widget_bottom_fill, View.VISIBLE)
                    views.setViewVisibility(R.id.widget_background_image_fit, View.VISIBLE)
                    views.setViewVisibility(R.id.widget_background_image_crop, View.GONE)
                } else {
                    views.setImageViewBitmap(
                        R.id.widget_background_image_crop,
                        WidgetBackgroundStore.crop(background.bitmap, aspect, backgroundCrop),
                    )
                    views.setViewVisibility(R.id.widget_top_fill, View.GONE)
                    views.setViewVisibility(R.id.widget_bottom_fill, View.GONE)
                    views.setViewVisibility(R.id.widget_background_image_fit, View.GONE)
                    views.setViewVisibility(R.id.widget_background_image_crop, View.VISIBLE)
                }
                views.setViewVisibility(R.id.widget_scrim, View.VISIBLE)
            } else {
                views.setViewVisibility(R.id.widget_top_fill, View.GONE)
                views.setViewVisibility(R.id.widget_bottom_fill, View.GONE)
                views.setViewVisibility(R.id.widget_background_image_fit, View.GONE)
                views.setViewVisibility(R.id.widget_background_image_crop, View.GONE)
                views.setViewVisibility(R.id.widget_scrim, View.GONE)
            }

            if (counter == null) {
                views.setTextViewText(R.id.widget_title, context.getString(R.string.app_name))
                views.setViewVisibility(R.id.widget_content, View.GONE)
                views.setTextViewText(R.id.widget_hint, context.getString(R.string.widget_empty))
                views.setViewVisibility(R.id.widget_hint, View.VISIBLE)
                return views
            }

            val breakdown = elapsedBreakdown(counter.startEpochMillis, nowMillis)
            val zone = elapsedClockZoneId(counter.startEpochMillis)

            views.setTextViewText(R.id.widget_title, counter.title)
            views.setTextViewText(R.id.widget_days, breakdown.days.toString().padStart(2, '0') + ":")
            // The clocks' own tickers render HH: and mm:ss; they wrap instead of overflowing.
            views.setString(R.id.widget_hours, "setTimeZone", zone)
            views.setCharSequence(R.id.widget_hours, "setFormat12Hour", "HH:")
            views.setCharSequence(R.id.widget_hours, "setFormat24Hour", "HH:")
            views.setString(R.id.widget_clock, "setTimeZone", zone)
            views.setCharSequence(R.id.widget_clock, "setFormat12Hour", "mm:ss")
            views.setCharSequence(R.id.widget_clock, "setFormat24Hour", "mm:ss")
            views.setViewVisibility(R.id.widget_content, View.VISIBLE)
            views.setViewVisibility(R.id.widget_hint, View.GONE)
            return views
        }
    }
}
