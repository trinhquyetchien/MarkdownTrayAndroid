package com.trinhquyetchien.markdowntray.viewmodel

import android.content.Context
import androidx.lifecycle.ViewModel
import com.trinhquyetchien.markdowntray.alarm.CalendarAlarmScheduler
import com.trinhquyetchien.markdowntray.data.CalendarEvent
import com.trinhquyetchien.markdowntray.data.CalendarOccurrence
import com.trinhquyetchien.markdowntray.data.CalendarRepository
import com.trinhquyetchien.markdowntray.data.CalendarUtils
import com.trinhquyetchien.markdowntray.data.CalendarViewMode
import com.trinhquyetchien.markdowntray.data.DirectoryObserver
import com.trinhquyetchien.markdowntray.data.DailyTaskCalendarRepository
import com.trinhquyetchien.markdowntray.data.StorageManager
import com.trinhquyetchien.markdowntray.data.SyncStatusInfo
import java.io.File
import java.util.Calendar
import java.util.Date
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

data class CalendarUiState(
    val events: List<CalendarEvent> = emptyList(),
    val syncInfo: SyncStatusInfo? = null,
    val viewMode: CalendarViewMode = CalendarViewMode.DAY,
    val selectedCalendar: Calendar = Calendar.getInstance(),
    val selectedYMD: String = "",
    val todayYMD: String = "",
    val editingOccurrence: CalendarOccurrence? = null,
    val showNewEventDialog: Boolean = false
)

class CalendarViewModel(
    private val context: Context,
    private val storageManager: StorageManager
) : ViewModel() {

    private val _uiState = MutableStateFlow(
        CalendarUiState(
            selectedYMD = CalendarUtils.formatYMD(Date()),
            todayYMD = CalendarUtils.formatYMD(Date())
        )
    )
    val uiState: StateFlow<CalendarUiState> = _uiState.asStateFlow()

    private var directoryObserver: DirectoryObserver? = null
    private var dailyObserver: DirectoryObserver? = null
    private var calendarEvents: List<CalendarEvent> = emptyList()
    private var alarmsInitialized = false

    init {
        loadEvents()
        setupDirectoryObserver()
    }

    private fun setupDirectoryObserver() {
        directoryObserver?.stop()
        val file = storageManager.getCalendarFile()
        val parentDir = file.parentFile ?: File(StorageManager.DEFAULT_STORAGE_ROOT)
        directoryObserver = storageManager.createDirectoryObserver(parentDir) { changedPath ->
            if (changedPath == null || changedPath == file.name) {
                loadEvents()
            }
        }
        directoryObserver?.start()
        dailyObserver?.stop()
        dailyObserver = storageManager.createDirectoryObserver(File(storageManager.dailyNotesDir)) { path ->
            if (path == null || Regex("\\d{4}-\\d{2}-\\d{2}\\.md").matches(path)) {
                loadEvents()
                CalendarAlarmScheduler.scheduleUpcomingAlarms(context, storageManager)
            }
        }
        dailyObserver?.start()
    }

    fun loadEvents() {
        val file = storageManager.getCalendarFile()
        val loadedEvents = CalendarRepository.loadEventsOrNull(file)
        if (loadedEvents != null && (!alarmsInitialized || loadedEvents != calendarEvents)) {
            calendarEvents = loadedEvents
            CalendarAlarmScheduler.scheduleUpcomingAlarms(context, storageManager)
            alarmsInitialized = true
        }
        val sync = storageManager.getFileSyncInfo(file)
        val dailyDir = File(storageManager.dailyNotesDir)
        val base = runCatching {
            java.text.SimpleDateFormat("yyyy-MM-dd", java.util.Locale.US).parse(_uiState.value.selectedYMD)
        }.getOrNull()
        if (base != null) {
            val day = Calendar.getInstance().apply { time = base }
            repeat(if (_uiState.value.viewMode == CalendarViewMode.THREE_DAY) 3 else 1) {
                DailyTaskCalendarRepository.materialize(dailyDir, CalendarUtils.formatYMD(day.time), calendarEvents)
                day.add(Calendar.DAY_OF_MONTH, 1)
            }
        }

        val defaultColor = storageManager.defaultEventColor
        val dailyTasks = DailyTaskCalendarRepository.load(dailyDir, _uiState.value.selectedYMD, defaultColor)
        val linkedTemplateIds = dailyTasks.mapNotNull { it.note.takeIf(String::isNotBlank) }.toSet()
        // Include JSON events (recurring templates & standalone calendar events) dynamically
        // without creating future .md files. Skip templates already represented by a daily line marker.
        val dynamicJsonEvents = calendarEvents.filterNot { it.id in linkedTemplateIds && it.repeatDays.isEmpty() }

        _uiState.value = _uiState.value.copy(
            events = dailyTasks + dynamicJsonEvents,
            syncInfo = sync
        )
    }

    fun setViewMode(mode: CalendarViewMode) {
        _uiState.value = _uiState.value.copy(viewMode = mode)
        loadEvents()
    }

    fun selectDate(ymd: String, cal: Calendar) {
        _uiState.value = _uiState.value.copy(
            selectedCalendar = cal,
            selectedYMD = ymd
        )
        loadEvents()
    }

    fun navigatePrevious() {
        val cal = _uiState.value.selectedCalendar.clone() as Calendar
        cal.add(Calendar.DAY_OF_YEAR, -1)
        _uiState.value = _uiState.value.copy(
            selectedCalendar = cal,
            selectedYMD = CalendarUtils.formatYMD(cal.time)
        )
        loadEvents()
    }

    fun navigateNext() {
        val cal = _uiState.value.selectedCalendar.clone() as Calendar
        cal.add(Calendar.DAY_OF_YEAR, 1)
        _uiState.value = _uiState.value.copy(
            selectedCalendar = cal,
            selectedYMD = CalendarUtils.formatYMD(cal.time)
        )
        loadEvents()
    }

    fun navigateDays(offset: Int) {
        val cal = _uiState.value.selectedCalendar.clone() as Calendar
        cal.add(Calendar.DAY_OF_YEAR, offset)
        _uiState.value = _uiState.value.copy(
            selectedCalendar = cal,
            selectedYMD = CalendarUtils.formatYMD(cal.time)
        )
        loadEvents()
    }

    fun navigateWeek(offsetWeeks: Int) {
        val cal = _uiState.value.selectedCalendar.clone() as Calendar
        cal.add(Calendar.WEEK_OF_YEAR, offsetWeeks)
        _uiState.value = _uiState.value.copy(
            selectedCalendar = cal,
            selectedYMD = CalendarUtils.formatYMD(cal.time)
        )
        loadEvents()
    }

    fun navigateToday() {
        val cal = Calendar.getInstance()
        _uiState.value = _uiState.value.copy(
            selectedCalendar = cal,
            selectedYMD = CalendarUtils.formatYMD(cal.time)
        )
        loadEvents()
    }

    fun setEditingOccurrence(occurrence: CalendarOccurrence?) {
        _uiState.value = _uiState.value.copy(editingOccurrence = occurrence)
    }

    fun repeatDaysForDailyTask(event: CalendarEvent): List<Int> =
        calendarEvents.firstOrNull { it.id == event.note }?.repeatDays ?: emptyList()

    fun setShowNewEventDialog(show: Boolean) {
        _uiState.value = _uiState.value.copy(showNewEventDialog = show)
    }

    fun saveAllEvents(newEvents: List<CalendarEvent>): Boolean {
        val file = storageManager.getCalendarFile()
        val success = CalendarRepository.saveEvents(file, newEvents.filterNot(DailyTaskCalendarRepository::isDailyTask))
        if (success) {
            calendarEvents = newEvents.filterNot(DailyTaskCalendarRepository::isDailyTask)
            val sync = storageManager.getFileSyncInfo(file)
            CalendarAlarmScheduler.scheduleUpcomingAlarms(context, storageManager)
            com.trinhquyetchien.markdowntray.widget.WidgetRenderer.updateAll(
                context, com.trinhquyetchien.markdowntray.widget.WidgetKind.CALENDAR
            )
            com.trinhquyetchien.markdowntray.widget.WidgetRenderer.updateAll(
                context, com.trinhquyetchien.markdowntray.widget.WidgetKind.ALARM
            )
            loadEvents()
        }
        return success
    }

    fun addEvent(event: CalendarEvent): Boolean {
        return saveAllEvents(calendarEvents + event)
    }

    fun updateEvent(event: CalendarEvent, expectedOriginal: CalendarEvent? = null): Boolean {
        if (DailyTaskCalendarRepository.isDailyTask(event)) {
            val original = expectedOriginal ?: _uiState.value.events.firstOrNull { it.id == event.id } ?: return false
            val success = DailyTaskCalendarRepository.update(File(storageManager.dailyNotesDir), original, event)
            if (success) {
                loadEvents()
                CalendarAlarmScheduler.scheduleUpcomingAlarms(context, storageManager)
                com.trinhquyetchien.markdowntray.widget.WidgetRenderer.updateAll(
                    context, com.trinhquyetchien.markdowntray.widget.WidgetKind.CALENDAR
                )
                com.trinhquyetchien.markdowntray.widget.WidgetRenderer.updateAll(
                    context, com.trinhquyetchien.markdowntray.widget.WidgetKind.TODAY
                )
            }
            return success
        }
        val updated = calendarEvents.toMutableList()
        val index = updated.indexOfFirst { it.id == event.id }
        if (index != -1) {
            updated[index] = event
        } else {
            updated.add(event)
        }
        return saveAllEvents(updated)
    }

    fun deleteEvent(eventId: String): Boolean {
        val dailyTask = _uiState.value.events.firstOrNull { it.id == eventId && DailyTaskCalendarRepository.isDailyTask(it) }
        if (dailyTask != null) {
            val template = calendarEvents.firstOrNull { it.id == dailyTask.note }
            if (template != null) {
                val date = dailyTask.start.take(10)
                val updated = if (template.repeatDays.isEmpty()) calendarEvents.filterNot { it.id == template.id }
                    else calendarEvents.map { if (it.id == template.id) it.copy(exceptionDates = (it.exceptionDates + date).distinct()) else it }
                if (!CalendarRepository.saveEvents(storageManager.getCalendarFile(), updated)) return false
                calendarEvents = updated
            }
            val success = DailyTaskCalendarRepository.delete(File(storageManager.dailyNotesDir), dailyTask)
            if (success) loadEvents()
            return success
        }
        val filtered = calendarEvents.filter { it.id != eventId }
        return saveAllEvents(filtered)
    }

    fun setDailyTaskRepeat(event: CalendarEvent, days: List<Int>): Boolean {
        val previous = calendarEvents.firstOrNull { it.id == event.note }
        val updated = calendarEvents.filterNot { it.id == previous?.id }.toMutableList()
        val templateId = previous?.id ?: System.currentTimeMillis().toString()
        if (days.isNotEmpty()) {
            updated += event.copy(
                id = templateId,
                note = "", repeatDays = days, exceptionDates = previous?.exceptionDates ?: emptyList(),
                start = (previous?.start?.take(10) ?: event.start.take(10)) + event.start.drop(10),
                end = (previous?.end?.take(10) ?: event.end.take(10)) + event.end.drop(10)
            )
        }
        if (!CalendarRepository.saveEvents(storageManager.getCalendarFile(), updated)) return false
        if (!DailyTaskCalendarRepository.attachTemplate(
                File(storageManager.dailyNotesDir), event, if (days.isNotEmpty()) templateId else ""
            )) return false
        calendarEvents = updated
        loadEvents()
        CalendarAlarmScheduler.scheduleUpcomingAlarms(context, storageManager)
        return true
    }

    fun updateRecurringEvent(
        existingEvent: CalendarEvent,
        updatedEvent: CalendarEvent,
        occurrenceDate: String,
        applyToAll: Boolean
    ): Boolean {
        val currentEvents = calendarEvents.toMutableList()
        if (applyToAll) {
            val idx = currentEvents.indexOfFirst { it.id == existingEvent.id }
            if (idx != -1) {
                currentEvents[idx] = updatedEvent
            }
        } else {
            val idx = currentEvents.indexOfFirst { it.id == existingEvent.id }
            if (idx != -1) {
                val old = currentEvents[idx]
                val exc = (old.exceptionDates + occurrenceDate).distinct()
                currentEvents[idx] = old.copy(exceptionDates = exc)
            }
            currentEvents.add(
                updatedEvent.copy(
                    id = System.currentTimeMillis().toString(),
                    start = occurrenceDate + updatedEvent.start.drop(10),
                    end = occurrenceDate + updatedEvent.end.drop(10),
                    repeatDays = emptyList(),
                    exceptionDates = emptyList(),
                    untilDate = null
                )
            )
        }
        return saveAllEvents(currentEvents)
    }

    fun deleteRecurringEvent(
        existingEvent: CalendarEvent,
        occurrenceDate: String,
        applyToAll: Boolean
    ): Boolean {
        val currentEvents = calendarEvents.toMutableList()
        if (applyToAll) {
            currentEvents.removeAll { it.id == existingEvent.id }
        } else {
            val idx = currentEvents.indexOfFirst { it.id == existingEvent.id }
            if (idx != -1) {
                val old = currentEvents[idx]
                val exc = (old.exceptionDates + occurrenceDate).distinct()
                currentEvents[idx] = old.copy(exceptionDates = exc)
            }
        }
        return saveAllEvents(currentEvents)
    }

    override fun onCleared() {
        super.onCleared()
        directoryObserver?.stop()
        directoryObserver = null
        dailyObserver?.stop()
        dailyObserver = null
    }
}
