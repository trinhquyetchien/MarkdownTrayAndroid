package com.trinhquyetchien.markdowntray

import androidx.compose.ui.res.stringResource
import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.ui.Alignment
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.Icon
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.FolderOpen
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import com.trinhquyetchien.markdowntray.alarm.CalendarAlarmScheduler
import com.trinhquyetchien.markdowntray.data.StorageManager
import com.trinhquyetchien.markdowntray.data.ThemeMode
import com.trinhquyetchien.markdowntray.screens.MainScreen
import com.trinhquyetchien.markdowntray.ui.theme.MarkdownTrayTheme

class MainActivity : ComponentActivity() {
    companion object {
        const val EXTRA_TAB_INDEX = "extra_tab_index"
    }

    private lateinit var storageManager: StorageManager
    private var requestedTabIndex by mutableStateOf<Int?>(null)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        requestedTabIndex = intent?.getIntExtra(EXTRA_TAB_INDEX, -1)?.takeIf { it in 0..4 }
        storageManager = StorageManager(applicationContext)

        // Initialize calendar notification channel and alarms
        CalendarAlarmScheduler.createNotificationChannel(applicationContext)
        CalendarAlarmScheduler.scheduleUpcomingAlarms(applicationContext, storageManager)

        setContent {
            var themeMode by remember { mutableStateOf(storageManager.themeMode) }
            val systemDark = isSystemInDarkTheme()
            MarkdownTrayTheme(darkTheme = when (themeMode) {
                ThemeMode.SYSTEM -> systemDark
                ThemeMode.LIGHT -> false
                ThemeMode.DARK -> true
            }) {
                Surface(
                    modifier = Modifier.fillMaxSize(),
                    color = MaterialTheme.colorScheme.background
                ) {
                    AppRoot(
                        storageManager = storageManager,
                        requestedTabIndex = requestedTabIndex,
                        onRequestedTabConsumed = { requestedTabIndex = null },
                        onThemeModeChanged = { themeMode = it }
                    )
                }
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        requestedTabIndex = intent.getIntExtra(EXTRA_TAB_INDEX, -1).takeIf { it in 0..4 }
    }
}

@Composable
private fun AppRoot(
    storageManager: StorageManager,
    requestedTabIndex: Int?,
    onRequestedTabConsumed: () -> Unit,
    onThemeModeChanged: (ThemeMode) -> Unit
) {
    val context = LocalContext.current
    var hasStoragePermission by remember { mutableStateOf(storageManager.hasStoragePermission()) }
    var showStorageDialog by remember { mutableStateOf(!hasStoragePermission) }

    // Android 13+ Notification Permission Launcher
    val notificationPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { _ -> }

    LaunchedEffect(Unit) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            val isGranted = ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.POST_NOTIFICATIONS
            ) == PackageManager.PERMISSION_GRANTED
            if (!isGranted) {
                notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
            }
        }
    }

    MainScreen(
        storageManager = storageManager,
        requestedTabIndex = requestedTabIndex,
        onRequestedTabConsumed = onRequestedTabConsumed,
        onThemeModeChanged = onThemeModeChanged
    )

    // First Launch Storage Access Dialog
    if (showStorageDialog && !hasStoragePermission) {
        AlertDialog(
            onDismissRequest = { showStorageDialog = false },
            shape = MaterialTheme.shapes.extraLarge,
            containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
            title = {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Surface(
                        modifier = Modifier.size(44.dp),
                        shape = MaterialTheme.shapes.medium,
                        color = MaterialTheme.colorScheme.primaryContainer
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.FolderOpen,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onPrimaryContainer,
                            modifier = Modifier.padding(10.dp)
                        )
                    }
                    Text(
                        text = stringResource(R.string.text_ket_noi_thu_muc_ghi_chu),
                        style = MaterialTheme.typography.titleLarge
                    )
                }
            },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = stringResource(R.string.text_cho_phep_markdown_tray_doc_ghi_va_dong_bo)
                    )
                    Text(
                        text = stringResource(R.string.text_ban_co_the_cap_quyen_ngay_hoac_tiep_tuc_th),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        showStorageDialog = false
                        try {
                            context.startActivity(storageManager.getRequestStoragePermissionIntent())
                        } catch (e: Exception) {
                            e.printStackTrace()
                        }
                    }
                ) {
                    Icon(Icons.Rounded.FolderOpen, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.size(8.dp))
                    Text(stringResource(R.string.text_cap_quyen_ngay))
                }
            },
            dismissButton = {
                TextButton(onClick = { showStorageDialog = false }) {
                    Text(stringResource(R.string.text_de_sau))
                }
            }
        )
    }
}
