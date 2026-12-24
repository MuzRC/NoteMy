package com.muzrc.notemy.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Code
import androidx.compose.material.icons.rounded.CreateNewFolder
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Folder
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.rounded.NoteAdd
import androidx.compose.material.icons.rounded.Save
import androidx.compose.material.icons.rounded.UploadFile
import androidx.compose.material.icons.rounded.WarningAmber
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.VerticalDivider
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.muzrc.notemy.BuildConfig
import com.muzrc.notemy.data.StarterTemplates
import com.muzrc.notemy.i18n.AppStrings
import com.muzrc.notemy.model.FileItem
import com.muzrc.notemy.ui.theme.LocalNoteMyTheme

private data class ExplorerRow(
    val file: FileItem,
    val depth: Int
)

@Composable
fun FileExplorerDrawer(
    isOpen: Boolean,
    files: List<FileItem>,
    activeFileId: String?,
    strings: AppStrings,
    onClose: () -> Unit,
    onSelectFile: (String) -> Unit,
    onQuickCreateFile: () -> Unit,
    onCreateFolder: (String) -> Unit,
    onRenameFile: (String, String) -> Unit,
    onDeleteFile: (String) -> Unit,
    onExportSingleFile: (String) -> Unit,
    onSaveBackOriginal: (String) -> Unit,
    onImportFilesClick: () -> Unit
) {
    val theme = LocalNoteMyTheme.current
    val collapsedFolders = remember { mutableStateMapOf<String, Boolean>() }
    var isCreatingFolder by remember { mutableStateOf(false) }
    var newFolderName by remember { mutableStateOf("") }
    var fileToRename by remember { mutableStateOf<FileItem?>(null) }
    var renameDraft by remember { mutableStateOf("") }
    var fileToDelete by remember { mutableStateOf<FileItem?>(null) }

    val orderedRows = remember(files, collapsedFolders.toMap()) {
        buildExplorerTree(files, collapsedFolders)
    }

    Box(modifier = Modifier.fillMaxSize()) {
        // Lapisan tirai gelap latar belakang
        AnimatedVisibility(
            visible = isOpen,
            enter = fadeIn(),
            exit = fadeOut()
        ) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Color.Black.copy(alpha = 0.55f))
                    .clickable(
                        interactionSource = remember { MutableInteractionSource() },
                        indication = null,
                        onClick = onClose
                    )
            )
        }

        // Panel sisi penjelajah fail
        AnimatedVisibility(
            visible = isOpen,
            enter = slideInHorizontally(initialOffsetX = { -it }),
            exit = slideOutHorizontally(targetOffsetX = { -it })
        ) {
            Row(
                modifier = Modifier
                    .fillMaxHeight()
                    .width(292.dp)
            ) {
                Column(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxHeight()
                        .background(theme.sidebarBg)
                ) {
                    // Header Penjelajah Fail
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                            .padding(horizontal = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            text = strings.fileExplorer.uppercase(),
                            color = theme.tabText,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold,
                            letterSpacing = 0.8.sp,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f)
                        )

                        Row(verticalAlignment = Alignment.CenterVertically) {
                            IconButton(
                                onClick = {
                                    onQuickCreateFile()
                                    onClose()
                                },
                                modifier = Modifier.size(32.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.NoteAdd,
                                    contentDescription = strings.newFile,
                                    tint = theme.tabText,
                                    modifier = Modifier.size(17.dp)
                                )
                            }

                            IconButton(
                                onClick = {
                                    isCreatingFolder = !isCreatingFolder
                                    newFolderName = ""
                                },
                                modifier = Modifier.size(32.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.CreateNewFolder,
                                    contentDescription = strings.newFolder,
                                    tint = if (isCreatingFolder) theme.accentColor else theme.tabText,
                                    modifier = Modifier.size(17.dp)
                                )
                            }

                            IconButton(
                                onClick = onImportFilesClick,
                                modifier = Modifier.size(32.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.UploadFile,
                                    contentDescription = strings.importFiles,
                                    tint = theme.tabText,
                                    modifier = Modifier.size(17.dp)
                                )
                            }

                            IconButton(
                                onClick = onClose,
                                modifier = Modifier.size(32.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Close,
                                    contentDescription = strings.close,
                                    tint = theme.tabText,
                                    modifier = Modifier.size(17.dp)
                                )
                            }
                        }
                    }

                    HorizontalDivider(thickness = 1.dp, color = theme.borderColor)

                    // Bar input cipta folder baharu inline
                    if (isCreatingFolder) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .background(theme.appBarBg.copy(alpha = 0.6f))
                                .padding(horizontal = 10.dp, vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Folder,
                                contentDescription = null,
                                tint = Color(0xFFFBBF24),
                                modifier = Modifier.size(16.dp)
                            )

                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .height(30.dp)
                                    .clip(RoundedCornerShape(6.dp))
                                    .background(if (theme.isDark) Color.Black.copy(alpha = 0.25f) else Color.White)
                                    .border(1.dp, theme.borderColor, RoundedCornerShape(6.dp))
                                    .padding(horizontal = 8.dp),
                                contentAlignment = Alignment.CenterStart
                            ) {
                                if (newFolderName.isEmpty()) {
                                    Text(
                                        text = "nama-folder",
                                        color = theme.tabText.copy(alpha = 0.65f),
                                        fontSize = 12.sp,
                                        fontFamily = FontFamily.Monospace
                                    )
                                }
                                BasicTextField(
                                    value = newFolderName,
                                    onValueChange = { newFolderName = it },
                                    singleLine = true,
                                    textStyle = TextStyle(
                                        color = theme.textColor,
                                        fontSize = 12.sp,
                                        fontFamily = FontFamily.Monospace
                                    ),
                                    cursorBrush = SolidColor(theme.accentColor),
                                    modifier = Modifier.fillMaxWidth()
                                )
                            }

                            Surface(
                                onClick = {
                                    val trimmed = newFolderName.trim()
                                    if (trimmed.isNotEmpty()) {
                                        onCreateFolder(trimmed)
                                        newFolderName = ""
                                        isCreatingFolder = false
                                    }
                                },
                                shape = RoundedCornerShape(6.dp),
                                color = theme.accentColor,
                                modifier = Modifier.height(30.dp)
                            ) {
                                Box(
                                    modifier = Modifier.padding(horizontal = 9.dp),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(
                                        text = strings.ok,
                                        color = Color(0xFF0B1120),
                                        fontSize = 11.sp,
                                        fontWeight = FontWeight.Bold
                                    )
                                }
                            }
                        }
                        HorizontalDivider(thickness = 1.dp, color = theme.borderColor)
                    }

                    // Senarai fail & folder
                    LazyColumn(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxWidth()
                            .padding(vertical = 4.dp)
                    ) {
                        items(orderedRows, key = { it.file.id }) { row ->
                            val file = row.file
                            val isActive = file.id == activeFileId
                            val isCollapsed = collapsedFolders[file.id] == true

                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .background(
                                        if (isActive) theme.accentColor.copy(alpha = 0.14f)
                                        else Color.Transparent
                                    )
                                    .clickable {
                                        if (file.isFolder) {
                                            collapsedFolders[file.id] = !isCollapsed
                                        } else {
                                            onSelectFile(file.id)
                                            onClose()
                                        }
                                    }
                                    .padding(
                                        start = (10 + row.depth * 14).dp,
                                        end = 6.dp,
                                        top = 6.dp,
                                        bottom = 6.dp
                                    ),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                if (file.isFolder) {
                                    Icon(
                                        imageVector = if (isCollapsed) {
                                            Icons.AutoMirrored.Rounded.KeyboardArrowRight
                                        } else {
                                            Icons.Rounded.KeyboardArrowDown
                                        },
                                        contentDescription = null,
                                        tint = theme.tabText,
                                        modifier = Modifier.size(15.dp)
                                    )
                                    Spacer(modifier = Modifier.width(3.dp))
                                }

                                Icon(
                                    imageVector = if (file.isFolder) Icons.Rounded.Folder else Icons.Rounded.Code,
                                    contentDescription = null,
                                    tint = fileIconTint(file),
                                    modifier = Modifier.size(16.dp)
                                )

                                Spacer(modifier = Modifier.width(8.dp))

                                Column(modifier = Modifier.weight(1f)) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(5.dp)
                                    ) {
                                        Text(
                                            text = file.name,
                                            color = if (isActive) theme.accentColor else theme.textColor,
                                            fontSize = 12.sp,
                                            fontFamily = FontFamily.Monospace,
                                            fontWeight = if (isActive) FontWeight.SemiBold else FontWeight.Normal,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                            modifier = Modifier.weight(1f, fill = false)
                                        )
                                        if (file.isUnsaved) {
                                            Box(
                                                modifier = Modifier
                                                    .size(6.dp)
                                                    .clip(CircleShape)
                                                    .background(Color(0xFFFBBF24))
                                            )
                                        }
                                    }
                                    if (!file.sourceUri.isNullOrBlank()) {
                                        Text(
                                            text = "Open With",
                                            color = theme.accentColor.copy(alpha = 0.8f),
                                            fontSize = 9.sp,
                                            fontFamily = FontFamily.Monospace
                                        )
                                    }
                                }

                                // Butang tindakan item
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    if (!file.isFolder && !file.sourceUri.isNullOrBlank()) {
                                        ExplorerMiniAction(
                                            onClick = { onSaveBackOriginal(file.id) }
                                        ) {
                                            Icon(
                                                imageVector = Icons.Rounded.Save,
                                                contentDescription = strings.saveBackOriginal,
                                                tint = Color(0xFF10B981),
                                                modifier = Modifier.size(15.dp)
                                            )
                                        }
                                    }

                                    if (!file.isFolder) {
                                        ExplorerMiniAction(
                                            onClick = { onExportSingleFile(file.id) }
                                        ) {
                                            Icon(
                                                imageVector = Icons.Rounded.Download,
                                                contentDescription = strings.downloadFile,
                                                tint = theme.tabText,
                                                modifier = Modifier.size(15.dp)
                                            )
                                        }
                                    }

                                    ExplorerMiniAction(
                                        onClick = {
                                            fileToRename = file
                                            renameDraft = file.name
                                        }
                                    ) {
                                        Icon(
                                            imageVector = Icons.Rounded.Edit,
                                            contentDescription = strings.rename,
                                            tint = theme.tabText,
                                            modifier = Modifier.size(14.dp)
                                        )
                                    }

                                    ExplorerMiniAction(
                                        onClick = { fileToDelete = file }
                                    ) {
                                        Icon(
                                            imageVector = Icons.Rounded.DeleteOutline,
                                            contentDescription = strings.delete,
                                            tint = Color(0xFFF87171),
                                            modifier = Modifier.size(15.dp)
                                        )
                                    }
                                }
                            }
                        }
                    }

                    HorizontalDivider(thickness = 1.dp, color = theme.borderColor)

                    // Kaki Penjelajah Fail
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 12.dp, vertical = 9.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        val fileCount = files.count { !it.isFolder }
                        Text(
                            text = "$fileCount Fail",
                            color = theme.gutterColor,
                            fontSize = 11.sp
                        )
                        Text(
                            text = "NoteMy v${BuildConfig.VERSION_NAME}",
                            color = theme.gutterColor,
                            fontSize = 10.sp,
                            fontFamily = FontFamily.Monospace
                        )
                    }
                }

                VerticalDivider(thickness = 1.dp, color = theme.borderColor)
            }
        }
    }

    // Dialog Tukar Nama Fail / Folder
    fileToRename?.let { target ->
        AlertDialog(
            onDismissRequest = { fileToRename = null },
            containerColor = theme.appBarBg,
            titleContentColor = theme.textColor,
            textContentColor = theme.textColor,
            title = {
                Text(
                    text = strings.rename,
                    fontSize = 15.sp,
                    fontWeight = FontWeight.Bold
                )
            },
            text = {
                OutlinedTextField(
                    value = renameDraft,
                    onValueChange = { renameDraft = it },
                    singleLine = true,
                    textStyle = TextStyle(
                        fontFamily = FontFamily.Monospace,
                        fontSize = 13.sp,
                        color = theme.textColor
                    ),
                    modifier = Modifier.fillMaxWidth()
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        val cleaned = renameDraft.trim()
                        if (cleaned.isNotEmpty()) {
                            onRenameFile(target.id, cleaned)
                        }
                        fileToRename = null
                    },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = theme.accentColor,
                        contentColor = Color(0xFF0B1120)
                    )
                ) {
                    Text(strings.ok, fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { fileToRename = null }) {
                    Text(strings.cancel, color = theme.tabText)
                }
            }
        )
    }

    // Dialog Pengesahan Padam
    fileToDelete?.let { target ->
        AlertDialog(
            onDismissRequest = { fileToDelete = null },
            containerColor = theme.appBarBg,
            titleContentColor = Color(0xFFF87171),
            textContentColor = theme.textColor,
            icon = {
                Icon(
                    imageVector = Icons.Rounded.WarningAmber,
                    contentDescription = null,
                    tint = Color(0xFFF87171)
                )
            },
            title = {
                Text(
                    text = strings.deleteConfirmTitle,
                    fontSize = 15.sp,
                    fontWeight = FontWeight.Bold
                )
            },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(
                        text = target.name,
                        color = theme.accentColor,
                        fontFamily = FontFamily.Monospace,
                        fontWeight = FontWeight.Bold,
                        fontSize = 13.sp
                    )
                    Text(
                        text = strings.deleteConfirmMessage,
                        color = theme.tabText,
                        fontSize = 12.sp
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        onDeleteFile(target.id)
                        fileToDelete = null
                    },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = Color(0xFFEF4444),
                        contentColor = Color.White
                    )
                ) {
                    Text(strings.delete, fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { fileToDelete = null }) {
                    Text(strings.cancel, color = theme.tabText)
                }
            }
        )
    }
}

@Composable
private fun ExplorerMiniAction(
    onClick: () -> Unit,
    content: @Composable () -> Unit
) {
    Box(
        modifier = Modifier
            .size(26.dp)
            .clip(RoundedCornerShape(6.dp))
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center
    ) {
        content()
    }
}

private fun fileIconTint(file: FileItem): Color {
    if (file.isFolder) return Color(0xFFFBBF24)
    val lang = file.language.ifBlank { StarterTemplates.detectLanguage(file.name) }.lowercase()
    return when (lang) {
        "html", "xml" -> Color(0xFFFB923C)
        "css", "scss" -> Color(0xFF38BDF8)
        "javascript", "jsx", "typescript", "tsx" -> Color(0xFFFACC15)
        "json" -> Color(0xFF34D399)
        "python" -> Color(0xFF60A5FA)
        "kotlin", "markdown" -> Color(0xFFC084FC)
        else -> Color(0xFF94A3B8)
    }
}

private fun buildExplorerTree(
    files: List<FileItem>,
    collapsedFolders: Map<String, Boolean>
): List<ExplorerRow> {
    val result = mutableListOf<ExplorerRow>()
    val byParent = files.groupBy { it.parentId }
    val validIds = files.map { it.id }.toSet()

    fun appendChildren(parentId: String?, depth: Int, visited: MutableSet<String>) {
        val children = byParent[parentId].orEmpty()
            .sortedWith(compareByDescending<FileItem> { it.isFolder }.thenBy { it.name.lowercase() })

        children.forEach { item ->
            if (!visited.add(item.id)) return@forEach
            result.add(ExplorerRow(item, depth))
            if (item.isFolder && collapsedFolders[item.id] != true) {
                appendChildren(item.id, depth + 1, visited)
            }
        }
    }

    val visited = mutableSetOf<String>()
    appendChildren(null, 0, visited)

    // Fail yatim (jika parentId tidak wujud) tetap dipaparkan di peringkat root
    files.filter { it.id !in visited && (it.parentId == null || it.parentId !in validIds) }
        .forEach { orphan ->
            if (visited.add(orphan.id)) {
                result.add(ExplorerRow(orphan, 0))
            }
        }

    return result
}
