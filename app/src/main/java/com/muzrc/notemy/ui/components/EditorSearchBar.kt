package com.muzrc.notemy.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.FindReplace
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.rounded.KeyboardArrowUp
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.muzrc.notemy.i18n.AppStrings
import com.muzrc.notemy.ui.theme.LocalNoteMyTheme

@Composable
fun EditorSearchBar(
    strings: AppStrings,
    searchQuery: String,
    replaceQuery: String,
    matchCase: Boolean,
    matchCount: Int,
    currentMatchIndex: Int,
    onSearchQueryChange: (String) -> Unit,
    onReplaceQueryChange: (String) -> Unit,
    onToggleMatchCase: () -> Unit,
    onPrevMatch: () -> Unit,
    onNextMatch: () -> Unit,
    onReplace: () -> Unit,
    onReplaceAll: () -> Unit,
    onClose: () -> Unit
) {
    val theme = LocalNoteMyTheme.current
    val inputBg = if (theme.isDark) Color.Black.copy(alpha = 0.25f) else Color.White

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .background(theme.appBarBg)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 10.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            // Baris 1: Carian + Peka Huruf + Bilangan Padanan + Navigasi + Tutup
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Icon(
                    imageVector = Icons.Rounded.Search,
                    contentDescription = null,
                    tint = theme.tabText,
                    modifier = Modifier.size(16.dp)
                )

                CompactSearchField(
                    value = searchQuery,
                    onValueChange = onSearchQueryChange,
                    placeholder = strings.findPlaceholder,
                    backgroundColor = inputBg,
                    textColor = theme.textColor,
                    placeholderColor = theme.tabText.copy(alpha = 0.7f),
                    borderColor = theme.borderColor,
                    accentColor = theme.accentColor,
                    modifier = Modifier.weight(1f)
                )

                Box(
                    modifier = Modifier
                        .height(30.dp)
                        .clip(RoundedCornerShape(6.dp))
                        .background(
                            if (matchCase) theme.accentColor.copy(alpha = 0.2f)
                            else Color.Transparent
                        )
                        .border(
                            width = 1.dp,
                            color = if (matchCase) theme.accentColor else theme.borderColor,
                            shape = RoundedCornerShape(6.dp)
                        )
                        .clickable(onClick = onToggleMatchCase)
                        .padding(horizontal = 7.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = "Aa",
                        color = if (matchCase) theme.accentColor else theme.tabText,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                        fontFamily = FontFamily.Monospace
                    )
                }

                val counterText = when {
                    matchCount > 0 -> "${currentMatchIndex + 1}/$matchCount"
                    searchQuery.isNotEmpty() -> strings.noMatches
                    else -> ""
                }
                if (counterText.isNotEmpty()) {
                    Text(
                        text = counterText,
                        color = theme.tabText,
                        fontSize = 11.sp,
                        fontFamily = FontFamily.Monospace
                    )
                }

                SmallIconAction(
                    enabled = matchCount > 0,
                    onClick = onPrevMatch
                ) {
                    Icon(
                        imageVector = Icons.Rounded.KeyboardArrowUp,
                        contentDescription = strings.prevMatchDesc,
                        tint = if (matchCount > 0) theme.textColor else theme.tabText.copy(alpha = 0.35f),
                        modifier = Modifier.size(18.dp)
                    )
                }

                SmallIconAction(
                    enabled = matchCount > 0,
                    onClick = onNextMatch
                ) {
                    Icon(
                        imageVector = Icons.Rounded.KeyboardArrowDown,
                        contentDescription = strings.nextMatchDesc,
                        tint = if (matchCount > 0) theme.textColor else theme.tabText.copy(alpha = 0.35f),
                        modifier = Modifier.size(18.dp)
                    )
                }

                SmallIconAction(enabled = true, onClick = onClose) {
                    Icon(
                        imageVector = Icons.Rounded.Close,
                        contentDescription = strings.close,
                        tint = theme.tabText,
                        modifier = Modifier.size(17.dp)
                    )
                }
            }

            // Baris 2: Ganti + Butang Ganti / Semua
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Icon(
                    imageVector = Icons.Rounded.FindReplace,
                    contentDescription = null,
                    tint = theme.tabText,
                    modifier = Modifier.size(16.dp)
                )

                CompactSearchField(
                    value = replaceQuery,
                    onValueChange = onReplaceQueryChange,
                    placeholder = strings.replacePlaceholder,
                    backgroundColor = inputBg,
                    textColor = theme.textColor,
                    placeholderColor = theme.tabText.copy(alpha = 0.7f),
                    borderColor = theme.borderColor,
                    accentColor = theme.accentColor,
                    modifier = Modifier.weight(1f)
                )

                SearchActionChip(
                    label = strings.replace,
                    enabled = matchCount > 0,
                    onClick = onReplace
                )

                SearchActionChip(
                    label = strings.replaceAll,
                    enabled = matchCount > 0,
                    onClick = onReplaceAll
                )
            }
        }

        HorizontalDivider(thickness = 1.dp, color = theme.borderColor)
    }
}

@Composable
private fun CompactSearchField(
    value: String,
    onValueChange: (String) -> Unit,
    placeholder: String,
    backgroundColor: Color,
    textColor: Color,
    placeholderColor: Color,
    borderColor: Color,
    accentColor: Color,
    modifier: Modifier = Modifier
) {
    Box(
        modifier = modifier
            .height(30.dp)
            .clip(RoundedCornerShape(6.dp))
            .background(backgroundColor)
            .border(1.dp, borderColor, RoundedCornerShape(6.dp))
            .padding(horizontal = 8.dp),
        contentAlignment = Alignment.CenterStart
    ) {
        if (value.isEmpty()) {
            Text(
                text = placeholder,
                color = placeholderColor,
                fontSize = 12.sp,
                fontFamily = FontFamily.Monospace,
                maxLines = 1
            )
        }
        BasicTextField(
            value = value,
            onValueChange = onValueChange,
            singleLine = true,
            textStyle = TextStyle(
                color = textColor,
                fontSize = 12.sp,
                fontFamily = FontFamily.Monospace
            ),
            cursorBrush = SolidColor(accentColor),
            modifier = Modifier.fillMaxWidth()
        )
    }
}

@Composable
private fun SmallIconAction(
    enabled: Boolean,
    onClick: () -> Unit,
    content: @Composable () -> Unit
) {
    Box(
        modifier = Modifier
            .size(28.dp)
            .clip(RoundedCornerShape(6.dp))
            .clickable(enabled = enabled, onClick = onClick),
        contentAlignment = Alignment.Center
    ) {
        content()
    }
}

@Composable
private fun SearchActionChip(
    label: String,
    enabled: Boolean,
    onClick: () -> Unit
) {
    val theme = LocalNoteMyTheme.current
    Surface(
        onClick = onClick,
        enabled = enabled,
        shape = RoundedCornerShape(6.dp),
        color = theme.quickKeyBg,
        border = BorderStroke(1.dp, theme.quickKeyBorder),
        modifier = Modifier.height(30.dp)
    ) {
        Box(
            modifier = Modifier.padding(horizontal = 10.dp),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = label,
                color = if (enabled) theme.textColor else theme.tabText.copy(alpha = 0.4f),
                fontSize = 11.sp,
                fontWeight = FontWeight.Medium
            )
        }
    }
}
