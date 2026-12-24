package com.muzrc.notemy.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Code
import androidx.compose.material.icons.rounded.Dashboard
import androidx.compose.material.icons.rounded.Public
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.muzrc.notemy.data.StarterTemplates
import com.muzrc.notemy.i18n.AppStrings
import com.muzrc.notemy.model.AppLanguage
import com.muzrc.notemy.model.ProjectTemplate
import com.muzrc.notemy.ui.theme.LocalNoteMyTheme

@Composable
fun TemplatesModal(
    isOpen: Boolean,
    language: AppLanguage,
    strings: AppStrings,
    onDismiss: () -> Unit,
    onSelectTemplate: (ProjectTemplate) -> Unit
) {
    if (!isOpen) return

    val theme = LocalNoteMyTheme.current
    var pendingTemplate by remember { mutableStateOf<ProjectTemplate?>(null) }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(
            modifier = Modifier
                .fillMaxWidth(0.92f)
                .heightIn(max = 580.dp),
            shape = RoundedCornerShape(18.dp),
            color = theme.appBarBg,
            border = BorderStroke(1.dp, theme.borderColor)
        ) {
            Column(modifier = Modifier.fillMaxWidth()) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Dashboard,
                            contentDescription = null,
                            tint = theme.accentColor,
                            modifier = Modifier.size(19.dp)
                        )
                        Text(
                            text = strings.chooseTemplateTitle,
                            color = theme.textColor,
                            fontSize = 15.sp,
                            fontWeight = FontWeight.SemiBold
                        )
                    }

                    IconButton(
                        onClick = onDismiss,
                        modifier = Modifier.size(32.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Close,
                            contentDescription = strings.close,
                            tint = theme.tabText,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }

                HorizontalDivider(thickness = 1.dp, color = theme.borderColor)

                LazyColumn(
                    modifier = Modifier
                        .weight(1f, fill = false)
                        .padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    item {
                        Text(
                            text = strings.chooseTemplateDesc,
                            color = theme.tabText,
                            fontSize = 12.sp,
                            lineHeight = 17.sp
                        )
                    }

                    items(StarterTemplates.templates, key = { it.id }) { tpl ->
                        val cardBg = if (theme.isDark) {
                            Color.Black.copy(alpha = 0.24f)
                        } else {
                            Color.Black.copy(alpha = 0.04f)
                        }

                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = cardBg,
                            border = BorderStroke(1.dp, theme.borderColor),
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(14.dp))
                                .clickable { pendingTemplate = tpl }
                        ) {
                            Column(
                                modifier = Modifier.padding(14.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.Top
                                ) {
                                    Row(
                                        modifier = Modifier.weight(1f),
                                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Box(
                                            modifier = Modifier
                                                .size(36.dp)
                                                .clip(RoundedCornerShape(10.dp))
                                                .background(theme.accentColor.copy(alpha = 0.14f)),
                                            contentAlignment = Alignment.Center
                                        ) {
                                            Icon(
                                                imageVector = when (tpl.id) {
                                                    "canvas-particle" -> Icons.Rounded.AutoAwesome
                                                    "blank-web" -> Icons.Rounded.Code
                                                    else -> Icons.Rounded.Public
                                                },
                                                contentDescription = null,
                                                tint = theme.accentColor,
                                                modifier = Modifier.size(19.dp)
                                            )
                                        }

                                        Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                            Text(
                                                text = tpl.localizedName(language),
                                                color = theme.textColor,
                                                fontSize = 14.sp,
                                                fontWeight = FontWeight.SemiBold
                                            )
                                            Text(
                                                text = tpl.localizedDescription(language),
                                                color = theme.tabText,
                                                fontSize = 11.sp,
                                                lineHeight = 15.sp
                                            )
                                        }
                                    }

                                    Surface(
                                        shape = RoundedCornerShape(50),
                                        color = theme.accentColor.copy(alpha = 0.14f),
                                        border = BorderStroke(1.dp, theme.accentColor.copy(alpha = 0.3f))
                                    ) {
                                        Text(
                                            text = tpl.localizedCategory(language).uppercase(),
                                            color = theme.accentColor,
                                            fontSize = 9.sp,
                                            fontWeight = FontWeight.Bold,
                                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                                        )
                                    }
                                }

                                Text(
                                    text = strings.templateFilesLabel
                                        .replace("{count}", tpl.files.size.toString())
                                        .replace("{files}", tpl.files.joinToString(", ") { it.name }),
                                    color = theme.gutterColor,
                                    fontSize = 11.sp,
                                    fontFamily = FontFamily.Monospace
                                )
                            }
                        }
                    }
                }

                HorizontalDivider(thickness = 1.dp, color = theme.borderColor)

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 10.dp),
                    horizontalArrangement = Arrangement.End
                ) {
                    TextButton(onClick = onDismiss) {
                        Text(
                            text = strings.close,
                            color = theme.tabText,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                }
            }
        }
    }

    pendingTemplate?.let { chosen ->
        AlertDialog(
            onDismissRequest = { pendingTemplate = null },
            containerColor = theme.appBarBg,
            titleContentColor = theme.textColor,
            textContentColor = theme.tabText,
            title = {
                Text(
                    text = chosen.localizedName(language),
                    fontSize = 15.sp,
                    fontWeight = FontWeight.Bold
                )
            },
            text = {
                Text(
                    text = strings.replaceTemplateConfirm,
                    fontSize = 12.sp
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        onSelectTemplate(chosen)
                        pendingTemplate = null
                        onDismiss()
                    },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = theme.accentColor,
                        contentColor = Color(0xFF0B1120)
                    )
                ) {
                    Text(strings.ok, fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { pendingTemplate = null }) {
                    Text(strings.cancel, color = theme.tabText)
                }
            }
        )
    }
}
