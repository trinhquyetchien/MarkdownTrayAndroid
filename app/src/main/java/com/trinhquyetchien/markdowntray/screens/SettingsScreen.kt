package com.trinhquyetchien.markdowntray.screens

import com.trinhquyetchien.markdowntray.R

import androidx.compose.ui.res.stringResource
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
                Toast.makeText(context, context.getString(R.string.text_da_chon_thu_muc_note), Toast.LENGTH_SHORT).show()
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
                Toast.makeText(context, context.getString(R.string.text_da_chon_thu_muc_daily), Toast.LENGTH_SHORT).show()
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
                Toast.makeText(context, context.getString(R.string.text_da_chon_tep_deadline), Toast.LENGTH_SHORT).show()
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
                Toast.makeText(context, context.getString(R.string.text_da_chon_tep_calendar), Toast.LENGTH_SHORT).show()
            }
        }
    }

    val scrollState = rememberScrollState()
    var showFilesDialog by remember { mutableStateOf(false) }

    Column(modifier = modifier.fillMaxSize()) {
        TrayTopBar(
            title = {
                Text(
                    text = stringResource(R.string.text_cai_dat),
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
                        Text(stringResource(R.string.text_dong_bo_du_lieu), style = MaterialTheme.typography.titleMedium)
                        Text(stringResource(R.string.text_doc_lai_cac_tep_tren_thiet_bi_va_cap_nhat),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                    Button(onClick = {
                        viewModel.refreshPermission()
                        onSync()
                        Toast.makeText(context, context.getString(R.string.text_da_lam_moi_du_lieu_tren_thiet_bi), Toast.LENGTH_SHORT).show()
                    }) { Text(stringResource(R.string.text_dong_bo)) }
                }
            }

            Surface(
                shape = MaterialTheme.shapes.medium,
                color = MaterialTheme.colorScheme.surfaceContainerLow,
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(Modifier.padding(TraySpace.lg)) {
                    Text(stringResource(R.string.text_giao_dien), style = MaterialTheme.typography.titleMedium)
                    Text(stringResource(R.string.text_chon_che_do_sang_toi_hoac_theo_thiet_bi), style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant)
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(TraySpace.sm)) {
                        listOf(ThemeMode.SYSTEM to stringResource(R.string.text_he_thong), ThemeMode.LIGHT to stringResource(R.string.text_sang), ThemeMode.DARK to stringResource(R.string.text_toi))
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
                            text = stringResource(R.string.text_thu_vien_ghi_chu),
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.SemiBold
                        )
                        Text(
                            text = stringResource(R.string.text_mo_tim_kiem_va_sap_xep_ghi_chu),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.ArrowForward,
                        contentDescription = stringResource(R.string.text_mo),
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
                            Text(stringResource(R.string.text_bat_bao_thuc_toan_man_hinh), style = MaterialTheme.typography.titleMedium)
                            Text(
                                stringResource(R.string.text_cho_phep_man_hinh_bao_thuc_hien_khi_den_gi),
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
                                    Toast.makeText(context, context.getString(R.string.text_khong_mo_duoc_cai_dat_quyen), Toast.LENGTH_SHORT).show()
                                }
                            }
                        ) { Text(stringResource(R.string.text_cap_quyen)) }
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
                            text = if (uiState.hasStoragePermission) stringResource(R.string.text_da_cap_quyen_bo_nho) else stringResource(R.string.text_chua_cap_quyen_bo_nho),
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.SemiBold
                        )
                        Text(
                            text = if (uiState.hasStoragePermission)
                                stringResource(R.string.text_markdown_tray_co_toan_quyen_doc_ghi_du_lie)
                            else
                                stringResource(R.string.text_can_quyen_all_files_access_de_dong_bo_file),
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
                                    Toast.makeText(context, context.getString(R.string.text_khong_mo_duoc_cai_dat_quyen), Toast.LENGTH_SHORT).show()
                                }
                            }
                        ) {
                            Text(stringResource(R.string.text_cap_quyen))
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
                            text = stringResource(R.string.text_duong_dan_syncthing),
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.SemiBold,
                            modifier = Modifier.weight(1f)
                        )
                        Text(if (pathsExpanded) stringResource(R.string.text_thu_gon) else stringResource(R.string.text_mo), style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.primary)
                    }

                    AnimatedVisibility(visible = pathsExpanded) {
                        Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {

                    // 1. Thư mục Note chính
                    OutlinedTextField(
                        value = notesRootDir,
                        onValueChange = { notesRootDir = it },
                        label = { Text(stringResource(R.string.text_thu_muc_note_chinh)) },
                        modifier = Modifier.fillMaxWidth(),
                        shape = MaterialTheme.shapes.small,
                        trailingIcon = {
                            IconButton(onClick = { notesRootFolderLauncher.launch(null) }) {
                                Icon(Icons.Rounded.FolderOpen, contentDescription = stringResource(R.string.text_duyet_thu_muc), tint = MaterialTheme.colorScheme.primary)
                            }
                        }
                    )

                    // 2. Thư mục Daily
                    OutlinedTextField(
                        value = dailyDir,
                        onValueChange = { dailyDir = it },
                        label = { Text(stringResource(R.string.text_thu_muc_daily)) },
                        modifier = Modifier.fillMaxWidth(),
                        shape = MaterialTheme.shapes.small,
                        trailingIcon = {
                            IconButton(onClick = { dailyFolderLauncher.launch(null) }) {
                                Icon(Icons.Rounded.FolderOpen, contentDescription = stringResource(R.string.text_duyet_thu_muc), tint = MaterialTheme.colorScheme.primary)
                            }
                        }
                    )

                    // 3. Tệp Deadline.md
                    OutlinedTextField(
                        value = deadlineFile,
                        onValueChange = { deadlineFile = it },
                        label = { Text(stringResource(R.string.text_tep_deadline)) },
                        modifier = Modifier.fillMaxWidth(),
                        shape = MaterialTheme.shapes.small,
                        trailingIcon = {
                            IconButton(onClick = { deadlineFileLauncher.launch(arrayOf("text/markdown", "text/plain", "*/*")) }) {
                                Icon(Icons.AutoMirrored.Rounded.InsertDriveFile, contentDescription = stringResource(R.string.text_chon_tep), tint = MaterialTheme.colorScheme.primary)
                            }
                        }
                    )

                    // 4. Tệp calendar.json
                    OutlinedTextField(
                        value = calendarFile,
                        onValueChange = { calendarFile = it },
                        label = { Text(stringResource(R.string.text_tep_lich_bieu_calendar_json)) },
                        modifier = Modifier.fillMaxWidth(),
                        shape = MaterialTheme.shapes.small,
                        trailingIcon = {
                            IconButton(onClick = { calendarFileLauncher.launch(arrayOf("application/json", "text/plain", "*/*")) }) {
                                Icon(Icons.AutoMirrored.Rounded.InsertDriveFile, contentDescription = stringResource(R.string.text_chon_tep), tint = MaterialTheme.colorScheme.primary)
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
                                Toast.makeText(context, context.getString(R.string.text_da_dat_lai_duong_dan_mac_dinh), Toast.LENGTH_SHORT).show()
                            },
                            shape = MaterialTheme.shapes.small,
                            modifier = Modifier.weight(1f)
                        ) {
                            Icon(Icons.Rounded.RestartAlt, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(stringResource(R.string.text_mac_dinh))
                        }

                        Button(
                            onClick = {
                                viewModel.savePaths(
                                    notesRootDir = notesRootDir,
                                    dailyDir = dailyDir,
                                    deadlineFile = deadlineFile,
                                    calendarFile = calendarFile
                                )
                                Toast.makeText(context, context.getString(R.string.text_da_luu_cai_dat), Toast.LENGTH_SHORT).show()
                            },
                            shape = MaterialTheme.shapes.small,
                            modifier = Modifier.weight(1f)
                        ) {
                            Icon(Icons.Rounded.Save, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(stringResource(R.string.text_luu))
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
