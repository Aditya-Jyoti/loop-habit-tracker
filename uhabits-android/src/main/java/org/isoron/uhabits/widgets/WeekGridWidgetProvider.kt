/*
 * Copyright (C) 2016-2025 Álinson Santos Xavier <git@axavier.org>
 *
 * This file is part of Loop Habit Tracker.
 *
 * Loop Habit Tracker is free software: you can redistribute it and/or modify
 * it under the terms of the GNU General Public License as published by the
 * Free Software Foundation, either version 3 of the License, or (at your
 * option) any later version.
 *
 * Loop Habit Tracker is distributed in the hope that it will be useful, but
 * WITHOUT ANY WARRANTY; without even the implied warranty of MERCHANTABILITY
 * or FITNESS FOR A PARTICULAR PURPOSE. See the GNU General Public License for
 * more details.
 *
 * You should have received a copy of the GNU General Public License along
 * with this program. If not, see <http://www.gnu.org/licenses/>.
 */
package org.isoron.uhabits.widgets

import android.annotation.SuppressLint
import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.res.ColorStateList
import android.content.res.Configuration
import android.graphics.Color
import android.graphics.Typeface
import android.net.Uri
import android.os.Build
import android.text.SpannableString
import android.text.style.StyleSpan
import android.widget.RemoteViews
import org.isoron.platform.time.LocalDate
import org.isoron.platform.time.getToday
import org.isoron.uhabits.HabitsApplication
import org.isoron.uhabits.R
import org.isoron.uhabits.core.ui.ThemeSwitcher
import org.isoron.uhabits.intents.IntentFactory
import org.isoron.uhabits.intents.PendingIntentFactory
import org.isoron.uhabits.utils.LoopDynamicColors
import java.util.Locale

/**
 * Returns the 7 dates shown by the week overview widget. The centre date (index 3) is
 * today, followed by three days before and three days after it.
 */
internal fun weekGridDates(today: LocalDate): List<LocalDate> =
    (0..6).map { i ->
        val delta = i - 3
        if (delta < 0) today.minus(-delta) else today.plus(delta)
    }

/**
 * Returns the header letter for the given date: the first letter of the locale's short
 * weekday name, in uppercase.
 */
internal fun weekGridHeaderLetter(date: LocalDate, locale: Locale): String {
    val d = date.dayOfWeek.daysSinceSunday
    val javaDay = java.time.DayOfWeek.of(if (d == 0) 7 else d)
    val name = javaDay.getDisplayName(java.time.format.TextStyle.SHORT, locale)
    return name.take(1).uppercase(locale)
}

/**
 * All theme color decisions for the week overview widget live here.
 */
internal object WeekGridColors {
    private fun isDark(context: Context): Boolean {
        val app = context.applicationContext as HabitsApplication
        val theme = app.component.preferences.theme
        val nightMode = context.resources.configuration.uiMode and Configuration.UI_MODE_NIGHT_MASK
        return theme == ThemeSwitcher.THEME_DARK ||
            (theme == ThemeSwitcher.THEME_AUTOMATIC && nightMode == Configuration.UI_MODE_NIGHT_YES)
    }

    private fun isDynamic(context: Context): Boolean {
        val app = context.applicationContext as HabitsApplication
        return LoopDynamicColors.isActive(context, app.component.preferences)
    }

    @SuppressLint("NewApi")
    fun background(context: Context): Int = when {
        isDynamic(context) -> LoopDynamicColors.background(context, isDark(context))
        isDark(context) -> Color.parseColor("#000000")
        else -> Color.parseColor("#FFFFFF")
    }

    @SuppressLint("NewApi")
    fun text(context: Context): Int = when {
        isDynamic(context) -> LoopDynamicColors.text(context, isDark(context))
        isDark(context) -> Color.parseColor("#DEDEDE")
        else -> Color.parseColor("#303030")
    }

    @SuppressLint("NewApi")
    fun accent(context: Context): Int =
        if (isDynamic(context)) {
            LoopDynamicColors.accent(context, isDark(context))
        } else {
            Color.parseColor("#2196F3")
        }
}

internal fun withAlpha(color: Int, alpha: Int): Int =
    (color and 0x00FFFFFF) or ((alpha.coerceIn(0, 255)) shl 24)

class WeekGridWidgetProvider : AppWidgetProvider() {
    override fun onUpdate(
        context: Context,
        appWidgetManager: AppWidgetManager,
        appWidgetIds: IntArray
    ) {
        updateWidgets(context, appWidgetManager, appWidgetIds)
    }

    companion object {
        /**
         * Rebuilds the root views and reloads the data of every instance of this widget.
         */
        fun refreshAll(context: Context) {
            val manager = AppWidgetManager.getInstance(context)
            val ids = manager.getAppWidgetIds(ComponentName(context, WeekGridWidgetProvider::class.java))
            if (ids.isEmpty()) return
            updateWidgets(context, manager, ids)
        }

        private fun updateWidgets(
            context: Context,
            manager: AppWidgetManager,
            ids: IntArray
        ) {
            for (id in ids) {
                manager.updateAppWidget(id, buildRootViews(context, id))
            }
            manager.notifyAppWidgetViewDataChanged(ids, R.id.week_grid_list)
        }

        private fun buildRootViews(context: Context, widgetId: Int): RemoteViews {
            val app = context.applicationContext as HabitsApplication
            val prefs = app.component.preferences
            val views = RemoteViews(context.packageName, R.layout.widget_week_grid)

            val textColor = WeekGridColors.text(context)
            val accent = WeekGridColors.accent(context)
            val bgColor = withAlpha(WeekGridColors.background(context), prefs.widgetOpacity)
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                views.setColorStateList(
                    R.id.week_grid_root,
                    "setBackgroundTintList",
                    ColorStateList.valueOf(bgColor)
                )
            } else {
                views.setInt(R.id.week_grid_root, "setBackgroundColor", bgColor)
            }

            val headerIds = intArrayOf(
                R.id.header_day_0,
                R.id.header_day_1,
                R.id.header_day_2,
                R.id.header_day_3,
                R.id.header_day_4,
                R.id.header_day_5,
                R.id.header_day_6
            )
            val dates = weekGridDates(getToday())
            val locale = Locale.getDefault()
            for (i in 0..6) {
                val letter = weekGridHeaderLetter(dates[i], locale)
                if (i == 3) {
                    val s = SpannableString(letter)
                    s.setSpan(StyleSpan(Typeface.BOLD), 0, s.length, 0)
                    views.setTextViewText(headerIds[i], s)
                    views.setTextColor(headerIds[i], accent)
                } else {
                    views.setTextViewText(headerIds[i], letter)
                    views.setTextColor(headerIds[i], withAlpha(textColor, 153))
                }
            }
            views.setTextColor(R.id.week_grid_empty, textColor)

            val serviceIntent = Intent(context, WeekGridWidgetService::class.java).apply {
                putExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, widgetId)
                data = Uri.parse(toUri(Intent.URI_INTENT_SCHEME))
            }
            views.setRemoteAdapter(R.id.week_grid_list, serviceIntent)
            views.setEmptyView(R.id.week_grid_list, R.id.week_grid_empty)

            val factory = PendingIntentFactory(context, IntentFactory())
            val useActivity = app.component.habitList.any { !it.isArchived && it.isNumerical }
            val template: PendingIntent = if (useActivity) {
                factory.weekGridClickTemplate()
            } else {
                factory.toggleCheckmarkTemplate()
            }
            views.setPendingIntentTemplate(R.id.week_grid_list, template)
            return views
        }
    }
}
