package com.trinhquyetchien.markdowntray.screens

import com.trinhquyetchien.markdowntray.R

import androidx.compose.ui.res.stringResource
import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.CreateNewFolder
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Description
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Folder
import androidx.compose.material.icons.rounded.FolderSpecial
import androidx.compose.material.icons.rounded.MoreVert
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.AssistChip
import androidx.compose.material3.AssistChipDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TextFieldDefaults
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.lifecycle.viewmodel.compose.viewModel
import com.trinhquyetchien.markdowntray.data.StorageManager
import com.trinhquyetchien.markdowntray.ui.components.TrayEmptyState
import com.trinhquyetchien.markdowntray.ui.components.TrayTopBar
import com.trinhquyetchien.markdowntray.ui.theme.TraySize
import com.trinhquyetchien.markdowntray.ui.theme.TraySpace
import com.trinhquyetchien.markdowntray.viewmodel.AppViewModelFactory
import com.trinhquyetchien.markdowntray.viewmodel.NotesListViewModel
import java.io.File

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun NotesListScreen(
    storageManager: StorageManager,
    modifier: Modifier = Modifier,
    onClose: (() -> Unit)? = null,
    viewModel: NotesListViewModel = viewModel(
        factory = AppViewModelFactory(LocalContext.current, storageManager)
    )
) {
    val context = LocalContext.current
    val uiState by viewModel.uiState.collectAsState()
    LaunchedEffect(Unit) {
        viewModel.refreshList()
        viewModel.refreshActiveNote()
    }

    // Handle Back Press to navigate up directories if inside subfolder or close modal
    BackHandler(enabled = uiState.currentFolder.absolutePath != uiState.rootFolder.absolutePath || onClose != null) {
        if (uiState.currentFolder.absolutePath != uiState.rootFolder.absolutePath) {
            viewModel.navigateUp()
        } else {
            onClose?.invoke()
        }
    }

    Scaffold(
        modifier = modifier.fillMaxSize(),
        topBar = {
            TrayTopBar(
                title = {
                    Column {
                        Text(
                            text = if (uiState.currentFolder.absolutePath == uiState.rootFolder.absolutePath) stringResource(R.string.text_thu_vien)
                            else uiState.currentFolder.name,
                            style = MaterialTheme.typography.titleLarge
                        )
                        Text(
                            text = uiState.currentFolder.absolutePath.replace(StorageManager.DEFAULT_STORAGE_ROOT, "~"),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                },
                navigationIcon = {
                    if (uiState.currentFolder.absolutePath != uiState.rootFolder.absolutePath) {
                        IconButton(onClick = { viewModel.navigateUp() }) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                                contentDescription = stringResource(R.string.text_quay_lai),
                                tint = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    } else if (onClose != null) {
                        IconButton(onClick = onClose) {
                            Icon(
                                imageVector = Icons.Rounded.Close,
                                contentDescription = stringResource(R.string.text_dong),
                                tint = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                },
                actions = {
                    // New Folder Button
                    IconButton(onClick = { viewModel.setShowNewFolderDialog(true) }) {
                        Icon(
                            imageVector = Icons.Rounded.CreateNewFolder,
                            contentDescription = stringResource(R.string.text_tao_thu_muc),
                            tint = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.background
                )
            )
        },
        floatingActionButton = {
            FloatingActionButton(
                onClick = { viewModel.setShowNewFileDialog(true) },
                shape = CircleShape,
                containerColor = MaterialTheme.colorScheme.primary,
                contentColor = MaterialTheme.colorScheme.onPrimary
            ) {
                Icon(Icons.Rounded.Add, contentDescription = stringResource(R.string.text_tao_ghi_chu_moi))
            }
        }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
        ) {
            // Search Bar
            OutlinedTextField(
                value = uiState.searchQuery,
                onValueChange = { viewModel.setSearchQuery(it) },
                placeholder = { Text(stringResource(R.string.text_tim_kiem_ghi_chu), style = MaterialTheme.typography.bodyMedium) },
                leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null, tint = MaterialTheme.colorScheme.onSurfaceVariant) },
                trailingIcon = {
                    if (uiState.searchQuery.isNotEmpty()) {
                        IconButton(onClick = { viewModel.setSearchQuery("") }) {
                            Icon(Icons.Rounded.Close, contentDescription = stringResource(R.string.text_xoa_tim_kiem), tint = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                    }
                },
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = TraySpace.lg, vertical = 6.dp),
                shape = MaterialTheme.shapes.medium,
                singleLine = true,
                colors = TextFieldDefaults.colors(
                    focusedContainerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
                    unfocusedContainerColor = MaterialTheme.colorScheme.surfaceContainerLow,
                    focusedIndicatorColor = MaterialTheme.colorScheme.primary,
                    unfocusedIndicatorColor = Color.Transparent
                )
            )

            // Thanh duyệt nhanh các thư mục có trong thư mục chính (Note)
            if (uiState.subfolders.isNotEmpty()) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState())
                        .padding(horizontal = TraySpace.lg, vertical = TraySpace.xs),
                    horizontalArrangement = Arrangement.spacedBy(TraySpace.sm)
                ) {
                    // Chip thư mục gốc
                    val isRoot = uiState.currentFolder.absolutePath == uiState.rootFolder.absolutePath
                    AssistChip(
                        onClick = { viewModel.navigateToFolder(uiState.rootFolder) },
                        label = { Text(stringResource(R.string.text_tat_ca), fontWeight = if (isRoot) FontWeight.Bold else FontWeight.Normal) },
                        shape = MaterialTheme.shapes.small,
                        leadingIcon = {
                            Icon(
                                imageVector = Icons.Rounded.FolderSpecial,
                                contentDescription = null,
                                tint = if (isRoot) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(TraySpace.lg)
                            )
                        },
                        colors = AssistChipDefaults.assistChipColors(
                            containerColor = if (isRoot) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surfaceContainerLow
                        ),
                        border = AssistChipDefaults.assistChipBorder(
                            enabled = true,
                            borderColor = if (isRoot) MaterialTheme.colorScheme.primary.copy(alpha = 0.4f) else MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f)
                        )
                    )

                    // Các thư mục con có trong thư mục chính Note (Daily, Deadline, Projects,...)
                    uiState.subfolders.forEach { dir ->
                        val isCurrent = uiState.currentFolder.absolutePath == dir.absolutePath
                        AssistChip(
                            onClick = { viewModel.navigateToFolder(dir) },
                            label = { Text(dir.name, fontWeight = if (isCurrent) FontWeight.SemiBold else FontWeight.Normal) },
                            shape = MaterialTheme.shapes.small,
                            leadingIcon = {
                                Icon(
                                    imageVector = Icons.Rounded.Folder,
                                    contentDescription = null,
                                    tint = if (isCurrent) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.size(TraySpace.lg)
                                )
                            },
                            colors = AssistChipDefaults.assistChipColors(
                                containerColor = if (isCurrent) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surfaceContainerLow
                            ),
                            border = AssistChipDefaults.assistChipBorder(
                                enabled = true,
                                borderColor = if (isCurrent) MaterialTheme.colorScheme.primary.copy(alpha = 0.4f) else MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f)
                            )
                        )
                    }
                }
            }

            // File & Folder List
            LazyColumn(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth(),
                contentPadding = PaddingValues(start = TraySpace.lg, end = TraySpace.lg, top = TraySpace.sm, bottom = TraySize.listBottom),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                if (uiState.filesAndDirs.isEmpty()) {
                    item {
                        TrayEmptyState(Icons.Rounded.Folder,
                            if (uiState.searchQuery.isEmpty()) stringResource(R.string.text_thu_muc_trong) else stringResource(R.string.text_khong_tim_thay_ghi_chu),
                            if (uiState.searchQuery.isEmpty()) stringResource(R.string.text_cham_de_tao_ghi_chu_dau_tien) else stringResource(R.string.text_thu_mot_ten_khac_hoac_xoa_bo_loc_tim_kiem))
                    }
                } else {
                    items(uiState.filesAndDirs, key = { it.absolutePath }) { file ->
                        FileOrFolderItem(
                            file = file,
                            storageManager = storageManager,
                            onClick = {
                                if (file.isDirectory) {
                                    viewModel.navigateToFolder(file)
                                } else {
                                    viewModel.openNote(file)
                                }
                            },
                            onRename = { viewModel.setTargetItemForRename(file) },
                            onDelete = { viewModel.setTargetItemForDelete(file) }
                        )
                    }
                }
            }
        }
    }

    // Modal Viewer Dialog for Active Note
    if (uiState.activeNoteFile != null) {
        val file = uiState.activeNoteFile!!
        Dialog(
            onDismissRequest = { viewModel.closeActiveNote() },
            properties = DialogProperties(usePlatformDefaultWidth = false)
        ) {
            Scaffold(
                modifier = Modifier.imePadding(),
                topBar = {
                    TrayTopBar(
                        title = {
                            Text(file.nameWithoutExtension, style = MaterialTheme.typography.titleMedium)
                        },
                        navigationIcon = {
                            IconButton(onClick = { viewModel.closeActiveNote() }) {
                                Icon(Icons.Rounded.Close, contentDescription = stringResource(R.string.text_dong), tint = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                        },
                        colors = TopAppBarDefaults.topAppBarColors(
                            containerColor = MaterialTheme.colorScheme.background
                        )
                    )
                }
            ) { dialogPadding ->
                MarkdownViewer(
                    title = file.nameWithoutExtension,
                    rawContent = uiState.activeNoteContent,
                    syncInfo = uiState.activeNoteSyncInfo,
                    onToggleTask = { lineIndex, isChecked ->
                        viewModel.toggleTask(lineIndex, isChecked)
                    },
                    onAddTask = { taskText ->
                        viewModel.addTask(taskText)
                    },
                    onSaveRawContent = { newContent ->
                        val success = viewModel.saveRawContent(newContent)
                        if (success) {
                            Toast.makeText(context, context.getString(R.string.text_da_luu_ghi_chu), Toast.LENGTH_SHORT).show()
                        }
                    },
                    onDeleteTask = { lineIndex ->
                        viewModel.deleteTask(lineIndex)
                    },
                    onUpdateTaskText = { lineIndex, newText ->
                        viewModel.updateTaskText(lineIndex, newText)
                    },
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(dialogPadding).consumeWindowInsets(dialogPadding)
                )
            }
        }
    }

    // Dialog Create New Note
    if (uiState.showNewFileDialog) {
        var noteTitle by remember { mutableStateOf("") }
        AlertDialog(
            onDismissRequest = { viewModel.setShowNewFileDialog(false) },
            title = { Text(stringResource(R.string.text_tao_ghi_chu_moi), fontWeight = FontWeight.SemiBold) },
            shape = MaterialTheme.shapes.large,
            text = {
                OutlinedTextField(
                    value = noteTitle,
                    onValueChange = { noteTitle = it },
                    label = { Text(stringResource(R.string.text_ten_ghi_chu)) },
                    placeholder = { Text(stringResource(R.string.text_vi_du_kehoachtuan)) },
                    modifier = Modifier.fillMaxWidth(),
                    shape = MaterialTheme.shapes.small,
                    singleLine = true
                )
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        if (noteTitle.isNotBlank()) {
                            val success = viewModel.createNote(noteTitle.trim())
                            if (!success) {
                                Toast.makeText(context, context.getString(R.string.text_loi_tao_file), Toast.LENGTH_SHORT).show()
                            }
                            viewModel.setShowNewFileDialog(false)
                        }
                    }
                ) {
                    Text(stringResource(R.string.text_tao), fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary)
                }
            },
            dismissButton = {
                TextButton(onClick = { viewModel.setShowNewFileDialog(false) }) {
                    Text(stringResource(R.string.text_huy))
                }
            }
        )
    }

    // Dialog Create New Folder
    if (uiState.showNewFolderDialog) {
        var folderName by remember { mutableStateOf("") }
        AlertDialog(
            onDismissRequest = { viewModel.setShowNewFolderDialog(false) },
            title = { Text(stringResource(R.string.text_tao_thu_muc_moi), fontWeight = FontWeight.SemiBold) },
            shape = MaterialTheme.shapes.large,
            text = {
                OutlinedTextField(
                    value = folderName,
                    onValueChange = { folderName = it },
                    label = { Text(stringResource(R.string.text_ten_thu_muc)) },
                    placeholder = { Text(stringResource(R.string.text_vi_du_projecta)) },
                    modifier = Modifier.fillMaxWidth(),
                    shape = MaterialTheme.shapes.small,
                    singleLine = true
                )
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        if (folderName.isNotBlank()) {
                            val success = viewModel.createFolder(folderName.trim())
                            if (success) {
                                Toast.makeText(context, context.getString(R.string.text_da_tao_thu_muc), Toast.LENGTH_SHORT).show()
                            } else {
                                Toast.makeText(context, context.getString(R.string.text_khong_the_tao_thu_muc), Toast.LENGTH_SHORT).show()
                            }
                            viewModel.setShowNewFolderDialog(false)
                        }
                    }
                ) {
                    Text(stringResource(R.string.text_tao), fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary)
                }
            },
            dismissButton = {
                TextButton(onClick = { viewModel.setShowNewFolderDialog(false) }) {
                    Text(stringResource(R.string.text_huy))
                }
            }
        )
    }

    // Dialog Rename
    if (uiState.targetItemForRename != null) {
        val target = uiState.targetItemForRename!!
        var newName by remember { mutableStateOf(target.name) }
        AlertDialog(
            onDismissRequest = { viewModel.setTargetItemForRename(null) },
            title = { Text(stringResource(R.string.text_doi_ten), fontWeight = FontWeight.SemiBold) },
            shape = MaterialTheme.shapes.large,
            text = {
                OutlinedTextField(
                    value = newName,
                    onValueChange = { newName = it },
                    label = { Text(stringResource(R.string.text_ten_moi)) },
                    modifier = Modifier.fillMaxWidth(),
                    shape = MaterialTheme.shapes.small,
                    singleLine = true
                )
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        if (newName.isNotBlank() && newName != target.name) {
                            val success = viewModel.renameItem(target, newName)
                            if (success) {
                                Toast.makeText(context, context.getString(R.string.text_da_doi_ten), Toast.LENGTH_SHORT).show()
                            } else {
                                Toast.makeText(context, context.getString(R.string.text_loi_doi_ten), Toast.LENGTH_SHORT).show()
                            }
                            viewModel.setTargetItemForRename(null)
                        }
                    }
                ) {
                    Text(stringResource(R.string.text_luu), fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary)
                }
            },
            dismissButton = {
                TextButton(onClick = { viewModel.setTargetItemForRename(null) }) {
                    Text(stringResource(R.string.text_huy))
                }
            }
        )
    }

    // Dialog Delete Confirm
    if (uiState.targetItemForDelete != null) {
        val target = uiState.targetItemForDelete!!
        AlertDialog(
            onDismissRequest = { viewModel.setTargetItemForDelete(null) },
            shape = MaterialTheme.shapes.large,
            title = { Text(stringResource(R.string.text_xac_nhan_xoa), fontWeight = FontWeight.SemiBold) },
            text = {
                Text(stringResource(R.string.folder_delete_confirmation, target.name))
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        val success = viewModel.deleteItem(target)
                        if (success) {
                            Toast.makeText(context, context.getString(R.string.text_da_xoa), Toast.LENGTH_SHORT).show()
                        } else {
                            Toast.makeText(context, context.getString(R.string.text_loi_xoa), Toast.LENGTH_SHORT).show()
                        }
                        viewModel.setTargetItemForDelete(null)
                    }
                ) {
                    Text(stringResource(R.string.text_xoa), color = MaterialTheme.colorScheme.error, fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { viewModel.setTargetItemForDelete(null) }) {
                    Text(stringResource(R.string.text_huy))
                }
            }
        )
    }
}

@Composable
private fun FileOrFolderItem(
    file: File,
    storageManager: StorageManager,
    onClick: () -> Unit,
    onRename: () -> Unit,
    onDelete: () -> Unit
) {
    var showMenu by remember { mutableStateOf(false) }

    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .clip(MaterialTheme.shapes.medium)
            .clickable { onClick() },
        shape = MaterialTheme.shapes.medium,
        color = MaterialTheme.colorScheme.surface
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Surface(
                shape = CircleShape,
                color = if (file.isDirectory) MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.6f)
                else MaterialTheme.colorScheme.surface,
                modifier = Modifier.size(36.dp)
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = if (file.isDirectory) Icons.Rounded.Folder else Icons.Rounded.Description,
                        contentDescription = null,
                        tint = if (file.isDirectory) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(18.dp)
                    )
                }
            }

            Spacer(modifier = Modifier.width(TraySpace.md))

            // Name & Info
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = file.name,
                    style = MaterialTheme.typography.bodyLarge,
                    fontWeight = if (file.isDirectory) FontWeight.SemiBold else FontWeight.Medium,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )

                val subInfo = if (file.isDirectory) {
                    val count = file.list()?.size ?: 0
                    stringResource(R.string.notes_count_items, count)
                } else {
                    storageManager.formatFileSize(file.length())
                }
                Text(
                    text = subInfo,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            // More Options Menu
            Box {
                IconButton(onClick = { showMenu = true }, modifier = Modifier.size(TraySize.touch)) {
                    Icon(
                        imageVector = Icons.Rounded.MoreVert,
                        contentDescription = stringResource(R.string.text_tuy_chon),
                        tint = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }

                DropdownMenu(
                    expanded = showMenu,
                    onDismissRequest = { showMenu = false }
                ) {
                    DropdownMenuItem(
                        text = { Text(stringResource(R.string.text_doi_ten)) },
                        onClick = {
                            showMenu = false
                            onRename()
                        },
                        leadingIcon = { Icon(Icons.Rounded.Edit, contentDescription = null, tint = MaterialTheme.colorScheme.onSurfaceVariant) }
                    )

                    DropdownMenuItem(
                        text = { Text(stringResource(R.string.text_xoa), color = MaterialTheme.colorScheme.error) },
                        onClick = {
                            showMenu = false
                            onDelete()
                        },
                        leadingIcon = { Icon(Icons.Rounded.Delete, contentDescription = null, tint = MaterialTheme.colorScheme.error) }
                    )
                }
            }
        }
    }
}
