package com.trinhquyetchien.markdowntray.streak

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.ChevronLeft
import androidx.compose.material.icons.filled.ChevronRight
import androidx.compose.material.icons.filled.Whatshot
import androidx.compose.material.icons.outlined.RadioButtonUnchecked
import androidx.compose.material3.Card
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import java.time.LocalDate
import java.time.YearMonth
import java.time.format.DateTimeFormatter
import java.util.Locale
import kotlinx.coroutines.launch

/**
 * Parent integration: `StreakScreen(repository = remember { StreakRepository.fromContext(context) })`.
 * The screen owns loading/month selection. Callers may refresh by changing [refreshSignal] after
 * editing a Markdown task or calendar event elsewhere in the app. Pass a new [today] after
 * midnight or a system time-zone/date change.
 */
@Composable
fun StreakScreen(
    repository: StreakRepository,
    modifier: Modifier = Modifier,
    refreshSignal: Int = 0,
    today: LocalDate = LocalDate.now(),
    onBack: (() -> Unit)? = null
) {
    var month by remember { mutableStateOf(YearMonth.from(today)) }
    var selected by remember { mutableStateOf(today) }
    var overview by remember { mutableStateOf<StreakOverview?>(null) }
    var selectedTasks by remember { mutableStateOf<List<StreakTask>>(emptyList()) }
    var error by remember { mutableStateOf<String?>(null) }
    var generation by remember { mutableIntStateOf(0) }
    val scope = rememberCoroutineScope()

    LaunchedEffect(repository, selected, today, refreshSignal, generation) {
        try {
            val result = repository.refresh(today)
            val tasks = repository.tasksOn(selected)
            overview = result
            selectedTasks = tasks
            error = null
        } catch (e: Exception) {
            error = e.message ?: "Không thể tải dữ liệu streak"
        }
    }

    Column(
        modifier = modifier.fillMaxSize().verticalScroll(rememberScrollState())
            .background(MaterialTheme.colorScheme.background).padding(20.dp),
        verticalArrangement = Arrangement.spacedBy(18.dp)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            if (onBack != null) {
                IconButton(onClick = onBack) {
                    Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Quay lại")
                }
            }
            Text("Chuỗi hoàn thành", style = MaterialTheme.typography.headlineSmall,
                fontWeight = FontWeight.Bold)
        }
        if (error != null) {
            Text(error!!, color = MaterialTheme.colorScheme.error)
        }
        val data = overview
        if (data == null) {
            Box(Modifier.fillMaxWidth().height(120.dp), contentAlignment = Alignment.Center) {
                CircularProgressIndicator()
            }
        } else {
            StreakSummary(data)
            StreakCalendar(month, selected, data.days,
                onPrevious = { month = month.minusMonths(1) },
                onNext = { month = month.plusMonths(1) },
                onSelect = { selected = it })
            Text("${selected.dayOfMonth}/${selected.monthValue}/${selected.year}",
                style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
            if (selectedTasks.isEmpty()) {
                Text("Không có công việc trong ngày này", color = MaterialTheme.colorScheme.onSurfaceVariant)
            } else {
                selectedTasks.forEach { task ->
                    Row(
                        modifier = Modifier.fillMaxWidth().clickable(
                            enabled = task.source == StreakTaskSource.CALENDAR &&
                                !selected.isAfter(today) &&
                                (data.days[selected]?.finalized != true ||
                                    task.key in data.days.getValue(selected).calendarKeys)
                        ) {
                            scope.launch {
                                try {
                                    repository.setCalendarCompleted(
                                        task.sourceId,
                                        selected,
                                        !task.completed
                                    )
                                    generation++
                                } catch (e: Exception) {
                                    error = e.message ?: "Không thể cập nhật công việc"
                                }
                            }
                        }.padding(vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            if (task.completed) Icons.Filled.CheckCircle
                            else Icons.Outlined.RadioButtonUnchecked,
                            contentDescription = if (task.completed) "Đã hoàn thành" else "Chưa hoàn thành",
                            tint = if (task.completed) MaterialTheme.colorScheme.primary
                            else MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Spacer(Modifier.width(12.dp))
                        Text(task.title, style = MaterialTheme.typography.bodyLarge)
                    }
                }
            }
            Text(
                "Công việc từ Markdown được đánh dấu trong trang công việc. Lịch sử ngày đã qua được giữ cố định sau khi ghi nhận.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

@Composable
private fun StreakSummary(data: StreakOverview) {
    Card(shape = RoundedCornerShape(24.dp)) {
        Column(Modifier.fillMaxWidth().padding(20.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Filled.Whatshot, contentDescription = null,
                    tint = MaterialTheme.colorScheme.tertiary, modifier = Modifier.size(44.dp))
                Spacer(Modifier.width(12.dp))
                Column {
                    Text("${data.current} ngày", style = MaterialTheme.typography.headlineMedium,
                        fontWeight = FontWeight.Bold)
                    Text("Chuỗi hiện tại", color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
            Text("Hôm nay · ${data.today.completed}/${data.today.total} công việc")
            LinearProgressIndicator(
                progress = { if (data.today.total == 0) 0f else data.today.completed.toFloat() / data.today.total },
                modifier = Modifier.fillMaxWidth()
            )
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                Text("Dài nhất: ${data.longest} ngày")
                Text("Ngày trọn vẹn: ${data.fullyCompletedDays}")
            }
        }
    }
}

@Composable
private fun StreakCalendar(
    month: YearMonth,
    selected: LocalDate,
    days: Map<LocalDate, StreakDay>,
    onPrevious: () -> Unit,
    onNext: () -> Unit,
    onSelect: (LocalDate) -> Unit
) {
    val first = month.atDay(1)
    val gridStart = first.minusDays((first.dayOfWeek.value - 1).toLong())
    val cells = (0 until 42).map { gridStart.plusDays(it.toLong()) }
    Card(shape = RoundedCornerShape(24.dp)) {
        Column(Modifier.fillMaxWidth().padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                IconButton(onClick = onPrevious) {
                    Icon(Icons.Filled.ChevronLeft, contentDescription = "Tháng trước")
                }
                Text(month.format(DateTimeFormatter.ofPattern("MMMM yyyy", Locale.forLanguageTag("vi"))),
                    modifier = Modifier.weight(1f), textAlign = TextAlign.Center,
                    style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
                IconButton(onClick = onNext) {
                    Icon(Icons.Filled.ChevronRight, contentDescription = "Tháng sau")
                }
            }
            Row {
                listOf("T2", "T3", "T4", "T5", "T6", "T7", "CN").forEach {
                    Text(it, Modifier.weight(1f), textAlign = TextAlign.Center,
                        style = MaterialTheme.typography.labelSmall)
                }
            }
            repeat(6) { week ->
                Row {
                    cells.subList(week * 7, week * 7 + 7).forEach { date ->
                        val day = days[date]
                        val active = YearMonth.from(date) == month
                        Column(
                            Modifier.weight(1f).height(62.dp)
                                .background(
                                    if (date == selected) MaterialTheme.colorScheme.primaryContainer
                                    else if (day?.isComplete == true) MaterialTheme.colorScheme.tertiaryContainer
                                    else MaterialTheme.colorScheme.surface,
                                    RoundedCornerShape(10.dp)
                                )
                                .clickable { onSelect(date) }.padding(3.dp),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Text("${date.dayOfMonth}", style = MaterialTheme.typography.labelMedium,
                                color = if (active) MaterialTheme.colorScheme.onSurface
                                else MaterialTheme.colorScheme.onSurfaceVariant)
                            if (active && day != null && day.total > 0) {
                                Text("${day.completed}/${day.total}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant)
                                if (day.isComplete) {
                                    Icon(Icons.Filled.Whatshot, contentDescription = "Hoàn thành",
                                        tint = MaterialTheme.colorScheme.tertiary,
                                        modifier = Modifier.size(14.dp))
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}
