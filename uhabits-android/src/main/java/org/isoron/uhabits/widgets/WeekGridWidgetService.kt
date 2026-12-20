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

import android.content.Context
import android.content.Intent
import android.os.Looper
import android.widget.RemoteViews
import android.widget.RemoteViewsService
import android.widget.RemoteViewsService.RemoteViewsFactory
import org.isoron.platform.gui.toInt
import org.isoron.platform.time.LocalDate
import org.isoron.platform.time.getToday
import org.isoron.uhabits.HabitsApplication
import org.isoron.uhabits.R
import org.isoron.uhabits.core.models.Entry
import org.isoron.uhabits.core.models.Habit
import org.isoron.uhabits.core.ui.views.WidgetTheme
import org.isoron.uhabits.intents.IntentFactory
import org.isoron.uhabits.intents.PendingIntentFactory
import org.isoron.uhabits.widgets.activities.WeekGridClickActivity

class WeekGridWidgetService : RemoteViewsService() {
    override fun onGetViewFactory(intent: Intent): RemoteViewsFactory {
        return WeekGridRemoteViewsFactory(this.applicationContext)
    }
}

internal enum class WeekGridCellState { DONE, SKIPPED, MISSED, FUTURE }

internal class WeekGridRow(
    val habit: Habit,
    val id: Long,
    val name: String,
    val color: Int,
    val isNumerical: Boolean,
    val states: List<WeekGridCellState>
)

internal class WeekGridRemoteViewsFactory(private val context: Context) : RemoteViewsFactory {
    private var rows: List<WeekGridRow> = emptyList()
    private var dates: List<LocalDate> = emptyList()
    private var today: LocalDate = getToday()
    private var useActivity: Boolean = false

    override fun onCreate() {}

    override fun onDestroy() {}

    override fun onDataSetChanged() {
        if (Looper.myLooper() == null) Looper.prepare()
        val app = context.applicationContext as HabitsApplication
        val habitList = app.component.habitList
        today = getToday()
        dates = weekGridDates(today)
        useActivity = habitList.any { !it.isArchived && it.isNumerical }
        val theme = WidgetTheme()
        rows = habitList.filter { !it.isArchived }.map { habit ->
            val states = dates.map { date ->
                if (date > today) {
                    WeekGridCellState.FUTURE
                } else {
                    val entry = habit.computedEntries.get(date)
                    val done = if (habit.isNumerical) {
                        entry.completed
                    } else {
                        entry.value == Entry.YES_MANUAL || entry.value == Entry.YES_AUTO
                    }
                    when {
                        done -> WeekGridCellState.DONE
                        entry.value == Entry.SKIP -> WeekGridCellState.SKIPPED
                        else -> WeekGridCellState.MISSED
                    }
                }
            }
            WeekGridRow(
                habit = habit,
                id = habit.id ?: -1L,
                name = habit.name,
                color = theme.color(habit.color).toInt(),
                isNumerical = habit.isNumerical,
                states = states
            )
        }
    }

    override fun getCount(): Int = rows.size

    override fun getViewAt(position: Int): RemoteViews? {
        if (position < 0 || position >= rows.size) return null
        val row = rows[position]
        val textColor = WeekGridColors.text(context)
        val views = RemoteViews(context.packageName, R.layout.widget_week_grid_row)
        views.setTextViewText(R.id.row_name, row.name)
        views.setTextColor(R.id.row_name, textColor)

        val dayIds = intArrayOf(
            R.id.row_day_0,
            R.id.row_day_1,
            R.id.row_day_2,
            R.id.row_day_3,
            R.id.row_day_4,
            R.id.row_day_5,
            R.id.row_day_6
        )
        for (i in 0..6) {
            val (res, color) = when (row.states[i]) {
                WeekGridCellState.FUTURE -> R.drawable.ic_week_cell_future to withAlpha(textColor, 60)
                WeekGridCellState.DONE -> R.drawable.ic_week_cell_done to withAlpha(row.color, 255)
                WeekGridCellState.SKIPPED -> R.drawable.ic_week_cell_skipped to withAlpha(row.color, 255)
                WeekGridCellState.MISSED -> R.drawable.ic_week_cell_missed to withAlpha(row.color, 90)
            }
            views.setImageViewResource(dayIds[i], res)
            views.setInt(dayIds[i], "setColorFilter", color)
        }

        val doneToday = row.states[3] == WeekGridCellState.DONE
        if (doneToday) {
            views.setImageViewResource(R.id.row_check, R.drawable.ic_week_check_on)
            views.setInt(R.id.row_check, "setColorFilter", withAlpha(row.color, 255))
        } else {
            views.setImageViewResource(R.id.row_check, R.drawable.ic_week_check_off)
            views.setInt(R.id.row_check, "setColorFilter", withAlpha(row.color, 140))
        }

        val factory = PendingIntentFactory(context, IntentFactory())
        if (useActivity) {
            // The ListView has a single template (the click trampoline activity), which
            // dispatches on the action supplied by each fill-in.
            val cellAction = if (row.isNumerical) {
                WeekGridClickActivity.ACTION_NUMBER
            } else {
                WeekGridClickActivity.ACTION_TOGGLE
            }
            for (i in 0..3) {
                views.setOnClickFillInIntent(
                    dayIds[i],
                    factory.weekGridClickFillIn(cellAction, row.habit, dates[i])
                )
            }
            views.setOnClickFillInIntent(
                R.id.row_check,
                factory.weekGridClickFillIn(cellAction, row.habit, today)
            )
            views.setOnClickFillInIntent(
                R.id.row_name,
                factory.weekGridClickFillIn(WeekGridClickActivity.ACTION_SHOW, row.habit, today)
            )
        } else {
            for (i in 0..3) {
                views.setOnClickFillInIntent(
                    dayIds[i],
                    factory.toggleCheckmarkFillIn(row.habit, dates[i])
                )
            }
            views.setOnClickFillInIntent(
                R.id.row_check,
                factory.toggleCheckmarkFillIn(row.habit, today)
            )
        }
        return views
    }

    override fun getLoadingView(): RemoteViews? = null

    override fun getViewTypeCount(): Int = 1

    override fun getItemId(position: Int): Long = rows[position].id

    override fun hasStableIds(): Boolean = true
}
