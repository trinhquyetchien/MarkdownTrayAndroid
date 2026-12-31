@file:OptIn(androidx.compose.foundation.layout.ExperimentalLayoutApi::class)

package com.trinhquyetchien.markdowntray.screens

import com.trinhquyetchien.markdowntray.R
import com.trinhquyetchien.markdowntray.data.ReminderRule
import com.trinhquyetchien.markdowntray.ui.components.TaskReminderSection

import android.app.AlarmManager
import android.app.TimePickerDialog
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.provider.Settings
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Alarm
import androidx.compose.material.icons.rounded.AlarmOff
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.Notifications
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FloatingActionButton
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
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.core.app.NotificationManagerCompat
import androidx.lifecycle.viewmodel.compose.viewModel
import com.trinhquyetchien.markdowntray.alarm.CalendarAlarmScheduler
import com.trinhquyetchien.markdowntray.data.CalendarEvent
import com.trinhquyetchien.markdowntray.data.CalendarUtils
import com.trinhquyetchien.markdowntray.data.ReminderType
import com.trinhquyetchien.markdowntray.data.StandaloneAlarm
import com.trinhquyetchien.markdowntray.data.StorageManager
import com.trinhquyetchien.markdowntray.ui.components.ReminderSettingsSection
import com.trinhquyetchien.markdowntray.ui.components.MultiReminderEditor
import com.trinhquyetchien.markdowntray.ui.components.TrayDialog
import com.trinhquyetchien.markdowntray.ui.components.TrayEmptyState
import com.trinhquyetchien.markdowntray.ui.components.TrayTopBar
import com.trinhquyetchien.markdowntray.ui.theme.TraySize
import com.trinhquyetchien.markdowntray.ui.theme.TraySpace
import com.trinhquyetchien.markdowntray.viewmodel.AppViewModelFactory
import com.trinhquyetchien.markdowntray.viewmodel.CalendarViewModel
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AlarmScreen(
    storageManager: StorageManager,
    modifier: Modifier = Modifier,
    onOpenDeadline: () -> Unit = {},
    syncSignal: Int = 0,
    viewModel: CalendarViewModel = viewModel(
        factory = AppViewModelFactory(LocalContext.current, storageManager)
    )
) {
    val context = LocalContext.current
    val uiState by viewModel.uiState.collectAsState()

    // Standalone Alarms state
    var standaloneAlarms by remember {
        mutableStateOf(storageManager.loadStandaloneAlarms())
    }
    var deadlineReminders by remember { mutableStateOf(storageManager.loadDeadlineReminders().filter { it.reminderEnabled }) }
    LaunchedEffect(syncSignal) {
        viewModel.loadEvents()
        standaloneAlarms = storageManager.loadStandaloneAlarms()
        deadlineReminders = storageManager.loadDeadlineReminders().filter { it.reminderEnabled }
    }
    val deadlineEligibility = remember(deadlineReminders) {
        deadlineReminders.associate { it.taskKey to
            CalendarAlarmScheduler.isSourceEligible(storageManager, "deadline:${it.taskKey}") }
    }
    val activeDeadlineCount = deadlineEligibility.values.count { it }

    var exactAlarmAllowed by remember {
        mutableStateOf(
            Build.VERSION.SDK_INT < Build.VERSION_CODES.S ||
                (context.getSystemService(Context.ALARM_SERVICE) as? AlarmManager)?.canScheduleExactAlarms() == true
        )
    }
    var notificationsEnabled by remember {
        mutableStateOf(NotificationManagerCompat.from(context).areNotificationsEnabled())
    }

    // Permission launcher for POST_NOTIFICATIONS (Android 13+)
    val notificationPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) notificationsEnabled = true
        if (!granted) {
            Toast.makeText(context, context.getString(R.string.text_can_cap_quyen_thong_bao_de_chuong_bao_thuc), Toast.LENGTH_LONG).show()
        }
    }
    val exactAlarmSettingsLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.StartActivityForResult()
    ) {
        exactAlarmAllowed = Build.VERSION.SDK_INT < Build.VERSION_CODES.S ||
            (context.getSystemService(Context.ALARM_SERVICE) as? AlarmManager)?.canScheduleExactAlarms() == true
    }

    // Check & request permissions on launch
    LaunchedEffect(Unit) {
        CalendarAlarmScheduler.createNotificationChannel(context)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            if (!notificationsEnabled) {
                notificationPermissionLauncher.launch(android.Manifest.permission.POST_NOTIFICATIONS)
            }
        }
    }

    // Helper to persist standalone alarms and reschedule
    fun updateStandaloneAlarmsList(newList: List<StandaloneAlarm>): Boolean {
        return if (storageManager.saveStandaloneAlarms(newList)) {
            standaloneAlarms = newList
            CalendarAlarmScheduler.scheduleUpcomingAlarms(context, storageManager)
            true
        } else {
            Toast.makeText(context, context.getString(R.string.text_khong_luu_duoc_bao_thuc), Toast.LENGTH_LONG).show()
            false
        }
    }

    var selectedDayOffset by remember { mutableIntStateOf(0) }
    val selectedDateCal = remember(selectedDayOffset) {
        Calendar.getInstance().apply { add(Calendar.DAY_OF_YEAR, selectedDayOffset) }
    }
    val selectedDateYmd = remember(selectedDateCal) {
        CalendarUtils.formatYMD(selectedDateCal.time)
    }
    val selectedDateLabel = remember(selectedDayOffset, selectedDateCal) {
        val dm = SimpleDateFormat("dd/MM", Locale.getDefault()).format(selectedDateCal.time)
        when (selectedDayOffset) {
            0 -> context.getString(R.string.alarm_today_date, dm)
            1 -> context.getString(R.string.alarm_tomorrow_date, dm)
            -1 -> context.getString(R.string.alarm_yesterday_date, dm)
            else -> {
                val dow = SimpleDateFormat("EEEE", Locale.forLanguageTag("vi-VN"))
                    .format(selectedDateCal.time)
                    .replaceFirstChar { it.uppercase() }
                context.getString(R.string.alarm_weekday_date, dow, dm)
            }
        }
    }

    // Calendar events for the selected day with alarms enabled
    val dayCalendarOccurrences = remember(uiState.events, selectedDateYmd) {
        CalendarUtils.getOccurrencesForDate(uiState.events, selectedDateYmd)
            .filter { it.event.alarmEnabled }
    }

    val totalAlarmCount = standaloneAlarms.size + dayCalendarOccurrences.size + deadlineReminders.size
    val activeAlarmCount = standaloneAlarms.count { it.isEnabled } + dayCalendarOccurrences.size + activeDeadlineCount

    var editingStandaloneAlarm by remember { mutableStateOf<StandaloneAlarm?>(null) }
    var showNewStandaloneAlarmDialog by remember { mutableStateOf(false) }
    var editingCalendarEvent by remember { mutableStateOf<CalendarEvent?>(null) }

    Scaffold(
        modifier = modifier.fillMaxSize(),
        topBar = {
            TrayTopBar(
                title = {
                    Column {
                        Text(text = stringResource(R.string.text_bao_thuc), style = MaterialTheme.typography.headlineMedium)
                        Text(
                            text = if (totalAlarmCount == 0) stringResource(R.string.text_san_sang_cho_lich_nhac_cua_ban)
                                else stringResource(R.string.alarm_managed_count, totalAlarmCount),
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                },
                actions = {
                    if (activeAlarmCount > 0) {
                        Surface(
                            shape = CircleShape,
                            color = MaterialTheme.colorScheme.primaryContainer,
                            modifier = Modifier.padding(end = TraySpace.md)
                        ) {
                            Text(
                                text = "$activeAlarmCount",
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                            )
                        }
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.background
                )
            )
        },
        floatingActionButton = {
            FloatingActionButton(
                onClick = { showNewStandaloneAlarmDialog = true },
                shape = CircleShape,
                containerColor = MaterialTheme.colorScheme.primary,
                contentColor = MaterialTheme.colorScheme.onPrimary
            ) {
                Icon(Icons.Rounded.Add, contentDescription = stringResource(R.string.text_them_bao_thuc_moi))
            }
        }
    ) { innerPadding ->
        LazyColumn(
            modifier = Modifier.fillMaxSize().padding(innerPadding),
            contentPadding = PaddingValues(start = TraySpace.lg, end = TraySpace.lg, top = TraySpace.sm, bottom = TraySize.listBottom),
            verticalArrangement = Arrangement.spacedBy(TraySpace.md)
        ) {
            item {
                AlarmSummaryCard(activeAlarmCount, standaloneAlarms.count { it.isEnabled }, dayCalendarOccurrences.size, activeDeadlineCount)
            }
            if (!exactAlarmAllowed || !notificationsEnabled) {
                item { AlarmPermissionCard(
                    exactAlarmAllowed = exactAlarmAllowed,
                    notificationsEnabled = notificationsEnabled,
                    onOpenExactAlarmSettings = {
                        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                            val intent = Intent(Settings.ACTION_REQUEST_SCHEDULE_EXACT_ALARM).apply {
                                data = Uri.parse("package:${context.packageName}")
                            }
                            exactAlarmSettingsLauncher.launch(intent)
                        }
                    },
                    onRequestNotifications = {
                        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                            notificationPermissionLauncher.launch(android.Manifest.permission.POST_NOTIFICATIONS)
                        }
                    },
                    modifier = Modifier
                ) }
            }

            // 1. Mục Báo thức cố định (luôn hiển thị)
            item {
                Text(
                    text = stringResource(R.string.text_bao_thuc_co_dinh),
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.padding(top = TraySpace.xs, bottom = 2.dp)
                )
            }

            if (standaloneAlarms.isEmpty()) {
                item {
                    TrayEmptyState(
                        Icons.Rounded.AlarmOff,
                        stringResource(R.string.text_chua_co_bao_thuc_co_dinh),
                        stringResource(R.string.text_nhan_de_them_bao_thuc_co_dinh),
                        action = { OutlinedButton(onClick = { showNewStandaloneAlarmDialog = true }) { Text(stringResource(R.string.text_them_bao_thuc)) } }
                    )
                }
            } else {
                items(standaloneAlarms, key = { "standalone_${it.id}" }) { alarm ->
                    StandaloneAlarmItemCard(
                        alarm = alarm,
                        onToggleAlarm = { isChecked ->
                            val updated = standaloneAlarms.map {
                                if (it.id == alarm.id) it.copy(isEnabled = isChecked) else it
                            }
                            if (updateStandaloneAlarmsList(updated)) {
                                val msg = if (isChecked) context.getString(R.string.text_da_bat_bao_thuc)
                                    else context.getString(R.string.text_da_tat_bao_thuc)
                                Toast.makeText(context, msg, Toast.LENGTH_SHORT).show()
                            }
                        },
                        onClick = { editingStandaloneAlarm = alarm }
                    )
                }
            }

            // 2. Mục Báo thức từ Lịch công việc (hiển thị theo ngày với nút chuyển qua lại)
            item {
                Spacer(modifier = Modifier.height(6.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = stringResource(R.string.text_bao_thuc_tu_lich_cong_viec),
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.primary
                    )
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        IconButton(
                            onClick = { selectedDayOffset -= 1 },
                            modifier = Modifier.size(32.dp)
                        ) {
                            Icon(
                                Icons.AutoMirrored.Rounded.ArrowBack,
                                contentDescription = stringResource(R.string.text_ngay_truoc),
                                modifier = Modifier.size(18.dp),
                                tint = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Surface(
                            shape = RoundedCornerShape(TraySpace.sm),
                            color = MaterialTheme.colorScheme.surfaceContainerLow,
                            modifier = Modifier.clickable { selectedDayOffset = 0 }
                        ) {
                            Text(
                                text = selectedDateLabel,
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.SemiBold,
                                color = MaterialTheme.colorScheme.onSurface,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                            )
                        }
                        IconButton(
                            onClick = { selectedDayOffset += 1 },
                            modifier = Modifier.size(32.dp)
                        ) {
                            Icon(
                                Icons.AutoMirrored.Rounded.ArrowForward,
                                contentDescription = stringResource(R.string.text_ngay_sau),
                                modifier = Modifier.size(18.dp),
                                tint = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }

            if (dayCalendarOccurrences.isEmpty()) {
                item {
                    Surface(
                        shape = MaterialTheme.shapes.medium,
                        color = MaterialTheme.colorScheme.surfaceContainerLow,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = stringResource(R.string.text_khong_co_bao_thuc_lich_nao_trong_ngay_nay),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(horizontal = TraySpace.lg, vertical = 14.dp)
                        )
                    }
                }
            } else {
                items(
                    dayCalendarOccurrences,
                    key = { "calendar_${it.event.id}_${it.occurrenceDate}_${it.startHour}_${it.startMinute}" }
                ) { occ ->
                    CalendarAlarmItemCard(
                        event = occ.event,
                        onToggleAlarm = { isEnabled ->
                            val updated = occ.event.copy(alarmEnabled = isEnabled)
                            val success = viewModel.updateEvent(updated)
                            if (success) {
                                val msg = if (isEnabled) context.getString(R.string.text_da_bat_bao_thuc_lich)
                                    else context.getString(R.string.text_da_tat_bao_thuc_lich)
                                Toast.makeText(context, msg, Toast.LENGTH_SHORT).show()
                                CalendarAlarmScheduler.scheduleUpcomingAlarms(context, storageManager)
                            }
                        },
                        onClick = { editingCalendarEvent = occ.event }
                    )
                }
            }

            item {
                Spacer(modifier = Modifier.height(6.dp))
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically) {
                    Text(stringResource(R.string.text_nhac_deadline), style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary)
                    TextButton(onClick = onOpenDeadline) { Text(stringResource(R.string.text_mo_deadline)) }
                }
            }
            if (deadlineReminders.isEmpty()) {
                item {
                    Surface(shape = MaterialTheme.shapes.medium,
                        color = MaterialTheme.colorScheme.surfaceContainerLow) {
                        Text(stringResource(R.string.text_chua_co_nhac_deadline_dang_bat), style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.fillMaxWidth().padding(TraySpace.lg))
                    }
                }
            } else {
                items(deadlineReminders, key = { "deadline_${it.taskKey}" }) { config ->
                    Surface(
                        shape = MaterialTheme.shapes.medium,
                        color = MaterialTheme.colorScheme.surfaceContainerLow,
                        modifier = Modifier.fillMaxWidth().clickable(onClick = onOpenDeadline)
                    ) {
                        Column(Modifier.padding(TraySpace.lg), verticalArrangement = Arrangement.spacedBy(TraySpace.xs)) {
                            Text(config.taskKey, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
                            val typeLabel = config.activeReminders().joinToString(" + ") {
                                context.getString(if (it.type == ReminderType.ALARM) R.string.text_bao_thuc else R.string.text_thong_bao)
                            }
                            val intervalLabel = if (config.reminderIntervalMinutes > 0)
                                stringResource(R.string.alarm_interval_every, config.reminderIntervalMinutes) else ""
                            val sourceActive = deadlineEligibility[config.taskKey] == true
                            Text(stringResource(R.string.alarm_repeat_summary,
                                typeLabel,
                                "${config.executionDate} ${String.format(Locale.US, "%02d:%02d", config.executionHour, config.executionMinute)}$intervalLabel",
                                if (sourceActive) "" else stringResource(R.string.alarm_inactive_suffix),
                                ""),
                                style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                    }
                }
            }
        }
    }

    // Modal Edit Standalone Alarm
    if (editingStandaloneAlarm != null) {
        val al = editingStandaloneAlarm!!
        StandaloneAlarmDialog(
            existingAlarm = al,
            onDismiss = { editingStandaloneAlarm = null },
            onSave = { updated ->
                val updatedList = standaloneAlarms.map { if (it.id == updated.id) updated else it }
                if (updateStandaloneAlarmsList(updatedList)) {
                    Toast.makeText(context, context.getString(R.string.text_da_cap_nhat_bao_thuc), Toast.LENGTH_SHORT).show()
                    editingStandaloneAlarm = null
                }
            },
            onDelete = {
                val updatedList = standaloneAlarms.filter { it.id != al.id }
                if (updateStandaloneAlarmsList(updatedList)) {
                    Toast.makeText(context, context.getString(R.string.text_da_xoa_bao_thuc), Toast.LENGTH_SHORT).show()
                    editingStandaloneAlarm = null
                }
            }
        )
    }

    // Modal Create New Standalone Alarm
    if (showNewStandaloneAlarmDialog) {
        StandaloneAlarmDialog(
            existingAlarm = null,
            onDismiss = { showNewStandaloneAlarmDialog = false },
            onSave = { newAlarm ->
                val updatedList = standaloneAlarms + newAlarm
                if (updateStandaloneAlarmsList(updatedList)) {
                    Toast.makeText(context, context.getString(R.string.text_da_tao_bao_thuc_moi), Toast.LENGTH_SHORT).show()
                    showNewStandaloneAlarmDialog = false
                }
            },
            onDelete = null
        )
    }

    // Modal Edit Calendar Event
    if (editingCalendarEvent != null) {
        val ev = editingCalendarEvent!!
        CalendarAlarmDetailDialog(
            event = ev,
            onDismiss = { editingCalendarEvent = null },
            onSave = { updated ->
                viewModel.updateEvent(updated)
                CalendarAlarmScheduler.scheduleUpcomingAlarms(context, storageManager)
                Toast.makeText(context, context.getString(R.string.text_da_cap_nhat_cong_viec), Toast.LENGTH_SHORT).show()
                editingCalendarEvent = null
            },
            onDelete = {
                viewModel.deleteEvent(ev.id)
                CalendarAlarmScheduler.scheduleUpcomingAlarms(context, storageManager)
                Toast.makeText(context, context.getString(R.string.text_da_xoa_cong_viec), Toast.LENGTH_SHORT).show()
                editingCalendarEvent = null
            }
        )
    }
}

// -------------------------------------------------------------
// Component: Card Báo thức Độc Lập (Standalone Alarm)
// -------------------------------------------------------------
@Composable
private fun AlarmSummaryCard(
    activeAlarmCount: Int,
    standaloneCount: Int,
    calendarCount: Int,
    deadlineCount: Int,
    modifier: Modifier = Modifier
) {
    Column(modifier.fillMaxWidth().padding(vertical = TraySpace.sm), verticalArrangement = Arrangement.spacedBy(TraySpace.xs)) {
        Text(if (activeAlarmCount == 0) stringResource(R.string.text_san_sang_cho_ngay_moi)
            else stringResource(R.string.alarm_active_count, activeAlarmCount),
            style = MaterialTheme.typography.titleMedium)
        Text(stringResource(R.string.alarm_category_counts, standaloneCount, calendarCount, deadlineCount), style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}

@Composable
private fun AlarmPermissionCard(
    exactAlarmAllowed: Boolean,
    notificationsEnabled: Boolean,
    onOpenExactAlarmSettings: () -> Unit,
    onRequestNotifications: () -> Unit,
    modifier: Modifier = Modifier
) {
    val missingExactAlarm = !exactAlarmAllowed
    Surface(
        modifier = modifier
            .fillMaxWidth()
            .padding(bottom = TraySpace.xs),
        shape = MaterialTheme.shapes.medium,
        color = MaterialTheme.colorScheme.tertiaryContainer.copy(alpha = 0.78f),
        border = androidx.compose.foundation.BorderStroke(
            1.dp,
            MaterialTheme.colorScheme.tertiary.copy(alpha = 0.25f)
        )
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    imageVector = Icons.Rounded.Info,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onTertiaryContainer,
                    modifier = Modifier.size(20.dp)
                )
                Spacer(modifier = Modifier.width(TraySpace.sm))
                Text(
                    text = stringResource(R.string.text_can_hoan_tat_quyen_bao_thuc),
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.onTertiaryContainer
                )
            }
            Spacer(modifier = Modifier.height(5.dp))
            Text(
                text = stringResource(R.string.text_bat_cac_quyen_duoi_day_de_chuong_van_keu_k),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onTertiaryContainer.copy(alpha = 0.82f)
            )
            Spacer(modifier = Modifier.height(10.dp))
            FlowRow(horizontalArrangement = Arrangement.spacedBy(TraySpace.sm)) {
                if (missingExactAlarm) {
                    OutlinedButton(onClick = onOpenExactAlarmSettings) {
                        Icon(Icons.Rounded.Alarm, contentDescription = null, modifier = Modifier.size(TraySpace.lg))
                        Spacer(modifier = Modifier.width(5.dp))
                        Text(stringResource(R.string.text_cho_phep_bao_dung_gio))
                    }
                }
                if (!notificationsEnabled && Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                    OutlinedButton(onClick = onRequestNotifications) {
                        Icon(Icons.Rounded.Notifications, contentDescription = null, modifier = Modifier.size(TraySpace.lg))
                        Spacer(modifier = Modifier.width(5.dp))
                        Text(stringResource(R.string.text_bat_thong_bao))
                    }
                }
            }
        }
    }
}

@Composable
private fun StandaloneAlarmItemCard(
    alarm: StandaloneAlarm,
    onToggleAlarm: (Boolean) -> Unit,
    onClick: () -> Unit
) {
    val context = LocalContext.current
    val timeFormatted = String.format(Locale.getDefault(), "%02d:%02d", alarm.hour, alarm.minute)

    // Chuỗi hiển thị các ngày lặp lại
    val repeatDisplay = remember(alarm.repeatDays) {
        if (alarm.repeatDays.isEmpty()) {
            context.getString(R.string.text_mot_lan)
        } else if (alarm.repeatDays.size == 7) {
            context.getString(R.string.text_moi_ngay)
        } else if (alarm.repeatDays.containsAll(listOf(1, 2, 3, 4, 5)) && alarm.repeatDays.size == 5) {
            context.getString(R.string.text_thu_hai_thu_sau)
        } else {
            val dayNames = mapOf(
                1 to "T2", 2 to "T3", 3 to "T4", 4 to "T5", 5 to "T6", 6 to "T7", 0 to "CN"
            )
            // Sắp xếp T2..CN
            val sorted = alarm.repeatDays.sortedWith(compareBy { if (it == 0) 7 else it })
            sorted.mapNotNull { dayNames[it] }.joinToString(", ")
        }
    }

    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .clip(MaterialTheme.shapes.medium)
            .clickable { onClick() },
        shape = MaterialTheme.shapes.medium,
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        border = androidx.compose.foundation.BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.35f))
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = TraySpace.lg, vertical = 14.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                // Giờ và phút
                Text(
                    text = timeFormatted,
                    style = MaterialTheme.typography.displayLarge,
                    color = if (alarm.isEnabled) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.onSurfaceVariant
                )

                Spacer(modifier = Modifier.height(2.dp))

                // Nhãn và ngày lặp
                Column(verticalArrangement = Arrangement.spacedBy(TraySpace.xs)) {
                    if (alarm.title.isNotBlank()) {
                        Text(
                            text = alarm.title,
                            style = MaterialTheme.typography.bodyMedium,
                            fontWeight = FontWeight.SemiBold,
                            color = MaterialTheme.colorScheme.onSurface,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }

                    if (alarm.note.isNotBlank()) {
                        Text(
                            text = alarm.note,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis
                        )
                    }

                    val typeLabel = if (alarm.reminderType == ReminderType.NOTIFICATION) stringResource(R.string.text_thong_bao) else stringResource(R.string.text_bao_thuc)
                    val leadLabel = if (alarm.leadMinutes > 0) stringResource(R.string.alarm_lead_label, alarm.leadMinutes) else ""
                    val freqLabel = when {
                        alarm.untilDue && alarm.leadMinutes > 0 && alarm.reminderIntervalMinutes > 0 ->
                            stringResource(R.string.alarm_due_repeat_label, alarm.reminderIntervalMinutes)
                        alarm.reminderIntervalMinutes > 0 && alarm.reminderCount > 1 ->
                            stringResource(R.string.alarm_repeat_count_label, alarm.reminderCount, alarm.reminderIntervalMinutes)
                        else -> ""
                    }
                    Text(
                        text = stringResource(R.string.alarm_repeat_summary, repeatDisplay, typeLabel, leadLabel, freqLabel),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            Spacer(modifier = Modifier.width(TraySpace.sm))

            Switch(
                modifier = Modifier.semantics { contentDescription = context.getString(R.string.alarm_time_content_description, timeFormatted) },
                checked = alarm.isEnabled,
                onCheckedChange = onToggleAlarm,
                colors = SwitchDefaults.colors(
                    checkedThumbColor = MaterialTheme.colorScheme.onPrimary,
                    checkedTrackColor = MaterialTheme.colorScheme.primary
                )
            )
        }
    }
}

// -------------------------------------------------------------
// Component: Card Báo thức từ Task trong Lịch (Calendar Event Alarm)
// -------------------------------------------------------------
@Composable
private fun CalendarAlarmItemCard(
    event: CalendarEvent,
    onToggleAlarm: (Boolean) -> Unit,
    onClick: () -> Unit
) {
    val context = LocalContext.current
    val evColor = try {
        Color(android.graphics.Color.parseColor(event.color))
    } catch (e: Exception) {
        MaterialTheme.colorScheme.primary
    }

    val dateDisplay = remember(event.start) {
        if (event.start.length >= 10) {
            val ymd = event.start.substring(0, 10)
            try {
                val parsed = SimpleDateFormat("yyyy-MM-dd", Locale.getDefault()).parse(ymd)
                if (parsed != null) {
                    SimpleDateFormat("EEEE, dd/MM", Locale.forLanguageTag("vi-VN")).format(parsed).replaceFirstChar { it.uppercase() }
                } else ymd
            } catch (e: Exception) {
                ymd
            }
        } else context.getString(R.string.text_chua_ro)
    }

    val timeDisplay = remember(event.start, event.end) {
        val s = if (event.start.length >= 16) event.start.substring(11, 16) else "09:00"
        val e = if (event.end.length >= 16) event.end.substring(11, 16) else "10:00"
        "$s - $e"
    }

    val leadText = when (event.alarmLeadMinutes) {
        0 -> stringResource(R.string.text_dung_gio)
        5 -> stringResource(R.string.text_truoc_5_phut)
        15 -> stringResource(R.string.text_truoc_15_phut)
        30 -> stringResource(R.string.text_truoc_30_phut)
        60 -> stringResource(R.string.text_truoc_1_gio)
        else -> stringResource(R.string.alarm_lead_minutes, event.alarmLeadMinutes)
    }

    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .clip(MaterialTheme.shapes.medium)
            .clickable { onClick() },
        shape = MaterialTheme.shapes.medium,
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        border = androidx.compose.foundation.BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.35f))
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            // Thanh màu bên trái
            Box(
                modifier = Modifier
                    .width(TraySpace.xs)
                    .height(TraySize.touch)
                    .clip(RoundedCornerShape(2.dp))
                    .background(evColor)
            )

            Spacer(modifier = Modifier.width(TraySpace.md))

            Column(modifier = Modifier.weight(1f)) {
                // Nhãn [Lịch] + Tiêu đề task
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Surface(
                        shape = RoundedCornerShape(6.dp),
                        color = MaterialTheme.colorScheme.primaryContainer
                    ) {
                        Text(
                            text = stringResource(R.string.text_lich),
                            style = MaterialTheme.typography.labelSmall.copy(fontSize = 11.sp, fontWeight = FontWeight.Bold),
                            color = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                        )
                    }
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = event.title,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                Spacer(modifier = Modifier.height(TraySpace.xs))

                // Ngày và Giờ
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        imageVector = Icons.Rounded.Schedule,
                        contentDescription = null,
                        modifier = Modifier.size(14.dp),
                        tint = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Spacer(modifier = Modifier.width(TraySpace.xs))
                    Text(
                        text = stringResource(R.string.alarm_event_time_date, timeDisplay, dateDisplay),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }

                Spacer(modifier = Modifier.height(TraySpace.xs))

                // Thời gian nhắc trước
                Row(verticalAlignment = Alignment.CenterVertically) {
                    val typeLabel = event.activeReminders().joinToString(" + ") {
                        context.getString(if (it.type == ReminderType.NOTIFICATION) R.string.text_thong_bao else R.string.text_bao_thuc)
                    }
                    Surface(
                        shape = RoundedCornerShape(6.dp),
                        color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.7f)
                    ) {
                        Text(
                            text = stringResource(R.string.alarm_type_and_lead, typeLabel, leadText),
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.secondary,
                            fontWeight = FontWeight.SemiBold,
                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                        )
                    }

                    if (event.repeatDays.isNotEmpty()) {
                        Spacer(modifier = Modifier.width(6.dp))
                        Surface(
                            shape = RoundedCornerShape(6.dp),
                            color = MaterialTheme.colorScheme.surfaceVariant
                        ) {
                            Text(
                                text = stringResource(R.string.text_lap_tuan),
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                            )
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.width(TraySpace.sm))

            Switch(
                modifier = Modifier.semantics { contentDescription = context.getString(R.string.event_content_description, event.title) },
                checked = event.alarmEnabled,
                onCheckedChange = onToggleAlarm,
                colors = SwitchDefaults.colors(
                    checkedThumbColor = MaterialTheme.colorScheme.onPrimary,
                    checkedTrackColor = MaterialTheme.colorScheme.primary
                )
            )
        }
    }
}

// -------------------------------------------------------------
// Dialog: Thêm / Sửa Báo Thức Độc Lập (Standalone Alarm)
// -------------------------------------------------------------
@Composable
private fun StandaloneAlarmDialog(
    existingAlarm: StandaloneAlarm?,
    onDismiss: () -> Unit,
    onSave: (StandaloneAlarm) -> Unit,
    onDelete: (() -> Unit)?
) {
    val context = LocalContext.current
    var title by remember { mutableStateOf(existingAlarm?.title ?: "") }
    var note by remember { mutableStateOf(existingAlarm?.note ?: "") }
    var hour by remember { mutableIntStateOf(existingAlarm?.hour ?: 7) }
    var minute by remember { mutableIntStateOf(existingAlarm?.minute ?: 0) }
    val repeatDays = remember {
        mutableStateListOf<Int>().apply {
            if (existingAlarm != null) addAll(existingAlarm.repeatDays)
        }
    }
    var reminderType by remember { mutableStateOf(existingAlarm?.reminderType ?: ReminderType.ALARM) }
    var leadMinutes by remember { mutableIntStateOf(existingAlarm?.leadMinutes ?: 0) }
    var reminderIntervalMinutes by remember { mutableIntStateOf(existingAlarm?.reminderIntervalMinutes ?: 0) }

    val daysOfWeek = listOf(
        Pair(1, "T2"),
        Pair(2, "T3"),
        Pair(3, "T4"),
        Pair(4, "T5"),
        Pair(5, "T6"),
        Pair(6, "T7"),
        Pair(0, "CN")
    )

    TrayDialog(onDismiss = onDismiss) {
        // Header
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = if (existingAlarm == null) stringResource(R.string.text_them_bao_thuc_moi) else stringResource(R.string.text_chinh_sua_bao_thuc),
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold,
                modifier = Modifier.weight(1f)
            )
            IconButton(onClick = onDismiss, modifier = Modifier.size(TraySize.touch)) {
                Icon(Icons.Rounded.Close, contentDescription = stringResource(R.string.text_dong), tint = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }

        Spacer(modifier = Modifier.height(TraySpace.lg))

        // Time display & TimePicker trigger
        Surface(
            shape = MaterialTheme.shapes.medium,
            color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.4f),
            modifier = Modifier
                .fillMaxWidth()
                .clip(MaterialTheme.shapes.medium)
                .clickable {
                    TimePickerDialog(context, { _, h, m ->
                        hour = h
                        minute = m
                    }, hour, minute, true).show()
                }
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 18.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Text(
                    text = String.format(Locale.getDefault(), "%02d:%02d", hour, minute),
                    style = MaterialTheme.typography.displayMedium,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.primary
                )
                Spacer(modifier = Modifier.height(TraySpace.xs))
                Text(
                    text = stringResource(R.string.text_cham_de_doi_gio),
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }

        Spacer(modifier = Modifier.height(TraySpace.lg))

        // Title Input
        OutlinedTextField(
            value = title,
            onValueChange = { title = it },
            label = { Text(stringResource(R.string.text_ten_bao_thuc)) },
            placeholder = { Text(stringResource(R.string.text_vi_du_day_tap_the_duc_uong_thuoc)) },
            modifier = Modifier.fillMaxWidth(),
            singleLine = true,
            shape = MaterialTheme.shapes.small
        )

        Spacer(modifier = Modifier.height(TraySpace.md))

        // Note Input
        OutlinedTextField(
            value = note,
            onValueChange = { note = it },
            label = { Text(stringResource(R.string.text_ghi_chu_tuy_chon)) },
            placeholder = { Text(stringResource(R.string.text_noi_dung_chi_tiet_hien_thi_khi_nhac)) },
            modifier = Modifier.fillMaxWidth(),
            minLines = 2,
            maxLines = 4,
            shape = MaterialTheme.shapes.small
        )

        Spacer(modifier = Modifier.height(TraySpace.lg))

        // Repeat Days Chips
        Text(
            text = stringResource(R.string.text_lap_lai_cac_ngay),
            style = MaterialTheme.typography.labelMedium,
            fontWeight = FontWeight.SemiBold,
            color = MaterialTheme.colorScheme.onSurface
        )
        Spacer(modifier = Modifier.height(TraySpace.sm))

        FlowRow(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(TraySpace.xs),
            verticalArrangement = Arrangement.spacedBy(TraySpace.xs)
        ) {
            daysOfWeek.forEach { (dayInt, label) ->
                val isSelected = repeatDays.contains(dayInt)
                Surface(
                    shape = CircleShape,
                    color = if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.6f),
                    modifier = Modifier
                        .size(TraySize.touch)
                        .clip(CircleShape)
                        .toggleable(value = isSelected, role = Role.Checkbox) { checked ->
                            if (checked) repeatDays.add(dayInt) else repeatDays.remove(dayInt)
                        }
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Text(
                            text = label,
                            style = MaterialTheme.typography.bodySmall,
                            fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                            color = if (isSelected) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(TraySpace.lg))

        ReminderSettingsSection(
            reminderType = reminderType,
            onReminderTypeChange = { reminderType = it },
            leadMinutes = leadMinutes,
            onLeadMinutesChange = { leadMinutes = it },
            intervalMinutes = reminderIntervalMinutes,
            onIntervalChange = { reminderIntervalMinutes = it }
        )

        Spacer(modifier = Modifier.height(TraySpace.xl))

        // Action buttons
        FlowRow(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(TraySpace.sm, Alignment.End),
            verticalArrangement = Arrangement.spacedBy(TraySpace.sm)
        ) {
            if (onDelete != null) {
                IconButton(onClick = onDelete) {
                    Icon(Icons.Rounded.Delete, contentDescription = stringResource(R.string.text_xoa), tint = MaterialTheme.colorScheme.error)
                }
            }

            TextButton(onClick = onDismiss) {
                Text(stringResource(R.string.text_huy))
            }

            Spacer(modifier = Modifier.width(TraySpace.sm))

            Button(
                onClick = {
                    val alarm = StandaloneAlarm(
                        id = existingAlarm?.id ?: java.util.UUID.randomUUID().toString(),
                        title = title.trim(),
                        note = note.trim(),
                        hour = hour,
                        minute = minute,
                        repeatDays = repeatDays.toList(),
                        isEnabled = existingAlarm?.isEnabled ?: true,
                        reminderType = reminderType,
                        leadMinutes = leadMinutes,
                        reminderIntervalMinutes = reminderIntervalMinutes,
                        reminderCount = if (reminderIntervalMinutes > 0 && leadMinutes > 0)
                            leadMinutes / reminderIntervalMinutes + 1 else 1,
                        untilDue = leadMinutes > 0 && reminderIntervalMinutes > 0
                    )
                    onSave(alarm)
                },
                shape = MaterialTheme.shapes.small
            ) {
                Text(stringResource(R.string.text_luu_bao_thuc), fontWeight = FontWeight.Bold)
            }
        }
    }
}

// -------------------------------------------------------------
// Dialog: Chi tiết & Bật tắt Báo thức của sự kiện Lịch
// -------------------------------------------------------------
@Composable
private fun CalendarAlarmDetailDialog(
    event: CalendarEvent,
    onDismiss: () -> Unit,
    onSave: (CalendarEvent) -> Unit,
    onDelete: () -> Unit
) {
    var reminderMode by remember { mutableStateOf(event.resolvedReminderMode()) }
    var alarmLeadMinutes by remember { mutableIntStateOf(event.alarmLeadMinutes.coerceIn(0, 60)) }
    var notificationCount by remember { mutableIntStateOf(event.notificationCount.coerceIn(1, 20)) }

    val alarmLeadOptions = listOf(
        Pair(0, stringResource(R.string.text_dung_gio)),
        Pair(5, stringResource(R.string.text_truoc_5p)),
        Pair(15, stringResource(R.string.text_truoc_15p)),
        Pair(30, stringResource(R.string.text_truoc_30p)),
        Pair(60, stringResource(R.string.text_truoc_1h))
    )

    TrayDialog(onDismiss = onDismiss) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = stringResource(R.string.text_bao_thuc_lich_cong_viec),
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold,
                modifier = Modifier.weight(1f)
            )
            IconButton(onClick = onDismiss, modifier = Modifier.size(TraySize.touch)) {
                Icon(Icons.Rounded.Close, contentDescription = stringResource(R.string.text_dong), tint = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }

        Spacer(modifier = Modifier.height(14.dp))

        Text(
            text = event.title,
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.SemiBold,
            color = MaterialTheme.colorScheme.onSurface
        )

        if (event.note.isNotBlank()) {
            Spacer(modifier = Modifier.height(TraySpace.xs))
            Text(
                text = event.note,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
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

        Spacer(modifier = Modifier.height(TraySpace.xl))

        FlowRow(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(TraySpace.sm, Alignment.End),
            verticalArrangement = Arrangement.spacedBy(TraySpace.sm)
        ) {
            IconButton(onClick = onDelete) {
                Icon(Icons.Rounded.Delete, contentDescription = stringResource(R.string.text_xoa_cong_viec), tint = MaterialTheme.colorScheme.error)
            }

            TextButton(onClick = onDismiss) {
                Text(stringResource(R.string.text_dong))
            }

            Spacer(modifier = Modifier.width(TraySpace.sm))

            Button(
                onClick = {
                    val isAlarm = reminderMode == "ALARM"
                    val isNotif = reminderMode == "NOTIFICATION"
                    val clampedLead = alarmLeadMinutes.coerceIn(0, 60)
                    val clampedCount = notificationCount.coerceIn(1, 20)
                    val updated = event.copy(
                        alarmEnabled = isAlarm,
                        alarmLeadMinutes = if (isAlarm) clampedLead else 0,
                        reminderType = if (isNotif) ReminderType.NOTIFICATION else ReminderType.ALARM,
                        reminders = when (reminderMode) {
                            "ALARM" -> listOf(ReminderRule(ReminderType.ALARM, clampedLead))
                            "NOTIFICATION" -> listOf(ReminderRule(ReminderType.NOTIFICATION, 0))
                            else -> emptyList()
                        },
                        notificationEnabled = isNotif,
                        notificationCount = if (isNotif) clampedCount else 1
                    )
                    onSave(updated)
                },
                shape = MaterialTheme.shapes.small
            ) {
                Text(stringResource(R.string.text_luu), fontWeight = FontWeight.Bold)
            }
        }
    }
}
