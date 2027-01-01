package com.trinhquyetchien.markdowntray.screens

import androidx.compose.ui.res.stringResource
import androidx.compose.ui.res.colorResource
import com.trinhquyetchien.markdowntray.ui.components.TaskReminderSection
import android.app.DatePickerDialog
import android.app.TimePickerDialog
import android.widget.Toast
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGesturesAfterLongPress
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.scrollBy
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.ScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Alarm
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.DateRange
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Event
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.Repeat
import androidx.compose.material.icons.rounded.TouchApp
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.compositeOver
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.zIndex
import androidx.lifecycle.viewmodel.compose.viewModel
import com.trinhquyetchien.markdowntray.data.CalendarEvent
import com.trinhquyetchien.markdowntray.data.CalendarOccurrence
import com.trinhquyetchien.markdowntray.data.CalendarUtils
import com.trinhquyetchien.markdowntray.data.CalendarViewMode
import com.trinhquyetchien.markdowntray.data.DailyTaskCalendarRepository
import com.trinhquyetchien.markdowntray.data.DailyTaskReminder
import com.trinhquyetchien.markdowntray.data.ReminderRule
import com.trinhquyetchien.markdowntray.data.ReminderType
import com.trinhquyetchien.markdowntray.data.StorageManager
import com.trinhquyetchien.markdowntray.ui.components.TaskReminderSection
import com.trinhquyetchien.markdowntray.ui.components.TrayChoice
import com.trinhquyetchien.markdowntray.ui.components.TrayDialog
import com.trinhquyetchien.markdowntray.ui.components.TrayEmptyState
import com.trinhquyetchien.markdowntray.ui.components.TrayTopBar
import com.trinhquyetchien.markdowntray.R
import com.trinhquyetchien.markdowntray.ui.theme.TraySize
import com.trinhquyetchien.markdowntray.ui.theme.TraySpace
import com.trinhquyetchien.markdowntray.viewmodel.AppViewModelFactory
import com.trinhquyetchien.markdowntray.viewmodel.CalendarViewModel
import java.util.Calendar
import java.util.Date
import java.util.Locale
import java.util.UUID
import kotlin.math.roundToInt
import kotlin.math.abs
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

private fun draftOccurrence(date: String, startMinutes: Int, endMinutes: Int): CalendarOccurrence {
    val start = startMinutes.coerceIn(0, 1410)
    val end = endMinutes.coerceIn(start + 15, 1425)
    val event = CalendarEvent(
        id = UUID.randomUUID().toString(),
        title = "",
        start = String.format(Locale.US, "%sT%02d:%02d:00", date, start / 60, start % 60),
        end = String.format(Locale.US, "%sT%02d:%02d:00", date, end / 60, end % 60)
    )
    return CalendarOccurrence(event, date, start / 60, start % 60, end / 60, end % 60, false)
}

private fun snapQuarterHour(minutes: Float): Int =
    ((minutes.roundToInt() + 7) / 15 * 15).coerceIn(0, 1410)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CalendarScreen(
    storageManager: StorageManager,
    modifier: Modifier = Modifier,
    syncSignal: Int = 0,
    viewModel: CalendarViewModel = viewModel(
        factory = AppViewModelFactory(LocalContext.current, storageManager)
    )
) {
    val context = LocalContext.current
    val uiState by viewModel.uiState.collectAsState()
    LaunchedEffect(syncSignal) { viewModel.loadEvents() }

    val dayOccurrences = remember(uiState.events, uiState.selectedYMD) {
        CalendarUtils.getOccurrencesForDate(uiState.events, uiState.selectedYMD)
    }
    // Both timelines share the same pixel scale and scroll position across mode changes.
    val timelineScrollState = rememberScrollState(initial = 7 * 64)

    var showRecurringChoiceDialog by remember { mutableStateOf(false) }
    var pendingAction by remember { mutableStateOf<((Boolean) -> Unit)?>(null) }

    // Date Picker Dialog để chọn nhanh bất kỳ ngày nào
    val openDatePicker = {
        val cal = uiState.selectedCalendar
        DatePickerDialog(
            context,
            { _, year, month, dayOfMonth ->
                val newCal = Calendar.getInstance().apply {
                    set(year, month, dayOfMonth)
                }
                viewModel.selectDate(CalendarUtils.formatYMD(newCal.time), newCal)
            },
            cal.get(Calendar.YEAR),
            cal.get(Calendar.MONTH),
            cal.get(Calendar.DAY_OF_MONTH)
        ).show()
    }

    Scaffold(
        modifier = modifier.fillMaxSize(),
        topBar = {
            TrayTopBar(
                title = {
                    Text(
                        text = stringResource(R.string.text_lich_cua_ban),
                        style = MaterialTheme.typography.headlineMedium
                    )
                },
                actions = {
                    // Nút chọn ngày tháng bất kỳ (DatePicker)
                    IconButton(onClick = openDatePicker) {
                        Icon(
                            imageVector = Icons.Rounded.DateRange,
                            contentDescription = stringResource(R.string.text_chon_ngay),
                            tint = MaterialTheme.colorScheme.primary
                        )
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.background
                )
            )
        },
        floatingActionButton = {
            FloatingActionButton(
                onClick = { viewModel.setShowNewEventDialog(true) },
                shape = CircleShape,
                containerColor = MaterialTheme.colorScheme.primary,
                contentColor = MaterialTheme.colorScheme.onPrimary
            ) {
                Icon(Icons.Rounded.Add, contentDescription = stringResource(R.string.text_them_su_kien))
            }
        }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
        ) {
            // 1. THANH CHUYỂN ĐỔI CHẾ ĐỘ XEM (stringResource(R.string.text_danh_sach) & stringResource(R.string.text_lich)) VÀ THANH ĐIỀU HƯỚNG THỜI GIAN
            TopTimeNavBar(
                selectedCalendar = uiState.selectedCalendar,
                selectedYMD = uiState.selectedYMD,
                todayYMD = uiState.todayYMD,
                viewMode = uiState.viewMode,
                allEvents = uiState.events,
                onSelectDate = { ymd, cal -> viewModel.selectDate(ymd, cal) },
                onNavigatePrevWeek = { viewModel.navigateWeek(-1) },
                onNavigateNextWeek = { viewModel.navigateWeek(1) },
                onNavigateToday = { viewModel.navigateToday() },
                onOpenDatePicker = openDatePicker,
                onViewModeChange = { mode -> viewModel.setViewMode(mode) }
            )

            // Tiêu đề ngày tháng hiện tại
            val currentDayDisplay = remember(uiState.selectedCalendar.time) {
                val cal = uiState.selectedCalendar
                val dayOfWeek = when (cal.get(Calendar.DAY_OF_WEEK)) {
                    Calendar.MONDAY -> context.getString(R.string.text_thu_hai)
                    Calendar.TUESDAY -> context.getString(R.string.text_thu_ba)
                    Calendar.WEDNESDAY -> context.getString(R.string.text_thu_tu)
                    Calendar.THURSDAY -> context.getString(R.string.text_thu_nam)
                    Calendar.FRIDAY -> context.getString(R.string.text_thu_sau)
                    Calendar.SATURDAY -> context.getString(R.string.text_thu_bay)
                    Calendar.SUNDAY -> context.getString(R.string.text_chu_nhat)
                    else -> ""
                }
                context.getString(R.string.calendar_day_date_heading,
                    dayOfWeek, cal.get(Calendar.DAY_OF_MONTH), cal.get(Calendar.MONTH) + 1)
            }

            Text(
                text = currentDayDisplay,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.primary,
                modifier = Modifier.padding(horizontal = TraySpace.lg, vertical = 6.dp)
            )

            // 2. NỘI DUNG THEO 2 CHẾ ĐỘ XEM: DANH SÁCH HOẶC LỊCH
            when (uiState.viewMode) {
                CalendarViewMode.DAY -> {
                    // Chế độ stringResource(R.string.text_danh_sach) (Agenda theo mẫu Pasted image (7).png)
                    DayScheduleView(
                        selectedDateYMD = uiState.selectedYMD,
                        todayYMD = uiState.todayYMD,
                        events = uiState.events,
                        onOccurrenceClick = { occ -> viewModel.setEditingOccurrence(occ) },
                        modifier = Modifier.weight(1f)
                    )
                }
                CalendarViewMode.THREE_DAY -> {
                    ThreeDayTimelineView(
                        startDateYMD = uiState.selectedYMD,
                        todayYMD = uiState.todayYMD,
                        events = uiState.events,
                        scrollState = timelineScrollState,
                        onOccurrenceClick = { occ -> viewModel.setEditingOccurrence(occ) },
                        onOccurrenceDateTimeChanged = { occ, newDate, newStartH, newStartM, newEndH, newEndM ->
                            val sStr = String.format(Locale.US, "%sT%02d:%02d:00", newDate, newStartH, newStartM)
                            val eStr = String.format(Locale.US, "%sT%02d:%02d:00", newDate, newEndH, newEndM)
                            val updated = occ.event.copy(start = sStr, end = eStr)
                            if (occ.isRecurring) {
                                pendingAction = { applyToAll ->
                                    viewModel.updateRecurringEvent(occ.event, updated, occ.occurrenceDate, applyToAll = applyToAll)
                                    Toast.makeText(context, context.getString(R.string.text_da_cap_nhat_gio_su_kien), Toast.LENGTH_SHORT).show()
                                }
                                showRecurringChoiceDialog = true
                            } else {
                                val success = viewModel.updateEvent(updated, occ.event)
                                Toast.makeText(context, context.getString(if (success) R.string.text_da_cap_nhat_gio else R.string.text_khong_the_cap_nhat_gio), Toast.LENGTH_SHORT).show()
                            }
                        },
                        onCreateEventAtTime = { date, hour, minute ->
                            val start = snapQuarterHour(hour * 60f + minute)
                            viewModel.setEditingOccurrence(draftOccurrence(date, start, start + 60))
                        },
                        onCreateEventRange = { date, start, end ->
                            viewModel.setEditingOccurrence(draftOccurrence(date, start, end))
                        },
                        onNavigateDays = viewModel::navigateDays,
                        modifier = Modifier.weight(1f)
                    )
                }
                CalendarViewMode.TIMELINE -> {
                    // Chế độ stringResource(R.string.text_lich) (Timeline 24h hỗ trợ kéo thả mượt mà, tránh va chạm, tap/drag tạo mới)
                    DraggableTimelineView(
                        selectedDateYMD = uiState.selectedYMD,
                        todayYMD = uiState.todayYMD,
                        occurrences = dayOccurrences,
                        scrollState = timelineScrollState,
                        onOccurrenceClick = { occ -> viewModel.setEditingOccurrence(occ) },
                        onOccurrenceTimeChanged = { occ, newStartH, newStartM, newEndH, newEndM ->
                            val sStr = String.format(Locale.US, "%sT%02d:%02d:00", occ.occurrenceDate, newStartH, newStartM)
                            val eStr = String.format(Locale.US, "%sT%02d:%02d:00", occ.occurrenceDate, newEndH, newEndM)
                            val updated = occ.event.copy(start = sStr, end = eStr)
                            if (occ.isRecurring) {
                                pendingAction = { applyToAll ->
                                    viewModel.updateRecurringEvent(occ.event, updated, occ.occurrenceDate, applyToAll = applyToAll)
                                    Toast.makeText(context, context.getString(R.string.text_da_cap_nhat_gio_su_kien), Toast.LENGTH_SHORT).show()
                                }
                                showRecurringChoiceDialog = true
                            } else {
                                val success = viewModel.updateEvent(updated, occ.event)
                                Toast.makeText(context, context.getString(if (success) R.string.text_da_cap_nhat_gio else R.string.text_khong_the_cap_nhat_gio), Toast.LENGTH_SHORT).show()
                            }
                        },
                        onCreateEventAtTime = { hour, minute ->
                            val start = snapQuarterHour(hour * 60f + minute)
                            viewModel.setEditingOccurrence(draftOccurrence(uiState.selectedYMD, start, start + 60))
                        },
                        onCreateEventRange = { start, end ->
                            viewModel.setEditingOccurrence(draftOccurrence(uiState.selectedYMD, start, end))
                        },
                        onNavigateDays = viewModel::navigateDays,
                        modifier = Modifier.weight(1f)
                    )
                }
            }
        }
    }

    // Dialog Edit / Add Event
    if (uiState.showNewEventDialog) {
        EventEditDialog(
            initialDateYMD = uiState.selectedYMD,
            existingEvent = null,
            occurrenceDate = uiState.selectedYMD,
            onDismiss = { viewModel.setShowNewEventDialog(false) },
            onSave = { newEvent ->
                val success = viewModel.addEvent(newEvent)
                if (success) {
                    Toast.makeText(context, context.getString(R.string.text_da_them_su_kien), Toast.LENGTH_SHORT).show()
                }
                viewModel.setShowNewEventDialog(false)
            },
            onDelete = null
        )
    }

    // Modal sửa Occurrence hiện tại
    if (uiState.editingOccurrence != null) {
        val occ = uiState.editingOccurrence!!
        val isNewFromTimeline = occ.event.title.isEmpty()

        if (DailyTaskCalendarRepository.isDailyTask(occ.event)) {
            DailyTaskTimeDialog(
                event = occ.event,
                initialRules = storageManager.loadDailyTaskReminders().firstOrNull {
                    it.date == occ.occurrenceDate && it.title == occ.event.title
                }?.rules ?: emptyList(),
                initialRepeatDays = viewModel.repeatDaysForDailyTask(occ.event),
                onDismiss = { viewModel.setEditingOccurrence(null) },
                onSave = { updated, rules, repeatDays ->
                    val changed = viewModel.updateEvent(updated, occ.event)
                    val success = changed && viewModel.setDailyTaskRepeat(updated, repeatDays)
                    if (success) {
                        if (updated.title != occ.event.title) {
                            storageManager.saveDailyTaskReminder(DailyTaskReminder(occ.occurrenceDate, occ.event.title, emptyList()))
                        }
                        storageManager.saveDailyTaskReminder(DailyTaskReminder(occ.occurrenceDate, updated.title, rules))
                        com.trinhquyetchien.markdowntray.alarm.CalendarAlarmScheduler.scheduleUpcomingAlarms(context, storageManager)
                    }
                    Toast.makeText(context, context.getString(if (success) R.string.text_da_cap_nhat_task else R.string.text_khong_the_cap_nhat_task), Toast.LENGTH_SHORT).show()
                    if (success) viewModel.setEditingOccurrence(null)
                },
                onDelete = {
                    val success = viewModel.deleteEvent(occ.event.id)
                    if (success) {
                        storageManager.saveDailyTaskReminder(DailyTaskReminder(occ.occurrenceDate, occ.event.title, emptyList()))
                        com.trinhquyetchien.markdowntray.alarm.CalendarAlarmScheduler.scheduleUpcomingAlarms(context, storageManager)
                    }
                    Toast.makeText(context, context.getString(if (success) R.string.text_da_xoa_task else R.string.text_khong_the_xoa_task), Toast.LENGTH_SHORT).show()
                    if (success) viewModel.setEditingOccurrence(null)
                }
            )
        } else {
        EventEditDialog(
            initialDateYMD = occ.occurrenceDate,
            existingEvent = if (isNewFromTimeline) null else occ.event,
            occurrenceDate = occ.occurrenceDate,
            defaultStartTime = String.format(Locale.US, "%02d:%02d", occ.startHour, occ.startMinute),
            defaultEndTime = String.format(Locale.US, "%02d:%02d", occ.endHour, occ.endMinute),
            onDismiss = { viewModel.setEditingOccurrence(null) },
            onSave = { updatedEvent ->
                if (isNewFromTimeline) {
                    val success = viewModel.addEvent(updatedEvent)
                    if (success) {
                        Toast.makeText(context, context.getString(R.string.text_da_tao_su_kien), Toast.LENGTH_SHORT).show()
                    }
                    viewModel.setEditingOccurrence(null)
                } else if (occ.isRecurring) {
                    pendingAction = { applyToAll ->
                        val success = viewModel.updateRecurringEvent(
                            existingEvent = occ.event,
                            updatedEvent = updatedEvent,
                            occurrenceDate = occ.occurrenceDate,
                            applyToAll = applyToAll
                        )
                        if (success) {
                            Toast.makeText(context, context.getString(R.string.text_da_cap_nhat_su_kien), Toast.LENGTH_SHORT).show()
                        }
                    }
                    showRecurringChoiceDialog = true
                } else {
                    val success = viewModel.updateEvent(updatedEvent)
                    if (success) {
                        Toast.makeText(context, context.getString(R.string.text_da_cap_nhat_su_kien), Toast.LENGTH_SHORT).show()
                    }
                    viewModel.setEditingOccurrence(null)
                }
            },
            onDelete = if (isNewFromTimeline) null else {
                {
                    if (occ.isRecurring) {
                        pendingAction = { applyToAll ->
                            val success = viewModel.deleteRecurringEvent(
                                existingEvent = occ.event,
                                occurrenceDate = occ.occurrenceDate,
                                applyToAll = applyToAll
                            )
                            if (success) {
                                Toast.makeText(context, context.getString(R.string.text_da_xoa_su_kien), Toast.LENGTH_SHORT).show()
                            }
                        }
                        showRecurringChoiceDialog = true
                    } else {
                        val success = viewModel.deleteEvent(occ.event.id)
                        if (success) {
                            Toast.makeText(context, context.getString(R.string.text_da_xoa_su_kien), Toast.LENGTH_SHORT).show()
                        }
                        viewModel.setEditingOccurrence(null)
                    }
                }
            }
        )
        }

        if (showRecurringChoiceDialog && pendingAction != null) {
            AlertDialog(
                onDismissRequest = {
                    showRecurringChoiceDialog = false
                    pendingAction = null
                },
                title = { Text(stringResource(R.string.text_lap_lai_cong_viec), fontWeight = FontWeight.SemiBold) },
                text = { Text(stringResource(R.string.text_cong_viec_nay_duoc_lap_lai_hang_tuan_ban_m)) },
                confirmButton = {
                    TextButton(onClick = {
                        pendingAction?.invoke(true)
                        showRecurringChoiceDialog = false
                        pendingAction = null
                        viewModel.setEditingOccurrence(null)
                    }) {
                        Text(stringResource(R.string.text_ap_dung_cho_toan_bo_cac_lan_lap_lai_sau_na), fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary)
                    }
                },
                dismissButton = {
                    TextButton(onClick = {
                        pendingAction?.invoke(false)
                        showRecurringChoiceDialog = false
                        pendingAction = null
                        viewModel.setEditingOccurrence(null)
                    }) {
                        Text(stringResource(R.string.text_chi_ap_dung_cho_cong_viec_nay))
                    }
                }
            )
        }
    }
}

// -------------------------------------------------------------
// Thanh điều hướng thời gian trên cùng (Tuần, Các nút ngày, DatePicker, Chuyển chế độ)
// -------------------------------------------------------------
@Composable
private fun TopTimeNavBar(
    selectedCalendar: Calendar,
    selectedYMD: String,
    todayYMD: String,
    viewMode: CalendarViewMode,
    allEvents: List<CalendarEvent>,
    onSelectDate: (String, Calendar) -> Unit,
    onNavigatePrevWeek: () -> Unit,
    onNavigateNextWeek: () -> Unit,
    onNavigateToday: () -> Unit,
    onOpenDatePicker: () -> Unit,
    onViewModeChange: (CalendarViewMode) -> Unit
) {
    val context = LocalContext.current
    val weekDates = remember(selectedCalendar) {
        CalendarUtils.getWeekDates(selectedCalendar)
    }
    val dayNames = listOf("T2", "T3", "T4", "T5", "T6", "T7", "CN")

    Column(Modifier.fillMaxWidth().padding(horizontal = TraySpace.lg)) {
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            TextButton(onClick = onOpenDatePicker, modifier = Modifier.weight(1f)) {
                Text(stringResource(R.string.calendar_month_year,
                    selectedCalendar.get(Calendar.MONTH) + 1, selectedCalendar.get(Calendar.YEAR)),
                    style = MaterialTheme.typography.titleMedium)
            }
            IconButton(onClick = onNavigatePrevWeek) {
                Icon(Icons.AutoMirrored.Rounded.ArrowBack, stringResource(R.string.text_tuan_truoc))
            }
            TextButton(onClick = onNavigateToday) { Text(stringResource(R.string.text_hom_nay)) }
            IconButton(onClick = onNavigateNextWeek) {
                Icon(Icons.AutoMirrored.Rounded.ArrowForward, stringResource(R.string.text_tuan_sau))
            }
        }
        Row(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(TraySpace.xs)) {
            weekDates.forEachIndexed { index, date ->
                val ymd = CalendarUtils.formatYMD(date)
                val isSelected = ymd == selectedYMD
                val hasEvents = CalendarUtils.getOccurrencesForDate(allEvents, ymd).isNotEmpty()
                val dateCal = Calendar.getInstance().apply { time = date }
                Surface(
                    modifier = Modifier.widthIn(min = TraySize.touch).weight(1f)
                        .selectable(selected = isSelected, role = Role.Tab,
                            onClick = { onSelectDate(ymd, dateCal) })
                        .semantics {
                            contentDescription = context.getString(
                                R.string.calendar_date_content_description,
                                ymd,
                                if (ymd == todayYMD) context.getString(R.string.calendar_today_suffix) else "",
                                if (hasEvents) context.getString(R.string.calendar_has_events_suffix) else ""
                            )
                        },
                    shape = MaterialTheme.shapes.small,
                    color = if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surfaceContainerLow,
                    contentColor = if (isSelected) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurface
                ) {
                    Column(Modifier.padding(vertical = TraySpace.md), horizontalAlignment = Alignment.CenterHorizontally) {
                        Text(dayNames[index], style = MaterialTheme.typography.labelMedium)
                        Text(dateCal.get(Calendar.DAY_OF_MONTH).toString(), style = MaterialTheme.typography.titleMedium)
                        Box(Modifier.padding(top = TraySpace.xs).size(TraySpace.xs).clip(CircleShape)
                            .background(if (hasEvents) (if (isSelected) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.primary) else Color.Transparent))
                    }
                }
            }
        }
        Row(Modifier.fillMaxWidth().padding(vertical = TraySpace.md), horizontalArrangement = Arrangement.spacedBy(TraySpace.sm)) {
            TrayChoice(stringResource(R.string.text_danh_sach), viewMode == CalendarViewMode.DAY,
                { onViewModeChange(CalendarViewMode.DAY) }, Modifier.weight(1f))
            TrayChoice(stringResource(R.string.text_1_ngay), viewMode == CalendarViewMode.TIMELINE,
                { onViewModeChange(CalendarViewMode.TIMELINE) }, Modifier.weight(1f))
            TrayChoice(stringResource(R.string.text_3_ngay), viewMode == CalendarViewMode.THREE_DAY,
                { onViewModeChange(CalendarViewMode.THREE_DAY) }, Modifier.weight(1f))
        }
    }
}

// -------------------------------------------------------------
// Interactive 24H Draggable Timeline View (Smooth animation + Collision Avoidance + Tap/Drag to Add + Current Time Indicator)
// -------------------------------------------------------------
private data class OccurrenceLayout(
    val occurrence: CalendarOccurrence,
    val columnIndex: Int,
    val totalColumns: Int
)

private fun computeCollisionLayout(occurrences: List<CalendarOccurrence>): List<OccurrenceLayout> {
    if (occurrences.isEmpty()) return emptyList()

    // Chuyển sang danh sách sự kiện có phút bắt đầu/kết thúc
    class TempItem(val occ: CalendarOccurrence, val startMin: Int, val endMin: Int)
    val items = occurrences.map { occ ->
        val s = occ.startHour * 60 + occ.startMinute
        val e = (occ.endHour * 60 + occ.endMinute).let { if (it <= s) s + 30 else it }
        TempItem(occ, s, e)
    }.sortedWith(compareBy({ it.startMin }, { it.endMin }, { it.occ.event.id }))

    fun itemKey(item: TempItem): String = "${item.occ.event.id}@${item.occ.occurrenceDate}"

    // Thuật toán gán cột (interval coloring)
    val columns = mutableListOf<MutableList<TempItem>>()
    val assignedColumn = mutableMapOf<String, Int>()

    for (item in items) {
        var placed = false
        for (colIdx in columns.indices) {
            val col = columns[colIdx]
            if (col.last().endMin <= item.startMin) {
                col.add(item)
                assignedColumn[itemKey(item)] = colIdx
                placed = true
                break
            }
        }
        if (!placed) {
            assignedColumn[itemKey(item)] = columns.size
            columns.add(mutableListOf(item))
        }
    }

    // Nhóm các cụm va chạm (overlapping clusters) để tính tổng số cột
    val clusters = mutableListOf<MutableList<TempItem>>()
    var currentCluster = mutableListOf<TempItem>()
    var clusterEnd = -1

    for (item in items) {
        if (currentCluster.isEmpty()) {
            currentCluster.add(item)
            clusterEnd = item.endMin
        } else if (item.startMin < clusterEnd) {
            currentCluster.add(item)
            clusterEnd = maxOf(clusterEnd, item.endMin)
        } else {
            clusters.add(currentCluster)
            currentCluster = mutableListOf(item)
            clusterEnd = item.endMin
        }
    }
    if (currentCluster.isNotEmpty()) {
        clusters.add(currentCluster)
    }

    val totalColumnsMap = mutableMapOf<String, Int>()
    for (cluster in clusters) {
        val maxCol = cluster.maxOf { assignedColumn[itemKey(it)] ?: 0 } + 1
        for (it in cluster) {
            totalColumnsMap[itemKey(it)] = maxCol
        }
    }

    return items.map { item ->
        OccurrenceLayout(
            occurrence = item.occ,
            columnIndex = assignedColumn[itemKey(item)] ?: 0,
            totalColumns = totalColumnsMap[itemKey(item)] ?: 1
        )
    }
}

@Composable
private fun DraggableTimelineView(
    selectedDateYMD: String,
    todayYMD: String,
    occurrences: List<CalendarOccurrence>,
    scrollState: ScrollState,
    onOccurrenceClick: (CalendarOccurrence) -> Unit,
    onOccurrenceTimeChanged: (CalendarOccurrence, startH: Int, startM: Int, endH: Int, endM: Int) -> Unit,
    onCreateEventAtTime: (hour: Int, minute: Int) -> Unit,
    onCreateEventRange: (startMinutes: Int, endMinutes: Int) -> Unit,
    onNavigateDays: (Int) -> Unit,
    modifier: Modifier = Modifier
) {
    val hourHeightDp = 64.dp
    val density = LocalDensity.current
    val hourHeightPx = with(density) { hourHeightDp.toPx() }
    val haptic = LocalHapticFeedback.current
    val scrollScope = rememberCoroutineScope()
    val edgePx = with(density) { 48.dp.toPx() }
    val scrollStepPx = with(density) { 24.dp.toPx() }
    var selectionAnchor by remember(selectedDateYMD) { mutableIntStateOf(-1) }
    var selectionStart by remember(selectedDateYMD) { mutableIntStateOf(-1) }
    var selectionEnd by remember(selectedDateYMD) { mutableIntStateOf(-1) }
    var horizontalDrag by remember(selectedDateYMD) { mutableFloatStateOf(0f) }
    val swipeThresholdPx = with(density) { 72.dp.toPx() }

    // Tính toán bố cục đa cột né va chạm
    val layouts = remember(occurrences) {
        computeCollisionLayout(occurrences)
    }

    // 1. Đường chỉ thời gian thực hiện tại (Current Time Indicator - Chỉ hiển thị khi đang xem ngày HÔM NAY)
    val isToday = selectedDateYMD == todayYMD
    var currentMinuteOfDay by remember {
        val now = Calendar.getInstance()
        mutableIntStateOf(now.get(Calendar.HOUR_OF_DAY) * 60 + now.get(Calendar.MINUTE))
    }

    LaunchedEffect(isToday) {
        if (isToday) {
            while (true) {
                val now = Calendar.getInstance()
                currentMinuteOfDay = now.get(Calendar.HOUR_OF_DAY) * 60 + now.get(Calendar.MINUTE)
                delay(30_000L) // Cập nhật mỗi 30 giây
            }
        }
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .pointerInput(selectedDateYMD, swipeThresholdPx) {
                detectHorizontalDragGestures(
                    onHorizontalDrag = { change, amount ->
                        horizontalDrag += amount
                        change.consume()
                    },
                    onDragEnd = {
                        if (abs(horizontalDrag) >= swipeThresholdPx) {
                            onNavigateDays(if (horizontalDrag < 0f) 1 else -1)
                        }
                        horizontalDrag = 0f
                    },
                    onDragCancel = { horizontalDrag = 0f }
                )
            }
            .verticalScroll(scrollState)
    ) {
        // The grid owns gestures only in empty space; event blocks above it keep their own input.
        Column(modifier = Modifier
            .fillMaxWidth()
            .height(hourHeightDp * 24)
            .pointerInput(selectedDateYMD, hourHeightPx) {
                detectTapGestures(onTap = { offset ->
                    if (offset.x >= 54.dp.toPx()) {
                        val minutes = (offset.y / hourHeightPx * 60f).toInt().coerceIn(0, 1439)
                        onCreateEventAtTime(minutes / 60, minutes % 60)
                    }
                })
            }
            .pointerInput(selectedDateYMD, hourHeightPx) {
                detectDragGesturesAfterLongPress(
                    onDragStart = { offset ->
                        if (offset.x >= 54.dp.toPx()) {
                            selectionAnchor = snapQuarterHour(offset.y / hourHeightPx * 60f)
                            selectionStart = selectionAnchor
                            selectionEnd = selectionStart + 15
                            haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                        }
                    },
                    onDrag = { change, _ ->
                        if (selectionAnchor >= 0) {
                            val current = snapQuarterHour(change.position.y / hourHeightPx * 60f)
                            val start = minOf(selectionAnchor, current)
                            val end = maxOf(selectionAnchor, current) + 15
                            selectionStart = start
                            selectionEnd = end.coerceAtMost(1425)
                            val viewportY = change.position.y - scrollState.value
                            if (viewportY < edgePx) {
                                scrollScope.launch { scrollState.scrollBy(-scrollStepPx) }
                            } else if (viewportY > scrollState.viewportSize - edgePx) {
                                scrollScope.launch { scrollState.scrollBy(scrollStepPx) }
                            }
                            change.consume()
                        }
                    },
                    onDragEnd = {
                        if (selectionStart >= 0 && selectionEnd > selectionStart) {
                            onCreateEventRange(selectionStart, selectionEnd)
                        }
                        selectionStart = -1
                        selectionEnd = -1
                        selectionAnchor = -1
                    },
                    onDragCancel = {
                        selectionStart = -1
                        selectionEnd = -1
                        selectionAnchor = -1
                    }
                )
            }) {
            for (hour in 0..23) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(hourHeightDp),
                    verticalAlignment = Alignment.Top
                ) {
                    Text(
                        text = String.format(Locale.US, "%02d:00", hour),
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier
                            .width(52.dp)
                            .padding(start = TraySpace.sm, top = 2.dp)
                    )
                    HorizontalDivider(
                        color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.35f),
                        modifier = Modifier.weight(1f)
                    )
                }
            }
        }

        if (selectionStart >= 0 && selectionEnd > selectionStart) {
            CalendarSelectionPreview(
                startMinutes = selectionStart,
                endMinutes = selectionEnd,
                hourHeight = hourHeightDp,
                modifier = Modifier.fillMaxWidth().padding(start = 54.dp, end = TraySpace.md)
            )
        }

        // Overlay các sự kiện hỗ trợ kéo thả mượt mà & né va chạm thông minh
        BoxWithConstraints(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 54.dp, end = TraySpace.md)
        ) {
            val totalAvailableWidth = maxWidth

            layouts.forEach { layout ->
                androidx.compose.runtime.key(layout.occurrence.event.id, layout.occurrence.occurrenceDate) {
                    val totalCols = layout.totalColumns
                    val colIdx = layout.columnIndex
                    val colWidth = totalAvailableWidth / totalCols

                    DraggableEventBlock(
                        occurrence = layout.occurrence,
                        hourHeightPx = hourHeightPx,
                        offsetX = colWidth * colIdx,
                        itemWidth = colWidth - TraySpace.xs,
                        onClick = { onOccurrenceClick(layout.occurrence) },
                        onDragCommit = { startH, startM, endH, endM ->
                            onOccurrenceTimeChanged(layout.occurrence, startH, startM, endH, endM)
                        }
                    )
                }
            }
        }

        // ĐƯỜNG KẺ ĐỎ HIỆN TẠI (Current Time Line) - CHỈ HIỂN THỊ KHI LÀ NGÀY HÔM NAY
        if (isToday) {
            val currentTimeTopPx = (currentMinuteOfDay / 60f) * hourHeightPx
            val currentTimeTopDp = with(density) { currentTimeTopPx.toDp() }

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .offset(y = currentTimeTopDp - 6.dp)
                    .padding(end = TraySpace.xs),
                verticalAlignment = Alignment.CenterVertically
            ) {
                // Mốc chấm đỏ + nhãn giờ
                Box(
                    modifier = Modifier
                        .width(52.dp)
                        .padding(start = TraySpace.xs),
                    contentAlignment = Alignment.CenterStart
                ) {
                    Surface(
                        shape = RoundedCornerShape(TraySpace.xs),
                        color = MaterialTheme.colorScheme.tertiary
                    ) {
                        Text(
                            text = String.format(Locale.US, "%02d:%02d", currentMinuteOfDay / 60, currentMinuteOfDay % 60),
                            style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.sp),
                            color = MaterialTheme.colorScheme.onTertiary,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.padding(horizontal = TraySpace.xs, vertical = 1.dp)
                        )
                    }
                }

                // Chấm tròn đỏ
                Box(
                    modifier = Modifier
                        .size(10.dp)
                        .clip(CircleShape)
                        .background(MaterialTheme.colorScheme.tertiary)
                )

                // Đường kẻ ngang đỏ đậm xuyên suốt
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .height(2.dp)
                        .background(MaterialTheme.colorScheme.tertiary)
                )
            }
        }
    }
}

@Composable
private fun DraggableEventBlock(
    occurrence: CalendarOccurrence,
    hourHeightPx: Float,
    offsetX: androidx.compose.ui.unit.Dp,
    itemWidth: androidx.compose.ui.unit.Dp,
    onClick: () -> Unit,
    onDragCommit: (startH: Int, startM: Int, endH: Int, endM: Int) -> Unit
) {
    val durationMin = occurrence.durationMinutes
    val durationHours = durationMin / 60f
    val baseTopPx = (occurrence.startHour + occurrence.startMinute / 60f) * hourHeightPx
    val heightPx = (durationHours * hourHeightPx).coerceAtLeast(36f)

    val density = LocalDensity.current
    val haptic = LocalHapticFeedback.current

    var dragDeltaY by remember(occurrence.event.id, occurrence.occurrenceDate, baseTopPx) { mutableFloatStateOf(0f) }
    var isDragging by remember(occurrence.event.id, occurrence.occurrenceDate, baseTopPx) { mutableStateOf(false) }

    val evColor = try {
        Color(android.graphics.Color.parseColor(occurrence.event.color))
    } catch (e: Exception) {
        MaterialTheme.colorScheme.primary
    }

    val baseTopDp = with(density) { baseTopPx.toDp() }
    val heightDp = with(density) { heightPx.toDp() }

    val maxStartMin = (24 * 60 - 1 - durationMin.coerceAtLeast(15)).coerceAtLeast(0)
    val currentY = (baseTopPx + dragDeltaY).coerceIn(0f, (maxStartMin / 60f) * hourHeightPx)
    val rawTotalMinutes = (currentY / hourHeightPx * 60f).roundToInt()
    val snappedMin = (((rawTotalMinutes + 7) / 15) * 15).coerceIn(0, maxStartMin)
    val snappedStartH = snappedMin / 60
    val snappedStartM = snappedMin % 60
    val snappedEndTotalMin = (snappedMin + durationMin).coerceAtMost(24 * 60 - 1)
    val snappedEndH = snappedEndTotalMin / 60
    val snappedEndM = snappedEndTotalMin % 60
    val snappedTopDp = with(density) { ((snappedMin / 60f) * hourHeightPx).toDp() }

    // Ô bóng xanh hiển thị vị trí dự kiến đặt xuống khi đang kéo
    if (isDragging) {
        val dropHighlight = colorResource(R.color.tray_drop_highlight)
        Surface(
            modifier = Modifier
                .offset(x = offsetX, y = snappedTopDp)
                .width(itemWidth)
                .height(heightDp)
                .zIndex(5f),
            color = dropHighlight.copy(alpha = 0.22f),
            shape = MaterialTheme.shapes.small,
            border = BorderStroke(2.dp, dropHighlight)
        ) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(horizontal = TraySpace.sm, vertical = TraySpace.xs),
                contentAlignment = Alignment.TopStart
            ) {
                Text(
                    text = String.format(
                        Locale.US,
                        "%02d:%02d - %02d:%02d",
                        snappedStartH,
                        snappedStartM,
                        snappedEndH,
                        snappedEndM
                    ),
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = FontWeight.Bold,
                    color = dropHighlight
                )
            }
        }
    }

    Surface(
        modifier = Modifier
            .offset(x = offsetX, y = baseTopDp)
            .zIndex(if (isDragging) 10f else 1f)
            .graphicsLayer {
                translationY = dragDeltaY
                shadowElevation = if (isDragging) TraySpace.md.toPx() else 0f
                alpha = if (isDragging) 0.90f else 0.92f
                scaleX = if (isDragging) 1.02f else 1.0f
                scaleY = if (isDragging) 1.02f else 1.0f
            }
            .width(itemWidth)
            .height(heightDp)
            .clip(MaterialTheme.shapes.small)
            .pointerInput(occurrence.event.id, occurrence.occurrenceDate, baseTopPx, durationMin, hourHeightPx) {
                detectDragGesturesAfterLongPress(
                    onDragStart = {
                        haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                        isDragging = true
                    },
                    onDrag = { change, dragAmount ->
                        change.consume()
                        dragDeltaY += dragAmount.y
                    },
                    onDragEnd = {
                        val finalY = (baseTopPx + dragDeltaY).coerceIn(0f, (maxStartMin / 60f) * hourHeightPx)
                        val totalMinutes = (finalY / hourHeightPx * 60f).roundToInt()
                        val finalSnappedMin = (((totalMinutes + 7) / 15) * 15).coerceIn(0, maxStartMin)
                        val newStartH = finalSnappedMin / 60
                        val newStartM = finalSnappedMin % 60
                        val endTotalMin = (finalSnappedMin + durationMin).coerceAtMost(24 * 60 - 1)
                        val newEndH = endTotalMin / 60
                        val newEndM = endTotalMin % 60

                        dragDeltaY = 0f
                        isDragging = false
                        onDragCommit(newStartH, newStartM, newEndH, newEndM)
                    },
                    onDragCancel = {
                        dragDeltaY = 0f
                        isDragging = false
                    }
                )
            }
            .clickable { onClick() },
        color = evColor.copy(alpha = 0.16f).compositeOver(MaterialTheme.colorScheme.surface),
        shape = MaterialTheme.shapes.small,
        shadowElevation = 0.dp
    ) {
        Row(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = TraySpace.sm, vertical = TraySpace.xs),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        text = occurrence.event.title,
                        style = MaterialTheme.typography.bodyMedium,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f, fill = false)
                    )
                    if (occurrence.event.alarmEnabled) {
                        Spacer(modifier = Modifier.width(TraySpace.xs))
                        Icon(
                            imageVector = Icons.Rounded.NotificationsActive,
                            contentDescription = stringResource(R.string.text_bao_thuc),
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(13.dp)
                        )
                    }
                }
                if (heightDp >= 48.dp) Text(
                    text = String.format(Locale.US, "%02d:%02d - %02d:%02d", occurrence.startHour, occurrence.startMinute, occurrence.endHour, occurrence.endMinute),
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            Icon(
                imageVector = Icons.Rounded.TouchApp,
                contentDescription = stringResource(R.string.text_keo_de_doi_gio),
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.size(14.dp)
            )
        }
    }
}

// -------------------------------------------------------------
// Chế độ stringResource(R.string.text_danh_sach): Agenda nhiều ngày tối giản theo mẫu Pasted image (7).png
// -------------------------------------------------------------
@Composable
private fun DayScheduleView(
    selectedDateYMD: String,
    todayYMD: String,
    events: List<CalendarEvent>,
    onOccurrenceClick: (CalendarOccurrence) -> Unit,
    modifier: Modifier = Modifier
) {
    val agendaDays = remember(selectedDateYMD, events) {
        val sdf = java.text.SimpleDateFormat("yyyy-MM-dd", Locale.US)
        val base = runCatching { sdf.parse(selectedDateYMD) }.getOrNull() ?: Date()
        val cal = Calendar.getInstance()
        (0..13).mapNotNull { offset ->
            cal.time = base
            cal.add(Calendar.DAY_OF_MONTH, offset)
            val ymd = sdf.format(cal.time)
            val occs = CalendarUtils.getOccurrencesForDate(events, ymd)
            if (offset == 0 || occs.isNotEmpty()) {
                val dow = when (cal.get(Calendar.DAY_OF_WEEK)) {
                    Calendar.MONDAY -> "T2"
                    Calendar.TUESDAY -> "T3"
                    Calendar.WEDNESDAY -> "T4"
                    Calendar.THURSDAY -> "T5"
                    Calendar.FRIDAY -> "T6"
                    Calendar.SATURDAY -> "T7"
                    Calendar.SUNDAY -> "CN"
                    else -> ""
                }
                Triple(ymd, dow to cal.get(Calendar.DAY_OF_MONTH), occs)
            } else null
        }
    }

    val hasAnyEvent = agendaDays.any { it.third.isNotEmpty() }
    if (!hasAnyEvent) {
        Box(modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            TrayEmptyState(
                Icons.Rounded.Event,
                stringResource(R.string.text_mot_ngay_con_trong),
                stringResource(R.string.text_cham_de_them_cong_viec_hoac_lich_hen_cho_n)
            )
        }
    } else {
        LazyColumn(
            modifier = modifier.fillMaxSize(),
            contentPadding = PaddingValues(
                start = TraySpace.lg,
                end = TraySpace.lg,
                top = TraySpace.sm,
                bottom = TraySize.listBottom
            )
        ) {
            items(agendaDays, key = { it.first }) { (ymd, dayLabel, occs) ->
                val isToday = ymd == todayYMD
                val (weekdayShort, dayNum) = dayLabel
                Column(modifier = Modifier.fillMaxWidth()) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(IntrinsicSize.Min)
                            .padding(vertical = 10.dp)
                    ) {
                        // Left date column
                        Column(
                            modifier = Modifier.width(54.dp),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            if (isToday) {
                                Surface(
                                    shape = RoundedCornerShape(10.dp),
                                    color = MaterialTheme.colorScheme.onSurface
                                ) {
                                    Column(
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 6.dp),
                                        horizontalAlignment = Alignment.CenterHorizontally
                                    ) {
                                        Text(
                                            text = stringResource(R.string.calendar_today_badge),
                                            style = MaterialTheme.typography.labelSmall,
                                            fontSize = 9.sp,
                                            fontWeight = FontWeight.Bold,
                                            color = MaterialTheme.colorScheme.surface
                                        )
                                        Text(
                                            text = dayNum.toString(),
                                            style = MaterialTheme.typography.titleMedium,
                                            fontWeight = FontWeight.Bold,
                                            color = MaterialTheme.colorScheme.surface
                                        )
                                    }
                                }
                            } else {
                                Text(
                                    text = weekdayShort,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                Text(
                                    text = dayNum.toString(),
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.SemiBold,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                            }
                        }

                        // Vertical timeline spine
                        Box(
                            modifier = Modifier
                                .padding(horizontal = 10.dp)
                                .width(1.dp)
                                .fillMaxHeight()
                                .background(
                                    if (isToday) MaterialTheme.colorScheme.primary.copy(alpha = 0.6f)
                                    else MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f)
                                )
                        )

                        // Right event rows
                        Column(
                            modifier = Modifier.weight(1f),
                            verticalArrangement = Arrangement.spacedBy(2.dp)
                        ) {
                            if (occs.isEmpty()) {
                                Text(
                                    text = stringResource(R.string.text_khong_co_su_kien),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.padding(vertical = 8.dp)
                                )
                            } else {
                                occs.forEach { occ ->
                                    AgendaEventRow(
                                        occurrence = occ,
                                        onClick = { onOccurrenceClick(occ) }
                                    )
                                }
                            }
                        }
                    }
                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.35f))
                }
            }
        }
    }
}

@Composable
private fun AgendaEventRow(
    occurrence: CalendarOccurrence,
    onClick: () -> Unit
) {
    val ev = occurrence.event
    val fallbackColor = colorResource(R.color.tray_daily_task)
    val eventColor = remember(ev.color) {
        try {
            Color(android.graphics.Color.parseColor(ev.color))
        } catch (_: Exception) {
            fallbackColor
        }
    }
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(8.dp))
            .clickable(onClick = onClick)
            .padding(horizontal = 4.dp, vertical = 7.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Text(
            text = String.format(Locale.US, "%02d:%02d", occurrence.startHour, occurrence.startMinute),
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.width(44.dp)
        )
        Box(
            modifier = Modifier
                .size(8.dp)
                .clip(CircleShape)
                .background(eventColor)
        )
        Text(
            text = ev.title,
            style = MaterialTheme.typography.bodyMedium,
            fontWeight = FontWeight.Medium,
            color = MaterialTheme.colorScheme.onSurface,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f)
        )
        if (ev.alarmEnabled) {
            Icon(
                imageVector = Icons.Rounded.NotificationsActive,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(14.dp)
            )
        }
        if (occurrence.isRecurring) {
            Icon(
                imageVector = Icons.Rounded.Repeat,
                contentDescription = stringResource(R.string.text_lap_lai),
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.size(14.dp)
            )
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun DailyTaskTimeDialog(
    event: CalendarEvent,
    initialRules: List<ReminderRule>,
    initialRepeatDays: List<Int>,
    onDismiss: () -> Unit,
    onSave: (CalendarEvent, List<ReminderRule>, List<Int>) -> Unit,
    onDelete: () -> Unit
) {
    val context = LocalContext.current
    var title by remember(event.id) { mutableStateOf(event.title) }
    var start by remember(event.id) { mutableStateOf(event.start.substring(11, 16)) }
    var end by remember(event.id) { mutableStateOf(event.end.substring(11, 16)) }
    var rules by remember(event.id) { mutableStateOf(initialRules) }
    var reminderMode by remember(event.id) {
        mutableStateOf(
            when {
                initialRules.any { it.type == ReminderType.ALARM } -> "ALARM"
                initialRules.any { it.type == ReminderType.NOTIFICATION } -> "NOTIFICATION"
                else -> "NONE"
            }
        )
    }
    var alarmLeadMinutes by remember(event.id) {
        mutableIntStateOf((initialRules.firstOrNull { it.type == ReminderType.ALARM }?.leadMinutes ?: 0).coerceIn(0, 60))
    }
    var notificationCount by remember(event.id) { mutableIntStateOf(1) }
    val repeatDays = remember(event.id) { mutableStateListOf<Int>().apply { addAll(initialRepeatDays) } }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(R.string.text_task_tu_ghi_chu_hang_ngay)) },
        text = {
            Column(
                modifier = Modifier.heightIn(max = 400.dp).verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(TraySpace.md)
            ) {
                OutlinedTextField(
                    value = title,
                    onValueChange = { title = it },
                    label = { Text(stringResource(R.string.text_noi_dung_task)) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                Row(horizontalArrangement = Arrangement.spacedBy(TraySpace.sm)) {
                    OutlinedButton(onClick = {
                        val (hour, minute) = CalendarUtils.parseTime(start)
                        TimePickerDialog(context, { _, h, m -> start = String.format(Locale.US, "%02d:%02d", h, m) }, hour, minute, true).show()
                    }, modifier = Modifier.weight(1f)) { Text(stringResource(R.string.calendar_from_time, start)) }
                    OutlinedButton(onClick = {
                        val (hour, minute) = CalendarUtils.parseTime(end)
                        TimePickerDialog(context, { _, h, m -> end = String.format(Locale.US, "%02d:%02d", h, m) }, hour, minute, true).show()
                    }, modifier = Modifier.weight(1f)) { Text(stringResource(R.string.calendar_to_time, end)) }
                }
                Text(stringResource(R.string.text_gio_se_duoc_luu_trong_file_markdown_cua_ng), style = MaterialTheme.typography.bodySmall)
                Text(stringResource(R.string.text_lap_lai_hang_tuan), style = MaterialTheme.typography.labelMedium)
                FlowRow(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                    listOf(1 to "T2", 2 to "T3", 3 to "T4", 4 to "T5", 5 to "T6", 6 to "T7", 0 to "CN").forEach { (day, label) ->
                        FilterChip(
                            selected = day in repeatDays,
                            onClick = { if (day in repeatDays) repeatDays.remove(day) else repeatDays.add(day) },
                            label = { Text(label, style = MaterialTheme.typography.labelSmall) }
                        )
                    }
                }
                TaskReminderSection(
                    mode = reminderMode,
                    onModeChange = { reminderMode = it },
                    alarmLeadMinutes = alarmLeadMinutes,
                    onAlarmLeadMinutesChange = { alarmLeadMinutes = it.coerceIn(0, 60) },
                    notificationCount = notificationCount,
                    onNotificationCountChange = { notificationCount = it.coerceIn(1, 20) }
                )
            }
        },
        confirmButton = {
            TextButton(onClick = {
                if (title.isBlank() || end <= start) {
                    Toast.makeText(context, context.getString(R.string.text_kiem_tra_noi_dung_va_gio_ket_thuc), Toast.LENGTH_SHORT).show()
                } else {
                    val finalRules = when (reminderMode) {
                        "ALARM" -> listOf(ReminderRule(ReminderType.ALARM, alarmLeadMinutes.coerceIn(0, 60)))
                        "NOTIFICATION" -> listOf(ReminderRule(ReminderType.NOTIFICATION, 0))
                        else -> emptyList()
                    }
                    onSave(event.copy(
                        title = title.trim(),
                        start = event.start.take(11) + start + ":00",
                        end = event.end.take(11) + end + ":00"
                    ), finalRules, repeatDays.toList())
                }
            }) { Text(stringResource(R.string.text_luu)) }
        },
        dismissButton = {
            Row {
                TextButton(onClick = onDelete) { Text(stringResource(R.string.text_xoa), color = MaterialTheme.colorScheme.error) }
                TextButton(onClick = onDismiss) { Text(stringResource(R.string.text_huy)) }
            }
        }
    )
}

// -------------------------------------------------------------
// Dialog: Thêm / Sửa Sự kiện (Tích hợp tính năng Báo thức / Nhắc nhở)
// -------------------------------------------------------------
@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun EventEditDialog(
    initialDateYMD: String,
    existingEvent: CalendarEvent?,
    occurrenceDate: String,
    defaultStartTime: String? = null,
    defaultEndTime: String? = null,
    onDismiss: () -> Unit,
    onSave: (CalendarEvent) -> Unit,
    onDelete: (() -> Unit)?
) {
    val context = LocalContext.current

    var title by remember { mutableStateOf(existingEvent?.title ?: "") }
    var note by remember { mutableStateOf(existingEvent?.note ?: "") }
    var selectedColor by remember {
        mutableStateOf(
            existingEvent?.color ?: StorageManager(context).defaultEventColor
        )
    }

    // Editing any occurrence edits the series; preserve its original anchor date.
    var dateStr by remember { mutableStateOf(existingEvent?.start?.take(10) ?: occurrenceDate) }
    var repeatEndDate by remember {
        mutableStateOf(existingEvent?.untilDate?.let {
            val calendar = Calendar.getInstance().apply {
                val parts = it.split('-').map(String::toInt)
                clear()
                set(parts[0], parts[1] - 1, parts[2])
                add(Calendar.DAY_OF_MONTH, -1)
            }
            String.format(Locale.US, "%04d-%02d-%02d", calendar.get(Calendar.YEAR), calendar.get(Calendar.MONTH) + 1, calendar.get(Calendar.DAY_OF_MONTH))
        })
    }

    val initialStart = defaultStartTime ?: if (existingEvent != null && existingEvent.start.length >= 16) {
        existingEvent.start.substring(11, 16)
    } else "09:00"

    val initialEnd = defaultEndTime ?: if (existingEvent != null && existingEvent.end.length >= 16) {
        existingEvent.end.substring(11, 16)
    } else "10:00"

    var startTime by remember { mutableStateOf(initialStart) }
    var endTime by remember { mutableStateOf(initialEnd) }

    // Mutually exclusive reminder configuration: "ALARM", "NOTIFICATION", or "NONE"
    var reminderMode by remember { mutableStateOf(existingEvent?.resolvedReminderMode() ?: "NONE") }
    var alarmLeadMinutes by remember { mutableIntStateOf((existingEvent?.alarmLeadMinutes ?: 0).coerceIn(0, 60)) }
    var notificationCount by remember { mutableIntStateOf((existingEvent?.notificationCount ?: 1).coerceIn(1, 20)) }

    val repeatDays = remember {
        mutableStateListOf<Int>().apply {
            existingEvent?.repeatDays?.let { addAll(it) }
        }
    }

    val eventColorOptions = remember(context) {
        val colors = context.resources.obtainTypedArray(R.array.event_color_options)
        try {
            List(colors.length()) { index ->
                String.format(Locale.US, "#%06X", colors.getColor(index, 0) and 0xFFFFFF)
            }
        } finally {
            colors.recycle()
        }
    }
    val colorOptions = remember(selectedColor, eventColorOptions) {
        if (eventColorOptions.any { it.equals(selectedColor, ignoreCase = true) }) eventColorOptions
        else listOf(selectedColor) + eventColorOptions
    }

    val weekDays = listOf(
        Pair(1, "T2"),
        Pair(2, "T3"),
        Pair(3, "T4"),
        Pair(4, "T5"),
        Pair(5, "T6"),
        Pair(6, "T7"),
        Pair(0, "CN")
    )

    val alarmLeadOptions = listOf(
        Pair(0, stringResource(R.string.text_dung_gio)),
        Pair(5, stringResource(R.string.text_truoc_5p)),
        Pair(15, stringResource(R.string.text_truoc_15p)),
        Pair(30, stringResource(R.string.text_truoc_30p)),
        Pair(60, stringResource(R.string.text_truoc_1h))
    )

    TrayDialog(onDismiss = onDismiss) {
        // Header
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = if (existingEvent == null) stringResource(R.string.text_them_cong_viec) else stringResource(R.string.text_chi_tiet_cong_viec),
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold,
                modifier = Modifier.weight(1f)
            )
            IconButton(onClick = onDismiss, modifier = Modifier.size(TraySize.touch)) {
                Icon(Icons.Rounded.Close, contentDescription = stringResource(R.string.text_dong), tint = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }

        Spacer(modifier = Modifier.height(TraySpace.lg))

        // Title Input
        OutlinedTextField(
            value = title,
            onValueChange = { title = it },
            label = { Text(stringResource(R.string.text_tieu_de)) },
            placeholder = { Text(stringResource(R.string.text_ban_dinh_lam_gi)) },
            modifier = Modifier.fillMaxWidth(),
            singleLine = true,
            shape = MaterialTheme.shapes.small
        )

        Spacer(modifier = Modifier.height(TraySpace.md))

        // Note Input
        OutlinedTextField(
            value = note,
            onValueChange = { note = it },
            label = { Text(stringResource(R.string.text_ghi_chu_mo_ta)) },
            modifier = Modifier.fillMaxWidth(),
            maxLines = 3,
            shape = MaterialTheme.shapes.small
        )

        Spacer(modifier = Modifier.height(TraySpace.lg))

        OutlinedButton(
            onClick = {
                val parts = dateStr.split('-').map(String::toInt)
                DatePickerDialog(context, { _, year, month, day ->
                    dateStr = String.format(Locale.US, "%04d-%02d-%02d", year, month + 1, day)
                }, parts[0], parts[1] - 1, parts[2]).show()
            },
            modifier = Modifier.fillMaxWidth(),
            shape = MaterialTheme.shapes.small
        ) {
            Icon(Icons.Rounded.DateRange, contentDescription = null)
            Spacer(Modifier.width(TraySpace.sm))
            Text(if (repeatDays.isEmpty()) stringResource(R.string.calendar_selected_date, dateStr)
                else stringResource(R.string.calendar_repeat_start_date, dateStr))
        }

        Spacer(modifier = Modifier.height(TraySpace.md))

        // Time Pickers (Start - End)
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(TraySpace.md)
        ) {
            // Start Time Button
            OutlinedButton(
                onClick = {
                    val (h, m) = CalendarUtils.parseTime(startTime)
                    TimePickerDialog(context, { _, hour, minute ->
                        startTime = String.format(Locale.US, "%02d:%02d", hour, minute)
                    }, h, m, true).show()
                },
                modifier = Modifier.weight(1f),
                shape = MaterialTheme.shapes.small
            ) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(stringResource(R.string.text_bat_dau), style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    Text(startTime, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.onSurface)
                }
            }

            // End Time Button
            OutlinedButton(
                onClick = {
                    val (h, m) = CalendarUtils.parseTime(endTime)
                    TimePickerDialog(context, { _, hour, minute ->
                        endTime = String.format(Locale.US, "%02d:%02d", hour, minute)
                    }, h, m, true).show()
                },
                modifier = Modifier.weight(1f),
                shape = MaterialTheme.shapes.small
            ) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(stringResource(R.string.text_ket_thuc), style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    Text(endTime, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.onSurface)
                }
            }
        }

        Spacer(modifier = Modifier.height(TraySpace.lg))

        TaskReminderSection(
            mode = reminderMode,
            onModeChange = { reminderMode = it },
            alarmLeadMinutes = alarmLeadMinutes,
            onAlarmLeadMinutesChange = { alarmLeadMinutes = it.coerceIn(0, 60) },
            notificationCount = notificationCount,
            onNotificationCountChange = { notificationCount = it.coerceIn(1, 20) }
        )

        Spacer(modifier = Modifier.height(TraySpace.lg))

        // Color picker
        Text(stringResource(R.string.text_mau_sac), style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.SemiBold)
        Spacer(modifier = Modifier.height(6.dp))
        FlowRow(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(TraySpace.sm),
            verticalArrangement = Arrangement.spacedBy(TraySpace.sm)
        ) {
            colorOptions.forEach { hex ->
                val color = Color(android.graphics.Color.parseColor(hex))
                val isSelected = selectedColor.equals(hex, ignoreCase = true)

                Box(
                    modifier = Modifier
                        .size(TraySize.touch)
                        .semantics { contentDescription = context.getString(R.string.calendar_color_content_description, hex) }
                        .clip(CircleShape)
                        .background(color)
                        .selectable(selected = isSelected, role = Role.RadioButton) { selectedColor = hex }
                        .then(
                            if (isSelected) Modifier.border(3.dp, MaterialTheme.colorScheme.onSurface, CircleShape)
                            else Modifier
                        ),
                    contentAlignment = Alignment.Center
                ) {
                    if (isSelected) {
                        Icon(
                            Icons.Rounded.Check,
                            contentDescription = stringResource(R.string.text_da_chon),
                            tint = if (color.luminance() > 0.5f) Color.Black else Color.White
                        )
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(TraySpace.lg))

        // Repeat Days Selector
        Text(stringResource(R.string.text_lap_lai_hang_tuan), style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.SemiBold)
        Spacer(modifier = Modifier.height(6.dp))
        FlowRow(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(TraySpace.xs),
            verticalArrangement = Arrangement.spacedBy(TraySpace.xs)
        ) {
            weekDays.forEach { (dayInt, dayLabel) ->
                val isChecked = repeatDays.contains(dayInt)
                Surface(
                    shape = CircleShape,
                    color = if (isChecked) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surfaceVariant,
                    modifier = Modifier
                        .size(TraySize.touch)
                        .toggleable(value = isChecked, role = Role.Checkbox) { checked ->
                            if (checked) repeatDays.add(dayInt) else repeatDays.remove(dayInt)
                        }
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Text(
                            text = dayLabel,
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold,
                            color = if (isChecked) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        }

        if (repeatDays.isNotEmpty()) {
            Spacer(modifier = Modifier.height(TraySpace.md))
            Text(stringResource(R.string.text_thoi_han_lap), style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.SemiBold)
            FlowRow(horizontalArrangement = Arrangement.spacedBy(TraySpace.sm)) {
                TrayChoice(label = stringResource(R.string.text_khong_gioi_han), selected = repeatEndDate == null, onClick = { repeatEndDate = null })
                TrayChoice(label = stringResource(R.string.text_den_ngay), selected = repeatEndDate != null, onClick = { repeatEndDate = repeatEndDate ?: dateStr })
            }
            if (repeatEndDate != null) {
                OutlinedButton(onClick = {
                    val parts = (repeatEndDate ?: dateStr).split('-').map(String::toInt)
                    DatePickerDialog(context, { _, year, month, day ->
                        repeatEndDate = String.format(Locale.US, "%04d-%02d-%02d", year, month + 1, day)
                    }, parts[0], parts[1] - 1, parts[2]).show()
                }) { Text(stringResource(R.string.calendar_repeat_end_date, repeatEndDate.orEmpty())) }
                if (repeatEndDate!! < dateStr) {
                    Text(stringResource(R.string.text_ngay_ket_thuc_phai_tu_ngay_bat_dau_tro_di), color = MaterialTheme.colorScheme.error)
                }
            }
        }

        Spacer(modifier = Modifier.height(TraySpace.xl))

        // Actions: Save & Delete
        FlowRow(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(TraySpace.sm, Alignment.End),
            verticalArrangement = Arrangement.spacedBy(TraySpace.sm)
        ) {
            if (onDelete != null) {
                IconButton(onClick = onDelete) {
                    Icon(Icons.Rounded.Delete, contentDescription = stringResource(R.string.text_xoa_cong_viec), tint = MaterialTheme.colorScheme.error)
                }
            }

            TextButton(onClick = onDismiss) {
                Text(stringResource(R.string.text_huy))
            }

            Spacer(modifier = Modifier.width(TraySpace.sm))

            Button(
                onClick = {
                    if (endTime <= startTime) {
                        Toast.makeText(context, context.getString(R.string.text_gio_ket_thuc_phai_sau_gio_bat_dau), Toast.LENGTH_SHORT).show()
                        return@Button
                    }
                    if (repeatDays.isNotEmpty() && repeatEndDate != null && repeatEndDate!! < dateStr) {
                        Toast.makeText(context, context.getString(R.string.text_ngay_ket_thuc_lap_khong_hop_le), Toast.LENGTH_SHORT).show()
                        return@Button
                    }
                    val cleanTitle = title.trim().ifEmpty { context.getString(R.string.text_khong_tieu_de) }
                    val startDateTime = "${dateStr}T${startTime}:00"
                    val endDateTime = "${dateStr}T${endTime}:00"

                    val isAlarm = reminderMode == "ALARM"
                    val isNotif = reminderMode == "NOTIFICATION"
                    val clampedLead = alarmLeadMinutes.coerceIn(0, 60)
                    val clampedCount = notificationCount.coerceIn(1, 20)
                    val computedReminders = when (reminderMode) {
                        "ALARM" -> listOf(ReminderRule(ReminderType.ALARM, clampedLead))
                        "NOTIFICATION" -> listOf(ReminderRule(ReminderType.NOTIFICATION, 0))
                        else -> emptyList()
                    }

                    val event = CalendarEvent(
                        id = existingEvent?.id ?: System.currentTimeMillis().toString(),
                        title = cleanTitle,
                        note = note.trim(),
                        color = selectedColor,
                        start = startDateTime,
                        end = endDateTime,
                        repeatDays = repeatDays.toList(),
                        exceptionDates = existingEvent?.exceptionDates ?: emptyList(),
                        untilDate = if (repeatDays.isNotEmpty()) repeatEndDate?.let(CalendarUtils::nextDate) else null,
                        alarmEnabled = isAlarm,
                        alarmLeadMinutes = if (isAlarm) clampedLead else 0,
                        reminderType = if (isNotif) ReminderType.NOTIFICATION else ReminderType.ALARM,
                        reminders = computedReminders,
                        notificationEnabled = isNotif,
                        notificationCount = if (isNotif) clampedCount else 1,
                        completed = existingEvent?.completed ?: false
                    )
                    onSave(event)
                },
                shape = MaterialTheme.shapes.small
            ) {
                Text(stringResource(R.string.text_luu), fontWeight = FontWeight.Bold)
            }
        }
    }
}

@Composable
private fun CalendarSelectionPreview(
    startMinutes: Int,
    endMinutes: Int,
    hourHeight: androidx.compose.ui.unit.Dp,
    modifier: Modifier = Modifier
) {
    val selectionBlue = colorResource(R.color.tray_selection)
    val top = hourHeight * (startMinutes / 60f)
    val height = hourHeight * ((endMinutes - startMinutes) / 60f)
    Box(
        modifier = modifier
            .offset(y = top)
            .height(height)
            .drawBehind {
                drawRoundRect(selectionBlue.copy(alpha = 0.2f), cornerRadius =
                    androidx.compose.ui.geometry.CornerRadius(10.dp.toPx()))
                drawRoundRect(
                    selectionBlue,
                    cornerRadius = androidx.compose.ui.geometry.CornerRadius(10.dp.toPx()),
                    style = Stroke(width = 2.dp.toPx(),
                        pathEffect = PathEffect.dashPathEffect(floatArrayOf(8.dp.toPx(), 5.dp.toPx())))
                )
            }
            .padding(TraySpace.xs)
    ) {
        Text(
            text = String.format(Locale.US, stringResource(R.string.text_02d_02d_02d_02d),
                startMinutes / 60, startMinutes % 60, endMinutes / 60, endMinutes % 60),
            style = MaterialTheme.typography.labelSmall,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.onSurface,
            maxLines = 1
        )
    }
}

@Composable
private fun ThreeDayTimelineView(
    startDateYMD: String,
    todayYMD: String,
    events: List<CalendarEvent>,
    scrollState: ScrollState,
    onOccurrenceClick: (CalendarOccurrence) -> Unit,
    onOccurrenceDateTimeChanged: (occ: CalendarOccurrence, newDate: String, startH: Int, startM: Int, endH: Int, endM: Int) -> Unit,
    onCreateEventAtTime: (date: String, hour: Int, minute: Int) -> Unit,
    onCreateEventRange: (date: String, startMinutes: Int, endMinutes: Int) -> Unit,
    onNavigateDays: (Int) -> Unit,
    modifier: Modifier = Modifier
) {
    val days = remember(startDateYMD) {
        val sdf = java.text.SimpleDateFormat("yyyy-MM-dd", Locale.getDefault())
        val base = runCatching { sdf.parse(startDateYMD) }.getOrNull() ?: java.util.Date()
        val cal = Calendar.getInstance()
        (0..2).map { offset ->
            cal.time = base
            cal.add(Calendar.DAY_OF_MONTH, offset)
            val ymd = sdf.format(cal.time)
            val label = java.text.SimpleDateFormat("EE dd/MM", Locale.forLanguageTag("vi-VN")).format(cal.time)
            ymd to label
        }
    }

    val dayOccurrencesMap = remember(events, days) {
        days.associate { (ymd, _) -> ymd to CalendarUtils.getOccurrencesForDate(events, ymd) }
    }

    val hourHeight = 64.dp
    val hourHeightPx = with(LocalDensity.current) { hourHeight.toPx() }
    val haptic = LocalHapticFeedback.current
    val scrollScope = rememberCoroutineScope()
    val edgePx = with(LocalDensity.current) { 48.dp.toPx() }
    val scrollStepPx = with(LocalDensity.current) { 24.dp.toPx() }
    val swipeThresholdPx = with(LocalDensity.current) { 72.dp.toPx() }
    var horizontalDrag by remember(startDateYMD) { mutableFloatStateOf(0f) }
    val nowCal = remember(todayYMD) { Calendar.getInstance() }
    val nowMinutes = nowCal.get(Calendar.HOUR_OF_DAY) * 60 + nowCal.get(Calendar.MINUTE)
    var columnWidthPx by remember { mutableFloatStateOf(1f) }

    Column(modifier = modifier.fillMaxSize()
        .pointerInput(startDateYMD, swipeThresholdPx) {
            detectHorizontalDragGestures(
                onHorizontalDrag = { change, amount ->
                    horizontalDrag += amount
                    change.consume()
                },
                onDragEnd = {
                    if (abs(horizontalDrag) >= swipeThresholdPx) {
                        onNavigateDays(if (horizontalDrag < 0f) 3 else -3)
                    }
                    horizontalDrag = 0f
                },
                onDragCancel = { horizontalDrag = 0f }
            )
        }) {
        // Header 3 ngày
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 48.dp, bottom = TraySpace.xs)
        ) {
            days.forEach { (ymd, label) ->
                val isToday = ymd == todayYMD
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .padding(horizontal = 2.dp)
                        .clip(MaterialTheme.shapes.small)
                        .background(
                            if (isToday) MaterialTheme.colorScheme.primaryContainer
                            else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f)
                        )
                        .padding(vertical = 6.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = label,
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = if (isToday) FontWeight.Bold else FontWeight.Medium,
                        color = if (isToday) MaterialTheme.colorScheme.onPrimaryContainer else MaterialTheme.colorScheme.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }

        // Lưới 24 giờ cho 3 ngày
        Box(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .verticalScroll(scrollState)
        ) {
            Row(modifier = Modifier.fillMaxWidth().height(hourHeight * 24)) {
                // Cột giờ bên trái
                Column(modifier = Modifier.width(48.dp).height(hourHeight * 24)) {
                    for (hour in 0..23) {
                        Box(
                            modifier = Modifier.height(hourHeight).fillMaxWidth(),
                            contentAlignment = Alignment.TopCenter
                        ) {
                            Text(
                                text = String.format(Locale.US, "%02d:00", hour),
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }

                // 3 cột ngày
                days.forEachIndexed { dayIndex, (ymd, _) ->
                    val occs = dayOccurrencesMap[ymd].orEmpty()
                    val layouts = remember(occs) { computeCollisionLayout(occs) }
                    var selectionAnchor by remember(ymd) { mutableIntStateOf(-1) }
                    var selectionStart by remember(ymd) { mutableIntStateOf(-1) }
                    var selectionEnd by remember(ymd) { mutableIntStateOf(-1) }
                    BoxWithConstraints(
                        modifier = Modifier
                            .weight(1f)
                            .height(hourHeight * 24)
                            .padding(horizontal = 2.dp)
                    ) {
                        val colWidth = maxWidth
                        columnWidthPx = with(LocalDensity.current) { colWidth.toPx().coerceAtLeast(1f) }

                        // Đường kẻ ngang mỗi giờ + tap để tạo mới
                        Column(modifier = Modifier.fillMaxSize()
                            .pointerInput(ymd, hourHeightPx) {
                                detectTapGestures { offset ->
                                    val mins = snapQuarterHour(offset.y / hourHeightPx * 60f)
                                    onCreateEventAtTime(ymd, mins / 60, mins % 60)
                                }
                            }
                            .pointerInput(ymd, hourHeightPx) {
                                detectDragGesturesAfterLongPress(
                                    onDragStart = { offset ->
                                        selectionAnchor = snapQuarterHour(offset.y / hourHeightPx * 60f)
                                        selectionStart = selectionAnchor
                                        selectionEnd = selectionAnchor + 15
                                        haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                    },
                                    onDrag = { change, _ ->
                                        if (selectionAnchor >= 0) {
                                            val current = snapQuarterHour(change.position.y / hourHeightPx * 60f)
                                            selectionStart = minOf(selectionAnchor, current)
                                            selectionEnd = (maxOf(selectionAnchor, current) + 15).coerceAtMost(1425)
                                            val viewportY = change.position.y - scrollState.value
                                            if (viewportY < edgePx) {
                                                scrollScope.launch { scrollState.scrollBy(-scrollStepPx) }
                                            } else if (viewportY > scrollState.viewportSize - edgePx) {
                                                scrollScope.launch { scrollState.scrollBy(scrollStepPx) }
                                            }
                                            change.consume()
                                        }
                                    },
                                    onDragEnd = {
                                        if (selectionStart >= 0 && selectionEnd > selectionStart) {
                                            onCreateEventRange(ymd, selectionStart, selectionEnd)
                                        }
                                        selectionAnchor = -1
                                        selectionStart = -1
                                        selectionEnd = -1
                                    },
                                    onDragCancel = {
                                        selectionAnchor = -1
                                        selectionStart = -1
                                        selectionEnd = -1
                                    }
                                )
                            }) {
                            for (hour in 0..23) {
                                Box(
                                    modifier = Modifier
                                        .height(hourHeight)
                                        .fillMaxWidth()
                                        .border(0.5.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.35f))
                                )
                            }
                        }

                        if (ymd == todayYMD) {
                            val nowOffsetDp = (nowMinutes / 60f) * hourHeight.value
                            Box(
                                modifier = Modifier
                                    .offset(y = nowOffsetDp.dp)
                                    .fillMaxWidth()
                                    .height(2.dp)
                                    .background(MaterialTheme.colorScheme.error)
                            )
                        }

                        if (selectionStart >= 0 && selectionEnd > selectionStart) {
                            CalendarSelectionPreview(selectionStart, selectionEnd, hourHeight,
                                modifier = Modifier.fillMaxWidth())
                        }

                        // Các sự kiện trong ngày (tránh va chạm + kéo thả đổi giờ & đổi ngày)
                        layouts.forEach { layout ->
                            val occ = layout.occurrence
                            val startMins = occ.startHour * 60 + occ.startMinute
                            val durationMins = ((occ.endHour * 60 + occ.endMinute) - startMins).coerceAtLeast(30)
                            val evColor = try {
                                Color(android.graphics.Color.parseColor(occ.event.color))
                            } catch (_: Exception) {
                                MaterialTheme.colorScheme.primary
                            }
                            val itemWidth = colWidth / layout.totalColumns.coerceAtLeast(1)
                            val itemOffsetX = itemWidth * layout.columnIndex
                            val baseXPx = with(LocalDensity.current) { itemOffsetX.roundToPx() }
                            val topDp = (startMins / 60f) * hourHeight.value
                            val baseYPx = with(LocalDensity.current) { topDp.dp.roundToPx() }

                            var dragOffsetY by remember(occ.event.id, ymd) { mutableFloatStateOf(0f) }
                            var dragOffsetX by remember(occ.event.id, ymd) { mutableFloatStateOf(0f) }
                            var isDragging by remember(occ.event.id, ymd) { mutableStateOf(false) }

                            val heightDp = (durationMins / 60f * hourHeight.value).coerceAtLeast(24f)

                            Surface(
                                modifier = Modifier
                                    .offset {
                                        IntOffset(
                                            x = baseXPx + dragOffsetX.roundToInt(),
                                            y = baseYPx + dragOffsetY.roundToInt()
                                        )
                                    }
                                    .width(itemWidth - 2.dp)
                                    .height(heightDp.dp)
                                    .border(
                                        if (isDragging) 2.dp else 1.dp,
                                        if (isDragging) MaterialTheme.colorScheme.primary else evColor.copy(alpha = 0.5f),
                                        MaterialTheme.shapes.small
                                    )
                                    .clickable { if (!isDragging) onOccurrenceClick(occ) }
                                    .pointerInput(occ.event.id, ymd, dayIndex, hourHeightPx, columnWidthPx) {
                                        detectDragGesturesAfterLongPress(
                                            onDragStart = {
                                                isDragging = true
                                                dragOffsetX = 0f
                                                dragOffsetY = 0f
                                                haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                            },
                                            onDrag = { change, dragAmount ->
                                                change.consume()
                                                dragOffsetX += dragAmount.x
                                                dragOffsetY += dragAmount.y
                                            },
                                            onDragEnd = {
                                                val rawTargetMin = startMins + (dragOffsetY / hourHeightPx * 60f)
                                                val newStart = snapQuarterHour(rawTargetMin).coerceIn(0, (1440 - durationMins).coerceAtLeast(0))
                                                val newEnd = (newStart + durationMins).coerceAtMost(1439)
                                                val dayShift = kotlin.math.round(dragOffsetX / columnWidthPx).toInt()
                                                val targetIdx = (dayIndex + dayShift).coerceIn(0, days.lastIndex)
                                                val targetDate = days[targetIdx].first
                                                isDragging = false
                                                dragOffsetX = 0f
                                                dragOffsetY = 0f
                                                if (targetDate != ymd || newStart != startMins) {
                                                    onOccurrenceDateTimeChanged(
                                                        occ, targetDate,
                                                        newStart / 60, newStart % 60,
                                                        newEnd / 60, newEnd % 60
                                                    )
                                                }
                                            },
                                            onDragCancel = {
                                                isDragging = false
                                                dragOffsetX = 0f
                                                dragOffsetY = 0f
                                            }
                                        )
                                    },
                                shape = MaterialTheme.shapes.small,
                                color = evColor.copy(alpha = if (isDragging) 0.30f else 0.16f)
                                    .compositeOver(MaterialTheme.colorScheme.surface),
                                tonalElevation = if (isDragging) 4.dp else 0.dp
                            ) {
                                Row(modifier = Modifier.fillMaxSize()) {
                                    Box(
                                        modifier = Modifier
                                            .width(3.dp)
                                            .fillMaxHeight()
                                            .background(evColor)
                                    )
                                    Column(modifier = Modifier.padding(horizontal = 4.dp, vertical = 2.dp)) {
                                        Text(
                                            text = occ.event.title,
                                            style = MaterialTheme.typography.labelSmall,
                                            fontWeight = FontWeight.SemiBold,
                                            color = MaterialTheme.colorScheme.onSurface,
                                            maxLines = 2,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}
