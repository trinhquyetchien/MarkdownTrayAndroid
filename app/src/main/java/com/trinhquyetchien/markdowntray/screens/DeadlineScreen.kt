package com.trinhquyetchien.markdowntray.screens

import com.trinhquyetchien.markdowntray.R

import androidx.compose.ui.res.stringResource
import android.app.DatePickerDialog
import android.app.TimePickerDialog
import android.widget.Toast
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.DateRange
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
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
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.trinhquyetchien.markdowntray.data.DeadlineReminderConfig
import com.trinhquyetchien.markdowntray.data.MarkdownNode
import com.trinhquyetchien.markdowntray.data.ReminderType
import com.trinhquyetchien.markdowntray.data.StorageManager
import com.trinhquyetchien.markdowntray.data.ReminderRule
import com.trinhquyetchien.markdowntray.ui.components.TaskReminderSection
import com.trinhquyetchien.markdowntray.ui.components.TrayChoice
import com.trinhquyetchien.markdowntray.ui.components.TrayDialog
import com.trinhquyetchien.markdowntray.ui.components.TrayTopBar
import com.trinhquyetchien.markdowntray.ui.theme.TraySize
import com.trinhquyetchien.markdowntray.ui.theme.TraySpace
import com.trinhquyetchien.markdowntray.viewmodel.AppViewModelFactory
import com.trinhquyetchien.markdowntray.viewmodel.DeadlineViewModel
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DeadlineScreen(
    storageManager: StorageManager,
    modifier: Modifier = Modifier,
    syncSignal: Int = 0,
    viewModel: DeadlineViewModel = viewModel(
        factory = AppViewModelFactory(LocalContext.current, storageManager)
    )
) {
    val context = LocalContext.current
    val uiState by viewModel.uiState.collectAsState()
    LaunchedEffect(syncSignal) { viewModel.loadContent() }
    var configuringTask by remember { mutableStateOf<MarkdownNode.Task?>(null) }

    Column(modifier = modifier.fillMaxSize()) {
        TrayTopBar(
            title = {
                Text(
                    text = uiState.deadlineAlias,
                    style = MaterialTheme.typography.headlineMedium
                )
            },
            colors = TopAppBarDefaults.topAppBarColors(
                containerColor = MaterialTheme.colorScheme.background
            )
        )

        MarkdownViewer(
            title = stringResource(R.string.text_viec_can_hoan_thanh),
            rawContent = uiState.rawContent,
            syncInfo = uiState.syncInfo,
            onToggleTask = { lineIndex, isChecked ->
                val success = viewModel.toggleTask(lineIndex, isChecked)
                if (success) {
                    viewModel.rescheduleAlarms(context)
                } else {
                    Toast.makeText(context, context.getString(R.string.text_khong_the_cap_nhat_task), Toast.LENGTH_SHORT).show()
                }
            },
            onAddTask = { taskText ->
                val success = viewModel.addTask(taskText)
                if (success) {
                    Toast.makeText(context, context.getString(R.string.text_da_them_cong_viec), Toast.LENGTH_SHORT).show()
                } else {
                    Toast.makeText(context, context.getString(R.string.text_loi_them_task), Toast.LENGTH_SHORT).show()
                }
            },
            onSaveRawContent = { newContent ->
                val success = viewModel.saveRawContent(newContent)
                if (success) {
                    viewModel.rescheduleAlarms(context)
                    Toast.makeText(context, context.getString(R.string.text_da_luu_ghi_chu), Toast.LENGTH_SHORT).show()
                } else {
                    Toast.makeText(context, context.getString(R.string.text_loi_luu_ghi_chu), Toast.LENGTH_SHORT).show()
                }
            },
            onDeleteTask = { lineIndex ->
                val success = viewModel.deleteTask(lineIndex)
                if (success) {
                    viewModel.rescheduleAlarms(context)
                    Toast.makeText(context, context.getString(R.string.text_da_xoa_nhiem_vu), Toast.LENGTH_SHORT).show()
                } else {
                    Toast.makeText(context, context.getString(R.string.text_khong_the_xoa_nhiem_vu), Toast.LENGTH_SHORT).show()
                }
            },
            onUpdateTaskText = { lineIndex, newText ->
                val success = viewModel.updateTaskText(lineIndex, newText)
                if (success) {
                    Toast.makeText(context, context.getString(R.string.text_da_cap_nhat_nhiem_vu), Toast.LENGTH_SHORT).show()
                } else {
                    Toast.makeText(context, context.getString(R.string.text_khong_the_cap_nhat_nhiem_vu), Toast.LENGTH_SHORT).show()
                }
            },
            taskBadges = { task ->
                val key = DeadlineReminderConfig.normalizeKey(task.text)
                val cfg = uiState.deadlineReminders[key] ?: return@MarkdownViewer emptyList()
                buildList {
                    val shortDate = if (cfg.executionDate.length == 10) {
                        "${cfg.executionDate.substring(8, 10)}/${cfg.executionDate.substring(5, 7)}"
                    } else {
                        cfg.executionDate
                    }
                    val timePart = String.format(Locale.US, "%02d:%02d", cfg.executionHour, cfg.executionMinute)
                    add(context.getString(R.string.deadline_execute_time, shortDate, timePart))
                    if (cfg.reminderEnabled) {
                        cfg.activeReminders().forEach { rule ->
                            add(context.getString(
                                R.string.deadline_alarm_reminder,
                                context.getString(if (rule.type == ReminderType.ALARM) R.string.text_bao_thuc else R.string.text_thong_bao),
                                if (rule.leadMinutes == 0) context.getString(R.string.text_dung_gio)
                                else context.getString(R.string.alarm_lead_label, rule.leadMinutes).trimStart(' ', '·')
                            ))
                        }
                    }
                }
            },
            onConfigureTaskDetail = { task ->
                configuringTask = task
            },
            modifier = Modifier.weight(1f)
        )
    }

    configuringTask?.let { task ->
        val taskKey = DeadlineReminderConfig.normalizeKey(task.text)
        val existingConfig = uiState.deadlineReminders[taskKey]
        DeadlineDetailDialog(
            taskTitle = task.text,
            taskKey = taskKey,
            existingConfig = existingConfig,
            onDismiss = { configuringTask = null },
            onSave = { config ->
                viewModel.saveDeadlineConfig(context, config)
                configuringTask = null
                Toast.makeText(context, context.getString(R.string.text_da_luu_thoi_gian_nhac_nho), Toast.LENGTH_SHORT).show()
            },
            onDelete = if (existingConfig != null) {
                {
                    viewModel.removeDeadlineConfig(context, taskKey)
                    configuringTask = null
                    Toast.makeText(context, context.getString(R.string.text_da_xoa_lich_nhac_deadline), Toast.LENGTH_SHORT).show()
                }
            } else {
                null
            }
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun DeadlineDetailDialog(
    taskTitle: String,
    taskKey: String,
    existingConfig: DeadlineReminderConfig?,
    onDismiss: () -> Unit,
    onSave: (DeadlineReminderConfig) -> Unit,
    onDelete: (() -> Unit)?
) {
    val context = LocalContext.current
    val todayYmd = remember {
        SimpleDateFormat("yyyy-MM-dd", Locale.getDefault()).format(Calendar.getInstance().time)
    }

    var executionDate by remember { mutableStateOf(existingConfig?.executionDate ?: todayYmd) }
    var executionHour by remember { mutableIntStateOf(existingConfig?.executionHour ?: 9) }
    var executionMinute by remember { mutableIntStateOf(existingConfig?.executionMinute ?: 0) }
    var reminderEnabled by remember { mutableStateOf(existingConfig?.reminderEnabled ?: true) }
    var reminders by remember { mutableStateOf(existingConfig?.activeReminders() ?: emptyList()) }

    var reminderMode by remember {
        mutableStateOf(
            when {
                !reminderEnabled -> "NONE"
                reminders.any { it.type == ReminderType.ALARM } -> "ALARM"
                reminders.any { it.type == ReminderType.NOTIFICATION } -> "NOTIFICATION"
                else -> "NOTIFICATION"
            }
        )
    }
    var alarmLeadMinutes by remember {
        mutableIntStateOf((reminders.firstOrNull { it.type == ReminderType.ALARM }?.leadMinutes ?: 0).coerceIn(0, 60))
    }
    var notificationCount by remember { mutableIntStateOf(1) }

    TrayDialog(onDismiss = onDismiss) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = stringResource(R.string.text_chi_tiet_deadline),
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold,
                modifier = Modifier.weight(1f)
            )
            IconButton(onClick = onDismiss, modifier = Modifier.size(TraySize.touch)) {
                Icon(Icons.Rounded.Close, contentDescription = stringResource(R.string.text_dong), tint = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }

        Text(
            text = taskTitle,
            style = MaterialTheme.typography.bodyMedium,
            fontWeight = FontWeight.Medium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis
        )

        Spacer(modifier = Modifier.height(TraySpace.lg))

        Text(
            text = stringResource(R.string.text_thoi_gian_thuc_hien),
            style = MaterialTheme.typography.labelMedium,
            fontWeight = FontWeight.SemiBold,
            color = MaterialTheme.colorScheme.onSurface
        )
        Spacer(modifier = Modifier.height(TraySpace.sm))

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(TraySpace.sm)
        ) {
            Surface(
                shape = MaterialTheme.shapes.small,
                color = MaterialTheme.colorScheme.surfaceContainerLow,
                modifier = Modifier
                    .weight(1f)
                    .clip(MaterialTheme.shapes.small)
                    .clickable {
                        val parts = executionDate.split("-")
                        val cal = Calendar.getInstance()
                        val y = parts.getOrNull(0)?.toIntOrNull() ?: cal.get(Calendar.YEAR)
                        val m = (parts.getOrNull(1)?.toIntOrNull()?.minus(1)) ?: cal.get(Calendar.MONTH)
                        val d = parts.getOrNull(2)?.toIntOrNull() ?: cal.get(Calendar.DAY_OF_MONTH)
                        DatePickerDialog(context, { _, year, month, day ->
                            executionDate = String.format(Locale.US, "%04d-%02d-%02d", year, month + 1, day)
                        }, y, m, d).show()
                    }
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(TraySpace.xs)
                ) {
                    Icon(Icons.Rounded.DateRange, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(18.dp))
                    Text(executionDate, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Medium)
                }
            }

            Surface(
                shape = MaterialTheme.shapes.small,
                color = MaterialTheme.colorScheme.surfaceContainerLow,
                modifier = Modifier
                    .weight(1f)
                    .clip(MaterialTheme.shapes.small)
                    .clickable {
                        TimePickerDialog(context, { _, h, m ->
                            executionHour = h
                            executionMinute = m
                        }, executionHour, executionMinute, true).show()
                    }
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(TraySpace.xs)
                ) {
                    Icon(Icons.Rounded.Schedule, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(18.dp))
                    Text(
                        String.format(Locale.US, "%02d:%02d", executionHour, executionMinute),
                        style = MaterialTheme.typography.bodyMedium,
                        fontWeight = FontWeight.Medium
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(TraySpace.lg))

        Surface(
            shape = MaterialTheme.shapes.small,
            color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.4f),
            modifier = Modifier.fillMaxWidth()
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 14.dp, vertical = 10.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = stringResource(R.string.text_bat_nhac_nho),
                    modifier = Modifier.weight(1f),
                    style = MaterialTheme.typography.bodyMedium,
                    fontWeight = FontWeight.SemiBold
                )
                Switch(
                    checked = reminderEnabled,
                    onCheckedChange = { reminderEnabled = it },
                    colors = SwitchDefaults.colors(
                        checkedThumbColor = MaterialTheme.colorScheme.onPrimary,
                        checkedTrackColor = MaterialTheme.colorScheme.primary
                    )
                )
            }
        }

        TaskReminderSection(
            mode = reminderMode,
            onModeChange = {
                reminderMode = it
                reminderEnabled = it != "NONE"
            },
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
            if (onDelete != null) {
                IconButton(onClick = onDelete) {
                    Icon(Icons.Rounded.Delete, contentDescription = stringResource(R.string.text_xoa_lich_nhac), tint = MaterialTheme.colorScheme.error)
                }
            }
            TextButton(onClick = onDismiss) {
                Text(stringResource(R.string.text_huy))
            }
            Spacer(modifier = Modifier.width(TraySpace.sm))
            Button(
                onClick = {
                    val finalRules = when (reminderMode) {
                        "ALARM" -> listOf(ReminderRule(ReminderType.ALARM, alarmLeadMinutes.coerceIn(0, 60)))
                        "NOTIFICATION" -> listOf(ReminderRule(ReminderType.NOTIFICATION, 0))
                        else -> emptyList()
                    }
                    onSave(
                        DeadlineReminderConfig(
                            taskKey = taskKey,
                            executionDate = executionDate,
                            executionHour = executionHour,
                            executionMinute = executionMinute,
                            reminderEnabled = finalRules.isNotEmpty(),
                            reminderType = finalRules.firstOrNull()?.type ?: ReminderType.NOTIFICATION,
                            leadMinutes = if (reminderMode == "ALARM") alarmLeadMinutes.coerceIn(0, 60) else 0,
                            reminderIntervalMinutes = 0,
                            reminderCount = if (reminderMode == "NOTIFICATION") notificationCount.coerceIn(1, 20) else 1,
                            untilDue = false,
                            reminders = finalRules
                        )
                    )
                },
                shape = MaterialTheme.shapes.small
            ) {
                Text(stringResource(R.string.text_luu), fontWeight = FontWeight.Bold)
            }
        }
    }
}
