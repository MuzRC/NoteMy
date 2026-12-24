package com.muzrc.notemy

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.TextRange
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.TextFieldValue
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import androidx.lifecycle.viewmodel.compose.viewModel
import com.muzrc.notemy.editor.EditorController
import com.muzrc.notemy.i18n.AppStrings
import com.muzrc.notemy.i18n.StringsProvider
import com.muzrc.notemy.ui.components.CodeEditorView
import com.muzrc.notemy.ui.components.EditorSearchBar
import com.muzrc.notemy.ui.components.EditorStatusBar
import com.muzrc.notemy.ui.components.FileExplorerDrawer
import com.muzrc.notemy.ui.components.HeaderBar
import com.muzrc.notemy.ui.components.LivePreviewModal
import com.muzrc.notemy.ui.components.QuickKeysBar
import com.muzrc.notemy.ui.components.SettingsModal
import com.muzrc.notemy.ui.components.TabBar
import com.muzrc.notemy.ui.components.TemplatesModal
import com.muzrc.notemy.ui.theme.EditorThemes
import com.muzrc.notemy.ui.theme.LocalNoteMyTheme
import com.muzrc.notemy.ui.theme.NoteMyTheme
import com.muzrc.notemy.updater.ReleaseInfo
import com.muzrc.notemy.viewmodel.EditorViewModel

class MainActivity : ComponentActivity() {

    private var pendingExternalUri by mutableStateOf<Uri?>(null)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        handleIncomingIntent(intent)

        setContent {
            val viewModel: EditorViewModel = viewModel()
            val uiState by viewModel.uiState.collectAsState()
            val activeTheme = remember(uiState.settings.themeId) {
                EditorThemes.byId(uiState.settings.themeId)
            }
            val strings = remember(uiState.settings.language) {
                StringsProvider.get(uiState.settings.language)
            }

            // Buka fail luar (Open With) secara automatik ke dalam tab editor
            LaunchedEffect(pendingExternalUri) {
                val uri = pendingExternalUri ?: return@LaunchedEffect
                viewModel.openExternalUri(uri)
                pendingExternalUri = null
            }

            LaunchedEffect(activeTheme) {
                val topBarArgb = activeTheme.appBarBg.toArgb()
                val bottomBarArgb = activeTheme.bg.toArgb()
                enableEdgeToEdge(
                    statusBarStyle = if (activeTheme.isDark) {
                        SystemBarStyle.dark(topBarArgb)
                    } else {
                        SystemBarStyle.light(topBarArgb, topBarArgb)
                    },
                    navigationBarStyle = if (activeTheme.isDark) {
                        SystemBarStyle.dark(bottomBarArgb)
                    } else {
                        SystemBarStyle.light(bottomBarArgb, bottomBarArgb)
                    }
                )
            }

            NoteMyTheme(editorTheme = activeTheme) {
                NoteMyWorkspaceScreen(
                    viewModel = viewModel,
                    strings = strings
                )
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        handleIncomingIntent(intent)
    }

    /**
     * Tapis keselamatan URI luaran (Open With):
     * Hanya benarkan skema content:// atau file:// yang tidak menunjuk ke direktori peribadi aplikasi.
     */
    private fun handleIncomingIntent(intent: Intent?) {
        if (intent == null) return
        val action = intent.action
        if (action != Intent.ACTION_VIEW && action != Intent.ACTION_EDIT) return

        val uri = intent.data ?: return
        if (!isSafeExternalUri(uri)) return

        pendingExternalUri = uri
    }

    private fun isSafeExternalUri(uri: Uri): Boolean {
        val scheme = uri.scheme?.lowercase() ?: return false
        if (scheme != "content" && scheme != "file") return false

        if (scheme == "file") {
            val path = uri.path ?: return false
            val privateDir = applicationInfo.dataDir
            if (path.startsWith(privateDir) || path.contains("..")) {
                return false
            }
        }
        return true
    }
}

@Composable
private fun NoteMyWorkspaceScreen(
    viewModel: EditorViewModel,
    strings: AppStrings
) {
    val context = LocalContext.current
    val uiState by viewModel.uiState.collectAsState()
    val updateState by viewModel.updateState.collectAsState()
    val theme = LocalNoteMyTheme.current
    val activeFile = uiState.activeFile
    val snackbarHostState = remember { SnackbarHostState() }

    var pendingDownloadRelease by remember { mutableStateOf<ReleaseInfo?>(null) }

    val notificationPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { _ ->
        pendingDownloadRelease?.let { rel ->
            viewModel.startUpdateDownload(rel)
            pendingDownloadRelease = null
        }
    }

    val importLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenMultipleDocuments()
    ) { uris ->
        if (uris.isNotEmpty()) {
            viewModel.importExternalUris(uris)
        }
    }

    var editorValue by remember(activeFile?.id) {
        mutableStateOf(TextFieldValue(text = activeFile?.content.orEmpty()))
    }

    LaunchedEffect(activeFile?.id, activeFile?.content) {
        val latest = activeFile?.content.orEmpty()
        if (editorValue.text != latest) {
            editorValue = viewModel.computeTextFieldValue(editorValue, latest)
            viewModel.updateCursorPosition(EditorController.computeCursorPosition(editorValue))
        }
    }

    LaunchedEffect(uiState.pendingSelectionOverride) {
        val override = uiState.pendingSelectionOverride ?: return@LaunchedEffect
        val maxLen = editorValue.text.length
        val safeStart = override.start.coerceIn(0, maxLen)
        val safeEnd = override.end.coerceIn(0, maxLen)
        val updated = editorValue.copy(selection = TextRange(safeStart, safeEnd))
        editorValue = updated
        viewModel.updateCursorPosition(EditorController.computeCursorPosition(updated))
        viewModel.consumeSelectionOverride()
    }

    LaunchedEffect(uiState.statusNotice) {
        val msg = uiState.statusNotice ?: return@LaunchedEffect
        snackbarHostState.showSnackbar(msg)
        viewModel.clearStatusNotice()
    }

    // Keutamaan butang Back fizikal Android
    val hasOverlayOpen = uiState.isPreviewOpen ||
        uiState.isSettingsOpen ||
        uiState.isTemplatesOpen ||
        uiState.isSidebarOpen ||
        uiState.isSearchOpen

    BackHandler(enabled = hasOverlayOpen) {
        when {
            uiState.isPreviewOpen -> viewModel.closePreview()
            uiState.isSettingsOpen -> viewModel.closeSettings()
            uiState.isTemplatesOpen -> viewModel.closeTemplates()
            uiState.isSidebarOpen -> viewModel.closeSidebar()
            uiState.isSearchOpen -> viewModel.closeSearch()
        }
    }

    Scaffold(
        modifier = Modifier
            .fillMaxSize()
            .background(theme.bg)
            .safeDrawingPadding()
            .imePadding(),
        containerColor = theme.bg,
        snackbarHost = { SnackbarHost(hostState = snackbarHostState) }
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
        ) {
            Column(modifier = Modifier.fillMaxSize()) {
                HeaderBar(
                    strings = strings,
                    isSidebarOpen = uiState.isSidebarOpen,
                    isSearchOpen = uiState.isSearchOpen,
                    activeFileName = activeFile?.name,
                    isUnsaved = activeFile?.isUnsaved == true,
                    onToggleSidebar = { viewModel.toggleSidebar() },
                    onSaveActiveFile = { viewModel.saveActiveFile() },
                    onToggleSearch = { viewModel.toggleSearch() },
                    onOpenTemplates = { viewModel.openTemplates() },
                    onExportZip = { viewModel.exportProjectZip() },
                    onOpenSettings = { viewModel.openSettings() },
                    onRunPreview = { viewModel.openPreview() }
                )

                TabBar(
                    files = uiState.files,
                    activeFileId = uiState.activeFileId,
                    strings = strings,
                    onSelectTab = { viewModel.selectTab(it) },
                    onCloseTab = { viewModel.closeTab(it) },
                    onCloseAll = { viewModel.closeAllTabs() }
                )

                if (uiState.isSearchOpen && activeFile != null) {
                    EditorSearchBar(
                        strings = strings,
                        searchQuery = uiState.searchQuery,
                        replaceQuery = uiState.replaceQuery,
                        matchCase = uiState.matchCase,
                        matchCount = uiState.searchMatches.size,
                        currentMatchIndex = uiState.currentMatchIndex,
                        onSearchQueryChange = { viewModel.updateSearchQuery(it) },
                        onReplaceQueryChange = { viewModel.updateReplaceQuery(it) },
                        onToggleMatchCase = { viewModel.toggleMatchCase() },
                        onPrevMatch = { viewModel.prevMatch() },
                        onNextMatch = { viewModel.nextMatch() },
                        onReplace = { viewModel.replaceCurrentMatch() },
                        onReplaceAll = { viewModel.replaceAllMatches() },
                        onClose = { viewModel.closeSearch() }
                    )
                }

                if (activeFile != null) {
                    CodeEditorView(
                        file = activeFile,
                        textFieldValue = editorValue,
                        settings = uiState.settings,
                        strings = strings,
                        searchMatches = uiState.searchMatches,
                        activeMatchIndex = uiState.currentMatchIndex,
                        onValueChange = { incoming ->
                            val processed = EditorController.applySmartTextChange(
                                oldValue = editorValue,
                                newValue = incoming,
                                settings = uiState.settings
                            )
                            editorValue = processed
                            val cursorPos = EditorController.computeCursorPosition(processed)
                            viewModel.onActiveContentChanged(processed.text, cursorPos)
                        },
                        modifier = Modifier.weight(1f)
                    )
                } else {
                    EmptyEditorPlaceholder(
                        strings = strings,
                        onOpenExplorer = { viewModel.toggleSidebar() },
                        onCreateMainJs = { viewModel.createQuickFile("main.js") },
                        modifier = Modifier.weight(1f)
                    )
                }

                if (uiState.settings.quickKeysVisible && activeFile != null) {
                    QuickKeysBar(
                        strings = strings,
                        tabSize = uiState.settings.tabSize,
                        canUndo = uiState.canUndo,
                        canRedo = uiState.canRedo,
                        onInsertText = { textToInsert, offset ->
                            val updated = EditorController.insertQuickText(editorValue, textToInsert, offset)
                            editorValue = updated
                            val cursorPos = EditorController.computeCursorPosition(updated)
                            viewModel.onActiveContentChanged(updated.text, cursorPos)
                        },
                        onUndo = { viewModel.undo() },
                        onRedo = { viewModel.redo() },
                        onFormat = { viewModel.formatActiveCode() }
                    )
                }

                EditorStatusBar(
                    strings = strings,
                    cursorPosition = uiState.cursorPosition,
                    language = activeFile?.language,
                    tabSize = uiState.settings.tabSize
                )
            }

            FileExplorerDrawer(
                isOpen = uiState.isSidebarOpen,
                files = uiState.files,
                activeFileId = uiState.activeFileId,
                strings = strings,
                onClose = { viewModel.closeSidebar() },
                onSelectFile = { viewModel.selectTab(it) },
                onQuickCreateFile = { viewModel.createAutoNumberedFile() },
                onCreateFolder = { viewModel.createFolder(it) },
                onRenameFile = { id, name -> viewModel.renameFile(id, name) },
                onDeleteFile = { viewModel.deleteFile(it) },
                onExportSingleFile = { viewModel.exportSingleFile(it) },
                onSaveBackOriginal = { viewModel.saveBackToOriginal(it) },
                onImportFilesClick = { importLauncher.launch(arrayOf("*/*")) }
            )
        }
    }

    TemplatesModal(
        isOpen = uiState.isTemplatesOpen,
        language = uiState.settings.language,
        strings = strings,
        onDismiss = { viewModel.closeTemplates() },
        onSelectTemplate = { viewModel.applyTemplate(it) }
    )

    LivePreviewModal(
        isOpen = uiState.isPreviewOpen,
        files = uiState.files,
        strings = strings,
        onDismiss = { viewModel.closePreview() }
    )

    SettingsModal(
        isOpen = uiState.isSettingsOpen,
        settings = uiState.settings,
        strings = strings,
        updateState = updateState,
        onDismiss = { viewModel.closeSettings() },
        onUpdateSettings = { viewModel.updateSettings(it) },
        onCheckForUpdates = { viewModel.checkForUpdates() },
        onStartDownloadUpdate = { release ->
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
                ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS)
                != PackageManager.PERMISSION_GRANTED
            ) {
                pendingDownloadRelease = release
                notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
            } else {
                viewModel.startUpdateDownload(release)
            }
        },
        onCancelDownloadUpdate = { viewModel.cancelUpdateDownload() },
        onInstallDownloadedApk = { path -> viewModel.installDownloadedApk(path) },
        onResetProject = { viewModel.resetProjectToDefault() }
    )
}

@Composable
private fun EmptyEditorPlaceholder(
    strings: AppStrings,
    onOpenExplorer: () -> Unit,
    onCreateMainJs: () -> Unit,
    modifier: Modifier = Modifier
) {
    val theme = LocalNoteMyTheme.current

    Box(
        modifier = modifier
            .fillMaxWidth()
            .background(theme.editorBg)
            .padding(24.dp),
        contentAlignment = Alignment.Center
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Text(
                text = strings.noActiveFileTitle,
                color = theme.textColor,
                fontSize = 16.sp,
                fontWeight = FontWeight.SemiBold
            )
            Text(
                text = strings.noActiveFileDesc,
                color = theme.tabText,
                fontSize = 12.sp,
                textAlign = TextAlign.Center
            )
            Spacer(modifier = Modifier.height(6.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                Button(
                    onClick = onOpenExplorer,
                    shape = RoundedCornerShape(10.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = theme.accentColor,
                        contentColor = Color(0xFF0B1120)
                    )
                ) {
                    Text(
                        text = strings.openFileExplorer,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold
                    )
                }

                OutlinedButton(
                    onClick = onCreateMainJs,
                    shape = RoundedCornerShape(10.dp)
                ) {
                    Text(
                        text = strings.createMainJs,
                        color = theme.textColor,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Medium
                    )
                }
            }
        }
    }
}
