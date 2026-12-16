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
import com.trinhquyetchien.markdowntray.data.ReminderRule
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

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun MultiReminderEditor(
    rules: List<ReminderRule>,
    onChange: (List<ReminderRule>) -> Unit,
    modifier: Modifier = Modifier
) {
    var type by remember { mutableStateOf(ReminderType.ALARM) }
    var minutes by remember { mutableStateOf(0) }
    var customMinutes by remember { mutableStateOf("") }
    Column(modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(TraySpace.sm)) {
        Text("Các mốc nhắc", style = MaterialTheme.typography.titleSmall)
        rules.sortedWith(compareBy({ it.leadMinutes }, { it.type.name })).forEach { rule ->
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    "${if (rule.type == ReminderType.ALARM) "Báo thức" else "Thông báo"} · ${if (rule.leadMinutes == 0) "Đúng giờ" else "Trước ${rule.leadMinutes} phút"}",
                    modifier = Modifier.weight(1f), style = MaterialTheme.typography.bodyMedium
                )
                TextButton(onClick = { onChange(rules - rule) }) { Text("Xóa") }
            }
        }
        Row(horizontalArrangement = Arrangement.spacedBy(TraySpace.sm)) {
            TrayChoice("Báo thức", type == ReminderType.ALARM, { type = ReminderType.ALARM }, Modifier.weight(1f))
            TrayChoice("Thông báo", type == ReminderType.NOTIFICATION, { type = ReminderType.NOTIFICATION }, Modifier.weight(1f))
        }
        FlowRow(horizontalArrangement = Arrangement.spacedBy(TraySpace.xs)) {
            listOf(0, 5, 15, 30, 60, 120, 1440).forEach { value ->
                TrayChoice(if (value == 0) "Đúng giờ" else "$value phút", minutes == value,
                    { minutes = value; customMinutes = "" })
            }
        }
        OutlinedTextField(
            value = customMinutes,
            onValueChange = { value ->
                customMinutes = value.filter(Char::isDigit).take(5)
                customMinutes.toIntOrNull()?.let { minutes = it }
            },
            label = { Text("Số phút trước (tùy chọn)") },
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
            singleLine = true,
            modifier = Modifier.fillMaxWidth()
        )
        Button(onClick = {
            val rule = ReminderRule(type, minutes)
            onChange((rules + rule).distinct())
        }) { Text("Thêm mốc nhắc") }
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
    val intervalPresets = listOf(0, 5, 10, 15, 30, 60)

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

    var showCustomInterval by remember { mutableStateOf(intervalMinutes !in intervalPresets) }
    var customIntervalText by remember { mutableStateOf(intervalMinutes.coerceAtLeast(1).toString()) }

    fun applyInterval(minutes: Int) {
        val safeInterval = minutes.coerceAtLeast(0)
        onIntervalChange(safeInterval)
    }

    fun applyLead(minutes: Int) {
        val safeLead = minutes.coerceAtLeast(0)
        onLeadMinutesChange(safeLead)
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
                    },
                    modifier = Modifier.weight(1f)
                )
            }
        }

        Column(verticalArrangement = Arrangement.spacedBy(TraySpace.xs)) {
                Text(
                    text = "Bắt đầu nhắc trước:",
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
                                if (exceeds) {
                                    alarmExceedsDeadline = true
                                    applyLead(maxLeadMinutes ?: mins)
                                } else {
                                    alarmExceedsDeadline = false
                                    applyLead(mins)
                                }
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
                                        applyLead(maxLeadMinutes)
                                    } else {
                                        alarmExceedsDeadline = false
                                        applyLead(total)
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
                                applyLead(maxLeadMinutes)
                            } else {
                                alarmExceedsDeadline = false
                                applyLead(total)
                            }
                        },
                        label = { Text("Thời gian nhắc trước ($customAlarmUnit)") },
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

        Column(verticalArrangement = Arrangement.spacedBy(TraySpace.xs)) {
            Text("Khoảng cách giữa các lần nhắc", style = MaterialTheme.typography.labelMedium,
                fontWeight = FontWeight.SemiBold)
            FlowRow(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(TraySpace.xs),
                verticalArrangement = Arrangement.spacedBy(TraySpace.xs)
            ) {
                intervalPresets.forEach { minutes ->
                    TrayChoice(
                        label = if (minutes == 0) "Một lần" else "Mỗi $minutes phút",
                        selected = !showCustomInterval && intervalMinutes == minutes,
                        onClick = {
                            showCustomInterval = false
                            applyInterval(minutes)
                        }
                    )
                }
                TrayChoice(label = "Tùy chỉnh", selected = showCustomInterval, onClick = {
                    showCustomInterval = true
                    if (customIntervalText.isBlank()) customIntervalText = intervalMinutes.coerceAtLeast(1).toString()
                })
            }
            if (showCustomInterval) {
                Row(verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(TraySpace.sm)) {
                    OutlinedTextField(
                        value = customIntervalText,
                        onValueChange = { customIntervalText = it.filter(Char::isDigit).take(4) },
                        label = { Text("Số phút giữa các lần nhắc") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                    Button(onClick = {
                        val minutes = customIntervalText.toIntOrNull()?.coerceIn(1, 1440) ?: 10
                        customIntervalText = minutes.toString()
                        applyInterval(minutes)
                    }) { Text("Lưu") }
                }
            }
            Text(
                text = if (intervalMinutes == 0 || leadMinutes == 0) {
                    "Nhắc một lần, bắt đầu ${if (leadMinutes > 0) "trước $leadMinutes phút" else "đúng giờ"}."
                } else {
                    "Bắt đầu trước ${formatDurationVi(leadMinutes)}, nhắc mỗi ${formatDurationVi(intervalMinutes)}; dừng khi đến giờ."
                },
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.primary
            )
        }
    }
}
