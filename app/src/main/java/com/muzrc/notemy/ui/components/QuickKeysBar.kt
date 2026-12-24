package com.muzrc.notemy.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Redo
import androidx.compose.material.icons.automirrored.rounded.Undo
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.VerticalDivider
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.muzrc.notemy.i18n.AppStrings
import com.muzrc.notemy.ui.theme.LocalNoteMyTheme

private data class QuickKeySpec(
    val label: String,
    val insert: String,
    val offset: Int = 0
)

@Composable
fun QuickKeysBar(
    strings: AppStrings,
    tabSize: Int,
    canUndo: Boolean,
    canRedo: Boolean,
    onInsertText: (String, Int) -> Unit,
    onUndo: () -> Unit,
    onRedo: () -> Unit,
    onFormat: () -> Unit
) {
    val theme = LocalNoteMyTheme.current
    val tabSpaces = " ".repeat(tabSize.coerceIn(1, 8))

    val quickKeys = remember(tabSpaces) {
        listOf(
            QuickKeySpec("Tab", tabSpaces),
            QuickKeySpec("{", "{}", -1),
            QuickKeySpec("}", "}"),
            QuickKeySpec("(", "()", -1),
            QuickKeySpec(")", ")"),
            QuickKeySpec("<", "<>", -1),
            QuickKeySpec(">", ">"),
            QuickKeySpec("[", "[]", -1),
            QuickKeySpec("]", "]"),
            QuickKeySpec("\"", "\"\"", -1),
            QuickKeySpec("'", "''", -1),
            QuickKeySpec(";", ";"),
            QuickKeySpec(":", ":"),
            QuickKeySpec("=", " = "),
            QuickKeySpec("=>", " => "),
            QuickKeySpec("/", "/"),
            QuickKeySpec("\\", "\\"),
            QuickKeySpec("!", "!"),
            QuickKeySpec("$", "$"),
            QuickKeySpec("_", "_"),
            QuickKeySpec("&", "&"),
            QuickKeySpec("|", "|"),
            QuickKeySpec("+", " + "),
            QuickKeySpec("-", " - "),
            QuickKeySpec("?", "?"),
            QuickKeySpec("#", "#")
        )
    }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .background(theme.quickKeyBg)
    ) {
        HorizontalDivider(thickness = 1.dp, color = theme.borderColor)

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState())
                .padding(horizontal = 8.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Surface(
                onClick = onUndo,
                enabled = canUndo,
                shape = RoundedCornerShape(6.dp),
                color = if (theme.isDark) Color.White.copy(alpha = 0.06f) else Color.Black.copy(alpha = 0.05f),
                modifier = Modifier.height(32.dp)
            ) {
                Box(
                    modifier = Modifier.padding(horizontal = 9.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.Undo,
                        contentDescription = strings.undo,
                        tint = if (canUndo) theme.quickKeyText else theme.quickKeyText.copy(alpha = 0.35f),
                        modifier = Modifier.size(16.dp)
                    )
                }
            }

            Surface(
                onClick = onRedo,
                enabled = canRedo,
                shape = RoundedCornerShape(6.dp),
                color = if (theme.isDark) Color.White.copy(alpha = 0.06f) else Color.Black.copy(alpha = 0.05f),
                modifier = Modifier.height(32.dp)
            ) {
                Box(
                    modifier = Modifier.padding(horizontal = 9.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.Redo,
                        contentDescription = strings.redo,
                        tint = if (canRedo) theme.quickKeyText else theme.quickKeyText.copy(alpha = 0.35f),
                        modifier = Modifier.size(16.dp)
                    )
                }
            }

            VerticalDivider(
                thickness = 1.dp,
                color = theme.borderColor,
                modifier = Modifier.height(22.dp)
            )

            quickKeys.forEach { key ->
                Surface(
                    onClick = { onInsertText(key.insert, key.offset) },
                    shape = RoundedCornerShape(6.dp),
                    color = theme.quickKeyBg,
                    border = BorderStroke(1.dp, theme.quickKeyBorder),
                    modifier = Modifier
                        .height(32.dp)
                        .widthIn(min = 34.dp)
                ) {
                    Box(
                        modifier = Modifier.padding(horizontal = 8.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = key.label,
                            color = theme.quickKeyText,
                            fontSize = 12.sp,
                            fontFamily = FontFamily.Monospace,
                            fontWeight = FontWeight.SemiBold,
                            maxLines = 1
                        )
                    }
                }
            }

            Surface(
                onClick = onFormat,
                shape = RoundedCornerShape(6.dp),
                color = theme.accentColor.copy(alpha = 0.12f),
                border = BorderStroke(1.dp, theme.quickKeyBorder),
                modifier = Modifier.height(32.dp)
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.AutoAwesome,
                        contentDescription = strings.formatCode,
                        tint = theme.accentColor,
                        modifier = Modifier.size(14.dp)
                    )
                    Text(
                        text = strings.formatCode,
                        color = theme.accentColor,
                        fontSize = 12.sp,
                        fontFamily = FontFamily.Monospace,
                        fontWeight = FontWeight.SemiBold
                    )
                }
            }
        }
    }
}
