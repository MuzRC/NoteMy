package com.muzrc.notemy.editor

import androidx.compose.ui.text.TextRange
import androidx.compose.ui.text.input.TextFieldValue
import com.muzrc.notemy.model.CursorPosition
import com.muzrc.notemy.model.EditorSettings

/**
 * Sejarah Buat Asal / Buat Semula (maksimum 30 langkah bagi setiap fail).
 */
data class UndoStack(
    val entries: List<String>,
    val index: Int
) {
    val canUndo: Boolean get() = index > 0
    val canRedo: Boolean get() = index < entries.lastIndex

    fun push(content: String): UndoStack {
        if (entries.getOrNull(index) == content) return this
        val truncated = entries.take(index + 1) + content
        val bounded = if (truncated.size > MAX_HISTORY) {
            truncated.drop(truncated.size - MAX_HISTORY)
        } else {
            truncated
        }
        return UndoStack(entries = bounded, index = bounded.lastIndex)
    }

    fun undo(): Pair<UndoStack, String?> {
        if (!canUndo) return this to null
        val targetIndex = index - 1
        return copy(index = targetIndex) to entries[targetIndex]
    }

    fun redo(): Pair<UndoStack, String?> {
        if (!canRedo) return this to null
        val targetIndex = index + 1
        return copy(index = targetIndex) to entries[targetIndex]
    }

    companion object {
        const val MAX_HISTORY = 30
        fun initial(content: String): UndoStack = UndoStack(listOf(content), 0)
    }
}

/**
 * Utiliti manipulasi teks pintar editor (auto-inden, auto-tutup kurungan, format, cari & ganti).
 */
object EditorController {

    private val bracketPairs: Map<Char, Char> = mapOf(
        '(' to ')',
        '[' to ']',
        '{' to '}',
        '"' to '"',
        '\'' to '\'',
        '`' to '`'
    )

    fun computeCursorPosition(value: TextFieldValue): CursorPosition {
        val text = value.text
        val start = value.selection.min.coerceIn(0, text.length)
        val end = value.selection.max.coerceIn(0, text.length)

        var line = 1
        var lastNewlineIndex = -1
        for (i in 0 until start) {
            if (text[i] == '\n') {
                line++
                lastNewlineIndex = i
            }
        }
        val column = start - lastNewlineIndex
        return CursorPosition(
            line = line,
            column = column,
            selectionLength = (end - start).coerceAtLeast(0)
        )
    }

    /**
     * Memproses suntingan pengguna secara pintar:
     * 1. Auto-inden pada kekunci Enter (termasuk kembang blok { | }).
     * 2. Auto-tutup kurungan & tanda petik (serta balut teks dipilih).
     * 3. Auto-padam pasangan kurungan kosong apabila menekan Backspace.
     */
    fun applySmartTextChange(
        oldValue: TextFieldValue,
        newValue: TextFieldValue,
        settings: EditorSettings
    ): TextFieldValue {
        if (newValue.composition != null || oldValue.text == newValue.text) {
            return newValue
        }

        val oldText = oldValue.text
        val newText = newValue.text
        val delta = newText.length - oldText.length

        // Kes 1: Sisipan 1 aksara (Enter atau kurungan/petik)
        if (delta == 1 && oldValue.selection.collapsed && newValue.selection.collapsed) {
            val insertPos = (newValue.selection.start - 1).coerceIn(0, newText.lastIndex)
            val insertedChar = newText[insertPos]

            // 1A. Auto-inden Enter
            if (insertedChar == '\n') {
                val beforeNewline = oldText.substring(0, insertPos.coerceIn(0, oldText.length))
                val afterNewline = oldText.substring(insertPos.coerceIn(0, oldText.length))
                val lastLine = beforeNewline.substringAfterLast('\n')
                val baseIndent = lastLine.takeWhile { it == ' ' || it == '\t' }
                val trimmedLast = lastLine.trim()
                val tabStr = " ".repeat(settings.tabSize.coerceIn(1, 8))

                val opensBlock = trimmedLast.endsWith("{") ||
                    trimmedLast.endsWith("(") ||
                    trimmedLast.endsWith("[") ||
                    trimmedLast.endsWith(":")

                val isBetweenBraces = trimmedLast.endsWith("{") && afterNewline.trimStart().startsWith("}")

                if (isBetweenBraces) {
                    val innerIndent = baseIndent + tabStr
                    val insertion = "\n$innerIndent\n$baseIndent"
                    val updated = beforeNewline + insertion + afterNewline
                    val cursor = (beforeNewline.length + 1 + innerIndent.length).coerceIn(0, updated.length)
                    return TextFieldValue(text = updated, selection = TextRange(cursor))
                }

                val targetIndent = if (opensBlock) baseIndent + tabStr else baseIndent
                if (targetIndent.isNotEmpty()) {
                    val updated = beforeNewline + "\n" + targetIndent + afterNewline
                    val cursor = (beforeNewline.length + 1 + targetIndent.length).coerceIn(0, updated.length)
                    return TextFieldValue(text = updated, selection = TextRange(cursor))
                }
            }

            // 1B. Auto-tutup kurungan & petik
            if (settings.autoCloseBrackets) {
                val closingChar = bracketPairs[insertedChar]
                if (closingChar != null) {
                    val afterInsert = newText.substring((insertPos + 1).coerceIn(0, newText.length))
                    val updated = newText.substring(0, insertPos + 1) + closingChar + afterInsert
                    val cursor = (insertPos + 1).coerceIn(0, updated.length)
                    return TextFieldValue(text = updated, selection = TextRange(cursor))
                }
            }
        }

        // Kes 2: Balut teks dipilih dengan kurungan/petik apabila autoCloseBrackets aktif
        if (settings.autoCloseBrackets && !oldValue.selection.collapsed && newValue.selection.collapsed) {
            val selStart = oldValue.selection.min.coerceIn(0, oldText.length)
            val selEnd = oldValue.selection.max.coerceIn(selStart, oldText.length)
            val expectedLenAfterSingleChar = oldText.length - (selEnd - selStart) + 1
            if (newText.length == expectedLenAfterSingleChar && selStart < newText.length) {
                val typedChar = newText[selStart]
                val closingChar = bracketPairs[typedChar]
                if (closingChar != null) {
                    val selectedText = oldText.substring(selStart, selEnd)
                    val wrapped = "$typedChar$selectedText$closingChar"
                    val updated = oldText.substring(0, selStart) + wrapped + oldText.substring(selEnd)
                    return TextFieldValue(
                        text = updated,
                        selection = TextRange(selStart + 1, selEnd + 1)
                    )
                }
            }
        }

        // Kes 3: Padam pasangan kurungan kosong dengan 1 Backspace
        if (settings.autoCloseBrackets && delta == -1 && oldValue.selection.collapsed && newValue.selection.collapsed) {
            val deletePos = newValue.selection.start
            if (deletePos in 0 until oldText.length && deletePos + 1 < oldText.length) {
                val deletedChar = oldText[deletePos]
                val nextChar = oldText[deletePos + 1]
                if (bracketPairs[deletedChar] == nextChar) {
                    val updated = oldText.substring(0, deletePos) + oldText.substring(deletePos + 2)
                    val cursor = deletePos.coerceIn(0, updated.length)
                    return TextFieldValue(text = updated, selection = TextRange(cursor))
                }
            }
        }

        return newValue
    }

    fun insertQuickText(
        current: TextFieldValue,
        textToInsert: String,
        cursorOffset: Int = 0
    ): TextFieldValue {
        val text = current.text
        val start = current.selection.min.coerceIn(0, text.length)
        val end = current.selection.max.coerceIn(start, text.length)

        val updated = text.substring(0, start) + textToInsert + text.substring(end)
        val newCursor = (start + textToInsert.length + cursorOffset).coerceIn(0, updated.length)
        return TextFieldValue(text = updated, selection = TextRange(newCursor))
    }

    fun formatCode(content: String, tabSize: Int): String {
        val safeTabSize = tabSize.coerceIn(1, 8)
        val lines = content.split("\n")
        var indentLevel = 0

        return lines.joinToString("\n") { rawLine ->
            val trimmed = rawLine.trim()
            if (trimmed.isEmpty()) return@joinToString ""

            if (trimmed.startsWith("}") || trimmed.startsWith("]") || trimmed.startsWith(")")) {
                indentLevel = (indentLevel - 1).coerceAtLeast(0)
            }

            val indent = " ".repeat(indentLevel * safeTabSize)
            val result = indent + trimmed

            if (trimmed.endsWith("{") || trimmed.endsWith("[") || trimmed.endsWith("(")) {
                indentLevel++
            }

            result
        }
    }

    fun findMatches(content: String, query: String, matchCase: Boolean): List<IntRange> {
        if (query.isEmpty() || content.isEmpty()) return emptyList()
        val matches = mutableListOf<IntRange>()
        var index = content.indexOf(query, startIndex = 0, ignoreCase = !matchCase)
        while (index != -1) {
            matches.add(index until (index + query.length))
            index = content.indexOf(query, startIndex = index + query.length, ignoreCase = !matchCase)
        }
        return matches
    }

    fun replaceRange(content: String, range: IntRange, replacement: String): String {
        if (range.first < 0 || range.last >= content.length) return content
        return content.substring(0, range.first) + replacement + content.substring(range.last + 1)
    }

    fun replaceAll(
        content: String,
        query: String,
        replacement: String,
        matchCase: Boolean
    ): String {
        if (query.isEmpty()) return content
        val regex = Regex(
            pattern = Regex.escape(query),
            options = if (matchCase) emptySet() else setOf(RegexOption.IGNORE_CASE)
        )
        return regex.replace(content) { replacement }
    }
}
