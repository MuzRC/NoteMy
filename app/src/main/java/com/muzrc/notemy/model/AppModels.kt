package com.muzrc.notemy.model

import androidx.compose.runtime.Immutable
import androidx.compose.ui.graphics.Color

enum class AppLanguage(val code: String, val displayName: String) {
    MS("ms", "Bahasa Melayu"),
    EN("en", "English");

    companion object {
        fun fromCode(code: String?): AppLanguage =
            entries.firstOrNull { it.code.equals(code, ignoreCase = true) } ?: MS
    }
}

enum class ThemeId(val key: String) {
    ACODE_DARK("acode-dark"),
    AMOLED_BLACK("amoled-black"),
    ONE_DARK("one-dark"),
    DRACULA("dracula"),
    MONOKAI("monokai"),
    GITHUB_LIGHT("github-light");

    companion object {
        fun fromKey(key: String?): ThemeId =
            entries.firstOrNull { it.key.equals(key, ignoreCase = true) } ?: ACODE_DARK
    }
}

@Immutable
data class EditorTheme(
    val id: ThemeId,
    val name: String,
    val isDark: Boolean,
    val bg: Color,
    val appBarBg: Color,
    val editorBg: Color,
    val sidebarBg: Color,
    val tabBg: Color,
    val activeTabBg: Color,
    val tabText: Color,
    val activeTabText: Color,
    val textColor: Color,
    val gutterBg: Color,
    val gutterColor: Color,
    val activeLineGutter: Color,
    val activeLineBg: Color,
    val quickKeyBg: Color,
    val quickKeyText: Color,
    val quickKeyBorder: Color,
    val selectionBg: Color,
    val borderColor: Color,
    val accentColor: Color,
    // Warna token sintaks
    val keyword: Color,
    val string: Color,
    val number: Color,
    val comment: Color,
    val function: Color,
    val tag: Color,
    val attribute: Color,
    val operator: Color,
    val bracket: Color,
    val typeToken: Color,
    val property: Color
)

@Immutable
data class FileItem(
    val id: String,
    val name: String,
    val path: String,
    val content: String,
    val language: String,
    val isFolder: Boolean = false,
    val parentId: String? = null,
    val isOpen: Boolean = false,
    val isUnsaved: Boolean = false,
    val sourceUri: String? = null,
    val lastModified: Long = System.currentTimeMillis()
)

@Immutable
data class EditorSettings(
    val themeId: ThemeId = ThemeId.ACODE_DARK,
    val fontSize: Int = 14,
    val tabSize: Int = 2,
    val wordWrap: Boolean = false,
    val showLineNumbers: Boolean = true,
    val autoCloseBrackets: Boolean = true,
    val quickKeysVisible: Boolean = true,
    val language: AppLanguage = AppLanguage.MS,
    val largeFileHighlightLimitKb: Int = 100
)

@Immutable
data class CursorPosition(
    val line: Int = 1,
    val column: Int = 1,
    val selectionLength: Int = 0
)

enum class ConsoleLevel {
    LOG, INFO, WARN, ERROR
}

@Immutable
data class ConsoleMessage(
    val id: String,
    val level: ConsoleLevel,
    val text: String,
    val timestamp: String
)

@Immutable
data class ProjectTemplate(
    val id: String,
    val nameMs: String,
    val nameEn: String,
    val descriptionMs: String,
    val descriptionEn: String,
    val categoryMs: String,
    val categoryEn: String,
    val files: List<FileItem>
) {
    fun localizedName(lang: AppLanguage): String =
        if (lang == AppLanguage.EN) nameEn else nameMs

    fun localizedDescription(lang: AppLanguage): String =
        if (lang == AppLanguage.EN) descriptionEn else descriptionMs

    fun localizedCategory(lang: AppLanguage): String =
        if (lang == AppLanguage.EN) categoryEn else categoryMs
}
