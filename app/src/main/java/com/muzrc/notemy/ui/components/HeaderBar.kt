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
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Save
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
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
                modifier = Modifier.weight(1f, fill = false)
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

                Spacer(modifier = Modifier.width(6.dp))

                Column {
                    Text(
                        text = strings.appName,
                        color = theme.textColor,
                        fontSize = 16.sp,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1
                    )
                    if (!activeFileName.isNullOrBlank()) {
                        Text(
                            text = if (isUnsaved) "$activeFileName •" else activeFileName,
                            color = if (isUnsaved) Color(0xFFFBBF24) else theme.tabText,
                            fontSize = 10.sp,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }

            // Bahagian 2: Butang Alat & Tindakan Utama (Jalankan)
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

                IconButton(
                    onClick = onOpenTemplates,
                    modifier = Modifier.size(36.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Dashboard,
                        contentDescription = strings.templates,
                        tint = theme.tabText,
                        modifier = Modifier.size(19.dp)
                    )
                }

                IconButton(
                    onClick = onExportZip,
                    modifier = Modifier.size(36.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Download,
                        contentDescription = strings.exportZip,
                        tint = theme.tabText,
                        modifier = Modifier.size(19.dp)
                    )
                }

                IconButton(
                    onClick = onOpenSettings,
                    modifier = Modifier.size(36.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Settings,
                        contentDescription = strings.settings,
                        tint = theme.tabText,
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
                        maxLines = 1
                    )
                }
            }
        }

        HorizontalDivider(thickness = 1.dp, color = theme.borderColor)
    }
}
