package com.trinhquyetchien.markdowntray.ui.components

import com.trinhquyetchien.markdowntray.R

import androidx.compose.ui.res.stringResource
import androidx.compose.ui.platform.LocalContext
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
fun TaskReminderSection(
    mode: String, // "ALARM", "NOTIFICATION", or "NONE"
    onModeChange: (String) -> Unit,
    alarmLeadMinutes: Int,
    onAlarmLeadMinutesChange: (Int) -> Unit,
    notificationCount: Int,
    onNotificationCountChange: (Int) -> Unit,
    modifier: Modifier = Modifier
) {
    var customLead by remember(alarmLeadMinutes) { mutableStateOf(if (alarmLeadMinutes > 0) alarmLeadMinutes.toString() else "") }
    var customCount by remember(notificationCount) { mutableStateOf(notificationCount.toString()) }

    Column(modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(TraySpace.sm)) {
        Text(stringResource(R.string.text_cac_moc_nhac), style = MaterialTheme.typography.titleSmall)
        Row(horizontalArrangement = Arrangement.spacedBy(TraySpace.xs), modifier = Modifier.fillMaxWidth()) {
            TrayChoice(
                stringResource(R.string.text_bao_thuc),
                mode == "ALARM",
                { onModeChange("ALARM") },
                Modifier.weight(1f)
            )
            TrayChoice(
                stringResource(R.string.text_thong_bao),
                mode == "NOTIFICATION",
                { onModeChange("NOTIFICATION") },
                Modifier.weight(1f)
            )
            TrayChoice(
                "Không nhắc",
                mode == "NONE",
                { onModeChange("NONE") },
                Modifier.weight(1f)
            )
        }
        when (mode) {
            "ALARM" -> {
                Text(
                    "Báo trước (tối đa 60 phút)",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                FlowRow(horizontalArrangement = Arrangement.spacedBy(TraySpace.xs)) {
                    listOf(0, 5, 10, 15, 30, 45, 60).forEach { value ->
                        TrayChoice(
                            if (value == 0) stringResource(R.string.text_dung_gio)
                            else stringResource(R.string.reminder_minutes_count, value),
                            alarmLeadMinutes == value,
                            {
                                onAlarmLeadMinutesChange(value)
                                customLead = if (value > 0) value.toString() else ""
                            }
                        )
                    }
                }
                OutlinedTextField(
                    value = customLead,
                    onValueChange = { value ->
                        val digits = value.filter(Char::isDigit).take(2)
                        customLead = digits
                        val parsed = (digits.toIntOrNull() ?: 0).coerceIn(0, 60)
                        onAlarmLeadMinutesChange(parsed)
                    },
                    label = { Text("Số phút trước (0 - 60)") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
            }
            "NOTIFICATION" -> {
                Text(
                    "Số lần gửi thông báo đúng giờ",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                FlowRow(horizontalArrangement = Arrangement.spacedBy(TraySpace.xs)) {
                    listOf(1, 2, 3, 5).forEach { count ->
                        TrayChoice(
                            "${count} lần",
                            notificationCount == count,
                            {
                                onNotificationCountChange(count)
                                customCount = count.toString()
                            }
                        )
                    }
                }
                OutlinedTextField(
                    value = customCount,
                    onValueChange = { value ->
                        val digits = value.filter(Char::isDigit).take(2)
                        customCount = digits
                        val parsed = (digits.toIntOrNull() ?: 1).coerceIn(1, 20)
                        onNotificationCountChange(parsed)
                    },
                    label = { Text("Số lần thông báo (1 - 20)") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
            }
            else -> {
                // No Reminder: hide all Alarm and Notification controls
            }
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
        Text(stringResource(R.string.text_cac_moc_nhac), style = MaterialTheme.typography.titleSmall)
        rules.sortedWith(compareBy({ it.leadMinutes }, { it.type.name })).forEach { rule ->
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    stringResource(R.string.reminder_type_and_time,
                        stringResource(if (rule.type == ReminderType.ALARM) R.string.text_bao_thuc else R.string.text_thong_bao),
                        if (rule.leadMinutes == 0) stringResource(R.string.reminder_at_time)
                        else stringResource(R.string.reminder_before_minutes, rule.leadMinutes)),
                    modifier = Modifier.weight(1f), style = MaterialTheme.typography.bodyMedium
                )
                TextButton(onClick = { onChange(rules - rule) }) { Text(stringResource(R.string.text_xoa)) }
            }
        }
        Row(horizontalArrangement = Arrangement.spacedBy(TraySpace.sm)) {
            TrayChoice(stringResource(R.string.text_bao_thuc), type == ReminderType.ALARM, { type = ReminderType.ALARM }, Modifier.weight(1f))
            TrayChoice(stringResource(R.string.text_thong_bao), type == ReminderType.NOTIFICATION, { type = ReminderType.NOTIFICATION }, Modifier.weight(1f))
        }
        FlowRow(horizontalArrangement = Arrangement.spacedBy(TraySpace.xs)) {
            listOf(0, 5, 15, 30, 60, 120, 1440).forEach { value ->
                TrayChoice(if (value == 0) stringResource(R.string.text_dung_gio)
                    else stringResource(R.string.reminder_minutes_count, value), minutes == value,
                    { minutes = value; customMinutes = "" })
            }
        }
        OutlinedTextField(
            value = customMinutes,
            onValueChange = { value ->
                customMinutes = value.filter(Char::isDigit).take(5)
                customMinutes.toIntOrNull()?.let { minutes = it }
            },
            label = { Text(stringResource(R.string.text_so_phut_truoc_tuy_chon)) },
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
            singleLine = true,
            modifier = Modifier.fillMaxWidth()
        )
        Button(onClick = {
            val rule = ReminderRule(type, minutes)
            onChange((rules + rule).distinct())
        }) { Text(stringResource(R.string.text_them_moc_nhac)) }
    }
}

@Composable
private fun formatDurationVi(totalMinutes: Int): String {
    if (totalMinutes <= 0) return stringResource(R.string.text_0_phut)
    val days = totalMinutes / 1440
    val hours = (totalMinutes % 1440) / 60
    val mins = totalMinutes % 60
    val parts = mutableListOf<String>()
    if (days > 0) parts.add(stringResource(R.string.duration_days, days))
    if (hours > 0) parts.add(stringResource(R.string.duration_hours, hours))
    if (mins > 0) parts.add(stringResource(R.string.duration_minutes, mins))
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
    val context = LocalContext.current
    val nowMillis = remember(deadlineTimeMillis, reminderType) { System.currentTimeMillis() }
    val maxLeadMinutes = remember(deadlineTimeMillis, nowMillis) {
        deadlineTimeMillis?.let { ((it - nowMillis) / 60_000L).toInt().coerceAtLeast(0) }
    }

    val alarmPresets = listOf(
        0 to stringResource(R.string.text_dung_gio),
        5 to stringResource(R.string.text_5_phut),
        15 to stringResource(R.string.text_15_phut),
        30 to stringResource(R.string.text_30_phut),
        60 to stringResource(R.string.text_1_gio),
        120 to stringResource(R.string.text_2_gio),
        1440 to stringResource(R.string.text_1_ngay)
    )
    val intervalPresets = listOf(0, 5, 10, 15, 30, 60)

    var showCustomAlarm by remember {
        mutableStateOf(leadMinutes !in alarmPresets.map { it.first })
    }
    var customAlarmUnit by remember { mutableStateOf(context.getString(R.string.text_phut)) }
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
                text = stringResource(R.string.text_kieu_nhac_nho),
                style = MaterialTheme.typography.labelMedium,
                fontWeight = FontWeight.SemiBold,
                color = MaterialTheme.colorScheme.onSurface
            )
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(TraySpace.sm)
            ) {
                TrayChoice(
                    label = stringResource(R.string.text_bao_thuc),
                    selected = reminderType == ReminderType.ALARM,
                    onClick = { onReminderTypeChange(ReminderType.ALARM) },
                    modifier = Modifier.weight(1f)
                )
                TrayChoice(
                    label = stringResource(R.string.text_thong_bao),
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
                    text = stringResource(R.string.text_bat_dau_nhac_truoc),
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
                        label = stringResource(R.string.text_tuy_chinh),
                        selected = showCustomAlarm,
                        onClick = {
                            showCustomAlarm = true
                            if (customAlarmText.isBlank()) {
                                customAlarmText = if (leadMinutes > 0) leadMinutes.toString() else "10"
                                customAlarmUnit = context.getString(R.string.text_phut)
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
                        listOf(stringResource(R.string.text_phut), stringResource(R.string.text_gio), stringResource(R.string.text_ngay)).forEach { unit ->
                            TrayChoice(
                                label = unit.replaceFirstChar { it.uppercase() },
                                selected = customAlarmUnit == unit,
                                onClick = {
                                    customAlarmUnit = unit
                                    val rawVal = customAlarmText.toIntOrNull() ?: 0
                                    val multiplier = when (unit) {
                                        context.getString(R.string.text_gio) -> 60
                                        context.getString(R.string.text_ngay) -> 1440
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
                                context.getString(R.string.text_gio) -> 60
                                context.getString(R.string.text_ngay) -> 1440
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
                        label = { Text(stringResource(R.string.reminder_lead_time_custom, customAlarmUnit)) },
                        singleLine = true,
                        isError = alarmExceedsDeadline,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        modifier = Modifier.fillMaxWidth()
                    )
                }

                if (alarmExceedsDeadline && maxLeadMinutes != null) {
                    Text(
                        text = stringResource(R.string.reminder_deadline_limit, formatDurationVi(maxLeadMinutes)),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.error
                    )
                }
        }

        Column(verticalArrangement = Arrangement.spacedBy(TraySpace.xs)) {
            Text(stringResource(R.string.text_khoang_cach_giua_cac_lan_nhac), style = MaterialTheme.typography.labelMedium,
                fontWeight = FontWeight.SemiBold)
            FlowRow(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(TraySpace.xs),
                verticalArrangement = Arrangement.spacedBy(TraySpace.xs)
            ) {
                intervalPresets.forEach { minutes ->
                    TrayChoice(
                        label = if (minutes == 0) stringResource(R.string.text_mot_lan)
                        else stringResource(R.string.reminder_every_minutes, minutes),
                        selected = !showCustomInterval && intervalMinutes == minutes,
                        onClick = {
                            showCustomInterval = false
                            applyInterval(minutes)
                        }
                    )
                }
                TrayChoice(label = stringResource(R.string.text_tuy_chinh), selected = showCustomInterval, onClick = {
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
                        label = { Text(stringResource(R.string.text_so_phut_giua_cac_lan_nhac)) },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                    Button(onClick = {
                        val minutes = customIntervalText.toIntOrNull()?.coerceIn(1, 1440) ?: 10
                        customIntervalText = minutes.toString()
                        applyInterval(minutes)
                    }) { Text(stringResource(R.string.text_luu)) }
                }
            }
            Text(
                text = if (intervalMinutes == 0 || leadMinutes == 0) {
                    stringResource(R.string.reminder_once_summary,
                        if (leadMinutes > 0) stringResource(R.string.alarm_lead_minutes, leadMinutes)
                        else stringResource(R.string.text_dung_gio))
                } else stringResource(R.string.reminder_repeating_summary,
                    formatDurationVi(leadMinutes), formatDurationVi(intervalMinutes)),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.primary
            )
        }
    }
}
