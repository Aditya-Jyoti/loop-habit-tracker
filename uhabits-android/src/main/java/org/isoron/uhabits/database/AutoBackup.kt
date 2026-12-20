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

package org.isoron.uhabits.database

import android.content.Context
import android.net.Uri
import android.util.Log
import androidx.documentfile.provider.DocumentFile
import androidx.preference.PreferenceManager
import org.isoron.uhabits.AndroidDirFinder
import org.isoron.uhabits.utils.DatabaseUtils
import java.io.File

class AutoBackup(private val context: Context) {

    private val backupPattern = Regex("^Loop Habits Backup .+\\.db$")

    fun run(keep: Int = 5) {
        synchronized(lock) {
            runLocked(keep)
        }
    }

    private fun intervalMillis(): Long {
        val prefs = PreferenceManager.getDefaultSharedPreferences(context)
        val minutes = prefs.getString("autoBackupInterval", "1440")?.toLongOrNull() ?: 1440L
        return minutes * 60_000L
    }

    private fun databaseLastModified(): Long {
        val db = DatabaseUtils.getDatabaseFile(context)
        val candidates = listOf(
            db,
            File(db.absolutePath + "-wal"),
            File(db.absolutePath + "-journal")
        )
        return candidates.filter { it.exists() }.maxOfOrNull { it.lastModified() } ?: 0L
    }

    private fun shouldBackup(newestTimestamp: Long, intervalMillis: Long, hasBackup: Boolean): Boolean {
        if (!hasBackup) return true
        val now = System.currentTimeMillis()
        return now - newestTimestamp >= intervalMillis - 60_000L &&
            databaseLastModified() > newestTimestamp
    }

    private fun runLocked(keep: Int) {
        val interval = intervalMillis()
        if (interval == 0L) return
        Log.i("AutoBackup", "Starting automatic backups...")
        val prefs = PreferenceManager.getDefaultSharedPreferences(context)
        val uriString = prefs.getString("publicBackupFolder", null)
        if (uriString != null) {
            val uri = Uri.parse(uriString)
            val dir = if (uri.scheme == "content") {
                DocumentFile.fromTreeUri(context, uri)
            } else {
                DocumentFile.fromFile(File(uri.path!!))
            }
            if (dir != null) {
                runInPublicDir(dir, keep, interval)
                return
            }
        }

        val basedir = AndroidDirFinder(context).getFilesDir("Backups") ?: return
        runInPrivateDir(basedir, keep, interval)
    }

    private fun runInPrivateDir(dir: File, keep: Int, interval: Long) {
        val files = dir.listFiles()?.toMutableList() ?: mutableListOf()
        files.sortBy { it.lastModified() }
        val newestTimestamp = files.lastOrNull()?.lastModified() ?: 0L
        removeOldestPrivate(files, keep)
        if (shouldBackup(newestTimestamp, interval, files.isNotEmpty())) {
            DatabaseUtils.saveDatabaseCopy(context, dir)
        } else {
            Log.i("AutoBackup", "No backup needed (newest timestamp=$newestTimestamp)")
        }
    }

    private fun runInPublicDir(dir: DocumentFile, keep: Int, interval: Long) {
        val files = dir.listFiles()
            .filter { it.isFile && it.name?.matches(backupPattern) == true }
            .sortedBy { it.lastModified() }
        val newestTimestamp = files.lastOrNull()?.lastModified() ?: 0L
        removeOldestPublic(files, keep)
        if (shouldBackup(newestTimestamp, interval, files.isNotEmpty())) {
            DatabaseUtils.saveDatabaseCopy(context, dir)
        } else {
            Log.i("AutoBackup", "No backup needed (newest timestamp=$newestTimestamp)")
        }
    }

    private fun removeOldestPrivate(files: List<File>, keep: Int) {
        for (k in 0 until (files.size - keep)) {
            val file = files[k]
            Log.i("AutoBackup", "Removing $file")
            file.delete()
        }
    }

    private fun removeOldestPublic(files: List<DocumentFile>, keep: Int) {
        for (k in 0 until (files.size - keep)) {
            val file = files[k]
            Log.i("AutoBackup", "Removing ${file.uri}")
            file.delete()
        }
    }

    companion object {
        private val lock = Any()
    }
}
