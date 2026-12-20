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
package org.isoron.uhabits.widgets.activities

import android.app.Activity
import android.content.Intent
import android.os.Build
import android.os.Bundle
import android.util.Log
import org.isoron.uhabits.HabitsApplication
import org.isoron.uhabits.activities.habits.list.ListHabitsActivity
import org.isoron.uhabits.intents.PendingIntentFactory
import org.isoron.uhabits.receivers.WidgetComponent
import org.isoron.uhabits.receivers.create

/**
 * Invisible trampoline activity used by the week overview widget. Since a RemoteViews list
 * supports a single pending intent template, this activity dispatches to the right
 * behavior based on the action supplied by each fill-in intent.
 */
class WeekGridClickActivity : Activity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        try {
            handle(intent)
        } catch (e: RuntimeException) {
            Log.e(TAG, "could not process intent", e)
        }
        finish()
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
            overrideActivityTransition(OVERRIDE_TRANSITION_CLOSE, 0, 0)
        } else {
            @Suppress("DEPRECATION")
            overridePendingTransition(0, 0)
        }
    }

    private fun handle(intent: Intent) {
        val action = intent.action
        if (action != ACTION_TOGGLE && action != ACTION_NUMBER && action != ACTION_SHOW) return
        val app = applicationContext as HabitsApplication
        val data = app.component.intentParser.parseCheckmarkIntent(intent)
        when (action) {
            ACTION_TOGGLE -> {
                val controller = WidgetComponent::class.create(app.component).widgetController
                controller.onToggleRepetition(data.habit, data.date)
            }
            ACTION_NUMBER -> {
                val factory = PendingIntentFactory(this, app.component.intentFactory)
                val numberIntent = Intent(this, ListHabitsActivity::class.java).apply {
                    this.action = ListHabitsActivity.ACTION_EDIT
                    putExtras(factory.showNumberPickerFillIn(data.habit, data.date))
                    addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                }
                startActivity(numberIntent)
            }
            ACTION_SHOW -> {
                val showIntent = app.component.intentFactory
                    .startShowHabitActivity(this, data.habit.id!!)
                    .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                startActivity(showIntent)
            }
        }
    }

    companion object {
        const val ACTION_TOGGLE = "org.isoron.uhabits.WEEK_GRID_TOGGLE"
        const val ACTION_NUMBER = "org.isoron.uhabits.WEEK_GRID_NUMBER"
        const val ACTION_SHOW = "org.isoron.uhabits.WEEK_GRID_SHOW"
        private const val TAG = "WeekGridClickActivity"
    }
}
