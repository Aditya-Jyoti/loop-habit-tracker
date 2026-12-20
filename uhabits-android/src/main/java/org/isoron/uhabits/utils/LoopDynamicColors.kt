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

package org.isoron.uhabits.utils

import android.content.Context
import android.os.Build
import androidx.annotation.RequiresApi
import org.isoron.uhabits.core.preferences.Preferences

object LoopDynamicColors {
    fun isActive(context: Context, prefs: Preferences): Boolean =
        prefs.isDynamicColorEnabled && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S

    @RequiresApi(Build.VERSION_CODES.S)
    fun accent(context: Context, dark: Boolean): Int =
        context.getColor(
            if (dark) android.R.color.system_accent1_200 else android.R.color.system_accent1_600
        )

    @RequiresApi(Build.VERSION_CODES.S)
    fun background(context: Context, dark: Boolean): Int =
        context.getColor(
            if (dark) android.R.color.system_neutral1_900 else android.R.color.system_neutral1_50
        )

    @RequiresApi(Build.VERSION_CODES.S)
    fun text(context: Context, dark: Boolean): Int =
        context.getColor(
            if (dark) android.R.color.system_neutral1_100 else android.R.color.system_neutral1_900
        )
}
