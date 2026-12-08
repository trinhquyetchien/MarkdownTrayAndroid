@file:OptIn(androidx.compose.foundation.layout.ExperimentalLayoutApi::class)

package com.trinhquyetchien.markdowntray.screens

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
    val deadlineReminders = remember { storageManager.loadDeadlineReminders().filter { it.reminderEnabled } }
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
            Toast.makeText(context, "Cần cấp quyền thông báo để chuông báo thức hoạt động", Toast.LENGTH_LONG).show()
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
            Toast.makeText(context, "Không lưu được báo thức", Toast.LENGTH_LONG).show()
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
            0 -> "Hôm nay · $dm"
            1 -> "Ngày mai · $dm"
            -1 -> "Hôm qua · $dm"
            else -> {
                val dow = SimpleDateFormat("EEEE", Locale.forLanguageTag("vi-VN"))
                    .format(selectedDateCal.time)
                    .replaceFirstChar { it.uppercase() }
                "$dow · $dm"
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
                        Text(text = "Báo thức", style = MaterialTheme.typography.headlineMedium)
                        Text(
                            text = if (totalAlarmCount == 0) "Sẵn sàng cho lịch nhắc của bạn" else "$totalAlarmCount lịch nhắc đang được quản lý",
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
                Icon(Icons.Rounded.Add, contentDescription = "Thêm báo thức mới")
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
                    text = "Báo thức cố định",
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
                        "Chưa có báo thức cố định",
                        "Nhấn + để thêm báo thức cố định.",
                        action = { OutlinedButton(onClick = { showNewStandaloneAlarmDialog = true }) { Text("Thêm báo thức") } }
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
                                val msg = if (isChecked) "Đã bật báo thức" else "Đã tắt báo thức"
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
                        text = "Báo thức từ Lịch công việc",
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
                                contentDescription = "Ngày trước",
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
                                contentDescription = "Ngày sau",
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
                            text = "Không có báo thức lịch nào trong ngày này.",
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
                                val msg = if (isEnabled) "Đã bật báo thức lịch" else "Đã tắt báo thức lịch"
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
                    Text("Nhắc deadline", style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary)
                    TextButton(onClick = onOpenDeadline) { Text("Mở Deadline") }
                }
            }
            if (deadlineReminders.isEmpty()) {
                item {
                    Surface(shape = MaterialTheme.shapes.medium,
                        color = MaterialTheme.colorScheme.surfaceContainerLow) {
                        Text("Chưa có nhắc deadline đang bật.", style = MaterialTheme.typography.bodySmall,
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
                            val typeLabel = if (config.reminderType == ReminderType.ALARM) "Báo thức" else "Thông báo"
                            val intervalLabel = if (config.reminderIntervalMinutes > 0) " · mỗi ${config.reminderIntervalMinutes} phút" else ""
                            val sourceActive = deadlineEligibility[config.taskKey] == true
                            Text("$typeLabel · ${config.executionDate} ${String.format(Locale.US, "%02d:%02d", config.executionHour, config.executionMinute)}$intervalLabel${if (sourceActive) "" else " · không hoạt động"}",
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
                    Toast.makeText(context, "Đã cập nhật báo thức", Toast.LENGTH_SHORT).show()
                    editingStandaloneAlarm = null
                }
            },
            onDelete = {
                val updatedList = standaloneAlarms.filter { it.id != al.id }
                if (updateStandaloneAlarmsList(updatedList)) {
                    Toast.makeText(context, "Đã xóa báo thức", Toast.LENGTH_SHORT).show()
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
                    Toast.makeText(context, "Đã tạo báo thức mới", Toast.LENGTH_SHORT).show()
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
                Toast.makeText(context, "Đã cập nhật công việc", Toast.LENGTH_SHORT).show()
                editingCalendarEvent = null
            },
            onDelete = {
                viewModel.deleteEvent(ev.id)
                CalendarAlarmScheduler.scheduleUpcomingAlarms(context, storageManager)
                Toast.makeText(context, "Đã xóa công việc", Toast.LENGTH_SHORT).show()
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
        Text(if (activeAlarmCount == 0) "Sẵn sàng cho ngày mới" else "$activeAlarmCount báo thức đang bật",
            style = MaterialTheme.typography.titleMedium)
        Text("$standaloneCount cố định · $calendarCount từ lịch · $deadlineCount deadline", style = MaterialTheme.typography.bodyMedium,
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
                    text = "Cần hoàn tất quyền báo thức",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.onTertiaryContainer
                )
            }
            Spacer(modifier = Modifier.height(5.dp))
            Text(
                text = "Bật các quyền dưới đây để chuông vẫn kêu khi màn hình tắt hoặc ứng dụng đang đóng.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onTertiaryContainer.copy(alpha = 0.82f)
            )
            Spacer(modifier = Modifier.height(10.dp))
            FlowRow(horizontalArrangement = Arrangement.spacedBy(TraySpace.sm)) {
                if (missingExactAlarm) {
                    OutlinedButton(onClick = onOpenExactAlarmSettings) {
                        Icon(Icons.Rounded.Alarm, contentDescription = null, modifier = Modifier.size(TraySpace.lg))
                        Spacer(modifier = Modifier.width(5.dp))
                        Text("Cho phép báo đúng giờ")
                    }
                }
                if (!notificationsEnabled && Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                    OutlinedButton(onClick = onRequestNotifications) {
                        Icon(Icons.Rounded.Notifications, contentDescription = null, modifier = Modifier.size(TraySpace.lg))
                        Spacer(modifier = Modifier.width(5.dp))
                        Text("Bật thông báo")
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
    val timeFormatted = String.format(Locale.getDefault(), "%02d:%02d", alarm.hour, alarm.minute)

    // Chuỗi hiển thị các ngày lặp lại
    val repeatDisplay = remember(alarm.repeatDays) {
        if (alarm.repeatDays.isEmpty()) {
            "Một lần"
        } else if (alarm.repeatDays.size == 7) {
            "Mỗi ngày"
        } else if (alarm.repeatDays.containsAll(listOf(1, 2, 3, 4, 5)) && alarm.repeatDays.size == 5) {
            "Thứ Hai - Thứ Sáu"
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

                    val typeLabel = if (alarm.reminderType == ReminderType.NOTIFICATION) "Thông báo" else "Báo thức"
                    val leadLabel = if (alarm.leadMinutes > 0) " · Trước ${alarm.leadMinutes}p" else ""
                    val freqLabel = when {
                        alarm.untilDue && alarm.leadMinutes > 0 && alarm.reminderIntervalMinutes > 0 ->
                            " · Đến giờ (mỗi ${alarm.reminderIntervalMinutes}p)"
                        alarm.reminderIntervalMinutes > 0 && alarm.reminderCount > 1 ->
                            " · ${alarm.reminderCount} lần / ${alarm.reminderIntervalMinutes}p"
                        else -> ""
                    }
                    Text(
                        text = "$repeatDisplay · $typeLabel$leadLabel$freqLabel",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            Spacer(modifier = Modifier.width(TraySpace.sm))

            Switch(
                modifier = Modifier.semantics { contentDescription = "Báo thức $timeFormatted" },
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
        } else "Chưa rõ"
    }

    val timeDisplay = remember(event.start, event.end) {
        val s = if (event.start.length >= 16) event.start.substring(11, 16) else "09:00"
        val e = if (event.end.length >= 16) event.end.substring(11, 16) else "10:00"
        "$s - $e"
    }

    val leadText = when (event.alarmLeadMinutes) {
        0 -> "Đúng giờ"
        5 -> "Trước 5 phút"
        15 -> "Trước 15 phút"
        30 -> "Trước 30 phút"
        60 -> "Trước 1 giờ"
        else -> "Trước ${event.alarmLeadMinutes} phút"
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
                            text = "Lịch",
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
                        text = "$timeDisplay  •  $dateDisplay",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }

                Spacer(modifier = Modifier.height(TraySpace.xs))

                // Thời gian nhắc trước
                Row(verticalAlignment = Alignment.CenterVertically) {
                    val typeLabel = if (event.reminderType == ReminderType.NOTIFICATION) "Thông báo" else "Báo thức"
                    Surface(
                        shape = RoundedCornerShape(6.dp),
                        color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.7f)
                    ) {
                        Text(
                            text = "$typeLabel · $leadText",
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
                                text = "Lặp tuần",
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
                modifier = Modifier.semantics { contentDescription = "Báo thức ${event.title}" },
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
                text = if (existingAlarm == null) "Thêm báo thức mới" else "Chỉnh sửa báo thức",
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold,
                modifier = Modifier.weight(1f)
            )
            IconButton(onClick = onDismiss, modifier = Modifier.size(TraySize.touch)) {
                Icon(Icons.Rounded.Close, contentDescription = "Đóng", tint = MaterialTheme.colorScheme.onSurfaceVariant)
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
                    text = "Chạm để đổi giờ",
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
            label = { Text("Tên báo thức") },
            placeholder = { Text("Ví dụ: Dậy tập thể dục, Uống thuốc...") },
            modifier = Modifier.fillMaxWidth(),
            singleLine = true,
            shape = MaterialTheme.shapes.small
        )

        Spacer(modifier = Modifier.height(TraySpace.md))

        // Note Input
        OutlinedTextField(
            value = note,
            onValueChange = { note = it },
            label = { Text("Ghi chú (tùy chọn)") },
            placeholder = { Text("Nội dung chi tiết hiển thị khi nhắc...") },
            modifier = Modifier.fillMaxWidth(),
            minLines = 2,
            maxLines = 4,
            shape = MaterialTheme.shapes.small
        )

        Spacer(modifier = Modifier.height(TraySpace.lg))

        // Repeat Days Chips
        Text(
            text = "Lặp lại các ngày:",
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
                    Icon(Icons.Rounded.Delete, contentDescription = "Xóa", tint = MaterialTheme.colorScheme.error)
                }
            }

            TextButton(onClick = onDismiss) {
                Text("Hủy")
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
                Text("Lưu báo thức", fontWeight = FontWeight.Bold)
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
    var alarmEnabled by remember { mutableStateOf(event.alarmEnabled) }
    var alarmLeadMinutes by remember { mutableIntStateOf(event.alarmLeadMinutes) }
    var reminderType by remember { mutableStateOf(event.reminderType) }

    val alarmLeadOptions = listOf(
        Pair(0, "Đúng giờ"),
        Pair(5, "Trước 5p"),
        Pair(15, "Trước 15p"),
        Pair(30, "Trước 30p"),
        Pair(60, "Trước 1h")
    )

    TrayDialog(onDismiss = onDismiss) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "Báo thức Lịch công việc",
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold,
                modifier = Modifier.weight(1f)
            )
            IconButton(onClick = onDismiss, modifier = Modifier.size(TraySize.touch)) {
                Icon(Icons.Rounded.Close, contentDescription = "Đóng", tint = MaterialTheme.colorScheme.onSurfaceVariant)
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

        Surface(
            shape = MaterialTheme.shapes.small,
            color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f),
            border = androidx.compose.foundation.BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f)),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(modifier = Modifier.padding(14.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = "Bật chuông báo thức",
                        modifier = Modifier.weight(1f),
                        style = MaterialTheme.typography.bodyMedium,
                        fontWeight = FontWeight.SemiBold
                    )
                    Switch(
                        checked = alarmEnabled,
                        onCheckedChange = { alarmEnabled = it },
                        colors = SwitchDefaults.colors(
                            checkedThumbColor = MaterialTheme.colorScheme.onPrimary,
                            checkedTrackColor = MaterialTheme.colorScheme.primary
                        )
                    )
                }

                if (alarmEnabled) {
                    Spacer(modifier = Modifier.height(10.dp))
                    Text(
                        text = "Hình thức nhắc:",
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Medium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Spacer(modifier = Modifier.height(6.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        listOf(
                            ReminderType.ALARM to "Báo thức",
                            ReminderType.NOTIFICATION to "Thông báo"
                        ).forEach { (type, label) ->
                            val isSelected = reminderType == type
                            Surface(
                                shape = MaterialTheme.shapes.small,
                                color = if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surface,
                                border = androidx.compose.foundation.BorderStroke(
                                    1.dp,
                                    if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f)
                                ),
                                modifier = Modifier.weight(1f).heightIn(min = TraySize.touch).selectable(selected = isSelected, role = Role.RadioButton) { reminderType = type }
                            ) {
                                Box(contentAlignment = Alignment.Center, modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)) {
                                    Text(
                                        text = label,
                                        style = MaterialTheme.typography.labelSmall,
                                        fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal,
                                        color = if (isSelected) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurface
                                    )
                                }
                            }
                        }
                    }
                    Spacer(modifier = Modifier.height(10.dp))
                    Text(
                        text = "Nhắc trước khi bắt đầu:",
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Medium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Spacer(modifier = Modifier.height(6.dp))
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        alarmLeadOptions.forEach { (mins, label) ->
                            val isSelected = alarmLeadMinutes == mins
                            Surface(
                                shape = MaterialTheme.shapes.small,
                                color = if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surface,
                                border = androidx.compose.foundation.BorderStroke(
                                    1.dp,
                                    if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f)
                                ),
                                modifier = Modifier.heightIn(min = TraySize.touch).selectable(selected = isSelected, role = Role.RadioButton) { alarmLeadMinutes = mins }
                            ) {
                                Text(
                                    text = label,
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal,
                                    color = if (isSelected) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurface,
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                                )
                            }
                        }
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(TraySpace.xl))

        FlowRow(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(TraySpace.sm, Alignment.End),
            verticalArrangement = Arrangement.spacedBy(TraySpace.sm)
        ) {
            IconButton(onClick = onDelete) {
                Icon(Icons.Rounded.Delete, contentDescription = "Xóa công việc", tint = MaterialTheme.colorScheme.error)
            }

            TextButton(onClick = onDismiss) {
                Text("Đóng")
            }

            Spacer(modifier = Modifier.width(TraySpace.sm))

            Button(
                onClick = {
                    val updated = event.copy(
                        alarmEnabled = alarmEnabled,
                        alarmLeadMinutes = alarmLeadMinutes,
                        reminderType = reminderType
                    )
                    onSave(updated)
                },
                shape = MaterialTheme.shapes.small
            ) {
                Text("Lưu", fontWeight = FontWeight.Bold)
            }
        }
    }
}
