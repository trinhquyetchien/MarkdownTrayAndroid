package com.trinhquyetchien.markdowntray.screens

import com.trinhquyetchien.markdowntray.R

import androidx.compose.ui.res.stringResource
import android.widget.Toast
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.rounded.CalendarToday
import androidx.compose.material.icons.rounded.ExpandLess
import androidx.compose.material.icons.rounded.ExpandMore
import androidx.compose.material.icons.rounded.WarningAmber
import androidx.compose.material.icons.rounded.Whatshot
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CheckboxDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.trinhquyetchien.markdowntray.data.OverdueTask
import com.trinhquyetchien.markdowntray.data.StorageManager
import com.trinhquyetchien.markdowntray.ui.components.TrayTopBar
import com.trinhquyetchien.markdowntray.ui.theme.TraySize
import com.trinhquyetchien.markdowntray.ui.theme.TraySpace
import com.trinhquyetchien.markdowntray.viewmodel.AppViewModelFactory
import com.trinhquyetchien.markdowntray.viewmodel.TodayViewModel

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TodayScreen(
    storageManager: StorageManager,
    modifier: Modifier = Modifier,
    onOpenStreak: () -> Unit = {},
    syncSignal: Int = 0,
    viewModel: TodayViewModel = viewModel(
        factory = AppViewModelFactory(androidx.compose.ui.platform.LocalContext.current, storageManager)
    )
) {
    val context = androidx.compose.ui.platform.LocalContext.current
    val uiState by viewModel.uiState.collectAsState()
    LaunchedEffect(syncSignal) { viewModel.loadContent() }

    val isViewingToday = uiState.selectedDateStr == uiState.todayDateStr

    // Định dạng đầy đủ: stringResource(R.string.text_thu_ngay_dd_thang_mm_nam_yyyy)
    val fullDateTitle = remember(uiState.selectedCalendar.time) {
        val cal = uiState.selectedCalendar
        val dayOfWeek = when (cal.get(java.util.Calendar.DAY_OF_WEEK)) {
            java.util.Calendar.MONDAY -> context.getString(R.string.text_thu_hai)
            java.util.Calendar.TUESDAY -> context.getString(R.string.text_thu_ba)
            java.util.Calendar.WEDNESDAY -> context.getString(R.string.text_thu_tu)
            java.util.Calendar.THURSDAY -> context.getString(R.string.text_thu_nam)
            java.util.Calendar.FRIDAY -> context.getString(R.string.text_thu_sau)
            java.util.Calendar.SATURDAY -> context.getString(R.string.text_thu_bay)
            java.util.Calendar.SUNDAY -> context.getString(R.string.text_chu_nhat)
            else -> ""
        }
        val day = cal.get(java.util.Calendar.DAY_OF_MONTH)
        val month = cal.get(java.util.Calendar.MONTH) + 1
        val year = cal.get(java.util.Calendar.YEAR)
        context.getString(R.string.today_date_heading, dayOfWeek, day, month, year)
    }

    Column(modifier = modifier.fillMaxSize()) {
        TrayTopBar(
            title = {
                Text(if (isViewingToday) stringResource(R.string.text_hom_nay) else stringResource(R.string.text_ghi_chu_hang_ngay),
                    style = MaterialTheme.typography.headlineMedium)
            },
            actions = {
                IconButton(onClick = onOpenStreak) {
                    Icon(
                        imageVector = Icons.Rounded.Whatshot,
                        contentDescription = stringResource(R.string.text_chuoi_hoan_thanh),
                        tint = MaterialTheme.colorScheme.tertiary
                    )
                }
                // Hôm trước
                IconButton(onClick = { viewModel.selectPreviousDay() }) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                        contentDescription = stringResource(R.string.text_ngay_truoc),
                        tint = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }

                // Nút quay về Hôm nay nếu đang xem ngày khác
                if (!isViewingToday) {
                    IconButton(onClick = { viewModel.selectToday() }) {
                        Icon(
                            imageVector = Icons.Rounded.CalendarToday,
                            contentDescription = stringResource(R.string.text_hom_nay),
                            tint = MaterialTheme.colorScheme.primary
                        )
                    }
                }

                // Hôm sau
                IconButton(onClick = { viewModel.selectNextDay() }) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.ArrowForward,
                        contentDescription = stringResource(R.string.text_ngay_sau),
                        tint = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            },
            colors = TopAppBarDefaults.topAppBarColors(
                containerColor = MaterialTheme.colorScheme.background
            )
        )

        Text(fullDateTitle, style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(horizontal = TraySpace.lg, vertical = TraySpace.sm))

        // Overdue Tasks Section (Chỉ hiển thị khi đang xem ngày hôm nay và có task chưa hoàn thành)
        if (isViewingToday && uiState.overdueTasks.isNotEmpty()) {
            OverdueTasksHeader(
                tasks = uiState.overdueTasks,
                isExpanded = uiState.isOverdueExpanded,
                onToggleExpand = { viewModel.toggleOverdueExpanded() },
                onToggleTask = { task, isChecked ->
                    viewModel.toggleOverdueTask(task, isChecked)
                },
                onMoveToToday = { task ->
                    val success = viewModel.moveOverdueTaskToToday(task)
                    if (success) {
                        Toast.makeText(context, context.getString(R.string.text_da_chuyen_task_sang_hom_nay), Toast.LENGTH_SHORT).show()
                    }
                }
            )
        }

        MarkdownViewer(
            title = stringResource(R.string.text_cong_viec_cua_ban),
            rawContent = uiState.rawContent,
            syncInfo = uiState.syncInfo,
            onToggleTask = { lineIndex, isChecked ->
                val success = viewModel.toggleTask(lineIndex, isChecked)
                if (!success) {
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
                    Toast.makeText(context, context.getString(R.string.text_da_luu_ghi_chu), Toast.LENGTH_SHORT).show()
                } else {
                    Toast.makeText(context, context.getString(R.string.text_loi_luu_ghi_chu), Toast.LENGTH_SHORT).show()
                }
            },
            onDeleteTask = { lineIndex ->
                val success = viewModel.deleteTask(lineIndex)
                if (success) {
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
            modifier = Modifier.weight(1f)
        )
    }
}

@Composable
private fun OverdueTasksHeader(
    tasks: List<OverdueTask>,
    isExpanded: Boolean,
    onToggleExpand: () -> Unit,
    onToggleTask: (OverdueTask, Boolean) -> Unit,
    onMoveToToday: (OverdueTask) -> Unit
) {
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = TraySpace.lg, vertical = TraySpace.xs),
        shape = MaterialTheme.shapes.medium,
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        border = androidx.compose.foundation.BorderStroke(1.dp, MaterialTheme.colorScheme.tertiary.copy(alpha = 0.25f))
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable { onToggleExpand() },
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Surface(
                        shape = CircleShape,
                        color = MaterialTheme.colorScheme.tertiary.copy(alpha = 0.15f),
                        modifier = Modifier.size(TraySpace.xxl)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = Icons.Rounded.WarningAmber,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.tertiary,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }
                    Spacer(modifier = Modifier.width(10.dp))
                    Text(
                        text = stringResource(R.string.today_overdue_count, tasks.size),
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                }

                Icon(
                    imageVector = if (isExpanded) Icons.Rounded.ExpandLess else Icons.Rounded.ExpandMore,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(20.dp)
                )
            }

            AnimatedVisibility(
                visible = isExpanded,
                enter = expandVertically(),
                exit = shrinkVertically()
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(max = 200.dp)
                        .verticalScroll(rememberScrollState())
                        .padding(top = TraySpace.md),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    tasks.forEach { task ->
                        Surface(
                            shape = MaterialTheme.shapes.small,
                            color = MaterialTheme.colorScheme.surface,
                            border = androidx.compose.foundation.BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f)),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 10.dp, vertical = 6.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Checkbox(
                                    checked = false,
                                    onCheckedChange = { checked ->
                                        onToggleTask(task, checked)
                                    },
                                    colors = CheckboxDefaults.colors(
                                        uncheckedColor = MaterialTheme.colorScheme.tertiary
                                    )
                                )

                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = task.text,
                                        style = MaterialTheme.typography.bodyMedium,
                                        fontWeight = FontWeight.Medium,
                                        color = MaterialTheme.colorScheme.onSurface
                                    )
                                    Text(
                                        text = task.dateStr,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.tertiary
                                    )
                                }

                                IconButton(
                                    onClick = { onMoveToToday(task) },
                                    modifier = Modifier.size(TraySize.touch)
                                ) {
                                    Icon(
                                        imageVector = Icons.AutoMirrored.Rounded.ArrowForward,
                                        contentDescription = stringResource(R.string.text_chuyen_sang_hom_nay),
                                        tint = MaterialTheme.colorScheme.primary,
                                        modifier = Modifier.size(TraySpace.lg)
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

