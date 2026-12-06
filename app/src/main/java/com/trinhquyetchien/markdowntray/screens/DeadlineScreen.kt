package com.trinhquyetchien.markdowntray.screens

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
import com.trinhquyetchien.markdowntray.ui.components.ReminderSettingsSection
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
    viewModel: DeadlineViewModel = viewModel(
        factory = AppViewModelFactory(LocalContext.current, storageManager)
    )
) {
    val context = LocalContext.current
    val uiState by viewModel.uiState.collectAsState()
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
            title = "Việc cần hoàn thành",
            rawContent = uiState.rawContent,
            syncInfo = uiState.syncInfo,
            onToggleTask = { lineIndex, isChecked ->
                val success = viewModel.toggleTask(lineIndex, isChecked)
                if (success) {
                    viewModel.rescheduleAlarms(context)
                } else {
                    Toast.makeText(context, "Không thể cập nhật task", Toast.LENGTH_SHORT).show()
                }
            },
            onAddTask = { taskText ->
                val success = viewModel.addTask(taskText)
                if (success) {
                    Toast.makeText(context, "Đã thêm công việc", Toast.LENGTH_SHORT).show()
                } else {
                    Toast.makeText(context, "Lỗi thêm task", Toast.LENGTH_SHORT).show()
                }
            },
            onSaveRawContent = { newContent ->
                val success = viewModel.saveRawContent(newContent)
                if (success) {
                    viewModel.rescheduleAlarms(context)
                    Toast.makeText(context, "Đã lưu ghi chú", Toast.LENGTH_SHORT).show()
                } else {
                    Toast.makeText(context, "Lỗi lưu ghi chú", Toast.LENGTH_SHORT).show()
                }
            },
            onRefresh = {
                viewModel.loadContent()
                Toast.makeText(context, "Đã kiểm tra đồng bộ", Toast.LENGTH_SHORT).show()
            },
            onDeleteTask = { lineIndex ->
                val success = viewModel.deleteTask(lineIndex)
                if (success) {
                    viewModel.rescheduleAlarms(context)
                    Toast.makeText(context, "Đã xóa nhiệm vụ", Toast.LENGTH_SHORT).show()
                } else {
                    Toast.makeText(context, "Không thể xóa nhiệm vụ", Toast.LENGTH_SHORT).show()
                }
            },
            onUpdateTaskText = { lineIndex, newText ->
                val success = viewModel.updateTaskText(lineIndex, newText)
                if (success) {
                    Toast.makeText(context, "Đã cập nhật nhiệm vụ", Toast.LENGTH_SHORT).show()
                } else {
                    Toast.makeText(context, "Không thể cập nhật nhiệm vụ", Toast.LENGTH_SHORT).show()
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
                    add("Thực hiện: $shortDate $timePart")
                    if (cfg.reminderEnabled) {
                        val typeLabel = if (cfg.reminderType == ReminderType.ALARM) "Báo thức" else "Thông báo"
                        val leadLabel = if (cfg.leadMinutes > 0) " · Trước ${cfg.leadMinutes}p" else ""
                        val freqLabel = when {
                            cfg.untilDue && cfg.leadMinutes > 0 && cfg.reminderIntervalMinutes > 0 ->
                                " · Đến hạn (mỗi ${cfg.reminderIntervalMinutes}p)"
                            cfg.reminderIntervalMinutes > 0 && cfg.reminderCount > 1 ->
                                " · ${cfg.reminderCount} lần / ${cfg.reminderIntervalMinutes}p"
                            else -> ""
                        }
                        add("$typeLabel$leadLabel$freqLabel")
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
                Toast.makeText(context, "Đã lưu thời gian & nhắc nhở", Toast.LENGTH_SHORT).show()
            },
            onDelete = if (existingConfig != null) {
                {
                    viewModel.removeDeadlineConfig(context, taskKey)
                    configuringTask = null
                    Toast.makeText(context, "Đã xóa lịch nhắc deadline", Toast.LENGTH_SHORT).show()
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
    var reminderType by remember { mutableStateOf(existingConfig?.reminderType ?: ReminderType.NOTIFICATION) }
    var leadMinutes by remember { mutableIntStateOf(existingConfig?.leadMinutes ?: 0) }
    var reminderIntervalMinutes by remember { mutableIntStateOf(existingConfig?.reminderIntervalMinutes ?: 0) }
    var reminderCount by remember { mutableIntStateOf(existingConfig?.reminderCount ?: 1) }
    var untilDue by remember { mutableStateOf(existingConfig?.untilDue ?: false) }

    TrayDialog(onDismiss = onDismiss) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "Chi tiết Deadline",
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold,
                modifier = Modifier.weight(1f)
            )
            IconButton(onClick = onDismiss, modifier = Modifier.size(TraySize.touch)) {
                Icon(Icons.Rounded.Close, contentDescription = "Đóng", tint = MaterialTheme.colorScheme.onSurfaceVariant)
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
            text = "Thời gian thực hiện:",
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
                    text = "Bật nhắc nhở",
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

        if (reminderEnabled) {
            val deadlineMillis = remember(executionDate, executionHour, executionMinute) {
                runCatching {
                    val cal = Calendar.getInstance()
                    val parsed = SimpleDateFormat("yyyy-MM-dd", Locale.getDefault()).parse(executionDate)
                    if (parsed != null) {
                        cal.time = parsed
                    }
                    cal.set(Calendar.HOUR_OF_DAY, executionHour)
                    cal.set(Calendar.MINUTE, executionMinute)
                    cal.set(Calendar.SECOND, 0)
                    cal.set(Calendar.MILLISECOND, 0)
                    cal.timeInMillis
                }.getOrNull()
            }
            Spacer(modifier = Modifier.height(TraySpace.md))
            ReminderSettingsSection(
                reminderType = reminderType,
                onReminderTypeChange = { reminderType = it },
                leadMinutes = leadMinutes,
                onLeadMinutesChange = { leadMinutes = it },
                intervalMinutes = reminderIntervalMinutes,
                onIntervalChange = { reminderIntervalMinutes = it },
                repeatCount = reminderCount,
                onRepeatCountChange = { reminderCount = it },
                untilDue = untilDue,
                onUntilDueChange = { untilDue = it },
                untilDueLabel = "Nhắc cho tới khi tới hạn",
                deadlineTimeMillis = deadlineMillis
            )
        }

        Spacer(modifier = Modifier.height(TraySpace.xl))

        FlowRow(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(TraySpace.sm, Alignment.End),
            verticalArrangement = Arrangement.spacedBy(TraySpace.sm)
        ) {
            if (onDelete != null) {
                IconButton(onClick = onDelete) {
                    Icon(Icons.Rounded.Delete, contentDescription = "Xóa lịch nhắc", tint = MaterialTheme.colorScheme.error)
                }
            }
            TextButton(onClick = onDismiss) {
                Text("Hủy")
            }
            Spacer(modifier = Modifier.width(TraySpace.sm))
            Button(
                onClick = {
                    onSave(
                        DeadlineReminderConfig(
                            taskKey = taskKey,
                            executionDate = executionDate,
                            executionHour = executionHour,
                            executionMinute = executionMinute,
                            reminderEnabled = reminderEnabled,
                            reminderType = reminderType,
                            leadMinutes = leadMinutes,
                            reminderIntervalMinutes = reminderIntervalMinutes,
                            reminderCount = if (reminderIntervalMinutes > 0) reminderCount.coerceAtLeast(1) else 1,
                            untilDue = untilDue && leadMinutes > 0 && reminderIntervalMinutes > 0
                        )
                    )
                },
                shape = MaterialTheme.shapes.small
            ) {
                Text("Lưu", fontWeight = FontWeight.Bold)
            }
        }
    }
}
