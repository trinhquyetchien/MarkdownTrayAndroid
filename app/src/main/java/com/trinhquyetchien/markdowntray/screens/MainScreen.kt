package com.trinhquyetchien.markdowntray.screens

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
import androidx.compose.ui.unit.dp
import com.trinhquyetchien.markdowntray.data.StorageManager
import com.trinhquyetchien.markdowntray.ui.theme.TraySize

private data class TrayDestination(val icon: ImageVector, val selectedIcon: ImageVector, val label: String)
private val destinations = listOf(
    TrayDestination(Icons.Outlined.CheckCircle, Icons.Rounded.CheckCircle, "Hôm nay"),
    TrayDestination(Icons.Outlined.CalendarMonth, Icons.Rounded.CalendarMonth, "Lịch"),
    TrayDestination(Icons.Outlined.Alarm, Icons.Rounded.Alarm, "Báo thức"),
    TrayDestination(Icons.Outlined.Schedule, Icons.Rounded.Schedule, "Deadline"),
    TrayDestination(Icons.Outlined.Settings, Icons.Rounded.Settings, "Cài đặt")
)

@Composable
fun MainScreen(storageManager: StorageManager, modifier: Modifier = Modifier) {
    var selectedTabIndex by rememberSaveable { mutableIntStateOf(0) }
    val stateHolder = rememberSaveableStateHolder()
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
                        stateHolder.SaveableStateProvider(selectedTabIndex) {
                            when (selectedTabIndex) {
                                0 -> TodayScreen(storageManager)
                                1 -> CalendarScreen(storageManager)
                                2 -> AlarmScreen(storageManager)
                                3 -> DeadlineScreen(storageManager)
                                4 -> SettingsScreen(storageManager)
                            }
                        }
                    }
                }
            }
        }
    }
}
