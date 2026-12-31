package com.trinhquyetchien.markdowntray.screens

import com.trinhquyetchien.markdowntray.R

import androidx.compose.ui.res.stringResource
import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.animation.core.tween
import androidx.compose.foundation.layout.*
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.*
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.saveable.rememberSaveableStateHolder
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import com.trinhquyetchien.markdowntray.data.StorageManager
import com.trinhquyetchien.markdowntray.alarm.CalendarAlarmScheduler
import com.trinhquyetchien.markdowntray.widget.WidgetKind
import com.trinhquyetchien.markdowntray.widget.WidgetRenderer
import com.trinhquyetchien.markdowntray.data.ThemeMode
import com.trinhquyetchien.markdowntray.streak.StreakRepository
import com.trinhquyetchien.markdowntray.streak.StreakScreen
import com.trinhquyetchien.markdowntray.ui.theme.TraySize
import com.trinhquyetchien.markdowntray.ui.theme.TrayMotion

private data class TrayDestination(val icon: ImageVector, val selectedIcon: ImageVector, val label: String)
@Composable
fun MainScreen(
    storageManager: StorageManager,
    modifier: Modifier = Modifier,
    requestedTabIndex: Int? = null,
    onRequestedTabConsumed: () -> Unit = {},
    onThemeModeChanged: (ThemeMode) -> Unit = {}
) {
    val context = LocalContext.current
    val destinations = listOf(
        TrayDestination(Icons.Outlined.CheckCircle, Icons.Rounded.CheckCircle, stringResource(R.string.text_hom_nay)),
        TrayDestination(Icons.Outlined.CalendarMonth, Icons.Rounded.CalendarMonth, stringResource(R.string.text_lich)),
        TrayDestination(Icons.Outlined.Alarm, Icons.Rounded.Alarm, stringResource(R.string.text_bao_thuc)),
        TrayDestination(Icons.Outlined.Schedule, Icons.Rounded.Schedule, stringResource(R.string.tab_deadline)),
        TrayDestination(Icons.Outlined.Settings, Icons.Rounded.Settings, stringResource(R.string.text_cai_dat))
    )
    var selectedTabIndex by rememberSaveable { mutableIntStateOf(0) }
    var showStreak by rememberSaveable { mutableStateOf(false) }
    var streakRefreshSignal by remember { mutableIntStateOf(0) }
    var syncSignal by remember { mutableIntStateOf(0) }
    val streakRepository = remember(context) { StreakRepository.fromContext(context) }
    val stateHolder = rememberSaveableStateHolder()

    LaunchedEffect(requestedTabIndex) {
        if (requestedTabIndex != null && requestedTabIndex in destinations.indices) {
            showStreak = false
            selectedTabIndex = requestedTabIndex
            onRequestedTabConsumed()
        }
    }

    BackHandler(enabled = showStreak) {
        showStreak = false
    }

    if (showStreak) {
        Surface(modifier = modifier.fillMaxSize(), color = MaterialTheme.colorScheme.background) {
            Box(Modifier.fillMaxSize().windowInsetsPadding(WindowInsets.safeDrawing)) {
                StreakScreen(
                    repository = streakRepository,
                    refreshSignal = streakRefreshSignal,
                    onBack = { showStreak = false }
                )
            }
        }
        return
    }
    BoxWithConstraints(modifier.fillMaxSize()) {
        val useRail = maxWidth >= TraySize.railBreakpoint
        Row(Modifier.fillMaxSize()) {
            if (useRail) {
                NavigationRail(containerColor = MaterialTheme.colorScheme.surface) {
                    destinations.forEachIndexed { index, item ->
                        NavigationRailItem(
                            selected = selectedTabIndex == index,
                            onClick = { selectedTabIndex = index },
                            icon = { Icon(if (selectedTabIndex == index) item.selectedIcon else item.icon, null) },
                            label = { Text(item.label) }
                        )
                    }
                }
            }
            Scaffold(
                modifier = Modifier.weight(1f).imePadding(),
                containerColor = MaterialTheme.colorScheme.background,
                bottomBar = {
                    if (!useRail) {
                        Column {
                            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                            NavigationBar(containerColor = MaterialTheme.colorScheme.surface, tonalElevation = 0.dp) {
                                destinations.forEachIndexed { index, item ->
                                    NavigationBarItem(
                                        selected = selectedTabIndex == index,
                                        onClick = { selectedTabIndex = index },
                                        icon = {
                                            Icon(if (selectedTabIndex == index) item.selectedIcon else item.icon,
                                                contentDescription = null, modifier = Modifier.size(TraySize.icon))
                                        },
                                        label = { Text(item.label, style = MaterialTheme.typography.labelMedium) },
                                        colors = NavigationBarItemDefaults.colors(
                                            selectedIconColor = MaterialTheme.colorScheme.primary,
                                            selectedTextColor = MaterialTheme.colorScheme.primary,
                                            unselectedIconColor = MaterialTheme.colorScheme.onSurfaceVariant,
                                            unselectedTextColor = MaterialTheme.colorScheme.onSurfaceVariant,
                                            indicatorColor = MaterialTheme.colorScheme.primaryContainer
                                        )
                                    )
                                }
                            }
                        }
                    }
                }
            ) { padding ->
                Box(Modifier.fillMaxSize().padding(padding).consumeWindowInsets(padding), contentAlignment = Alignment.TopCenter) {
                    Box(Modifier.widthIn(max = TraySize.contentMaxWidth).fillMaxSize()) {
                        AnimatedContent(
                            targetState = selectedTabIndex,
                            modifier = Modifier.fillMaxSize(),
                            transitionSpec = {
                                val direction = if (targetState > initialState) 1 else -1
                                (fadeIn(tween(TrayMotion.short)) +
                                    slideInHorizontally(tween(TrayMotion.short)) { it * direction / 10 })
                                    .togetherWith(fadeOut(tween(TrayMotion.short)) +
                                        slideOutHorizontally(tween(TrayMotion.short)) { -it * direction / 10 })
                            },
                            label = stringResource(R.string.text_chuyen_trang)
                        ) { tabIndex ->
                            stateHolder.SaveableStateProvider(tabIndex) {
                                when (tabIndex) {
                                0 -> TodayScreen(
                                    storageManager = storageManager,
                                    syncSignal = syncSignal,
                                    onOpenStreak = {
                                        streakRefreshSignal++
                                        showStreak = true
                                    }
                                )
                                1 -> CalendarScreen(storageManager, syncSignal = syncSignal)
                                2 -> AlarmScreen(storageManager, onOpenDeadline = { selectedTabIndex = 3 }, syncSignal = syncSignal)
                                3 -> DeadlineScreen(storageManager, syncSignal = syncSignal)
                                4 -> SettingsScreen(storageManager, onThemeModeChanged = onThemeModeChanged,
                                    onSync = {
                                        syncSignal++
                                        CalendarAlarmScheduler.scheduleUpcomingAlarms(context, storageManager)
                                        WidgetKind.entries.forEach { WidgetRenderer.updateAll(context, it) }
                                    })
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}
