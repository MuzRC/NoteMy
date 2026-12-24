package com.muzrc.notemy.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.text.selection.LocalTextSelectionColors
import androidx.compose.foundation.text.selection.TextSelectionColors
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.WarningAmber
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.material3.VerticalDivider
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.text.TextLayoutResult
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.TextFieldValue
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.muzrc.notemy.editor.SyntaxHighlightTransformation
import com.muzrc.notemy.editor.SyntaxHighlighter
import com.muzrc.notemy.i18n.AppStrings
import com.muzrc.notemy.model.CursorPosition
import com.muzrc.notemy.model.EditorSettings
import com.muzrc.notemy.model.FileItem
import com.muzrc.notemy.ui.theme.LocalNoteMyTheme

@Composable
fun CodeEditorView(
    file: FileItem,
    textFieldValue: TextFieldValue,
    settings: EditorSettings,
    strings: AppStrings,
    searchMatches: List<IntRange>,
    activeMatchIndex: Int,
    onValueChange: (TextFieldValue) -> Unit,
    modifier: Modifier = Modifier
) {
    val theme = LocalNoteMyTheme.current
    val verticalScroll = rememberScrollState()
    val horizontalScroll = rememberScrollState()
    var textLayoutResult by remember(file.id) { mutableStateOf<TextLayoutResult?>(null) }

    val isLargeFile = remember(textFieldValue.text, settings.largeFileHighlightLimitKb) {
        SyntaxHighlighter.isLargeFile(textFieldValue.text, settings.largeFileHighlightLimitKb)
    }

    val lineHeightSp = remember(settings.fontSize) { (settings.fontSize * 1.6f).sp }
    val editorTextStyle = remember(settings.fontSize, lineHeightSp, theme.textColor) {
        TextStyle(
            color = theme.textColor,
            fontSize = settings.fontSize.sp,
            lineHeight = lineHeightSp,
            fontFamily = FontFamily.Monospace
        )
    }

    val transformation = remember(
        file.language,
        theme,
        settings.largeFileHighlightLimitKb,
        searchMatches,
        activeMatchIndex
    ) {
        SyntaxHighlightTransformation(
            language = file.language,
            theme = theme,
            largeFileLimitKb = settings.largeFileHighlightLimitKb,
            searchMatches = searchMatches,
            activeMatchIndex = activeMatchIndex
        )
    }

    val selectionColors = remember(theme.accentColor, theme.selectionBg) {
        TextSelectionColors(
            handleColor = theme.accentColor,
            backgroundColor = theme.selectionBg
        )
    }

    val totalLines = remember(textFieldValue.text) {
        var count = 1
        val text = textFieldValue.text
        for (i in text.indices) {
            if (text[i] == '\n') count++
        }
        count
    }

    // Jana teks nombor baris yang selaras walaupun mod Word Wrap diaktifkan
    val gutterText = remember(textFieldValue.text, totalLines, settings.wordWrap, textLayoutResult) {
        if (!settings.wordWrap || textLayoutResult == null) {
            buildString(totalLines * 4) {
                for (i in 1..totalLines) {
                    append(i)
                    if (i < totalLines) append('\n')
                }
            }
        } else {
            val layout = textLayoutResult!!
            val text = textFieldValue.text
            val maxOffset = layout.layoutInput.text.length
            val sb = StringBuilder(totalLines * 4)
            var lineNum = 1
            var lineStart = 0

            while (lineStart <= text.length) {
                val nextNewline = text.indexOf('\n', lineStart)
                val lineEnd = if (nextNewline == -1) text.length else nextNewline

                val safeStart = lineStart.coerceAtMost(maxOffset)
                val safeEnd = lineEnd.coerceAtMost(maxOffset)
                val startVisual = layout.getLineForOffset(safeStart)
                val endVisual = layout.getLineForOffset(safeEnd)
                val wrappedRows = (endVisual - startVisual).coerceAtLeast(0)

                sb.append(lineNum)
                repeat(wrappedRows) { sb.append('\n') }

                if (nextNewline == -1) break
                sb.append('\n')
                lineNum++
                lineStart = nextNewline + 1
            }
            sb.toString()
        }
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(theme.editorBg)
    ) {
        if (isLargeFile) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(Color(0xFFF59E0B).copy(alpha = 0.14f))
                    .padding(horizontal = 12.dp, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Icon(
                    imageVector = Icons.Rounded.WarningAmber,
                    contentDescription = null,
                    tint = Color(0xFFF59E0B),
                    modifier = Modifier.size(15.dp)
                )
                Text(
                    text = strings.largeFileBanner,
                    color = theme.textColor,
                    fontSize = 11.sp,
                    lineHeight = 15.sp
                )
            }
            HorizontalDivider(thickness = 1.dp, color = theme.borderColor)
        }

        Row(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
        ) {
            if (settings.showLineNumbers) {
                val minWidth = when {
                    totalLines > 999 -> 54.dp
                    totalLines > 99 -> 44.dp
                    else -> 36.dp
                }

                Box(
                    modifier = Modifier
                        .fillMaxHeight()
                        .widthIn(min = minWidth)
                        .background(theme.gutterBg)
                        .verticalScroll(verticalScroll)
                        .padding(vertical = 12.dp, horizontal = 8.dp),
                    contentAlignment = Alignment.TopEnd
                ) {
                    Text(
                        text = gutterText,
                        color = theme.gutterColor,
                        fontSize = settings.fontSize.sp,
                        lineHeight = lineHeightSp,
                        fontFamily = FontFamily.Monospace,
                        textAlign = TextAlign.End
                    )
                }

                VerticalDivider(
                    thickness = 1.dp,
                    color = theme.borderColor,
                    modifier = Modifier.fillMaxHeight()
                )
            }

            CompositionLocalProvider(LocalTextSelectionColors provides selectionColors) {
                val editorScrollModifier = if (settings.wordWrap) {
                    Modifier
                        .weight(1f)
                        .fillMaxHeight()
                        .verticalScroll(verticalScroll)
                } else {
                    Modifier
                        .weight(1f)
                        .fillMaxHeight()
                        .verticalScroll(verticalScroll)
                        .horizontalScroll(horizontalScroll)
                }

                Box(
                    modifier = editorScrollModifier.padding(12.dp)
                ) {
                    BasicTextField(
                        value = textFieldValue,
                        onValueChange = onValueChange,
                        textStyle = editorTextStyle,
                        cursorBrush = SolidColor(theme.accentColor),
                        visualTransformation = transformation,
                        softWrap = settings.wordWrap,
                        onTextLayout = { textLayoutResult = it },
                        keyboardOptions = KeyboardOptions(
                            capitalization = KeyboardCapitalization.None,
                            autoCorrectEnabled = false,
                            keyboardType = KeyboardType.Ascii
                        ),
                        modifier = if (settings.wordWrap) {
                            Modifier.fillMaxWidth()
                        } else {
                            Modifier.widthIn(min = 320.dp)
                        }
                    )
                }
            }
        }
    }
}

@Composable
fun EditorStatusBar(
    strings: AppStrings,
    cursorPosition: CursorPosition,
    language: String?,
    tabSize: Int
) {
    val theme = LocalNoteMyTheme.current

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .background(theme.appBarBg)
    ) {
        HorizontalDivider(thickness = 1.dp, color = theme.borderColor)

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(26.dp)
                .padding(horizontal = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text(
                    text = "${strings.lineLabel} ${cursorPosition.line}, ${strings.colLabel} ${cursorPosition.column}",
                    color = theme.gutterColor,
                    fontSize = 11.sp,
                    fontFamily = FontFamily.Monospace
                )

                if (cursorPosition.selectionLength > 0) {
                    Text(
                        text = "(${cursorPosition.selectionLength} ${strings.selectedLabel})",
                        color = theme.tabText,
                        fontSize = 11.sp,
                        fontFamily = FontFamily.Monospace
                    )
                }
            }

            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text(
                    text = "UTF-8",
                    color = theme.gutterColor,
                    fontSize = 11.sp,
                    fontFamily = FontFamily.Monospace
                )
                Text(
                    text = (language ?: "TEXT").uppercase(),
                    color = theme.accentColor,
                    fontSize = 11.sp,
                    fontFamily = FontFamily.Monospace,
                    fontWeight = FontWeight.SemiBold
                )
                Text(
                    text = "${strings.tabSpacingLabel}: $tabSize",
                    color = theme.gutterColor,
                    fontSize = 11.sp,
                    fontFamily = FontFamily.Monospace
                )
            }
        }
    }
}
