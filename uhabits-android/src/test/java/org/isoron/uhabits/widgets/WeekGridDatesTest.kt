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

import org.isoron.platform.time.LocalDate
import org.junit.Assert.assertEquals
import org.junit.Test
import java.util.Locale

class WeekGridDatesTest {
    @Test
    fun testCentreIsToday() {
        val today = LocalDate(2024, 5, 15)
        val dates = weekGridDates(today)
        assertEquals(7, dates.size)
        assertEquals(today, dates[3])
    }

    @Test
    fun testOrder() {
        val today = LocalDate(2024, 5, 15)
        val dates = weekGridDates(today)
        assertEquals(LocalDate(2024, 5, 12), dates[0])
        assertEquals(LocalDate(2024, 5, 14), dates[2])
        assertEquals(LocalDate(2024, 5, 16), dates[4])
        assertEquals(LocalDate(2024, 5, 18), dates[6])
    }

    @Test
    fun testCrossesMonthBoundary() {
        val dates = weekGridDates(LocalDate(2024, 3, 1))
        assertEquals(LocalDate(2024, 2, 27), dates[0])
        assertEquals(LocalDate(2024, 2, 29), dates[2])
        assertEquals(LocalDate(2024, 3, 4), dates[6])
    }

    @Test
    fun testHeaderLetters() {
        // 2024-05-13 is a Monday
        assertEquals("M", weekGridHeaderLetter(LocalDate(2024, 5, 13), Locale.US))
        assertEquals("S", weekGridHeaderLetter(LocalDate(2024, 5, 19), Locale.US))
        assertEquals("W", weekGridHeaderLetter(LocalDate(2024, 5, 15), Locale.US))
    }
}
