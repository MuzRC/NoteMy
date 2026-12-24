package com.muzrc.notemy.viewmodel

import androidx.compose.ui.text.TextRange
import androidx.compose.ui.text.input.TextFieldValue
import androidx.lifecycle.ViewModel
import com.muzrc.notemy.data.StarterTemplates
import com.muzrc.notemy.editor.EditorController
import com.muzrc.notemy.editor.UndoStack
import com.muzrc.notemy.model.CursorPosition
import com.muzrc.notemy.model.EditorSettings
import com.muzrc.notemy.model.FileItem
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update

data class EditorUiState(
    val files: List<FileItem> = StarterTemplates.defaultFiles,
    val activeFileId: String? = StarterTemplates.defaultFiles.firstOrNull { it.isOpen && !it.isFolder }?.id,
    val settings: EditorSettings = EditorSettings(),
    val cursorPosition: CursorPosition = CursorPosition(),
    val canUndo: Boolean = false,
    val canRedo: Boolean = false,
    val isSidebarOpen: Boolean = false,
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

class EditorViewModel : ViewModel() {

    private val _uiState = MutableStateFlow(EditorUiState())
    val uiState: StateFlow<EditorUiState> = _uiState.asStateFlow()

    private val historyMap = mutableMapOf<String, UndoStack>()

    init {
        _uiState.value.files
            .filterNot { it.isFolder }
            .forEach { file ->
                historyMap[file.id] = UndoStack.initial(file.content)
            }
    }

    private fun stackFor(fileId: String, currentContent: String): UndoStack {
        return historyMap.getOrPut(fileId) { UndoStack.initial(currentContent) }
    }

    fun selectTab(fileId: String) {
        val target = _uiState.value.files.firstOrNull { it.id == fileId && !it.isFolder } ?: return
        val stack = stackFor(target.id, target.content)
        _uiState.update { state ->
            val matches = if (state.isSearchOpen && state.searchQuery.isNotEmpty()) {
                EditorController.findMatches(target.content, state.searchQuery, state.matchCase)
            } else {
                emptyList()
            }
            state.copy(
                activeFileId = target.id,
                canUndo = stack.canUndo,
                canRedo = stack.canRedo,
                cursorPosition = CursorPosition(),
                searchMatches = matches,
                currentMatchIndex = if (matches.isNotEmpty()) 0 else -1,
                pendingSelectionOverride = null
            )
        }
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
    }

    fun createQuickFile(name: String = "main.js") {
        val existingLower = _uiState.value.files.map { it.name.lowercase() }.toSet()
        var finalName = name
        if (existingLower.contains(finalName.lowercase())) {
            val base = name.substringBeforeLast('.', name)
            val ext = name.substringAfterLast('.', "")
            var idx = 1
            while (existingLower.contains(finalName.lowercase())) {
                finalName = if (ext.isNotEmpty()) "${base}_$idx.$ext" else "${base}_$idx"
                idx++
            }
        }

        val newId = "f_${System.currentTimeMillis()}"
        val starterContent = "// Fail baharu: $finalName\n"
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
    }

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

    // --- Status & Pemberitahuan sementara untuk modul Fasa 3 & 4 ---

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
