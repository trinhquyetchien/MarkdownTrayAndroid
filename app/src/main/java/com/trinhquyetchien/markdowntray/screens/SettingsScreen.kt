package com.trinhquyetchien.markdowntray.screens

import android.app.NotificationManager
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.provider.Settings
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.clickable
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.automirrored.rounded.InsertDriveFile
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Folder
import androidx.compose.material.icons.rounded.FolderOpen
import androidx.compose.material.icons.rounded.RestartAlt
import androidx.compose.material.icons.rounded.Save
import androidx.compose.material.icons.rounded.Sync
import androidx.compose.material.icons.rounded.Warning
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.lifecycle.viewmodel.compose.viewModel
import com.trinhquyetchien.markdowntray.data.FilePathUtils
import com.trinhquyetchien.markdowntray.data.StorageManager
import com.trinhquyetchien.markdowntray.data.ThemeMode
import com.trinhquyetchien.markdowntray.ui.components.TrayTopBar
import com.trinhquyetchien.markdowntray.ui.theme.TraySpace
import com.trinhquyetchien.markdowntray.viewmodel.AppViewModelFactory
import com.trinhquyetchien.markdowntray.viewmodel.SettingsViewModel

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun SettingsScreen(
    storageManager: StorageManager,
    modifier: Modifier = Modifier,
    onThemeModeChanged: (ThemeMode) -> Unit = {},
    onSync: () -> Unit = {},
    viewModel: SettingsViewModel = viewModel(
        factory = AppViewModelFactory(LocalContext.current, storageManager)
    )
) {
    val context = LocalContext.current
    val uiState by viewModel.uiState.collectAsState()

    var notesRootDir by remember { mutableStateOf(uiState.notesRootDir) }
    var dailyDir by remember { mutableStateOf(uiState.dailyDir) }
    var deadlineFile by remember { mutableStateOf(uiState.deadlineFile) }
    var calendarFile by remember { mutableStateOf(uiState.calendarFile) }
    var themeMode by remember { mutableStateOf(storageManager.themeMode) }
    var pathsExpanded by remember { mutableStateOf(false) }
    val notificationManager = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
    var canShowFullScreenAlarms by remember {
        mutableStateOf(Build.VERSION.SDK_INT < Build.VERSION_CODES.UPSIDE_DOWN_CAKE ||
            notificationManager.canUseFullScreenIntent())
    }
    val fullScreenPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.StartActivityForResult()
    ) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
            canShowFullScreenAlarms = notificationManager.canUseFullScreenIntent()
        }
    }

    LaunchedEffect(uiState) {
        notesRootDir = uiState.notesRootDir
        dailyDir = uiState.dailyDir
        deadlineFile = uiState.deadlineFile
        calendarFile = uiState.calendarFile
    }

    // Launchers chọn thư mục
    val notesRootFolderLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocumentTree()
    ) { uri: Uri? ->
        if (uri != null) {
            val path = FilePathUtils.getAbsolutePathFromUri(context, uri)
            if (path != null) {
                notesRootDir = path
                viewModel.setNotesRootDir(path)
                Toast.makeText(context, "Đã chọn thư mục Note", Toast.LENGTH_SHORT).show()
            }
        }
    }

    val dailyFolderLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocumentTree()
    ) { uri: Uri? ->
        if (uri != null) {
            val path = FilePathUtils.getAbsolutePathFromUri(context, uri)
            if (path != null) {
                dailyDir = path
                viewModel.setDailyDir(path)
                Toast.makeText(context, "Đã chọn thư mục Daily", Toast.LENGTH_SHORT).show()
            }
        }
    }

    // Launchers chọn tệp (Deadline.md & calendar.json)
    val deadlineFileLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri: Uri? ->
        if (uri != null) {
            val path = FilePathUtils.getAbsolutePathFromUri(context, uri)
            if (path != null) {
                deadlineFile = path
                viewModel.setDeadlineFile(path)
                Toast.makeText(context, "Đã chọn tệp Deadline", Toast.LENGTH_SHORT).show()
            }
        }
    }

    val calendarFileLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri: Uri? ->
        if (uri != null) {
            val path = FilePathUtils.getAbsolutePathFromUri(context, uri)
            if (path != null) {
                calendarFile = path
                viewModel.setCalendarFile(path)
                Toast.makeText(context, "Đã chọn tệp Calendar", Toast.LENGTH_SHORT).show()
            }
        }
    }

    val scrollState = rememberScrollState()
    var showFilesDialog by remember { mutableStateOf(false) }

    Column(modifier = modifier.fillMaxSize()) {
        TrayTopBar(
            title = {
                Text(
                    text = "Cài đặt",
                    style = MaterialTheme.typography.headlineMedium
                )
            },
            colors = TopAppBarDefaults.topAppBarColors(
                containerColor = MaterialTheme.colorScheme.background
            )
        )

        Column(
            modifier = Modifier
                .fillMaxSize()
                .imePadding()
                .verticalScroll(scrollState)
                .padding(TraySpace.lg),
            verticalArrangement = Arrangement.spacedBy(TraySpace.lg)
        ) {
            Surface(
                shape = MaterialTheme.shapes.medium,
                color = MaterialTheme.colorScheme.surfaceContainerLow,
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier.padding(TraySpace.lg),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(Icons.Rounded.Sync, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                    Spacer(modifier = Modifier.width(TraySpace.md))
                    Column(modifier = Modifier.weight(1f)) {
                        Text("Đồng bộ dữ liệu", style = MaterialTheme.typography.titleMedium)
                        Text("Đọc lại các tệp trên thiết bị và cập nhật lịch, báo thức, widget.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                    Button(onClick = {
                        viewModel.refreshPermission()
                        onSync()
                        Toast.makeText(context, "Đã làm mới dữ liệu trên thiết bị", Toast.LENGTH_SHORT).show()
                    }) { Text("Đồng bộ") }
                }
            }

            Surface(
                shape = MaterialTheme.shapes.medium,
                color = MaterialTheme.colorScheme.surfaceContainerLow,
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(Modifier.padding(TraySpace.lg)) {
                    Text("Giao diện", style = MaterialTheme.typography.titleMedium)
                    Text("Chọn chế độ sáng, tối hoặc theo thiết bị", style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant)
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(TraySpace.sm)) {
                        listOf(ThemeMode.SYSTEM to "Hệ thống", ThemeMode.LIGHT to "Sáng", ThemeMode.DARK to "Tối")
                            .forEach { (mode, label) ->
                                FilterChip(
                                    selected = themeMode == mode,
                                    onClick = {
                                        themeMode = mode
                                        storageManager.themeMode = mode
                                        onThemeModeChanged(mode)
                                    },
                                    label = { Text(label) }
                                )
                            }
                    }
                }
            }
            // MỤC MỞ QUẢN LÝ TẬP TIN & THƯ MỤC NOTE
            Surface(
                shape = MaterialTheme.shapes.medium,
                color = MaterialTheme.colorScheme.surfaceContainerLow,
                border = androidx.compose.foundation.BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.35f)),
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable { showFilesDialog = true }
            ) {
                Row(
                    modifier = Modifier.padding(TraySpace.lg),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Surface(
                        shape = CircleShape,
                        color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.7f),
                        modifier = Modifier.size(42.dp)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = Icons.Rounded.Folder,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(22.dp)
                            )
                        }
                    }
                    Spacer(modifier = Modifier.width(14.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Thư viện ghi chú",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.SemiBold
                        )
                        Text(
                            text = "Mở, tìm kiếm và sắp xếp ghi chú",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.ArrowForward,
                        contentDescription = "Mở",
                        tint = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            // Full-screen alarm access on Android 14+.
            if (!canShowFullScreenAlarms) {
                Surface(
                    shape = MaterialTheme.shapes.medium,
                    color = MaterialTheme.colorScheme.surfaceContainerLow,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(TraySpace.lg),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Warning,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.error,
                            modifier = Modifier.padding(end = TraySpace.md)
                        )
                        Column(modifier = Modifier.weight(1f)) {
                            Text("Bật báo thức toàn màn hình", style = MaterialTheme.typography.titleMedium)
                            Text(
                                "Cho phép màn hình báo thức hiện khi đến giờ, kể cả lúc khóa máy.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Spacer(modifier = Modifier.width(TraySpace.sm))
                        Button(
                            shape = MaterialTheme.shapes.small,
                            onClick = {
                                try {
                                    fullScreenPermissionLauncher.launch(
                                        Intent(Settings.ACTION_MANAGE_APP_USE_FULL_SCREEN_INTENT,
                                            Uri.parse("package:${context.packageName}"))
                                    )
                                } catch (_: Exception) {
                                    Toast.makeText(context, "Không mở được cài đặt quyền", Toast.LENGTH_SHORT).show()
                                }
                            }
                        ) { Text("Cấp quyền") }
                    }
                }
            }

            // Permission Card
            Surface(
                shape = MaterialTheme.shapes.medium,
                color = MaterialTheme.colorScheme.surfaceContainerLow,
                border = androidx.compose.foundation.BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.35f)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier.padding(TraySpace.lg),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = if (uiState.hasStoragePermission) Icons.Rounded.CheckCircle else Icons.Rounded.Warning,
                        contentDescription = null,
                        tint = if (uiState.hasStoragePermission) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.error,
                        modifier = Modifier.padding(end = TraySpace.md)
                    )
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = if (uiState.hasStoragePermission) "Đã cấp quyền bộ nhớ" else "Chưa cấp quyền bộ nhớ",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.SemiBold
                        )
                        Text(
                            text = if (uiState.hasStoragePermission)
                                "Markdown Tray có toàn quyền đọc/ghi dữ liệu Syncthing."
                            else
                                "Cần quyền All Files Access để đồng bộ file ngoài ứng dụng.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }

                    if (!uiState.hasStoragePermission) {
                        Spacer(modifier = Modifier.width(TraySpace.sm))
                        Button(
                            shape = MaterialTheme.shapes.small,
                            onClick = {
                                try {
                                    context.startActivity(storageManager.getRequestStoragePermissionIntent())
                                } catch (e: Exception) {
                                    Toast.makeText(context, "Không mở được cài đặt quyền", Toast.LENGTH_SHORT).show()
                                }
                            }
                        ) {
                            Text("Cấp quyền")
                        }
                    }
                }
            }

            // Path Configuration Card with Folder & File Pickers
            Surface(
                shape = MaterialTheme.shapes.medium,
                color = MaterialTheme.colorScheme.surfaceContainerLow,
                border = androidx.compose.foundation.BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.35f)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(TraySpace.lg), verticalArrangement = Arrangement.spacedBy(14.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth().clickable { pathsExpanded = !pathsExpanded },
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(Icons.Rounded.Sync, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                        Spacer(modifier = Modifier.width(TraySpace.sm))
                        Text(
                            text = "Đường dẫn & Syncthing",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.SemiBold,
                            modifier = Modifier.weight(1f)
                        )
                        Text(if (pathsExpanded) "Thu gọn" else "Mở", style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.primary)
                    }

                    AnimatedVisibility(visible = pathsExpanded) {
                        Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {

                    // 1. Thư mục Note chính
                    OutlinedTextField(
                        value = notesRootDir,
                        onValueChange = { notesRootDir = it },
                        label = { Text("Thư mục Note chính") },
                        modifier = Modifier.fillMaxWidth(),
                        shape = MaterialTheme.shapes.small,
                        trailingIcon = {
                            IconButton(onClick = { notesRootFolderLauncher.launch(null) }) {
                                Icon(Icons.Rounded.FolderOpen, contentDescription = "Duyệt thư mục", tint = MaterialTheme.colorScheme.primary)
                            }
                        }
                    )

                    // 2. Thư mục Daily
                    OutlinedTextField(
                        value = dailyDir,
                        onValueChange = { dailyDir = it },
                        label = { Text("Thư mục Daily") },
                        modifier = Modifier.fillMaxWidth(),
                        shape = MaterialTheme.shapes.small,
                        trailingIcon = {
                            IconButton(onClick = { dailyFolderLauncher.launch(null) }) {
                                Icon(Icons.Rounded.FolderOpen, contentDescription = "Duyệt thư mục", tint = MaterialTheme.colorScheme.primary)
                            }
                        }
                    )

                    // 3. Tệp Deadline.md
                    OutlinedTextField(
                        value = deadlineFile,
                        onValueChange = { deadlineFile = it },
                        label = { Text("Tệp Deadline") },
                        modifier = Modifier.fillMaxWidth(),
                        shape = MaterialTheme.shapes.small,
                        trailingIcon = {
                            IconButton(onClick = { deadlineFileLauncher.launch(arrayOf("text/markdown", "text/plain", "*/*")) }) {
                                Icon(Icons.AutoMirrored.Rounded.InsertDriveFile, contentDescription = "Chọn tệp", tint = MaterialTheme.colorScheme.primary)
                            }
                        }
                    )

                    // 4. Tệp calendar.json
                    OutlinedTextField(
                        value = calendarFile,
                        onValueChange = { calendarFile = it },
                        label = { Text("Tệp Lịch biểu (calendar.json)") },
                        modifier = Modifier.fillMaxWidth(),
                        shape = MaterialTheme.shapes.small,
                        trailingIcon = {
                            IconButton(onClick = { calendarFileLauncher.launch(arrayOf("application/json", "text/plain", "*/*")) }) {
                                Icon(Icons.AutoMirrored.Rounded.InsertDriveFile, contentDescription = "Chọn tệp", tint = MaterialTheme.colorScheme.primary)
                            }
                        }
                    )

                    // Action Buttons (Save & Reset)
                    FlowRow(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(TraySpace.sm)
                    ) {
                        OutlinedButton(
                            onClick = {
                                viewModel.resetToDefaults()
                                Toast.makeText(context, "Đã đặt lại đường dẫn mặc định", Toast.LENGTH_SHORT).show()
                            },
                            shape = MaterialTheme.shapes.small,
                            modifier = Modifier.weight(1f)
                        ) {
                            Icon(Icons.Rounded.RestartAlt, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Mặc định")
                        }

                        Button(
                            onClick = {
                                viewModel.savePaths(
                                    notesRootDir = notesRootDir,
                                    dailyDir = dailyDir,
                                    deadlineFile = deadlineFile,
                                    calendarFile = calendarFile
                                )
                                Toast.makeText(context, "Đã lưu cài đặt", Toast.LENGTH_SHORT).show()
                            },
                            shape = MaterialTheme.shapes.small,
                            modifier = Modifier.weight(1f)
                        ) {
                            Icon(Icons.Rounded.Save, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Lưu")
                        }
                    }
                        }
                    }
                }
            }
        }
    }

    // Modal xem Quản lý Tập tin & Thư mục Note
    if (showFilesDialog) {
        Dialog(
            onDismissRequest = { showFilesDialog = false },
            properties = DialogProperties(usePlatformDefaultWidth = false)
        ) {
            NotesListScreen(
                storageManager = storageManager,
                onClose = { showFilesDialog = false },
                modifier = Modifier.safeDrawingPadding().imePadding()
            )
        }
    }
}
