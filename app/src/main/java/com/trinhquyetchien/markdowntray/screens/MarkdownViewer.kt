package com.trinhquyetchien.markdowntray.screens

import com.trinhquyetchien.markdowntray.R

import androidx.compose.ui.res.stringResource
import androidx.compose.foundation.background
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.border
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
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Inbox
import androidx.compose.material.icons.rounded.MoreVert
import androidx.compose.material.icons.rounded.Save
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CheckboxDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.PrimaryTabRow
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Tab
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TextFieldDefaults
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.TextRange
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.TextFieldValue
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.trinhquyetchien.markdowntray.data.MarkdownAnnotator
import com.trinhquyetchien.markdowntray.data.MarkdownNode
import com.trinhquyetchien.markdowntray.data.MarkdownParser
import com.trinhquyetchien.markdowntray.data.SyncStatusInfo
import com.trinhquyetchien.markdowntray.ui.components.TrayEmptyState
import com.trinhquyetchien.markdowntray.ui.components.TrayTopBar
import com.trinhquyetchien.markdowntray.ui.theme.TraySize
import com.trinhquyetchien.markdowntray.ui.theme.TrayMotion
import com.trinhquyetchien.markdowntray.ui.theme.TraySpace

@Composable
fun MarkdownViewer(
    title: String,
    rawContent: String,
    syncInfo: SyncStatusInfo?,
    onToggleTask: (lineIndex: Int, isChecked: Boolean) -> Unit,
    onAddTask: (taskText: String) -> Unit,
    onSaveRawContent: (newContent: String) -> Unit,
    onDeleteTask: ((lineIndex: Int) -> Unit)? = null,
    onUpdateTaskText: ((lineIndex: Int, newText: String) -> Unit)? = null,
    taskBadges: ((MarkdownNode.Task) -> List<String>)? = null,
    onConfigureTaskDetail: ((MarkdownNode.Task) -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    var newTaskText by remember { mutableStateOf("") }
    var showEditDialog by remember { mutableStateOf(false) }

    val nodes = remember(rawContent) { MarkdownParser.parse(rawContent) }
    val taskNodes = nodes.filterIsInstance<MarkdownNode.Task>()
    val completedCount = taskNodes.count { it.isChecked }
    val totalCount = taskNodes.size
    val pendingCount = totalCount - completedCount
    val progress = if (totalCount > 0) completedCount.toFloat() / totalCount.toFloat() else 0f

    Column(modifier = modifier.fillMaxSize()) {
        Column(Modifier.fillMaxWidth().padding(horizontal = TraySpace.lg, vertical = TraySpace.sm)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    Text(title, style = MaterialTheme.typography.titleMedium)
                    if (totalCount > 0) {
                        Text(if (pendingCount == 0) stringResource(R.string.text_da_hoan_thanh_tat_ca_cong_viec)
                            else stringResource(R.string.markdown_task_progress, completedCount, totalCount, pendingCount),
                            style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
                IconButton(onClick = { showEditDialog = true }) {
                    Icon(Icons.Rounded.Edit, stringResource(R.string.text_sua_markdown), tint = MaterialTheme.colorScheme.primary)
                }
            }
            if (totalCount > 0) {
                val animatedProgress by androidx.compose.animation.core.animateFloatAsState(
                    targetValue = progress,
                    animationSpec = androidx.compose.animation.core.tween(com.trinhquyetchien.markdowntray.ui.theme.TrayMotion.short),
                    label = "Task progress")
                LinearProgressIndicator(progress = { animatedProgress },
                    modifier = Modifier.fillMaxWidth().padding(top = TraySpace.sm).height(TraySpace.xs),
                    color = MaterialTheme.colorScheme.primary,
                    trackColor = MaterialTheme.colorScheme.primaryContainer)
            }
            if (syncInfo != null && !syncInfo.isSynced) {
                Text(syncInfo.statusText, style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.tertiary,
                    modifier = Modifier.padding(top = TraySpace.sm))
            }
        }

        // Markdown Nodes List
        LazyColumn(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth(),
            contentPadding = PaddingValues(horizontal = TraySpace.lg, vertical = 6.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            if (nodes.isEmpty()) {
                item {
                    TrayEmptyState(Icons.Rounded.Inbox, stringResource(R.string.text_trang_ghi_chu_con_trong),
                        stringResource(R.string.text_them_cong_viec_ben_duoi_hoac_mo_trinh_soan))
                }
            } else {
                itemsIndexed(nodes, key = { index, node ->
                    if (node is MarkdownNode.Task) "task_${node.lineIndex}" else "line_$index"
                }) { _, node ->
                    when (node) {
                        is MarkdownNode.Task -> {
                            TaskCardItem(
                                task = node,
                                onCheckedChange = { isChecked ->
                                    onToggleTask(node.lineIndex, isChecked)
                                },
                                onDelete = onDeleteTask?.let { { it(node.lineIndex) } },
                                onUpdateText = onUpdateTaskText?.let { { newText -> it(node.lineIndex, newText) } },
                                badges = taskBadges?.invoke(node).orEmpty(),
                                onConfigureDetail = onConfigureTaskDetail?.let { { it(node) } }
                            )
                        }
                        is MarkdownNode.Header -> {
                            HeaderItem(header = node)
                        }
                        is MarkdownNode.BulletList -> {
                            BulletListItem(item = node)
                        }
                        is MarkdownNode.NumberedList -> {
                            NumberedListItem(item = node)
                        }
                        is MarkdownNode.BlockQuote -> {
                            BlockQuoteItem(text = node.text)
                        }
                        is MarkdownNode.NormalText -> {
                            NormalTextItem(item = node)
                        }
                        is MarkdownNode.Divider -> {
                            HorizontalDivider(
                                modifier = Modifier.padding(vertical = TraySpace.sm),
                                color = MaterialTheme.colorScheme.outlineVariant
                            )
                        }
                    }
                }
            }
        }

        // Docked Quick-Add Task Bar
        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = TraySpace.lg, vertical = 6.dp),
            shape = MaterialTheme.shapes.medium,
            color = MaterialTheme.colorScheme.background
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 10.dp, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(TraySpace.sm)
            ) {
                OutlinedTextField(
                    value = newTaskText,
                    onValueChange = { newTaskText = it },
                    placeholder = {
                        Text(
                            text = stringResource(R.string.text_nhiem_vu_moi),
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    },
                    modifier = Modifier.weight(1f),
                    singleLine = true,
                    shape = MaterialTheme.shapes.medium,
                    keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
                    keyboardActions = KeyboardActions(onDone = {
                        if (newTaskText.isNotBlank()) {
                            onAddTask(newTaskText)
                            newTaskText = ""
                        }
                    }),
                    colors = TextFieldDefaults.colors(
                        focusedContainerColor = MaterialTheme.colorScheme.surface,
                        unfocusedContainerColor = MaterialTheme.colorScheme.surface,
                        focusedIndicatorColor = MaterialTheme.colorScheme.primary,
                        unfocusedIndicatorColor = Color.Transparent
                    )
                )

                IconButton(
                    onClick = {
                        if (newTaskText.isNotBlank()) {
                            onAddTask(newTaskText)
                            newTaskText = ""
                        }
                    },
                    modifier = Modifier
                        .size(TraySize.touch)
                        .clip(CircleShape)
                        .background(MaterialTheme.colorScheme.primary)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Add,
                        contentDescription = stringResource(R.string.text_them_task),
                        tint = MaterialTheme.colorScheme.onPrimary,
                        modifier = Modifier.size(20.dp)
                    )
                }
            }
        }
    }

    // Markdown Editor Dialog
    if (showEditDialog) {
        ModernMarkdownEditorDialog(
            initialContent = rawContent,
            onDismiss = { showEditDialog = false },
            onSave = { newContent ->
                onSaveRawContent(newContent)
                showEditDialog = false
            }
        )
    }
}

@Composable
private fun TaskCardItem(
    task: MarkdownNode.Task,
    onCheckedChange: (Boolean) -> Unit,
    onDelete: (() -> Unit)? = null,
    onUpdateText: ((String) -> Unit)? = null,
    badges: List<String> = emptyList(),
    onConfigureDetail: (() -> Unit)? = null
) {
    var showEditDialog by remember { mutableStateOf(false) }
    var showDeleteConfirm by remember { mutableStateOf(false) }
    var showTaskMenu by remember { mutableStateOf(false) }

    val primaryColor = MaterialTheme.colorScheme.primary
    val secondaryColor = MaterialTheme.colorScheme.secondary
    val codeBgColor = MaterialTheme.colorScheme.surfaceVariant

    val annotatedText = remember(task.text, primaryColor, secondaryColor, codeBgColor) {
        MarkdownAnnotator.annotate(task.text, primaryColor, secondaryColor, codeBgColor)
    }
    val cardColor by animateColorAsState(
        targetValue = if (task.isChecked) primaryColor.copy(alpha = 0.10f) else Color.Transparent,
        animationSpec = tween(TrayMotion.short), label = stringResource(R.string.text_nen_task)
    )
    val taskColor by animateColorAsState(
        targetValue = if (task.isChecked) MaterialTheme.colorScheme.onSurfaceVariant else MaterialTheme.colorScheme.onSurface,
        animationSpec = tween(TrayMotion.short), label = stringResource(R.string.text_mau_task)
    )
    val checkScale by animateFloatAsState(
        targetValue = if (task.isChecked) 1.08f else 1f,
        animationSpec = tween(TrayMotion.short), label = stringResource(R.string.text_tich_task)
    )

    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .padding(start = (task.indentLevel.coerceAtMost(4) * 12).dp)
            .clip(MaterialTheme.shapes.small)
            .toggleable(value = task.isChecked, role = Role.Checkbox, onValueChange = onCheckedChange),
        shape = MaterialTheme.shapes.small,
        color = cardColor
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 10.dp, vertical = TraySpace.sm),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Checkbox(
                checked = task.isChecked,
                onCheckedChange = null,
                modifier = Modifier.graphicsLayer { scaleX = checkScale; scaleY = checkScale },
                colors = CheckboxDefaults.colors(
                    checkedColor = MaterialTheme.colorScheme.primary,
                    uncheckedColor = MaterialTheme.colorScheme.onSurfaceVariant
                )
            )

            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = annotatedText,
                    style = MaterialTheme.typography.bodyLarge.copy(
                        textDecoration = if (task.isChecked) TextDecoration.LineThrough else TextDecoration.None
                    ),
                    color = taskColor,
                    fontWeight = if (task.isChecked) FontWeight.Normal else FontWeight.Medium
                )
                if (badges.isNotEmpty()) {
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = badges.joinToString(stringResource(R.string.text_2)),
                        style = MaterialTheme.typography.labelSmall,
                        color = if (task.isChecked) MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.7f)
                        else MaterialTheme.colorScheme.primary
                    )
                }
            }

            if (onConfigureDetail != null) {
                IconButton(onClick = onConfigureDetail) {
                    Icon(
                        imageVector = Icons.Rounded.Schedule,
                        contentDescription = stringResource(R.string.text_thoi_gian_nhac_nho),
                        tint = if (badges.isNotEmpty()) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            if (onUpdateText != null || onDelete != null) {
                Box {
                    IconButton(onClick = { showTaskMenu = true }) {
                        Icon(Icons.Rounded.MoreVert, stringResource(R.string.text_tuy_chon_nhiem_vu), tint = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                    DropdownMenu(expanded = showTaskMenu, onDismissRequest = { showTaskMenu = false }) {
                        if (onUpdateText != null) DropdownMenuItem(text = { Text(stringResource(R.string.text_chinh_sua)) },
                            onClick = { showTaskMenu = false; showEditDialog = true })
                        if (onDelete != null) DropdownMenuItem(text = { Text(stringResource(R.string.text_xoa), color = MaterialTheme.colorScheme.error) },
                            onClick = { showTaskMenu = false; showDeleteConfirm = true })
                    }
                }
            }
        }
    }

    // Edit Task Dialog
    if (showEditDialog && onUpdateText != null) {
        var editFieldValue by remember { mutableStateOf(task.text) }
        AlertDialog(
            onDismissRequest = { showEditDialog = false },
            title = { Text(stringResource(R.string.text_chinh_sua_nhiem_vu), fontWeight = FontWeight.SemiBold) },
            text = {
                OutlinedTextField(
                    value = editFieldValue,
                    onValueChange = { editFieldValue = it },
                    label = { Text(stringResource(R.string.text_noi_dung_task)) },
                    modifier = Modifier.fillMaxWidth()
                )
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        if (editFieldValue.isNotBlank()) {
                            onUpdateText(editFieldValue)
                            showEditDialog = false
                        }
                    }
                ) {
                    Text(stringResource(R.string.text_luu), fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary)
                }
            },
            dismissButton = {
                TextButton(onClick = { showEditDialog = false }) {
                    Text(stringResource(R.string.text_huy))
                }
            }
        )
    }

    // Delete Task Dialog
    if (showDeleteConfirm && onDelete != null) {
        AlertDialog(
            onDismissRequest = { showDeleteConfirm = false },
            title = { Text(stringResource(R.string.text_xoa_nhiem_vu), fontWeight = FontWeight.SemiBold) },
            text = { Text(stringResource(R.string.task_delete_confirmation, task.text)) },
            confirmButton = {
                TextButton(
                    onClick = {
                        onDelete()
                        showDeleteConfirm = false
                    }
                ) {
                    Text(stringResource(R.string.text_xoa), color = MaterialTheme.colorScheme.error, fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { showDeleteConfirm = false }) {
                    Text(stringResource(R.string.text_huy))
                }
            }
        )
    }
}

@Composable
private fun BulletListItem(item: MarkdownNode.BulletList) {
    val primaryColor = MaterialTheme.colorScheme.primary
    val secondaryColor = MaterialTheme.colorScheme.secondary
    val codeBgColor = MaterialTheme.colorScheme.surfaceVariant
    val annotated = remember(item.text, primaryColor, secondaryColor, codeBgColor) {
        MarkdownAnnotator.annotate(item.text, primaryColor, secondaryColor, codeBgColor)
    }

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(start = (item.indentLevel * 14 + 6).dp, top = 2.dp, bottom = 2.dp),
        verticalAlignment = Alignment.Top
    ) {
        Box(
            modifier = Modifier
                .padding(top = TraySpace.sm, end = TraySpace.sm)
                .size(5.dp)
                .clip(CircleShape)
                .background(MaterialTheme.colorScheme.primary)
        )
        Text(
            text = annotated,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurface
        )
    }
}

@Composable
private fun NumberedListItem(item: MarkdownNode.NumberedList) {
    val primaryColor = MaterialTheme.colorScheme.primary
    val secondaryColor = MaterialTheme.colorScheme.secondary
    val codeBgColor = MaterialTheme.colorScheme.surfaceVariant
    val annotated = remember(item.text, primaryColor, secondaryColor, codeBgColor) {
        MarkdownAnnotator.annotate(item.text, primaryColor, secondaryColor, codeBgColor)
    }

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(start = (item.indentLevel * 14 + 6).dp, top = 2.dp, bottom = 2.dp),
        verticalAlignment = Alignment.Top
    ) {
        Text(
            text = "${item.number}.",
            style = MaterialTheme.typography.bodyMedium,
            fontWeight = FontWeight.SemiBold,
            color = MaterialTheme.colorScheme.primary,
            modifier = Modifier.padding(end = 6.dp)
        )
        Text(
            text = annotated,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurface
        )
    }
}

@Composable
private fun BlockQuoteItem(text: String) {
    val primaryColor = MaterialTheme.colorScheme.primary
    val secondaryColor = MaterialTheme.colorScheme.secondary
    val codeBgColor = MaterialTheme.colorScheme.surfaceVariant
    val annotated = remember(text, primaryColor, secondaryColor, codeBgColor) {
        MarkdownAnnotator.annotate(text, primaryColor, secondaryColor, codeBgColor)
    }

    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 3.dp),
        shape = MaterialTheme.shapes.extraSmall,
        color = MaterialTheme.colorScheme.surfaceContainerLow
    ) {
        Row(modifier = Modifier.padding(10.dp)) {
            Box(
                modifier = Modifier
                    .width(3.dp)
                    .height(20.dp)
                    .background(MaterialTheme.colorScheme.primary)
            )
            Spacer(modifier = Modifier.width(TraySpace.sm))
            Text(
                text = annotated,
                style = MaterialTheme.typography.bodyMedium,
                fontStyle = FontStyle.Italic,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

@Composable
private fun HeaderItem(header: MarkdownNode.Header) {
    val (style, topPadding, bottomPadding) = when (header.level) {
        1 -> Triple(MaterialTheme.typography.headlineMedium, TraySpace.md, TraySpace.xs)
        2 -> Triple(MaterialTheme.typography.titleLarge, 10.dp, TraySpace.xs)
        else -> Triple(MaterialTheme.typography.titleMedium, TraySpace.sm, 2.dp)
    }

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(top = topPadding, bottom = bottomPadding),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            modifier = Modifier
                .width(3.dp)
                .height(18.dp)
                .clip(RoundedCornerShape(2.dp))
                .background(MaterialTheme.colorScheme.primary)
        )
        Spacer(modifier = Modifier.width(TraySpace.sm))
        Text(
            text = header.text,
            style = style,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.onSurface
        )
    }
}

@Composable
private fun NormalTextItem(item: MarkdownNode.NormalText) {
    val primaryColor = MaterialTheme.colorScheme.primary
    val secondaryColor = MaterialTheme.colorScheme.secondary
    val codeBgColor = MaterialTheme.colorScheme.surfaceVariant
    val annotated = remember(item.text, primaryColor, secondaryColor, codeBgColor) {
        MarkdownAnnotator.annotate(item.text, primaryColor, secondaryColor, codeBgColor)
    }

    Text(
        text = annotated,
        style = MaterialTheme.typography.bodyMedium,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        modifier = Modifier.padding(vertical = 2.dp)
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ModernMarkdownEditorDialog(
    initialContent: String,
    onDismiss: () -> Unit,
    onSave: (String) -> Unit
) {
    var textFieldValue by remember {
        mutableStateOf(TextFieldValue(initialContent, TextRange(initialContent.length)))
    }
    var selectedTab by remember { mutableIntStateOf(0) } // 0 = Edit, 1 = Preview

    fun insertSyntax(prefix: String, suffix: String = "") {
        val sel = textFieldValue.selection
        val text = textFieldValue.text
        val selectedText = text.substring(sel.start, sel.end)
        val replacement = "$prefix$selectedText$suffix"
        val newText = text.replaceRange(sel.start, sel.end, replacement)
        val newCursorPos = if (selectedText.isEmpty()) sel.start + prefix.length else sel.start + replacement.length
        textFieldValue = TextFieldValue(newText, TextRange(newCursorPos))
    }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Scaffold(
            modifier = Modifier.imePadding(),
            topBar = {
                TrayTopBar(
                    title = {
                        Text(
                            text = stringResource(R.string.text_soan_thao_markdown),
                            style = MaterialTheme.typography.titleMedium
                        )
                    },
                    navigationIcon = {
                        IconButton(onClick = onDismiss) {
                            Icon(Icons.Rounded.Close, contentDescription = stringResource(R.string.text_dong))
                        }
                    },
                    actions = {
                        IconButton(onClick = { onSave(textFieldValue.text) }) {
                            Icon(
                                Icons.Rounded.Save,
                                contentDescription = stringResource(R.string.text_luu),
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(22.dp)
                            )
                        }
                    },
                    colors = TopAppBarDefaults.topAppBarColors(
                        containerColor = MaterialTheme.colorScheme.background
                    )
                )
            },
            bottomBar = {
                if (selectedTab == 0) {
                    Surface(
                        color = MaterialTheme.colorScheme.surfaceContainer,
                        border = androidx.compose.foundation.BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .horizontalScroll(rememberScrollState())
                                .padding(horizontal = TraySpace.sm, vertical = TraySpace.xs),
                            horizontalArrangement = Arrangement.spacedBy(TraySpace.xs)
                        ) {
                            ToolbarButton(label = "Task", onClick = { insertSyntax("- [ ] ") })
                            ToolbarButton(label = "B", onClick = { insertSyntax("**", "**") })
                            ToolbarButton(label = "I", onClick = { insertSyntax("*", "*") })
                            ToolbarButton(label = "H1", onClick = { insertSyntax("# ") })
                            ToolbarButton(label = "H2", onClick = { insertSyntax("## ") })
                            ToolbarButton(label = "H3", onClick = { insertSyntax("### ") })
                            ToolbarButton(label = "List", onClick = { insertSyntax("- ") })
                            ToolbarButton(label = "Quote", onClick = { insertSyntax("> ") })
                            ToolbarButton(label = "Code", onClick = { insertSyntax("`", "`") })
                        }
                    }
                }
            }
        ) { innerPadding ->
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
                    .consumeWindowInsets(innerPadding)
            ) {
                PrimaryTabRow(
                    selectedTabIndex = selectedTab,
                    containerColor = MaterialTheme.colorScheme.surfaceContainer,
                    contentColor = MaterialTheme.colorScheme.primary
                ) {
                    Tab(
                        selected = selectedTab == 0,
                        onClick = { selectedTab = 0 },
                        text = { Text(stringResource(R.string.text_soan_thao), style = MaterialTheme.typography.labelLarge) }
                    )
                    Tab(
                        selected = selectedTab == 1,
                        onClick = { selectedTab = 1 },
                        text = { Text(stringResource(R.string.text_xem_truoc), style = MaterialTheme.typography.labelLarge) }
                    )
                }

                if (selectedTab == 0) {
                    OutlinedTextField(
                        value = textFieldValue,
                        onValueChange = { textFieldValue = it },
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(TraySpace.lg),
                        shape = MaterialTheme.shapes.small,
                        colors = TextFieldDefaults.colors(
                            focusedContainerColor = MaterialTheme.colorScheme.surfaceVariant,
                            unfocusedContainerColor = MaterialTheme.colorScheme.surfaceVariant,
                            focusedIndicatorColor = Color.Transparent,
                            unfocusedIndicatorColor = Color.Transparent
                        )
                    )
                } else {
                    val previewNodes = remember(textFieldValue.text) { MarkdownParser.parse(textFieldValue.text) }
                    LazyColumn(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(TraySpace.lg),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        itemsIndexed(previewNodes) { _, node ->
                            when (node) {
                                is MarkdownNode.Task -> TaskCardItem(task = node, onCheckedChange = {})
                                is MarkdownNode.Header -> HeaderItem(header = node)
                                is MarkdownNode.BulletList -> BulletListItem(item = node)
                                is MarkdownNode.NumberedList -> NumberedListItem(item = node)
                                is MarkdownNode.BlockQuote -> BlockQuoteItem(text = node.text)
                                is MarkdownNode.NormalText -> NormalTextItem(item = node)
                                is MarkdownNode.Divider -> HorizontalDivider(modifier = Modifier.padding(vertical = TraySpace.sm))
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun ToolbarButton(label: String, onClick: () -> Unit) {
    Surface(
        shape = MaterialTheme.shapes.small,
        color = MaterialTheme.colorScheme.surfaceContainerHigh,
        modifier = Modifier
            .height(TraySize.touch)
            .clickable { onClick() }
    ) {
        Box(Modifier.padding(horizontal = TraySpace.md), contentAlignment = Alignment.Center) {
            Text(label, style = MaterialTheme.typography.labelMedium,
                fontWeight = FontWeight.SemiBold, color = MaterialTheme.colorScheme.onSurface)
        }
    }
}
