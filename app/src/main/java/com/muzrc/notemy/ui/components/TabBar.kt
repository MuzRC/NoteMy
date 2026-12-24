package com.muzrc.notemy.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Code
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.material3.VerticalDivider
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.muzrc.notemy.i18n.AppStrings
import com.muzrc.notemy.model.FileItem
import com.muzrc.notemy.ui.theme.LocalNoteMyTheme

@Composable
fun TabBar(
    files: List<FileItem>,
    activeFileId: String?,
    strings: AppStrings,
    onSelectTab: (String) -> Unit,
    onCloseTab: (String) -> Unit,
    onCloseAll: () -> Unit
) {
    val theme = LocalNoteMyTheme.current
    val openFiles = files.filter { it.isOpen && !it.isFolder }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .background(theme.tabBg)
    ) {
        if (openFiles.isEmpty()) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(40.dp)
                    .padding(horizontal = 14.dp),
                contentAlignment = Alignment.CenterStart
            ) {
                Text(
                    text = strings.noOpenFiles,
                    color = theme.tabText.copy(alpha = 0.7f),
                    fontSize = 12.sp,
                    fontStyle = FontStyle.Italic,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        } else {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(40.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxHeight()
                        .horizontalScroll(rememberScrollState()),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    openFiles.forEach { file ->
                        val isActive = file.id == activeFileId

                        Column(
                            modifier = Modifier
                                .fillMaxHeight()
                                .background(if (isActive) theme.activeTabBg else theme.tabBg)
                                .clickable { onSelectTab(file.id) }
                        ) {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(2.dp)
                                    .background(if (isActive) theme.accentColor else Color.Transparent)
                            )

                            Row(
                                modifier = Modifier
                                    .weight(1f)
                                    .padding(horizontal = 12.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Code,
                                    contentDescription = null,
                                    tint = if (isActive) theme.activeTabText else theme.tabText,
                                    modifier = Modifier.size(14.dp)
                                )

                                Text(
                                    text = file.name,
                                    color = if (isActive) theme.activeTabText else theme.tabText,
                                    fontSize = 12.sp,
                                    fontFamily = FontFamily.Monospace,
                                    fontWeight = if (isActive) FontWeight.SemiBold else FontWeight.Normal,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.widthIn(max = 136.dp)
                                )

                                if (file.isUnsaved) {
                                    Box(
                                        modifier = Modifier
                                            .size(6.dp)
                                            .clip(CircleShape)
                                            .background(theme.accentColor)
                                    )
                                }

                                Box(
                                    modifier = Modifier
                                        .size(20.dp)
                                        .clip(CircleShape)
                                        .clickable { onCloseTab(file.id) },
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.Close,
                                        contentDescription = strings.close,
                                        tint = (if (isActive) theme.activeTabText else theme.tabText).copy(alpha = 0.75f),
                                        modifier = Modifier.size(13.dp)
                                    )
                                }
                            }
                        }

                        VerticalDivider(
                            thickness = 1.dp,
                            color = theme.borderColor,
                            modifier = Modifier.fillMaxHeight()
                        )
                    }
                }

                if (openFiles.size > 2) {
                    VerticalDivider(
                        thickness = 1.dp,
                        color = theme.borderColor,
                        modifier = Modifier.fillMaxHeight()
                    )
                    Box(
                        modifier = Modifier
                            .fillMaxHeight()
                            .clickable(onClick = onCloseAll)
                            .padding(horizontal = 10.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = strings.closeAllTabs,
                            color = theme.tabText,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Medium,
                            maxLines = 1
                        )
                    }
                }
            }
        }

        HorizontalDivider(thickness = 1.dp, color = theme.borderColor)
    }
}
