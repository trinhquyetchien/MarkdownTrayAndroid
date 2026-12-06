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
    modifier: Modifier = Modifier
) {
    val leadPresets = listOf(0, 5, 15, 30, 60)
    val intervalPresets = listOf(0, 5, 10, 15, 30, 60)
    val countPresets = listOf(2, 3, 5, 10)

    var showCustomLead by remember(leadMinutes) { mutableStateOf(leadMinutes !in leadPresets) }
    var customLeadText by remember(leadMinutes) { mutableStateOf(if (leadMinutes > 0) leadMinutes.toString() else "") }

    var showCustomInterval by remember(intervalMinutes) { mutableStateOf(intervalMinutes !in intervalPresets) }
    var customIntervalText by remember(intervalMinutes) { mutableStateOf(if (intervalMinutes > 0) intervalMinutes.toString() else "") }

    var showCustomCount by remember(repeatCount) { mutableStateOf(repeatCount > 1 && repeatCount !in countPresets) }
    var customCountText by remember(repeatCount) { mutableStateOf(if (repeatCount > 1) repeatCount.toString() else "2") }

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
                    onClick = { onReminderTypeChange(ReminderType.NOTIFICATION) },
                    modifier = Modifier.weight(1f)
                )
            }
        }

        // 2. Nhắc trước bao nhiêu phút
        Column(verticalArrangement = Arrangement.spacedBy(TraySpace.xs)) {
            Text(
                text = "Nhắc trước (phút):",
                style = MaterialTheme.typography.labelMedium,
                fontWeight = FontWeight.SemiBold,
                color = MaterialTheme.colorScheme.onSurface
            )
            FlowRow(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(TraySpace.xs),
                verticalArrangement = Arrangement.spacedBy(TraySpace.xs)
            ) {
                listOf(0 to "Đúng giờ", 5 to "5 phút", 15 to "15 phút", 30 to "30 phút", 60 to "60 phút").forEach { (mins, label) ->
                    TrayChoice(
                        label = label,
                        selected = !showCustomLead && leadMinutes == mins,
                        onClick = {
                            showCustomLead = false
                            onLeadMinutesChange(mins)
                            if (mins == 0 && untilDue) onUntilDueChange(false)
                        }
                    )
                }
                TrayChoice(
                    label = "Tùy chỉnh",
                    selected = showCustomLead,
                    onClick = {
                        showCustomLead = true
                        if (customLeadText.isBlank()) customLeadText = if (leadMinutes > 0) leadMinutes.toString() else "10"
                        onLeadMinutesChange(customLeadText.toIntOrNull()?.coerceAtLeast(1) ?: 10)
                    }
                )
            }
            if (showCustomLead) {
                OutlinedTextField(
                    value = customLeadText,
                    onValueChange = { raw ->
                        val digits = raw.filter { it.isDigit() }.take(4)
                        customLeadText = digits
                        onLeadMinutesChange(digits.toIntOrNull()?.coerceAtLeast(0) ?: 0)
                    },
                    label = { Text("Số phút nhắc trước") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    modifier = Modifier.fillMaxWidth()
                )
            }
        }

        // 3. Cách nhau bao lâu nhắc 1 lần
        Column(verticalArrangement = Arrangement.spacedBy(TraySpace.xs)) {
            Text(
                text = "Cách nhau bao lâu nhắc 1 lần:",
                style = MaterialTheme.typography.labelMedium,
                fontWeight = FontWeight.SemiBold,
                color = MaterialTheme.colorScheme.onSurface
            )
            FlowRow(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(TraySpace.xs),
                verticalArrangement = Arrangement.spacedBy(TraySpace.xs)
            ) {
                listOf(0 to "Không lặp", 5 to "5 phút", 10 to "10 phút", 15 to "15 phút", 30 to "30 phút", 60 to "60 phút").forEach { (mins, label) ->
                    TrayChoice(
                        label = label,
                        selected = !showCustomInterval && intervalMinutes == mins,
                        onClick = {
                            showCustomInterval = false
                            onIntervalChange(mins)
                            if (mins > 0 && repeatCount < 2) {
                                onRepeatCountChange(3)
                            } else if (mins == 0) {
                                onRepeatCountChange(1)
                                if (untilDue) onUntilDueChange(false)
                            }
                        }
                    )
                }
                TrayChoice(
                    label = "Tùy chỉnh",
                    selected = showCustomInterval,
                    onClick = {
                        showCustomInterval = true
                        if (customIntervalText.isBlank()) customIntervalText = if (intervalMinutes > 0) intervalMinutes.toString() else "10"
                        val parsed = customIntervalText.toIntOrNull()?.coerceAtLeast(1) ?: 10
                        onIntervalChange(parsed)
                        if (repeatCount < 2) onRepeatCountChange(3)
                    }
                )
            }
            if (showCustomInterval) {
                OutlinedTextField(
                    value = customIntervalText,
                    onValueChange = { raw ->
                        val digits = raw.filter { it.isDigit() }.take(4)
                        customIntervalText = digits
                        val parsed = digits.toIntOrNull()?.coerceAtLeast(0) ?: 0
                        onIntervalChange(parsed)
                        if (parsed > 0 && repeatCount < 2) onRepeatCountChange(3)
                    },
                    label = { Text("Khoảng cách lặp (phút)") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    modifier = Modifier.fillMaxWidth()
                )
            }
        }

        // 4. Số lần nhắc hoặc nhắc cho tới khi tới hạn
        if (intervalMinutes > 0) {
            if (leadMinutes > 0) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(TraySpace.sm)
                ) {
                    TrayChoice(
                        label = "Theo số lần",
                        selected = !untilDue,
                        onClick = { onUntilDueChange(false) },
                        modifier = Modifier.weight(1f)
                    )
                    TrayChoice(
                        label = untilDueLabel,
                        selected = untilDue,
                        onClick = { onUntilDueChange(true) },
                        modifier = Modifier.weight(1f)
                    )
                }
            }

            if (untilDue && leadMinutes > 0) {
                val approxCount = (leadMinutes / intervalMinutes) + 1
                Text(
                    text = "Sẽ nhắc $approxCount lần, bắt đầu trước ${leadMinutes}p và lặp mỗi ${intervalMinutes}p cho tới hạn.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.primary
                )
            } else {
                Column(verticalArrangement = Arrangement.spacedBy(TraySpace.xs)) {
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
                                    onRepeatCountChange(count)
                                }
                            )
                        }
                        TrayChoice(
                            label = "Tùy chỉnh",
                            selected = showCustomCount,
                            onClick = {
                                showCustomCount = true
                                if (customCountText.isBlank()) customCountText = repeatCount.coerceAtLeast(2).toString()
                                onRepeatCountChange(customCountText.toIntOrNull()?.coerceAtLeast(2) ?: 2)
                            }
                        )
                    }
                    if (showCustomCount) {
                        OutlinedTextField(
                            value = customCountText,
                            onValueChange = { raw ->
                                val digits = raw.filter { it.isDigit() }.take(3)
                                customCountText = digits
                                onRepeatCountChange(digits.toIntOrNull()?.coerceAtLeast(1) ?: 1)
                            },
                            label = { Text("Số lần nhắc") },
                            singleLine = true,
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                }
            }
        }
    }
}
