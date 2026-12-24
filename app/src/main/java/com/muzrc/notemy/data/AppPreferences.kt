package com.muzrc.notemy.data

import android.content.Context
import com.muzrc.notemy.model.AppLanguage
import com.muzrc.notemy.model.EditorSettings
import com.muzrc.notemy.model.ThemeId

/**
 * Simpanan kekal tetapan editor dalam SharedPreferences peribadi aplikasi (MODE_PRIVATE).
 * Sandaran awan & pemindahan peranti telah disekat melalui backup_rules.xml & data_extraction_rules.xml.
 */
class AppPreferences(context: Context) {

    private val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    fun loadSettings(): EditorSettings {
        val themeKey = prefs.getString(KEY_THEME, ThemeId.ACODE_DARK.key)
        val fontSize = prefs.getInt(KEY_FONT_SIZE, 14).coerceIn(11, 22)
        val tabSize = prefs.getInt(KEY_TAB_SIZE, 2).let { if (it == 4) 4 else 2 }
        val wordWrap = prefs.getBoolean(KEY_WORD_WRAP, false)
        val showLineNumbers = prefs.getBoolean(KEY_SHOW_LINE_NUMBERS, true)
        val autoCloseBrackets = prefs.getBoolean(KEY_AUTO_CLOSE_BRACKETS, true)
        val quickKeysVisible = prefs.getBoolean(KEY_QUICK_KEYS_VISIBLE, true)
        val languageCode = prefs.getString(KEY_LANGUAGE, AppLanguage.MS.code)
        val largeFileLimitKb = prefs.getInt(KEY_LARGE_FILE_LIMIT_KB, 100).coerceIn(50, 500)

        return EditorSettings(
            themeId = ThemeId.fromKey(themeKey),
            fontSize = fontSize,
            tabSize = tabSize,
            wordWrap = wordWrap,
            showLineNumbers = showLineNumbers,
            autoCloseBrackets = autoCloseBrackets,
            quickKeysVisible = quickKeysVisible,
            language = AppLanguage.fromCode(languageCode),
            largeFileHighlightLimitKb = largeFileLimitKb
        )
    }

    fun saveSettings(settings: EditorSettings) {
        prefs.edit()
            .putString(KEY_THEME, settings.themeId.key)
            .putInt(KEY_FONT_SIZE, settings.fontSize.coerceIn(11, 22))
            .putInt(KEY_TAB_SIZE, if (settings.tabSize == 4) 4 else 2)
            .putBoolean(KEY_WORD_WRAP, settings.wordWrap)
            .putBoolean(KEY_SHOW_LINE_NUMBERS, settings.showLineNumbers)
            .putBoolean(KEY_AUTO_CLOSE_BRACKETS, settings.autoCloseBrackets)
            .putBoolean(KEY_QUICK_KEYS_VISIBLE, settings.quickKeysVisible)
            .putString(KEY_LANGUAGE, settings.language.code)
            .putInt(KEY_LARGE_FILE_LIMIT_KB, settings.largeFileHighlightLimitKb.coerceIn(50, 500))
            .apply()
    }

    companion object {
        private const val PREFS_NAME = "notemy_editor_prefs"
        private const val KEY_THEME = "theme_id"
        private const val KEY_FONT_SIZE = "font_size"
        private const val KEY_TAB_SIZE = "tab_size"
        private const val KEY_WORD_WRAP = "word_wrap"
        private const val KEY_SHOW_LINE_NUMBERS = "show_line_numbers"
        private const val KEY_AUTO_CLOSE_BRACKETS = "auto_close_brackets"
        private const val KEY_QUICK_KEYS_VISIBLE = "quick_keys_visible"
        private const val KEY_LANGUAGE = "app_language"
        private const val KEY_LARGE_FILE_LIMIT_KB = "large_file_limit_kb"
    }
}
