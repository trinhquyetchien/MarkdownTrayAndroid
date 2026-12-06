package com.trinhquyetchien.markdowntray.ui.components

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.trinhquyetchien.markdowntray.data.ReminderType
import com.trinhquyetchien.markdowntray.ui.theme.TraySpace
import com.trinhquyetchien.markdowntray.ui.theme.TraySize

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TrayTopBar(
    title: @Composable () -> Unit,
    modifier: Modifier = Modifier,
    navigationIcon: @Composable () -> Unit = {},
    actions: @Composable RowScope.() -> Unit = {},
    colors: TopAppBarColors = TopAppBarDefaults.topAppBarColors(
        containerColor = MaterialTheme.colorScheme.background
    )
) {
    TopAppBar(title = title, modifier = modifier, navigationIcon = navigationIcon,
        actions = actions, colors = colors)
}

@Composable
fun TrayEmptyState(
    icon: ImageVector,
    title: String,
    message: String,
    modifier: Modifier = Modifier,
    action: (@Composable () -> Unit)? = null
) {
    Column(
        modifier = modifier.fillMaxWidth().padding(TraySpace.xl),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(TraySpace.md)
    ) {
        Icon(icon, contentDescription = null, tint = MaterialTheme.colorScheme.primary,
            modifier = Modifier.size(TraySize.touch))
        Text(title, style = MaterialTheme.typography.titleMedium, textAlign = TextAlign.Center)
        Text(message, style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant, textAlign = TextAlign.Center)
        action?.invoke()
    }
}

/** Natural height, scrollable with the IME, capped width on tablets. */
@Composable
fun TrayDialog(onDismiss: () -> Unit, content: @Composable ColumnScope.() -> Unit) {
    Dialog(onDismissRequest = onDismiss, properties = DialogProperties(usePlatformDefaultWidth = false)) {
        Surface(
            modifier = Modifier.safeDrawingPadding().imePadding().padding(TraySpace.lg)
                .widthIn(max = TraySize.dialogMaxWidth).fillMaxWidth(),
            shape = MaterialTheme.shapes.large,
            color = MaterialTheme.colorScheme.surface
        ) {
            Column(Modifier.verticalScroll(rememberScrollState()).padding(TraySpace.xl),
                content = content)
        }
    }
}

@Composable
fun TrayChoice(label: String, selected: Boolean, onClick: () -> Unit, modifier: Modifier = Modifier) {
    Surface(
        modifier = modifier.heightIn(min = TraySize.touch)
            .selectable(selected = selected, role = Role.RadioButton, onClick = onClick),
        shape = MaterialTheme.shapes.small,
        color = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surfaceContainerLow,
        contentColor = if (selected) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurfaceVariant
    ) {
        Box(Modifier.padding(horizontal = TraySpace.md, vertical = TraySpace.sm), contentAlignment = Alignment.Center) {
            Text(label, style = MaterialTheme.typography.labelLarge, textAlign = TextAlign.Center)
        }
    }
}

private fun formatDurationVi(totalMinutes: Int): String {
    if (totalMinutes <= 0) return "0 phút"
    val days = totalMinutes / 1440
    val hours = (totalMinutes % 1440) / 60
    val mins = totalMinutes % 60
    val parts = mutableListOf<String>()
    if (days > 0) parts.add("$days ngày")
    if (hours > 0) parts.add("$hours giờ")
    if (mins > 0) parts.add("$mins phút")
    return parts.joinToString(" ")
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun ReminderSettingsSection(
    reminderType: ReminderType,
    onReminderTypeChange: (ReminderType) -> Unit,
    leadMinutes: Int,
    onLeadMinutesChange: (Int) -> Unit,
    intervalMinutes: Int,
    onIntervalChange: (Int) -> Unit,
    repeatCount: Int,
    onRepeatCountChange: (Int) -> Unit,
    untilDue: Boolean,
    onUntilDueChange: (Boolean) -> Unit,
    untilDueLabel: String = "Nhắc cho tới khi tới hạn",
    deadlineTimeMillis: Long? = null,
    modifier: Modifier = Modifier
) {
    val nowMillis = remember(deadlineTimeMillis, reminderType) { System.currentTimeMillis() }
    val maxLeadMinutes = remember(deadlineTimeMillis, nowMillis) {
        deadlineTimeMillis?.let { ((it - nowMillis) / 60_000L).toInt().coerceAtLeast(0) }
    }

    val alarmPresets = listOf(
        0 to "Đúng giờ",
        5 to "5 phút",
        15 to "15 phút",
        30 to "30 phút",
        60 to "1 giờ",
        120 to "2 giờ",
        1440 to "1 ngày"
    )
    val countPresets = listOf(1, 2, 3, 5, 10)

    var showCustomAlarm by remember {
        mutableStateOf(leadMinutes !in alarmPresets.map { it.first })
    }
    var customAlarmUnit by remember { mutableStateOf("phút") } // "phút", "giờ", "ngày"
    var customAlarmText by remember {
        mutableStateOf(
            when {
                leadMinutes <= 0 -> ""
                leadMinutes % 1440 == 0 -> (leadMinutes / 1440).toString()
                leadMinutes % 60 == 0 -> (leadMinutes / 60).toString()
                else -> leadMinutes.toString()
            }
        )
    }
    var alarmExceedsDeadline by remember { mutableStateOf(false) }

    var showCustomCount by remember { mutableStateOf(repeatCount !in countPresets) }
    var customCountText by remember { mutableStateOf(repeatCount.coerceAtLeast(1).toString()) }

    fun applyNotificationAutoSchedule(count: Int) {
        val safeCount = count.coerceAtLeast(1)
        onRepeatCountChange(safeCount)
        if (safeCount <= 1) {
            onIntervalChange(0)
            onLeadMinutesChange(0)
            onUntilDueChange(false)
            return
        }
        val totalMins = maxLeadMinutes
        if (totalMins != null && totalMins > 0) {
            val calcInterval = (totalMins / safeCount).coerceAtLeast(1)
            val calcLead = (calcInterval * (safeCount - 1)).coerceAtMost(totalMins)
            onIntervalChange(calcInterval)
            onLeadMinutesChange(calcLead)
            onUntilDueChange(true)
        } else {
            val fallbackInterval = if (intervalMinutes > 0) intervalMinutes else 10
            onIntervalChange(fallbackInterval)
            onLeadMinutesChange(fallbackInterval * (safeCount - 1))
            onUntilDueChange(false)
        }
    }

    Column(modifier = modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(TraySpace.md)) {
        // 1. Kiểu nhắc nhở
        Column(verticalArrangement = Arrangement.spacedBy(TraySpace.xs)) {
            Text(
                text = "Kiểu nhắc nhở:",
                style = MaterialTheme.typography.labelMedium,
                fontWeight = FontWeight.SemiBold,
                color = MaterialTheme.colorScheme.onSurface
            )
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(TraySpace.sm)
            ) {
                TrayChoice(
                    label = "Báo thức",
                    selected = reminderType == ReminderType.ALARM,
                    onClick = { onReminderTypeChange(ReminderType.ALARM) },
                    modifier = Modifier.weight(1f)
                )
                TrayChoice(
                    label = "Thông báo",
                    selected = reminderType == ReminderType.NOTIFICATION,
                    onClick = {
                        onReminderTypeChange(ReminderType.NOTIFICATION)
                        applyNotificationAutoSchedule(repeatCount.coerceAtLeast(1))
                    },
                    modifier = Modifier.weight(1f)
                )
            }
        }

        if (reminderType == ReminderType.ALARM) {
            // MODE BÁO THỨC: Chọn báo thức trước (phút, giờ, ngày) + custom không vượt quá deadline
            Column(verticalArrangement = Arrangement.spacedBy(TraySpace.xs)) {
                Text(
                    text = "Báo thức trước:",
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.onSurface
                )
                FlowRow(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(TraySpace.xs),
                    verticalArrangement = Arrangement.spacedBy(TraySpace.xs)
                ) {
                    alarmPresets.forEach { (mins, label) ->
                        val exceeds = maxLeadMinutes != null && maxLeadMinutes > 0 && mins > maxLeadMinutes
                        TrayChoice(
                            label = label,
                            selected = !showCustomAlarm && leadMinutes == mins,
                            onClick = {
                                showCustomAlarm = false
                                if (exceeds && maxLeadMinutes != null) {
                                    alarmExceedsDeadline = true
                                    onLeadMinutesChange(maxLeadMinutes)
                                } else {
                                    alarmExceedsDeadline = false
                                    onLeadMinutesChange(mins)
                                }
                                onIntervalChange(0)
                                onRepeatCountChange(1)
                                onUntilDueChange(false)
                            }
                        )
                    }
                    TrayChoice(
                        label = "Tùy chỉnh",
                        selected = showCustomAlarm,
                        onClick = {
                            showCustomAlarm = true
                            if (customAlarmText.isBlank()) {
                                customAlarmText = if (leadMinutes > 0) leadMinutes.toString() else "10"
                                customAlarmUnit = "phút"
                            }
                        }
                    )
                }

                if (showCustomAlarm) {
                    Spacer(modifier = Modifier.height(TraySpace.xs))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(TraySpace.xs)
                    ) {
                        listOf("phút", "giờ", "ngày").forEach { unit ->
                            TrayChoice(
                                label = unit.replaceFirstChar { it.uppercase() },
                                selected = customAlarmUnit == unit,
                                onClick = {
                                    customAlarmUnit = unit
                                    val rawVal = customAlarmText.toIntOrNull() ?: 0
                                    val multiplier = when (unit) {
                                        "giờ" -> 60
                                        "ngày" -> 1440
                                        else -> 1
                                    }
                                    val total = rawVal * multiplier
                                    if (maxLeadMinutes != null && total > maxLeadMinutes) {
                                        alarmExceedsDeadline = true
                                        onLeadMinutesChange(maxLeadMinutes)
                                    } else {
                                        alarmExceedsDeadline = false
                                        onLeadMinutesChange(total)
                                    }
                                },
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }
                    OutlinedTextField(
                        value = customAlarmText,
                        onValueChange = { raw ->
                            val digits = raw.filter { it.isDigit() }.take(4)
                            customAlarmText = digits
                            val num = digits.toIntOrNull() ?: 0
                            val multiplier = when (customAlarmUnit) {
                                "giờ" -> 60
                                "ngày" -> 1440
                                else -> 1
                            }
                            val total = num * multiplier
                            if (maxLeadMinutes != null && maxLeadMinutes > 0 && total > maxLeadMinutes) {
                                alarmExceedsDeadline = true
                                onLeadMinutesChange(maxLeadMinutes)
                            } else {
                                alarmExceedsDeadline = false
                                onLeadMinutesChange(total)
                            }
                        },
                        label = { Text("Thời gian báo thức trước ($customAlarmUnit)") },
                        singleLine = true,
                        isError = alarmExceedsDeadline,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        modifier = Modifier.fillMaxWidth()
                    )
                }

                if (alarmExceedsDeadline && maxLeadMinutes != null) {
                    Text(
                        text = "Không được vượt quá thời gian deadline (tối đa ${formatDurationVi(maxLeadMinutes)}).",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.error
                    )
                }
            }
        } else {
            // MODE THÔNG BÁO: Tính từ thời điểm đặt tới deadline, chỉ chọn số lần nhắc nhở, hệ thống tự tính
            Column(verticalArrangement = Arrangement.spacedBy(TraySpace.xs)) {
                if (maxLeadMinutes != null) {
                    Text(
                        text = if (maxLeadMinutes > 0) {
                            "Thời gian tới deadline: ${formatDurationVi(maxLeadMinutes)}"
                        } else {
                            "Đã tới hoặc quá thời gian deadline."
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }

                Text(
                    text = "Số lần nhắc nhở:",
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.onSurface
                )
                FlowRow(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(TraySpace.xs),
                    verticalArrangement = Arrangement.spacedBy(TraySpace.xs)
                ) {
                    countPresets.forEach { count ->
                        TrayChoice(
                            label = "$count lần",
                            selected = !showCustomCount && repeatCount == count,
                            onClick = {
                                showCustomCount = false
                                applyNotificationAutoSchedule(count)
                            }
                        )
                    }
                    TrayChoice(
                        label = "Tùy chỉnh",
                        selected = showCustomCount,
                        onClick = {
                            showCustomCount = true
                            if (customCountText.isBlank()) customCountText = repeatCount.coerceAtLeast(1).toString()
                        }
                    )
                }

                if (showCustomCount) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(TraySpace.sm),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        OutlinedTextField(
                            value = customCountText,
                            onValueChange = { raw ->
                                customCountText = raw.filter { it.isDigit() }.take(3)
                            },
                            label = { Text("Số lần nhắc") },
                            singleLine = true,
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            modifier = Modifier.weight(1f)
                        )
                        Button(
                            onClick = {
                                val parsed = customCountText.toIntOrNull()?.coerceAtLeast(1) ?: 1
                                customCountText = parsed.toString()
                                applyNotificationAutoSchedule(parsed)
                            },
                            shape = MaterialTheme.shapes.small
                        ) {
                            Text("Lưu")
                        }
                    }
                }

                val summaryText = if (repeatCount <= 1) {
                    "Hệ thống sẽ nhắc 1 lần đúng giờ."
                } else {
                    "Hệ thống tự tính: lặp $repeatCount lần, cách nhau ${formatDurationVi(intervalMinutes)}."
                }
                Text(
                    text = summaryText,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.primary
                )
            }
        }
    }
}
