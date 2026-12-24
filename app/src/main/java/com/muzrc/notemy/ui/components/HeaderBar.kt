package com.muzrc.notemy.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Dashboard
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.FolderOpen
import androidx.compose.material.icons.rounded.MoreVert
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Save
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.muzrc.notemy.i18n.AppStrings
import com.muzrc.notemy.ui.theme.LocalNoteMyTheme

@Composable
fun HeaderBar(
    strings: AppStrings,
    isSidebarOpen: Boolean,
    isSearchOpen: Boolean,
    activeFileName: String?,
    isUnsaved: Boolean,
    onToggleSidebar: () -> Unit,
    onSaveActiveFile: () -> Unit,
    onToggleSearch: () -> Unit,
    onOpenTemplates: () -> Unit,
    onExportZip: () -> Unit,
    onOpenSettings: () -> Unit,
    onRunPreview: () -> Unit
) {
    val theme = LocalNoteMyTheme.current
    var isMoreMenuOpen by remember { mutableStateOf(false) }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .background(theme.appBarBg)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(52.dp)
                .padding(horizontal = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            // Bahagian 1: Penjelajah Fail & Nama Aplikasi
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier
                    .weight(1f)
                    .padding(end = 8.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(36.dp)
                        .clip(RoundedCornerShape(8.dp))
                        .background(
                            if (isSidebarOpen) theme.accentColor.copy(alpha = 0.16f)
                            else Color.Transparent
                        )
                        .clickable(onClick = onToggleSidebar),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Rounded.FolderOpen,
                        contentDescription = strings.fileExplorer,
                        tint = if (isSidebarOpen) theme.accentColor else theme.tabText,
                        modifier = Modifier.size(20.dp)
                    )
                }

                Spacer(modifier = Modifier.width(8.dp))

                Text(
                    text = strings.appName,
                    color = theme.textColor,
                    fontSize = 16.sp,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                    softWrap = false,
                    overflow = TextOverflow.Ellipsis
                )
            }

            // Bahagian 2: Butang Kerap Guna (Simpan, Cari, Jalankan) & Menu 3 Titik
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(2.dp)
            ) {
                IconButton(
                    onClick = onSaveActiveFile,
                    enabled = activeFileName != null,
                    modifier = Modifier.size(36.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Save,
                        contentDescription = strings.save,
                        tint = when {
                            activeFileName == null -> theme.tabText.copy(alpha = 0.35f)
                            isUnsaved -> Color(0xFFFBBF24)
                            else -> Color(0xFF10B981)
                        },
                        modifier = Modifier.size(19.dp)
                    )
                }

                IconButton(
                    onClick = onToggleSearch,
                    modifier = Modifier.size(36.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Search,
                        contentDescription = strings.search,
                        tint = if (isSearchOpen) theme.accentColor else theme.tabText,
                        modifier = Modifier.size(19.dp)
                    )
                }

                Spacer(modifier = Modifier.width(4.dp))

                // Butang Jalankan (Hijau Zamrud #10B981 seperti asal)
                Row(
                    modifier = Modifier
                        .height(34.dp)
                        .clip(RoundedCornerShape(8.dp))
                        .background(Color(0xFF10B981))
                        .clickable(onClick = onRunPreview)
                        .padding(horizontal = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(3.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.PlayArrow,
                        contentDescription = strings.run,
                        tint = Color.White,
                        modifier = Modifier.size(16.dp)
                    )
                    Text(
                        text = strings.run,
                        color = Color.White,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.SemiBold,
                        maxLines = 1,
                        softWrap = false
                    )
                }

                Spacer(modifier = Modifier.width(2.dp))

                Box {
                    IconButton(
                        onClick = { isMoreMenuOpen = true },
                        modifier = Modifier.size(36.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.MoreVert,
                            contentDescription = strings.moreOptions,
                            tint = if (isMoreMenuOpen) theme.accentColor else theme.tabText,
                            modifier = Modifier.size(20.dp)
                        )
                    }

                    DropdownMenu(
                        expanded = isMoreMenuOpen,
                        onDismissRequest = { isMoreMenuOpen = false },
                        modifier = Modifier.background(theme.appBarBg)
                    ) {
                        DropdownMenuItem(
                            text = {
                                Text(
                                    text = strings.templates,
                                    color = theme.textColor,
                                    fontSize = 13.sp,
                                    fontWeight = FontWeight.Medium
                                )
                            },
                            leadingIcon = {
                                Icon(
                                    imageVector = Icons.Rounded.Dashboard,
                                    contentDescription = null,
                                    tint = theme.tabText,
                                    modifier = Modifier.size(18.dp)
                                )
                            },
                            onClick = {
                                isMoreMenuOpen = false
                                onOpenTemplates()
                            }
                        )

                        DropdownMenuItem(
                            text = {
                                Text(
                                    text = strings.exportZip,
                                    color = theme.textColor,
                                    fontSize = 13.sp,
                                    fontWeight = FontWeight.Medium
                                )
                            },
                            leadingIcon = {
                                Icon(
                                    imageVector = Icons.Rounded.Download,
                                    contentDescription = null,
                                    tint = theme.tabText,
                                    modifier = Modifier.size(18.dp)
                                )
                            },
                            onClick = {
                                isMoreMenuOpen = false
                                onExportZip()
                            }
                        )

                        HorizontalDivider(thickness = 1.dp, color = theme.borderColor)

                        DropdownMenuItem(
                            text = {
                                Text(
                                    text = strings.settings,
                                    color = theme.textColor,
                                    fontSize = 13.sp,
                                    fontWeight = FontWeight.Medium
                                )
                            },
                            leadingIcon = {
                                Icon(
                                    imageVector = Icons.Rounded.Settings,
                                    contentDescription = null,
                                    tint = theme.tabText,
                                    modifier = Modifier.size(18.dp)
                                )
                            },
                            onClick = {
                                isMoreMenuOpen = false
                                onOpenSettings()
                            }
                        )
                    }
                }
            }
        }

        HorizontalDivider(thickness = 1.dp, color = theme.borderColor)
    }
}
