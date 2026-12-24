package com.muzrc.notemy.viewmodel

import android.app.Application
import android.net.Uri
import androidx.compose.ui.text.TextRange
import androidx.compose.ui.text.input.TextFieldValue
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.muzrc.notemy.BuildConfig
import com.muzrc.notemy.data.AppPreferences
import com.muzrc.notemy.data.ProjectExportManager
import com.muzrc.notemy.data.StarterTemplates
import com.muzrc.notemy.data.WorkspaceRepository
import com.muzrc.notemy.editor.EditorController
import com.muzrc.notemy.editor.UndoStack
import com.muzrc.notemy.i18n.AppStrings
import com.muzrc.notemy.i18n.StringsProvider
import com.muzrc.notemy.model.CursorPosition
import com.muzrc.notemy.model.EditorSettings
import com.muzrc.notemy.model.FileItem
import com.muzrc.notemy.model.ProjectTemplate
import com.muzrc.notemy.updater.ApkDownloadService
import com.muzrc.notemy.updater.ApkInstaller
import com.muzrc.notemy.updater.InstallLaunchStatus
import com.muzrc.notemy.updater.ReleaseInfo
import com.muzrc.notemy.updater.UpdateManager
import com.muzrc.notemy.updater.UpdateUiState
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File

data class EditorUiState(
    val files: List<FileItem> = StarterTemplates.defaultFiles,
    val activeFileId: String? = StarterTemplates.defaultFiles.firstOrNull { it.isOpen && !it.isFolder }?.id,
    val settings: EditorSettings = EditorSettings(),
    val cursorPosition: CursorPosition = CursorPosition(),
    val canUndo: Boolean = false,
    val canRedo: Boolean = false,
    val isSidebarOpen: Boolean = false,
    val isPreviewOpen: Boolean = false,
    val isSettingsOpen: Boolean = false,
    val isTemplatesOpen: Boolean = false,
    val isSearchOpen: Boolean = false,
    val searchQuery: String = "",
    val replaceQuery: String = "",
    val matchCase: Boolean = false,
    val searchMatches: List<IntRange> = emptyList(),
    val currentMatchIndex: Int = -1,
    val pendingSelectionOverride: TextRange? = null,
    val statusNotice: String? = null
) {
    val activeFile: FileItem?
        get() = files.firstOrNull { it.id == activeFileId }
}

class EditorViewModel(application: Application) : AndroidViewModel(application) {

    private val repository = WorkspaceRepository(application.applicationContext)
    private val preferences = AppPreferences(application.applicationContext)

    private val _uiState = MutableStateFlow(
        EditorUiState(settings = preferences.loadSettings())
    )
    val uiState: StateFlow<EditorUiState> = _uiState.asStateFlow()

    val updateState: StateFlow<UpdateUiState> = ApkDownloadService.state

    private val historyMap = mutableMapOf<String, UndoStack>()
    private var autoSaveJob: Job? = null

    private fun currentStrings(): AppStrings =
        StringsProvider.get(_uiState.value.settings.language)

    init {
        val saved = repository.loadWorkspace()
        if (saved != null && saved.files.isNotEmpty()) {
            val validActiveId = saved.activeFileId?.takeIf { id ->
                saved.files.any { it.id == id && !it.isFolder }
            } ?: saved.files.firstOrNull { it.isOpen && !it.isFolder }?.id
                ?: saved.files.firstOrNull { !it.isFolder }?.id

            _uiState.update {
                it.copy(
                    files = saved.files,
                    activeFileId = validActiveId
                )
            }
        }

        _uiState.value.files
            .filterNot { it.isFolder }
            .forEach { file ->
                historyMap[file.id] = UndoStack.initial(file.content)
            }
    }

    private fun stackFor(fileId: String, currentContent: String): UndoStack {
        return historyMap.getOrPut(fileId) { UndoStack.initial(currentContent) }
    }

    private fun scheduleAutoSave(immediate: Boolean = false) {
        autoSaveJob?.cancel()
        autoSaveJob = viewModelScope.launch(Dispatchers.IO) {
            if (!immediate) {
                delay(800L)
            }
            val snapshot = _uiState.value
            repository.saveWorkspace(snapshot.files, snapshot.activeFileId)
        }
    }

    // --- Kawalan Panel, Modal & Tetapan ---

    fun toggleSidebar() {
        _uiState.update { it.copy(isSidebarOpen = !it.isSidebarOpen) }
    }

    fun closeSidebar() {
        _uiState.update { it.copy(isSidebarOpen = false) }
    }

    fun openPreview() {
        _uiState.update { it.copy(isPreviewOpen = true) }
    }

    fun closePreview() {
        _uiState.update { it.copy(isPreviewOpen = false) }
    }

    fun openSettings() {
        _uiState.update { it.copy(isSettingsOpen = true) }
    }

    fun closeSettings() {
        _uiState.update { it.copy(isSettingsOpen = false) }
    }

    fun openTemplates() {
        _uiState.update { it.copy(isTemplatesOpen = true) }
    }

    fun closeTemplates() {
        _uiState.update { it.copy(isTemplatesOpen = false) }
    }

    fun updateSettings(newSettings: EditorSettings) {
        _uiState.update { it.copy(settings = newSettings) }
        preferences.saveSettings(newSettings)
    }

    fun resetProjectToDefault() {
        val strings = currentStrings()
        historyMap.clear()
        val defaults = StarterTemplates.defaultFiles.map { it.copy(lastModified = System.currentTimeMillis()) }
        defaults.filterNot { it.isFolder }.forEach { f ->
            historyMap[f.id] = UndoStack.initial(f.content)
        }
        val firstActive = defaults.firstOrNull { it.isOpen && !it.isFolder }?.id
            ?: defaults.firstOrNull { !it.isFolder }?.id

        _uiState.update { state ->
            state.copy(
                files = defaults,
                activeFileId = firstActive,
                canUndo = false,
                canRedo = false,
                cursorPosition = CursorPosition(),
                searchMatches = emptyList(),
                currentMatchIndex = -1,
                statusNotice = strings.noticeProjectReset
            )
        }
        scheduleAutoSave(immediate = true)
    }

    // --- Sistem Kemas Kini Manual Dalam Aplikasi ---

    fun checkForUpdates() {
        if (updateState.value is UpdateUiState.Checking || updateState.value is UpdateUiState.Downloading) {
            return
        }
        val strings = currentStrings()
        ApkDownloadService.setState(UpdateUiState.Checking)
        viewModelScope.launch {
            val result = UpdateManager.checkLatestRelease()
            result.onSuccess { release ->
                if (release != null) {
                    ApkDownloadService.setState(UpdateUiState.Available(release))
                } else {
                    ApkDownloadService.setState(UpdateUiState.UpToDate(BuildConfig.VERSION_NAME))
                }
            }.onFailure {
                ApkDownloadService.setState(
                    UpdateUiState.Error(strings.noticeUpdateCheckFailed)
                )
            }
        }
    }

    fun startUpdateDownload(release: ReleaseInfo) {
        ApkDownloadService.startDownload(
            context = getApplication(),
            release = release,
            languageCode = _uiState.value.settings.language.code
        )
    }

    fun cancelUpdateDownload() {
        ApkDownloadService.cancelDownload(getApplication())
    }

    fun installDownloadedApk(apkFilePath: String) {
        val strings = currentStrings()
        val status = ApkInstaller.launchInstall(
            context = getApplication(),
            apkFile = File(apkFilePath),
            openPermissionSettingsIfNeeded = true
        )
        when (status) {
            InstallLaunchStatus.PERMISSION_REQUIRED -> {
                showStatusNotice(strings.noticeInstallPermissionNeeded)
            }
            InstallLaunchStatus.INVALID_APK -> {
                ApkDownloadService.setState(UpdateUiState.Error(strings.noticeInvalidApk))
            }
            InstallLaunchStatus.FAILED -> {
                showStatusNotice(strings.noticeInstallerFailed)
            }
            InstallLaunchStatus.LAUNCHED -> Unit
        }
    }

    // --- Operasi Tab & Fail ---

    fun selectTab(fileId: String) {
        val target = _uiState.value.files.firstOrNull { it.id == fileId && !it.isFolder } ?: return
        val stack = stackFor(target.id, target.content)
        _uiState.update { state ->
            val updatedFiles = state.files.map { f ->
                if (f.id == target.id && !f.isOpen) f.copy(isOpen = true) else f
            }
            val matches = if (state.isSearchOpen && state.searchQuery.isNotEmpty()) {
                EditorController.findMatches(target.content, state.searchQuery, state.matchCase)
            } else {
                emptyList()
            }
            state.copy(
                files = updatedFiles,
                activeFileId = target.id,
                canUndo = stack.canUndo,
                canRedo = stack.canRedo,
                cursorPosition = CursorPosition(),
                searchMatches = matches,
                currentMatchIndex = if (matches.isNotEmpty()) 0 else -1,
                pendingSelectionOverride = null
            )
        }
        scheduleAutoSave()
    }

    fun closeTab(fileId: String) {
        _uiState.update { state ->
            val updatedFiles = state.files.map { file ->
                if (file.id == fileId) file.copy(isOpen = false) else file
            }
            val nextActiveId = if (state.activeFileId == fileId) {
                updatedFiles.firstOrNull { it.isOpen && !it.isFolder }?.id
            } else {
                state.activeFileId
            }
            val nextFile = updatedFiles.firstOrNull { it.id == nextActiveId }
            val nextStack = nextFile?.let { stackFor(it.id, it.content) }

            state.copy(
                files = updatedFiles,
                activeFileId = nextActiveId,
                canUndo = nextStack?.canUndo ?: false,
                canRedo = nextStack?.canRedo ?: false,
                cursorPosition = CursorPosition(),
                searchMatches = emptyList(),
                currentMatchIndex = -1
            )
        }
        scheduleAutoSave(immediate = true)
    }

    fun closeAllTabs() {
        _uiState.update { state ->
            state.copy(
                files = state.files.map { it.copy(isOpen = false) },
                activeFileId = null,
                canUndo = false,
                canRedo = false,
                cursorPosition = CursorPosition(),
                searchMatches = emptyList(),
                currentMatchIndex = -1
            )
        }
        scheduleAutoSave(immediate = true)
    }

    fun createAutoNumberedFile() {
        val existingLower = _uiState.value.files.map { it.name.lowercase() }.toSet()
        var count = 1
        while (existingLower.contains("file $count.txt")) {
            count++
        }
        createQuickFile("File $count.txt")
    }

    fun createQuickFile(name: String = "main.js") {
        val cleaned = WorkspaceRepository.sanitizeFileName(name).ifBlank { "File 1.txt" }
        val existingLower = _uiState.value.files.map { it.name.lowercase() }.toSet()
        var finalName = cleaned
        if (existingLower.contains(finalName.lowercase())) {
            val base = cleaned.substringBeforeLast('.', cleaned)
            val ext = cleaned.substringAfterLast('.', "")
            var idx = 1
            while (existingLower.contains(finalName.lowercase())) {
                finalName = if (ext.isNotEmpty() && cleaned.contains('.')) "${base}_$idx.$ext" else "${base}_$idx"
                idx++
            }
        }

        val newId = "f_${System.currentTimeMillis()}"
        val starterContent = currentStrings().newFileComment.replace("{name}", finalName)
        val newFile = FileItem(
            id = newId,
            name = finalName,
            path = "/$finalName",
            content = starterContent,
            language = StarterTemplates.detectLanguage(finalName),
            isFolder = false,
            parentId = null,
            isOpen = true,
            isUnsaved = false
        )
        historyMap[newId] = UndoStack.initial(starterContent)

        _uiState.update { state ->
            state.copy(
                files = state.files + newFile,
                activeFileId = newId,
                canUndo = false,
                canRedo = false,
                cursorPosition = CursorPosition()
            )
        }
        scheduleAutoSave(immediate = true)
    }

    fun createFolder(name: String) {
        val cleaned = WorkspaceRepository.sanitizeFileName(name)
        if (cleaned.isBlank()) return

        val folder = FileItem(
            id = "dir_${System.currentTimeMillis()}",
            name = cleaned,
            path = "/$cleaned",
            content = "",
            language = "text",
            isFolder = true,
            parentId = null,
            isOpen = false,
            isUnsaved = false
        )

        _uiState.update { state ->
            state.copy(files = state.files + folder)
        }
        scheduleAutoSave(immediate = true)
    }

    fun renameFile(fileId: String, newName: String) {
        val cleaned = WorkspaceRepository.sanitizeFileName(newName)
        if (cleaned.isBlank()) return

        _uiState.update { state ->
            val updatedFiles = state.files.map { file ->
                if (file.id == fileId) {
                    file.copy(
                        name = cleaned,
                        path = "/$cleaned",
                        language = if (file.isFolder) file.language else StarterTemplates.detectLanguage(cleaned),
                        lastModified = System.currentTimeMillis()
                    )
                } else {
                    file
                }
            }
            state.copy(files = updatedFiles)
        }
        scheduleAutoSave(immediate = true)
    }

    fun deleteFile(fileId: String) {
        _uiState.update { state ->
            val idsToRemove = mutableSetOf(fileId)
            var added: Boolean
            do {
                added = false
                state.files.forEach { item ->
                    if (item.parentId in idsToRemove && idsToRemove.add(item.id)) {
                        added = true
                    }
                }
            } while (added)

            idsToRemove.forEach { historyMap.remove(it) }

            val remaining = state.files.filterNot { it.id in idsToRemove }
            val nextActiveId = if (state.activeFileId in idsToRemove) {
                remaining.firstOrNull { it.isOpen && !it.isFolder }?.id
            } else {
                state.activeFileId
            }
            val nextFile = remaining.firstOrNull { it.id == nextActiveId }
            val nextStack = nextFile?.let { stackFor(it.id, it.content) }

            state.copy(
                files = remaining,
                activeFileId = nextActiveId,
                canUndo = nextStack?.canUndo ?: false,
                canRedo = nextStack?.canRedo ?: false,
                cursorPosition = CursorPosition(),
                searchMatches = emptyList(),
                currentMatchIndex = -1
            )
        }
        scheduleAutoSave(immediate = true)
    }

    fun applyTemplate(template: ProjectTemplate) {
        historyMap.clear()
        val freshFiles = template.files.map { file ->
            file.copy(lastModified = System.currentTimeMillis())
        }
        freshFiles.filterNot { it.isFolder }.forEach { file ->
            historyMap[file.id] = UndoStack.initial(file.content)
        }
        val firstActive = freshFiles.firstOrNull { it.isOpen && !it.isFolder }?.id
            ?: freshFiles.firstOrNull { !it.isFolder }?.id

        _uiState.update { state ->
            state.copy(
                files = freshFiles,
                activeFileId = firstActive,
                canUndo = false,
                canRedo = false,
                cursorPosition = CursorPosition(),
                searchMatches = emptyList(),
                currentMatchIndex = -1,
                isTemplatesOpen = false
            )
        }
        scheduleAutoSave(immediate = true)
    }

    // --- Open With, Import & Eksport ---

    fun openExternalUri(uri: Uri) {
        val strings = currentStrings()
        viewModelScope.launch {
            val result = withContext(Dispatchers.IO) {
                repository.readExternalUri(uri)
            }
            result.onSuccess { payload ->
                val detectedLang = StarterTemplates.detectLanguage(payload.name)
                var targetId = "ext_${System.currentTimeMillis()}"

                _uiState.update { state ->
                    val existing = state.files.firstOrNull {
                        !it.isFolder && (it.sourceUri == payload.sourceUri || it.name.equals(payload.name, ignoreCase = true))
                    }

                    val updatedFiles = if (existing != null) {
                        targetId = existing.id
                        state.files.map { f ->
                            if (f.id == existing.id) {
                                f.copy(
                                    content = payload.content,
                                    language = detectedLang,
                                    isOpen = true,
                                    isUnsaved = false,
                                    sourceUri = payload.sourceUri,
                                    lastModified = System.currentTimeMillis()
                                )
                            } else {
                                f
                            }
                        }
                    } else {
                        state.files + FileItem(
                            id = targetId,
                            name = payload.name,
                            path = "/${payload.name}",
                            content = payload.content,
                            language = detectedLang,
                            isFolder = false,
                            parentId = null,
                            isOpen = true,
                            isUnsaved = false,
                            sourceUri = payload.sourceUri
                        )
                    }

                    historyMap[targetId] = UndoStack.initial(payload.content)
                    val notice = if (payload.truncated) {
                        strings.noticeExternalTruncated.replace("{name}", payload.name)
                    } else {
                        strings.noticeExternalOpened.replace("{name}", payload.name)
                    }

                    state.copy(
                        files = updatedFiles,
                        activeFileId = targetId,
                        canUndo = false,
                        canRedo = false,
                        cursorPosition = CursorPosition(),
                        statusNotice = notice
                    )
                }
                scheduleAutoSave(immediate = true)
            }.onFailure {
                showStatusNotice(strings.noticeExternalOpenFailed)
            }
        }
    }

    fun importExternalUris(uris: List<Uri>) {
        if (uris.isEmpty()) return
        val strings = currentStrings()
        viewModelScope.launch {
            val imported = withContext(Dispatchers.IO) {
                uris.mapNotNull { uri ->
                    repository.readExternalUri(uri).getOrNull()
                }
            }
            if (imported.isEmpty()) {
                showStatusNotice(strings.noticeImportNone)
                return@launch
            }

            val baseTime = System.currentTimeMillis()
            val newItems = imported.mapIndexed { idx, payload ->
                val id = "imp_${baseTime}_$idx"
                historyMap[id] = UndoStack.initial(payload.content)
                FileItem(
                    id = id,
                    name = payload.name,
                    path = "/${payload.name}",
                    content = payload.content,
                    language = StarterTemplates.detectLanguage(payload.name),
                    isFolder = false,
                    parentId = null,
                    isOpen = true,
                    isUnsaved = false,
                    sourceUri = payload.sourceUri
                )
            }

            _uiState.update { state ->
                state.copy(
                    files = state.files + newItems,
                    activeFileId = newItems.first().id,
                    canUndo = false,
                    canRedo = false,
                    cursorPosition = CursorPosition(),
                    isSidebarOpen = false,
                    statusNotice = strings.noticeImportSuccess.replace("{count}", newItems.size.toString())
                )
            }
            scheduleAutoSave(immediate = true)
        }
    }

    fun saveActiveFile() {
        val active = _uiState.value.activeFile ?: return
        if (active.isFolder) return

        // Jika fail dibuka dari luar (Open With), tulis balik terus ke fail asal
        if (!active.sourceUri.isNullOrBlank()) {
            saveBackToOriginal(active.id)
            return
        }

        // Fail ruang kerja tempatan: tandakan disimpan & simpan segera ke storan dalaman
        val strings = currentStrings()
        _uiState.update { state ->
            state.copy(
                files = state.files.map { f ->
                    if (f.id == active.id) f.copy(isUnsaved = false, lastModified = System.currentTimeMillis()) else f
                },
                statusNotice = strings.noticeFileSavedLocal.replace("{name}", active.name)
            )
        }
        scheduleAutoSave(immediate = true)
    }

    fun saveBackToOriginal(fileId: String) {
        val strings = currentStrings()
        val target = _uiState.value.files.firstOrNull { it.id == fileId && !it.isFolder } ?: return
        val uriString = target.sourceUri
        if (uriString.isNullOrBlank()) {
            showStatusNotice(strings.noticeNoSourceUri)
            return
        }

        viewModelScope.launch {
            val result = withContext(Dispatchers.IO) {
                repository.writeToExternalUri(uriString, target.content)
            }
            result.onSuccess {
                _uiState.update { state ->
                    state.copy(
                        files = state.files.map { f ->
                            if (f.id == fileId) f.copy(isUnsaved = false) else f
                        },
                        statusNotice = strings.noticeSaveBackSuccess.replace("{name}", target.name)
                    )
                }
                scheduleAutoSave(immediate = true)
            }.onFailure {
                showStatusNotice(strings.noticeSaveBackReadOnly)
            }
        }
    }

    fun exportProjectZip() {
        val strings = currentStrings()
        val currentFiles = _uiState.value.files
        viewModelScope.launch {
            val result = withContext(Dispatchers.IO) {
                ProjectExportManager.exportProjectZip(
                    context = getApplication(),
                    files = currentFiles,
                    projectBaseName = "notemy-project"
                )
            }
            result.onSuccess { info ->
                showStatusNotice(strings.noticeZipSaved.replace("{path}", info.locationLabel))
            }.onFailure {
                showStatusNotice(strings.noticeZipFailed)
            }
        }
    }

    fun exportSingleFile(fileId: String) {
        val strings = currentStrings()
        val target = _uiState.value.files.firstOrNull { it.id == fileId && !it.isFolder } ?: return
        viewModelScope.launch {
            val result = withContext(Dispatchers.IO) {
                ProjectExportManager.exportSingleFile(getApplication(), target)
            }
            result.onSuccess { info ->
                _uiState.update { state ->
                    state.copy(
                        files = state.files.map { f ->
                            if (f.id == fileId) f.copy(isUnsaved = false) else f
                        },
                        statusNotice = strings.noticeFileSaved.replace("{path}", info.locationLabel)
                    )
                }
                scheduleAutoSave(immediate = true)
            }.onFailure {
                showStatusNotice(strings.noticeFileSaveFailed.replace("{name}", target.name))
            }
        }
    }

    // --- Suntingan Kod, Undo/Redo & Format ---

    fun onActiveContentChanged(newContent: String, cursorPosition: CursorPosition) {
        val state = _uiState.value
        val activeId = state.activeFileId ?: return
        val activeFile = state.activeFile ?: return

        if (activeFile.content == newContent) {
            if (state.cursorPosition != cursorPosition) {
                _uiState.update { it.copy(cursorPosition = cursorPosition) }
            }
            return
        }

        val updatedStack = stackFor(activeId, activeFile.content).push(newContent)
        historyMap[activeId] = updatedStack

        _uiState.update { cur ->
            val updatedFiles = cur.files.map { file ->
                if (file.id == activeId) {
                    file.copy(
                        content = newContent,
                        isUnsaved = true,
                        lastModified = System.currentTimeMillis()
                    )
                } else {
                    file
                }
            }
            val matches = if (cur.isSearchOpen && cur.searchQuery.isNotEmpty()) {
                EditorController.findMatches(newContent, cur.searchQuery, cur.matchCase)
            } else {
                emptyList()
            }
            val clampedMatchIdx = when {
                matches.isEmpty() -> -1
                cur.currentMatchIndex in matches.indices -> cur.currentMatchIndex
                else -> 0
            }

            cur.copy(
                files = updatedFiles,
                cursorPosition = cursorPosition,
                canUndo = updatedStack.canUndo,
                canRedo = updatedStack.canRedo,
                searchMatches = matches,
                currentMatchIndex = clampedMatchIdx
            )
        }
        scheduleAutoSave()
    }

    fun updateCursorPosition(position: CursorPosition) {
        if (_uiState.value.cursorPosition != position) {
            _uiState.update { it.copy(cursorPosition = position) }
        }
    }

    fun undo() {
        val state = _uiState.value
        val activeId = state.activeFileId ?: return
        val activeFile = state.activeFile ?: return

        val (nextStack, previousContent) = stackFor(activeId, activeFile.content).undo()
        if (previousContent == null) return
        historyMap[activeId] = nextStack

        applyProgrammaticContent(activeId, previousContent, nextStack)
    }

    fun redo() {
        val state = _uiState.value
        val activeId = state.activeFileId ?: return
        val activeFile = state.activeFile ?: return

        val (nextStack, nextContent) = stackFor(activeId, activeFile.content).redo()
        if (nextContent == null) return
        historyMap[activeId] = nextStack

        applyProgrammaticContent(activeId, nextContent, nextStack)
    }

    fun formatActiveCode() {
        val state = _uiState.value
        val activeId = state.activeFileId ?: return
        val activeFile = state.activeFile ?: return

        val formatted = EditorController.formatCode(activeFile.content, state.settings.tabSize)
        if (formatted == activeFile.content) return

        val nextStack = stackFor(activeId, activeFile.content).push(formatted)
        historyMap[activeId] = nextStack

        applyProgrammaticContent(activeId, formatted, nextStack)
    }

    private fun applyProgrammaticContent(fileId: String, content: String, stack: UndoStack) {
        _uiState.update { cur ->
            val updatedFiles = cur.files.map { file ->
                if (file.id == fileId) {
                    file.copy(
                        content = content,
                        isUnsaved = true,
                        lastModified = System.currentTimeMillis()
                    )
                } else {
                    file
                }
            }
            val matches = if (cur.isSearchOpen && cur.searchQuery.isNotEmpty()) {
                EditorController.findMatches(content, cur.searchQuery, cur.matchCase)
            } else {
                emptyList()
            }
            cur.copy(
                files = updatedFiles,
                canUndo = stack.canUndo,
                canRedo = stack.canRedo,
                searchMatches = matches,
                currentMatchIndex = if (matches.isNotEmpty()) 0 else -1
            )
        }
        scheduleAutoSave()
    }

    // --- Kawalan Carian & Ganti ---

    fun toggleSearch() {
        _uiState.update { state ->
            val willOpen = !state.isSearchOpen
            val content = state.activeFile?.content.orEmpty()
            val matches = if (willOpen && state.searchQuery.isNotEmpty()) {
                EditorController.findMatches(content, state.searchQuery, state.matchCase)
            } else {
                emptyList()
            }
            state.copy(
                isSearchOpen = willOpen,
                searchMatches = matches,
                currentMatchIndex = if (matches.isNotEmpty()) 0 else -1,
                pendingSelectionOverride = matches.firstOrNull()?.let { TextRange(it.first, it.last + 1) }
            )
        }
    }

    fun closeSearch() {
        _uiState.update {
            it.copy(
                isSearchOpen = false,
                searchMatches = emptyList(),
                currentMatchIndex = -1,
                pendingSelectionOverride = null
            )
        }
    }

    fun updateSearchQuery(query: String) {
        _uiState.update { state ->
            val content = state.activeFile?.content.orEmpty()
            val matches = EditorController.findMatches(content, query, state.matchCase)
            val firstMatch = matches.firstOrNull()
            state.copy(
                searchQuery = query,
                searchMatches = matches,
                currentMatchIndex = if (firstMatch != null) 0 else -1,
                pendingSelectionOverride = firstMatch?.let { TextRange(it.first, it.last + 1) }
            )
        }
    }

    fun updateReplaceQuery(query: String) {
        _uiState.update { it.copy(replaceQuery = query) }
    }

    fun toggleMatchCase() {
        _uiState.update { state ->
            val nextCase = !state.matchCase
            val content = state.activeFile?.content.orEmpty()
            val matches = EditorController.findMatches(content, state.searchQuery, nextCase)
            val firstMatch = matches.firstOrNull()
            state.copy(
                matchCase = nextCase,
                searchMatches = matches,
                currentMatchIndex = if (firstMatch != null) 0 else -1,
                pendingSelectionOverride = firstMatch?.let { TextRange(it.first, it.last + 1) }
            )
        }
    }

    fun nextMatch() {
        _uiState.update { state ->
            if (state.searchMatches.isEmpty()) return@update state
            val nextIdx = (state.currentMatchIndex + 1) % state.searchMatches.size
            val range = state.searchMatches[nextIdx]
            state.copy(
                currentMatchIndex = nextIdx,
                pendingSelectionOverride = TextRange(range.first, range.last + 1)
            )
        }
    }

    fun prevMatch() {
        _uiState.update { state ->
            if (state.searchMatches.isEmpty()) return@update state
            val prevIdx = (state.currentMatchIndex - 1 + state.searchMatches.size) % state.searchMatches.size
            val range = state.searchMatches[prevIdx]
            state.copy(
                currentMatchIndex = prevIdx,
                pendingSelectionOverride = TextRange(range.first, range.last + 1)
            )
        }
    }

    fun replaceCurrentMatch() {
        val state = _uiState.value
        val activeId = state.activeFileId ?: return
        val activeFile = state.activeFile ?: return
        val matchRange = state.searchMatches.getOrNull(state.currentMatchIndex) ?: return

        val updated = EditorController.replaceRange(activeFile.content, matchRange, state.replaceQuery)
        val nextStack = stackFor(activeId, activeFile.content).push(updated)
        historyMap[activeId] = nextStack
        applyProgrammaticContent(activeId, updated, nextStack)
    }

    fun replaceAllMatches() {
        val state = _uiState.value
        val activeId = state.activeFileId ?: return
        val activeFile = state.activeFile ?: return
        if (state.searchQuery.isEmpty()) return

        val updated = EditorController.replaceAll(
            content = activeFile.content,
            query = state.searchQuery,
            replacement = state.replaceQuery,
            matchCase = state.matchCase
        )
        if (updated == activeFile.content) return

        val nextStack = stackFor(activeId, activeFile.content).push(updated)
        historyMap[activeId] = nextStack
        applyProgrammaticContent(activeId, updated, nextStack)
    }

    fun consumeSelectionOverride() {
        if (_uiState.value.pendingSelectionOverride != null) {
            _uiState.update { it.copy(pendingSelectionOverride = null) }
        }
    }

    fun showStatusNotice(message: String) {
        _uiState.update { it.copy(statusNotice = message) }
    }

    fun clearStatusNotice() {
        _uiState.update { it.copy(statusNotice = null) }
    }

    fun computeTextFieldValue(current: TextFieldValue, content: String): TextFieldValue {
        val clampedStart = current.selection.start.coerceIn(0, content.length)
        val clampedEnd = current.selection.end.coerceIn(0, content.length)
        return TextFieldValue(
            text = content,
            selection = TextRange(clampedStart, clampedEnd)
        )
    }
}
