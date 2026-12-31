package com.trinhquyetchien.markdowntray.data

import android.content.Context
import android.content.Intent
import android.content.SharedPreferences
import android.net.Uri
import android.os.Build
import android.os.Environment
import android.os.FileObserver
import android.os.Handler
import android.os.Looper
import android.provider.Settings
import com.trinhquyetchien.markdowntray.R
import java.io.File
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

data class SyncStatusInfo(
    val exists: Boolean,
    val lastModified: Long,
    val sizeBytes: Long,
    val statusText: String,
    val isSynced: Boolean,
    val relativeTime: String
)

data class CustomMenuEntry(
    val name: String,
    val path: String
)

class DirectoryObserver(
    private val directory: File,
    private val onFileChanged: (path: String?) -> Unit
) {
    private var observer: FileObserver? = null
    private val mainHandler = Handler(Looper.getMainLooper())

    fun start() {
        if (!directory.exists()) {
            directory.mkdirs()
        }
        stop()
        val mask = FileObserver.CLOSE_WRITE or FileObserver.CREATE or FileObserver.DELETE or
            FileObserver.MOVED_TO or FileObserver.MOVED_FROM
        observer = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            object : FileObserver(directory, mask) {
                override fun onEvent(event: Int, path: String?) {
                    mainHandler.post { onFileChanged(path) }
                }
            }
        } else {
            @Suppress("DEPRECATION")
            object : FileObserver(directory.absolutePath, mask) {
                override fun onEvent(event: Int, path: String?) {
                    mainHandler.post { onFileChanged(path) }
                }
            }
        }
        try {
            observer?.startWatching()
        } catch (e: Exception) {
            e.printStackTrace()
        }
    }

    fun stop() {
        try {
            observer?.stopWatching()
        } catch (e: Exception) {
            e.printStackTrace()
        }
        observer = null
    }
}

class StorageManager(private val context: Context) {
    private val prefs: SharedPreferences =
        context.getSharedPreferences("markdown_tray_prefs", Context.MODE_PRIVATE)

    companion object {
        private const val KEY_DAILY_DIR = "key_daily_dir"
        private const val KEY_DAILY_ALIAS = "key_daily_alias"
        private const val KEY_DEADLINE_FILE = "key_deadline_file"
        private const val KEY_DEADLINE_ALIAS = "key_deadline_alias"
        private const val KEY_CALENDAR_FILE = "key_calendar_file"
        private const val KEY_ALARMS_FILE = "key_alarms_file"
        private const val KEY_NOTES_ROOT_DIR = "key_notes_root_dir"
        private const val KEY_CUSTOM_MENUS_JSON = "key_custom_menus_json"
        private const val KEY_THEME_MODE = "key_theme_mode"
        private const val KEY_DEFAULT_EVENT_COLOR = "key_default_event_color"

        val DEFAULT_STORAGE_ROOT: String = Environment.getExternalStorageDirectory().absolutePath
        val DEFAULT_NOTES_ROOT_DIR: String = "$DEFAULT_STORAGE_ROOT/Documents"
        val DEFAULT_DAILY_DIR: String = "$DEFAULT_STORAGE_ROOT/Documents/Daily"
        val DEFAULT_DEADLINE_FILE: String = "$DEFAULT_STORAGE_ROOT/Documents/Deadline/Deadline.md"
        val LEGACY_DEADLINE_FILE: String = "$DEFAULT_STORAGE_ROOT/Note/Daily/Deadline.md"
        val DEFAULT_CALENDAR_FILE: String = "$DEFAULT_STORAGE_ROOT/Documents/calendar.json"
        val DEFAULT_ALARMS_FILE: String = "$DEFAULT_STORAGE_ROOT/Documents/alarms.json"
    }

    var dailyNotesDir: String
        get() = prefs.getString(KEY_DAILY_DIR, DEFAULT_DAILY_DIR) ?: DEFAULT_DAILY_DIR
        set(value) = prefs.edit().putString(KEY_DAILY_DIR, value).apply()

    var defaultEventColor: String
        get() = prefs.getString(KEY_DEFAULT_EVENT_COLOR, "#CAD77E") ?: "#CAD77E"
        set(value) = prefs.edit().putString(KEY_DEFAULT_EVENT_COLOR, value).apply()

    var notesRootDir: String
        get() {
            val saved = prefs.getString(KEY_NOTES_ROOT_DIR, null)
            if (!saved.isNullOrEmpty()) return saved
            val dailyParent = File(dailyNotesDir).parentFile?.absolutePath
            return dailyParent ?: DEFAULT_NOTES_ROOT_DIR
        }
        set(value) = prefs.edit().putString(KEY_NOTES_ROOT_DIR, value).apply()

    var dailyAlias: String
        get() = prefs.getString(KEY_DAILY_ALIAS, "Daily List") ?: "Daily List"
        set(value) = prefs.edit().putString(KEY_DAILY_ALIAS, value).apply()

    var deadlineFilePath: String
        get() = prefs.getString(KEY_DEADLINE_FILE, DEFAULT_DEADLINE_FILE) ?: DEFAULT_DEADLINE_FILE
        set(value) = prefs.edit().putString(KEY_DEADLINE_FILE, value).apply()

    var deadlineAlias: String
        get() = prefs.getString(KEY_DEADLINE_ALIAS, "Deadline") ?: "Deadline"
        set(value) = prefs.edit().putString(KEY_DEADLINE_ALIAS, value).apply()

    var calendarFilePath: String
        get() = prefs.getString(KEY_CALENDAR_FILE, DEFAULT_CALENDAR_FILE) ?: DEFAULT_CALENDAR_FILE
        set(value) = prefs.edit().putString(KEY_CALENDAR_FILE, value).apply()

    var alarmsFilePath: String
        get() = prefs.getString(KEY_ALARMS_FILE, DEFAULT_ALARMS_FILE) ?: DEFAULT_ALARMS_FILE
        set(value) = prefs.edit().putString(KEY_ALARMS_FILE, value).apply()

    var themeMode: ThemeMode
        get() = runCatching {
            ThemeMode.valueOf(prefs.getString(KEY_THEME_MODE, ThemeMode.SYSTEM.name) ?: ThemeMode.SYSTEM.name)
        }.getOrDefault(ThemeMode.SYSTEM)
        set(value) = prefs.edit().putString(KEY_THEME_MODE, value.name).apply()

    fun getTodayDateString(): String {
        return SimpleDateFormat("yyyy-MM-dd", Locale.getDefault()).format(Date())
    }

    fun getTodayFile(): File {
        val todayStr = "${getTodayDateString()}.md"
        return File(dailyNotesDir, todayStr)
    }

    fun getDeadlineFile(): File {
        val configured = File(deadlineFilePath)
        if (!configured.exists() && deadlineFilePath == DEFAULT_DEADLINE_FILE) {
            val legacy = File(LEGACY_DEADLINE_FILE)
            if (legacy.exists()) return legacy
        }
        return configured
    }

    fun getCustomMenus(): List<CustomMenuEntry> {
        return try {
            val raw = prefs.getString(KEY_CUSTOM_MENUS_JSON, null)
            if (raw.isNullOrEmpty()) return emptyList()
            val array = org.json.JSONArray(raw)
            val list = mutableListOf<CustomMenuEntry>()
            for (i in 0 until array.length()) {
                val obj = array.getJSONObject(i)
                list.add(CustomMenuEntry(obj.optString("name"), obj.optString("path")))
            }
            list
        } catch (e: Exception) {
            e.printStackTrace()
            emptyList()
        }
    }

    fun saveCustomMenus(menus: List<CustomMenuEntry>) {
        try {
            val array = org.json.JSONArray()
            for (m in menus) {
                val obj = org.json.JSONObject()
                obj.put("name", m.name)
                obj.put("path", m.path)
                array.put(obj)
            }
            prefs.edit().putString(KEY_CUSTOM_MENUS_JSON, array.toString()).apply()
        } catch (e: Exception) {
            e.printStackTrace()
        }
    }

    fun addCustomMenu(name: String, path: String) {
        val current = getCustomMenus().toMutableList()
        current.removeAll { it.path == path }
        current.add(CustomMenuEntry(name.trim(), path.trim()))
        saveCustomMenus(current)
    }

    fun removeCustomMenu(path: String) {
        val current = getCustomMenus().filter { it.path != path }
        saveCustomMenus(current)
    }

    fun getCalendarFile(): File {
        return File(calendarFilePath)
    }

    fun getAlarmsFile(): File {
        return File(alarmsFilePath)
    }

    fun loadStandaloneAlarms(): List<StandaloneAlarm> {
        val file = getAlarmsFile()
        if (!file.exists()) return emptyList()
        return try {
            val content = file.readText(Charsets.UTF_8).trim()
            if (content.isEmpty()) return emptyList()
            val array = org.json.JSONArray(content)
            val list = mutableListOf<StandaloneAlarm>()
            for (i in 0 until array.length()) {
                val obj = array.optJSONObject(i) ?: continue
                list.add(StandaloneAlarm.fromJsonObject(obj))
            }
            list
        } catch (e: Exception) {
            e.printStackTrace()
            emptyList()
        }
    }

    fun saveStandaloneAlarms(alarms: List<StandaloneAlarm>): Boolean {
        val file = getAlarmsFile()
        return try {
            val array = org.json.JSONArray()
            for (alarm in alarms) {
                array.put(alarm.toJsonObject())
            }
            writeText(file, array.toString(2))
        } catch (e: Exception) {
            e.printStackTrace()
            false
        }
    }

    fun setStandaloneAlarmEnabled(id: String, enabled: Boolean): Boolean {
        val alarms = loadStandaloneAlarms()
        val updated = alarms.map { alarm ->
            if (alarm.id == id) alarm.copy(isEnabled = enabled) else alarm
        }
        return if (updated.any { it.id == id }) saveStandaloneAlarms(updated) else false
    }

    fun getDeadlineRemindersFile(): File {
        return File(context.filesDir, "deadline_reminders.json")
    }

    private fun dailyTaskRemindersFile(): File = File(context.filesDir, "daily_task_reminders.json")

    fun loadDailyTaskReminders(): List<DailyTaskReminder> = try {
        val file = dailyTaskRemindersFile()
        if (!file.exists()) emptyList() else {
            val array = org.json.JSONArray(file.readText(Charsets.UTF_8))
            (0 until array.length()).mapNotNull { index ->
                array.optJSONObject(index)?.let(DailyTaskReminder::fromJsonObject)
            }
        }
    } catch (_: Exception) {
        emptyList()
    }

    fun saveDailyTaskReminder(config: DailyTaskReminder): Boolean {
        val configs = loadDailyTaskReminders().filterNot { it.date == config.date && it.title == config.title }
        val result = if (config.rules.isEmpty()) configs else configs + config
        return writeText(dailyTaskRemindersFile(), org.json.JSONArray().also { array ->
            result.forEach { array.put(it.toJsonObject()) }
        }.toString(2))
    }

    fun loadDeadlineReminders(): List<DeadlineReminderConfig> {
        val file = getDeadlineRemindersFile()
        if (!file.exists()) return emptyList()
        return try {
            val content = file.readText(Charsets.UTF_8).trim()
            if (content.isEmpty()) return emptyList()
            val array = org.json.JSONArray(content)
            val list = mutableListOf<DeadlineReminderConfig>()
            for (i in 0 until array.length()) {
                val obj = array.optJSONObject(i) ?: continue
                val cfg = DeadlineReminderConfig.fromJsonObject(obj)
                if (cfg.taskKey.isNotEmpty()) {
                    list.add(cfg)
                }
            }
            list
        } catch (e: Exception) {
            e.printStackTrace()
            emptyList()
        }
    }

    fun saveDeadlineReminders(configs: List<DeadlineReminderConfig>): Boolean {
        val file = getDeadlineRemindersFile()
        return try {
            val array = org.json.JSONArray()
            for (cfg in configs) {
                array.put(cfg.toJsonObject())
            }
            writeText(file, array.toString(2))
        } catch (e: Exception) {
            e.printStackTrace()
            false
        }
    }

    fun upsertDeadlineReminder(config: DeadlineReminderConfig): Boolean {
        val existing = loadDeadlineReminders().filterNot { it.taskKey == config.taskKey }
        return saveDeadlineReminders(existing + config)
    }

    fun removeDeadlineReminder(taskKey: String): Boolean {
        val existing = loadDeadlineReminders()
        val updated = existing.filterNot { it.taskKey == taskKey }
        return if (updated.size != existing.size) saveDeadlineReminders(updated) else true
    }

    fun getNotesRootFolder(): File {
        val dir = File(notesRootDir)
        if (!dir.exists()) {
            dir.mkdirs()
        }
        return dir
    }

    fun newNoteTemplate(name: String): String = context.getString(R.string.new_note_template, name)

    fun readText(file: File): String {
        return try {
            if (file.exists()) file.readText(Charsets.UTF_8) else ""
        } catch (e: Exception) {
            e.printStackTrace()
            ""
        }
    }

    fun writeText(file: File, content: String): Boolean {
        return try {
            file.parentFile?.mkdirs()
            file.writeText(content, Charsets.UTF_8)
            true
        } catch (e: Exception) {
            e.printStackTrace()
            false
        }
    }

    fun ensureTodayFileExists(): File {
        val file = getTodayFile()
        if (!file.exists() || file.length() == 0L) {
            val dateStr = getTodayDateString()
            val initial = context.getString(R.string.today_file_template, dateStr)
            writeText(file, initial)
        }
        return file
    }

    fun ensureDeadlineFileExists(): File {
        val file = getDeadlineFile()
        if (!file.exists() || file.length() == 0L) {
            val initial = context.getString(R.string.deadline_file_template)
            writeText(file, initial)
        }
        return file
    }

    fun toggleTask(file: File, lineIndex: Int, isChecked: Boolean): Boolean {
        return try {
            if (!file.exists()) return false
            val lines = file.readLines(Charsets.UTF_8).toMutableList()
            if (lineIndex in lines.indices) {
                var line = lines[lineIndex]
                val uncheckRegex = Regex("^(\\s*[-*]\\s*)\\[ \\]\\s+")
                val checkRegex = Regex("^(\\s*[-*]\\s*)\\[[xX]\\]\\s+")

                line = if (isChecked) {
                    uncheckRegex.replace(line) { m -> "${m.groupValues[1]}[x] " }
                } else {
                    checkRegex.replace(line) { m -> "${m.groupValues[1]}[ ] " }
                }
                lines[lineIndex] = line
                file.writeText(lines.joinToString("\n"), Charsets.UTF_8)
                true
            } else {
                false
            }
        } catch (e: Exception) {
            e.printStackTrace()
            false
        }
    }

    fun appendTask(file: File, taskText: String): Boolean {
        return try {
            val cleanTask = taskText.trim()
            if (cleanTask.isEmpty()) return false

            val currentText = if (file.exists()) file.readText(Charsets.UTF_8) else ""
            val newText = if (currentText.isEmpty()) {
                val header = if (file.name.endsWith(".md")) {
                    "# ${file.nameWithoutExtension}\n\n"
                } else ""
                "$header- [ ] $cleanTask\n"
            } else {
                val separator = if (currentText.endsWith("\n")) "" else "\n"
                "$currentText$separator- [ ] $cleanTask\n"
            }
            writeText(file, newText)
        } catch (e: Exception) {
            e.printStackTrace()
            false
        }
    }

    fun deleteTask(file: File, lineIndex: Int): Boolean {
        return try {
            if (!file.exists()) return false
            val lines = file.readLines(Charsets.UTF_8).toMutableList()
            if (lineIndex in lines.indices) {
                lines.removeAt(lineIndex)
                file.writeText(lines.joinToString("\n"), Charsets.UTF_8)
                true
            } else false
        } catch (e: Exception) {
            e.printStackTrace()
            false
        }
    }

    fun updateTaskText(file: File, lineIndex: Int, newText: String): Boolean {
        return try {
            if (!file.exists()) return false
            val lines = file.readLines(Charsets.UTF_8).toMutableList()
            if (lineIndex in lines.indices) {
                val oldLine = lines[lineIndex]
                val taskRegex = Regex("^(\\s*[-*]\\s*\\[[ xX]\\]\\s*)")
                val match = taskRegex.find(oldLine)
                if (match != null) {
                    val marker = Regex("\\s*<!-- calendar:[^>]+ -->$").find(oldLine)?.value.orEmpty()
                    lines[lineIndex] = "${match.value}${newText.trim()}$marker"
                    file.writeText(lines.joinToString("\n"), Charsets.UTF_8)
                    true
                } else false
            } else false
        } catch (e: Exception) {
            e.printStackTrace()
            false
        }
    }

    fun createFolder(parent: File, name: String): Boolean {
        return try {
            val target = File(parent, name.trim())
            if (!target.exists()) target.mkdirs() else false
        } catch (e: Exception) {
            e.printStackTrace()
            false
        }
    }

    fun deleteFileOrFolder(target: File): Boolean {
        return try {
            if (target.isDirectory) target.deleteRecursively() else target.delete()
        } catch (e: Exception) {
            e.printStackTrace()
            false
        }
    }

    fun renameFileOrFolder(target: File, newName: String): File? {
        return try {
            val cleanName = newName.trim()
            if (cleanName.isEmpty()) return null
            val parent = target.parentFile ?: return null
            val dest = File(parent, cleanName)
            if (dest.exists()) return null
            val success = target.renameTo(dest)
            if (success) dest else null
        } catch (e: Exception) {
            e.printStackTrace()
            null
        }
    }

    fun getFileSyncInfo(file: File): SyncStatusInfo {
        if (!file.exists()) {
            return SyncStatusInfo(
                exists = false,
                lastModified = 0L,
                sizeBytes = 0L,
                statusText = context.getString(R.string.sync_missing_file),
                isSynced = false,
                relativeTime = context.getString(R.string.sync_not_created)
            )
        }

        val lastMod = file.lastModified()
        val now = System.currentTimeMillis()
        val diffMs = now - lastMod

        val relative = when {
            diffMs < 30_000L -> context.getString(R.string.sync_just_now)
            diffMs < 60_000L -> context.getString(R.string.sync_about_one_minute)
            diffMs < 3600_000L -> context.getString(R.string.sync_minutes_ago, diffMs / 60_000L)
            diffMs < 86400_000L -> context.getString(R.string.sync_hours_ago, diffMs / 3600_000L)
            else -> SimpleDateFormat("dd/MM HH:mm", Locale.getDefault()).format(Date(lastMod))
        }

        val sizeStr = formatFileSize(file.length())
        val timeStr = SimpleDateFormat("HH:mm:ss", Locale.getDefault()).format(Date(lastMod))

        return SyncStatusInfo(
            exists = true,
            lastModified = lastMod,
            sizeBytes = file.length(),
            statusText = context.getString(R.string.sync_status, relative, timeStr, sizeStr),
            isSynced = true,
            relativeTime = relative
        )
    }

    fun formatFileSize(bytes: Long): String {
        return when {
            bytes < 1024 -> "$bytes B"
            bytes < 1024 * 1024 -> String.format(Locale.US, "%.1f KB", bytes / 1024.0)
            else -> String.format(Locale.US, "%.1f MB", bytes / (1024.0 * 1024.0))
        }
    }

    fun createDirectoryObserver(dir: File, onFileChanged: (path: String?) -> Unit): DirectoryObserver {
        return DirectoryObserver(dir, onFileChanged)
    }

    fun hasStoragePermission(): Boolean {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            Environment.isExternalStorageManager()
        } else {
            true
        }
    }

    fun getRequestStoragePermissionIntent(): Intent {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            try {
                Intent(Settings.ACTION_MANAGE_APP_ALL_FILES_ACCESS_PERMISSION).apply {
                    data = Uri.parse("package:${context.packageName}")
                }
            } catch (e: Exception) {
                Intent(Settings.ACTION_MANAGE_ALL_FILES_ACCESS_PERMISSION)
            }
        } else {
            Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS).apply {
                data = Uri.parse("package:${context.packageName}")
            }
        }
    }
}
