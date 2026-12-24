package com.muzrc.notemy.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import com.muzrc.notemy.model.EditorTheme
import com.muzrc.notemy.model.ThemeId

object EditorThemes {

    val AcodeDark = EditorTheme(
        id = ThemeId.ACODE_DARK,
        name = "Acode Dark",
        isDark = true,
        bg = Color(0xFF0F141C),
        appBarBg = Color(0xFF161D27),
        editorBg = Color(0xFF0F141C),
        sidebarBg = Color(0xFF131923),
        tabBg = Color(0xFF161D27),
        activeTabBg = Color(0xFF0F141C),
        tabText = Color(0xFF8B9BB4),
        activeTabText = Color(0xFF38BDF8),
        textColor = Color(0xFFE2E8F0),
        gutterBg = Color(0xFF0F141C),
        gutterColor = Color(0xFF4A5568),
        activeLineGutter = Color(0xFF38BDF8),
        activeLineBg = Color(0x0D38BDF8),
        quickKeyBg = Color(0xFF161D27),
        quickKeyText = Color(0xFFCBD5E1),
        quickKeyBorder = Color(0xFF232D3B),
        selectionBg = Color(0x4038BDF8),
        borderColor = Color(0xFF202938),
        accentColor = Color(0xFF38BDF8),
        keyword = Color(0xFFF472B6),
        string = Color(0xFFA7F3D0),
        number = Color(0xFFFBBF24),
        comment = Color(0xFF64748B),
        function = Color(0xFF60A5FA),
        tag = Color(0xFFF87171),
        attribute = Color(0xFFFBBF24),
        operator = Color(0xFF38BDF8),
        bracket = Color(0xFFCBD5E1),
        typeToken = Color(0xFF2DD4BF),
        property = Color(0xFFA78BFA)
    )

    val AmoledBlack = EditorTheme(
        id = ThemeId.AMOLED_BLACK,
        name = "AMOLED Black",
        isDark = true,
        bg = Color(0xFF000000),
        appBarBg = Color(0xFF080808),
        editorBg = Color(0xFF000000),
        sidebarBg = Color(0xFF050505),
        tabBg = Color(0xFF0A0A0A),
        activeTabBg = Color(0xFF000000),
        tabText = Color(0xFF71717A),
        activeTabText = Color(0xFF10B981),
        textColor = Color(0xFFF4F4F5),
        gutterBg = Color(0xFF000000),
        gutterColor = Color(0xFF3F3F46),
        activeLineGutter = Color(0xFF10B981),
        activeLineBg = Color(0x0AFFFFFF),
        quickKeyBg = Color(0xFF0A0A0A),
        quickKeyText = Color(0xFFE4E4E7),
        quickKeyBorder = Color(0xFF18181B),
        selectionBg = Color(0x4010B981),
        borderColor = Color(0xFF18181B),
        accentColor = Color(0xFF10B981),
        keyword = Color(0xFFEC4899),
        string = Color(0xFF34D399),
        number = Color(0xFFF59E0B),
        comment = Color(0xFF52525B),
        function = Color(0xFF38BDF8),
        tag = Color(0xFFEF4444),
        attribute = Color(0xFFF59E0B),
        operator = Color(0xFF10B981),
        bracket = Color(0xFFD4D4D8),
        typeToken = Color(0xFF2DD4BF),
        property = Color(0xFFA78BFA)
    )

    val OneDark = EditorTheme(
        id = ThemeId.ONE_DARK,
        name = "One Dark Pro",
        isDark = true,
        bg = Color(0xFF282C34),
        appBarBg = Color(0xFF21252B),
        editorBg = Color(0xFF282C34),
        sidebarBg = Color(0xFF21252B),
        tabBg = Color(0xFF21252B),
        activeTabBg = Color(0xFF282C34),
        tabText = Color(0xFF9DA5B4),
        activeTabText = Color(0xFF61AFEF),
        textColor = Color(0xFFABB2BF),
        gutterBg = Color(0xFF282C34),
        gutterColor = Color(0xFF4B5263),
        activeLineGutter = Color(0xFF61AFEF),
        activeLineBg = Color(0x0AFFFFFF),
        quickKeyBg = Color(0xFF21252B),
        quickKeyText = Color(0xFFABB2BF),
        quickKeyBorder = Color(0xFF333842),
        selectionBg = Color(0x993D4A60),
        borderColor = Color(0xFF181A1F),
        accentColor = Color(0xFF61AFEF),
        keyword = Color(0xFFC678DD),
        string = Color(0xFF98C379),
        number = Color(0xFFD19A66),
        comment = Color(0xFF5C6370),
        function = Color(0xFF61AFEF),
        tag = Color(0xFFE06C75),
        attribute = Color(0xFFD19A66),
        operator = Color(0xFF56B6C2),
        bracket = Color(0xFFABB2BF),
        typeToken = Color(0xFFE5C07B),
        property = Color(0xFFE06C75)
    )

    val Dracula = EditorTheme(
        id = ThemeId.DRACULA,
        name = "Dracula",
        isDark = true,
        bg = Color(0xFF282A36),
        appBarBg = Color(0xFF21222C),
        editorBg = Color(0xFF282A36),
        sidebarBg = Color(0xFF1E1F29),
        tabBg = Color(0xFF21222C),
        activeTabBg = Color(0xFF282A36),
        tabText = Color(0xFF6272A4),
        activeTabText = Color(0xFFFF79C6),
        textColor = Color(0xFFF8F8F2),
        gutterBg = Color(0xFF282A36),
        gutterColor = Color(0xFF6272A4),
        activeLineGutter = Color(0xFFBD93F9),
        activeLineBg = Color(0x0DFFFFFF),
        quickKeyBg = Color(0xFF21222C),
        quickKeyText = Color(0xFFF8F8F2),
        quickKeyBorder = Color(0xFF343746),
        selectionBg = Color(0xFF44475A),
        borderColor = Color(0xFF191A21),
        accentColor = Color(0xFFBD93F9),
        keyword = Color(0xFFFF79C6),
        string = Color(0xFFF1FA8C),
        number = Color(0xFFBD93F9),
        comment = Color(0xFF6272A4),
        function = Color(0xFF50FA7B),
        tag = Color(0xFFFF79C6),
        attribute = Color(0xFF50FA7B),
        operator = Color(0xFFFF79C6),
        bracket = Color(0xFFF8F8F2),
        typeToken = Color(0xFF8BE9FD),
        property = Color(0xFFBD93F9)
    )

    val Monokai = EditorTheme(
        id = ThemeId.MONOKAI,
        name = "Monokai",
        isDark = true,
        bg = Color(0xFF272822),
        appBarBg = Color(0xFF1E1F1C),
        editorBg = Color(0xFF272822),
        sidebarBg = Color(0xFF1E1F1C),
        tabBg = Color(0xFF1E1F1C),
        activeTabBg = Color(0xFF272822),
        tabText = Color(0xFF75715E),
        activeTabText = Color(0xFFFD971F),
        textColor = Color(0xFFF8F8F2),
        gutterBg = Color(0xFF272822),
        gutterColor = Color(0xFF75715E),
        activeLineGutter = Color(0xFFE6DB74),
        activeLineBg = Color(0x0AFFFFFF),
        quickKeyBg = Color(0xFF1E1F1C),
        quickKeyText = Color(0xFFF8F8F2),
        quickKeyBorder = Color(0xFF3E3D32),
        selectionBg = Color(0xFF49483E),
        borderColor = Color(0xFF141411),
        accentColor = Color(0xFFFD971F),
        keyword = Color(0xFFF92672),
        string = Color(0xFFE6DB74),
        number = Color(0xFFAE81FF),
        comment = Color(0xFF75715E),
        function = Color(0xFFA6E22E),
        tag = Color(0xFFF92672),
        attribute = Color(0xFFA6E22E),
        operator = Color(0xFFF92672),
        bracket = Color(0xFFF8F8F2),
        typeToken = Color(0xFF66D9EF),
        property = Color(0xFFFD971F)
    )

    val GitHubLight = EditorTheme(
        id = ThemeId.GITHUB_LIGHT,
        name = "GitHub Light",
        isDark = false,
        bg = Color(0xFFFFFFFF),
        appBarBg = Color(0xFFF6F8FA),
        editorBg = Color(0xFFFFFFFF),
        sidebarBg = Color(0xFFF6F8FA),
        tabBg = Color(0xFFEAEEF2),
        activeTabBg = Color(0xFFFFFFFF),
        tabText = Color(0xFF57606A),
        activeTabText = Color(0xFF0969DA),
        textColor = Color(0xFF24292F),
        gutterBg = Color(0xFFFFFFFF),
        gutterColor = Color(0xFF8C959F),
        activeLineGutter = Color(0xFF0969DA),
        activeLineBg = Color(0x0D0969DA),
        quickKeyBg = Color(0xFFF6F8FA),
        quickKeyText = Color(0xFF24292F),
        quickKeyBorder = Color(0xFFD0D7DE),
        selectionBg = Color(0x260969DA),
        borderColor = Color(0xFFD0D7DE),
        accentColor = Color(0xFF0969DA),
        keyword = Color(0xFFCF222E),
        string = Color(0xFF0A3069),
        number = Color(0xFF0550AE),
        comment = Color(0xFF6E7781),
        function = Color(0xFF8250DF),
        tag = Color(0xFF116329),
        attribute = Color(0xFF953800),
        operator = Color(0xFF0969DA),
        bracket = Color(0xFF24292F),
        typeToken = Color(0xFF0550AE),
        property = Color(0xFF8250DF)
    )

    val all: List<EditorTheme> = listOf(
        AcodeDark,
        AmoledBlack,
        OneDark,
        Dracula,
        Monokai,
        GitHubLight
    )

    fun byId(id: ThemeId): EditorTheme = when (id) {
        ThemeId.ACODE_DARK -> AcodeDark
        ThemeId.AMOLED_BLACK -> AmoledBlack
        ThemeId.ONE_DARK -> OneDark
        ThemeId.DRACULA -> Dracula
        ThemeId.MONOKAI -> Monokai
        ThemeId.GITHUB_LIGHT -> GitHubLight
    }
}

val LocalNoteMyTheme = staticCompositionLocalOf { EditorThemes.AcodeDark }

@Composable
fun NoteMyTheme(
    editorTheme: EditorTheme = EditorThemes.AcodeDark,
    content: @Composable () -> Unit
) {
    val colorScheme = if (editorTheme.isDark) {
        darkColorScheme(
            primary = editorTheme.accentColor,
            onPrimary = Color(0xFF0B1120),
            background = editorTheme.bg,
            onBackground = editorTheme.textColor,
            surface = editorTheme.appBarBg,
            onSurface = editorTheme.textColor,
            surfaceVariant = editorTheme.sidebarBg,
            onSurfaceVariant = editorTheme.tabText,
            outline = editorTheme.borderColor
        )
    } else {
        lightColorScheme(
            primary = editorTheme.accentColor,
            onPrimary = Color.White,
            background = editorTheme.bg,
            onBackground = editorTheme.textColor,
            surface = editorTheme.appBarBg,
            onSurface = editorTheme.textColor,
            surfaceVariant = editorTheme.sidebarBg,
            onSurfaceVariant = editorTheme.tabText,
            outline = editorTheme.borderColor
        )
    }

    CompositionLocalProvider(LocalNoteMyTheme provides editorTheme) {
        MaterialTheme(
            colorScheme = colorScheme,
            content = content
        )
    }
}
