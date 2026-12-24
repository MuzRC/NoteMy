package com.muzrc.notemy.ui.components

import android.annotation.SuppressLint
import android.os.Handler
import android.os.Looper
import android.webkit.ConsoleMessage as WebConsoleMessage
import android.webkit.JavascriptInterface
import android.webkit.WebChromeClient
import android.webkit.WebResourceRequest
import android.webkit.WebResourceResponse
import android.webkit.WebSettings
import android.webkit.WebView
import android.webkit.WebViewClient
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Send
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.ErrorOutline
import androidx.compose.material.icons.rounded.Fullscreen
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.Public
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Smartphone
import androidx.compose.material.icons.rounded.Tablet
import androidx.compose.material.icons.rounded.Terminal
import androidx.compose.material.icons.rounded.WarningAmber
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.muzrc.notemy.i18n.AppStrings
import com.muzrc.notemy.model.ConsoleLevel
import com.muzrc.notemy.model.ConsoleMessage
import com.muzrc.notemy.model.FileItem
import com.muzrc.notemy.ui.theme.LocalNoteMyTheme
import org.json.JSONObject
import java.io.ByteArrayInputStream
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.concurrent.atomic.AtomicReference

private const val VIRTUAL_PREVIEW_HOST = "notemy.local"
private const val VIRTUAL_PREVIEW_ORIGIN = "https://notemy.local/"

private enum class PreviewTab { PREVIEW, CONSOLE }
private enum class ViewportMode { RESPONSIVE, TABLET, MOBILE }

private data class VirtualWorkspaceIndex(
    val byRelativePath: Map<String, FileItem>,
    val byLowerRelativePath: Map<String, FileItem>,
    val uniqueByLowerName: Map<String, FileItem>
)

private class PreviewConsoleBridge(
    private val onReceive: (ConsoleLevel, String) -> Unit
) {
    private val mainHandler = Handler(Looper.getMainLooper())

    @JavascriptInterface
    fun post(level: String?, message: String?) {
        val safeText = (message ?: "").take(4000)
        val parsedLevel = when (level?.lowercase(Locale.US)) {
            "error" -> ConsoleLevel.ERROR
            "warn" -> ConsoleLevel.WARN
            "info" -> ConsoleLevel.INFO
            else -> ConsoleLevel.LOG
        }
        mainHandler.post {
            onReceive(parsedLevel, safeText)
        }
    }
}

@SuppressLint("SetJavaScriptEnabled")
@Composable
fun LivePreviewModal(
    isOpen: Boolean,
    files: List<FileItem>,
    strings: AppStrings,
    onDismiss: () -> Unit
) {
    if (!isOpen) return

    val theme = LocalNoteMyTheme.current
    var activeTab by remember { mutableStateOf(PreviewTab.PREVIEW) }
    var viewportMode by remember { mutableStateOf(ViewportMode.RESPONSIVE) }
    var consoleFilter by remember { mutableStateOf<ConsoleLevel?>(null) }
    var replInput by remember { mutableStateOf("") }
    var reloadNonce by remember { mutableIntStateOf(0) }
    val consoleMessages = remember { mutableStateListOf<ConsoleMessage>() }
    var webViewRef by remember { mutableStateOf<WebView?>(null) }
    val consoleListState = rememberLazyListState()

    val mainHandler = remember { Handler(Looper.getMainLooper()) }
    val timeFormat = remember { SimpleDateFormat("HH:mm:ss", Locale.US) }
    val lastConsoleRecord = remember { AtomicReference<Triple<ConsoleLevel, String, Long>?>(null) }

    val virtualIndex = remember(files) { buildVirtualWorkspaceIndex(files) }
    val virtualIndexRef = remember { AtomicReference(virtualIndex) }
    virtualIndexRef.set(virtualIndex)

    val linePrefixRef = remember { AtomicReference(strings.consoleLinePrefix) }
    linePrefixRef.set(strings.consoleLinePrefix)

    val appendConsole: (ConsoleLevel, String) -> Unit = remember {
        { lvl, txt ->
            val now = System.currentTimeMillis()
            val prev = lastConsoleRecord.get()
            val isDuplicate = prev != null &&
                prev.first == lvl &&
                (now - prev.third) < 250L &&
                (prev.second == txt || prev.second.startsWith(txt) || txt.startsWith(prev.second))

            if (!isDuplicate) {
                lastConsoleRecord.set(Triple(lvl, txt, now))
                if (consoleMessages.size >= 300) {
                    consoleMessages.removeAt(0)
                }
                consoleMessages.add(
                    ConsoleMessage(
                        id = "${System.nanoTime()}",
                        level = lvl,
                        text = txt,
                        timestamp = timeFormat.format(Date())
                    )
                )
            }
        }
    }

    val htmlDocument = remember(files, reloadNonce, strings.noHtmlTitle, strings.noHtmlDesc, strings.consoleLinePrefix) {
        buildBundledPreviewHtml(files, strings)
    }

    val filteredLogs = consoleMessages.filter { msg ->
        consoleFilter == null || msg.level == consoleFilter
    }

    LaunchedEffect(filteredLogs.size, activeTab) {
        if (activeTab == PreviewTab.CONSOLE && filteredLogs.isNotEmpty()) {
            consoleListState.animateScrollToItem(filteredLogs.lastIndex)
        }
    }

    DisposableEffect(Unit) {
        onDispose {
            webViewRef?.let { wv ->
                try {
                    wv.removeJavascriptInterface("NoteMyConsole")
                    wv.stopLoading()
                    wv.loadUrl("about:blank")
                    wv.destroy()
                } catch (_: Exception) {
                }
            }
            webViewRef = null
        }
    }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(
            modifier = Modifier
                .fillMaxSize()
                .padding(8.dp),
            shape = RoundedCornerShape(16.dp),
            color = theme.appBarBg,
            border = BorderStroke(1.dp, theme.borderColor)
        ) {
            Column(modifier = Modifier.fillMaxSize()) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(50.dp)
                        .padding(horizontal = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(
                        modifier = Modifier
                            .clip(RoundedCornerShape(10.dp))
                            .background(Color.Black.copy(alpha = 0.25f))
                            .padding(3.dp),
                        horizontalArrangement = Arrangement.spacedBy(3.dp)
                    ) {
                        PreviewTabButton(
                            selected = activeTab == PreviewTab.PREVIEW,
                            label = strings.webPreview,
                            icon = {
                                Icon(
                                    imageVector = Icons.Rounded.Public,
                                    contentDescription = null,
                                    modifier = Modifier.size(14.dp)
                                )
                            },
                            onClick = { activeTab = PreviewTab.PREVIEW }
                        )
                        PreviewTabButton(
                            selected = activeTab == PreviewTab.CONSOLE,
                            label = if (consoleMessages.isNotEmpty()) {
                                "${strings.consoleTab} (${consoleMessages.size})"
                            } else {
                                strings.consoleTab
                            },
                            icon = {
                                Icon(
                                    imageVector = Icons.Rounded.Terminal,
                                    contentDescription = null,
                                    modifier = Modifier.size(14.dp)
                                )
                            },
                            onClick = { activeTab = PreviewTab.CONSOLE }
                        )
                    }

                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(2.dp)
                    ) {
                        if (activeTab == PreviewTab.PREVIEW) {
                            ViewportToggleIcon(
                                selected = viewportMode == ViewportMode.RESPONSIVE,
                                onClick = { viewportMode = ViewportMode.RESPONSIVE }
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Fullscreen,
                                    contentDescription = strings.responsiveDesc,
                                    modifier = Modifier.size(16.dp)
                                )
                            }
                            ViewportToggleIcon(
                                selected = viewportMode == ViewportMode.TABLET,
                                onClick = { viewportMode = ViewportMode.TABLET }
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Tablet,
                                    contentDescription = strings.tabletDesc,
                                    modifier = Modifier.size(15.dp)
                                )
                            }
                            ViewportToggleIcon(
                                selected = viewportMode == ViewportMode.MOBILE,
                                onClick = { viewportMode = ViewportMode.MOBILE }
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Smartphone,
                                    contentDescription = strings.mobileDesc,
                                    modifier = Modifier.size(15.dp)
                                )
                            }
                        }

                        IconButton(
                            onClick = { reloadNonce++ },
                            modifier = Modifier.size(32.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Refresh,
                                contentDescription = strings.refreshPreview,
                                tint = theme.tabText,
                                modifier = Modifier.size(17.dp)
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
                }

                HorizontalDivider(thickness = 1.dp, color = theme.borderColor)

                Box(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth()
                        .background(Color(0xFF020617))
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(if (viewportMode == ViewportMode.RESPONSIVE) 0.dp else 10.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        val frameModifier = when (viewportMode) {
                            ViewportMode.MOBILE -> Modifier
                                .widthIn(max = 360.dp)
                                .fillMaxHeight()
                                .clip(RoundedCornerShape(16.dp))
                                .border(3.dp, Color(0xFF334155), RoundedCornerShape(16.dp))
                            ViewportMode.TABLET -> Modifier
                                .widthIn(max = 720.dp)
                                .fillMaxHeight()
                                .clip(RoundedCornerShape(12.dp))
                                .border(3.dp, Color(0xFF334155), RoundedCornerShape(12.dp))
                            ViewportMode.RESPONSIVE -> Modifier.fillMaxSize()
                        }

                        Box(modifier = frameModifier) {
                            AndroidView(
                                modifier = Modifier.fillMaxSize(),
                                factory = { ctx ->
                                    WebView(ctx).apply {
                                        WebView.setWebContentsDebuggingEnabled(false)
                                        settings.javaScriptEnabled = true
                                        settings.domStorageEnabled = true
                                        settings.databaseEnabled = false
                                        settings.allowFileAccess = false
                                        settings.allowContentAccess = false
                                        settings.setGeolocationEnabled(false)
                                        settings.javaScriptCanOpenWindowsAutomatically = false
                                        settings.mixedContentMode = WebSettings.MIXED_CONTENT_NEVER_ALLOW
                                        settings.useWideViewPort = true
                                        settings.loadWithOverviewMode = true
                                        settings.mediaPlaybackRequiresUserGesture = false

                                        webViewClient = object : WebViewClient() {
                                            override fun shouldOverrideUrlLoading(
                                                view: WebView?,
                                                request: WebResourceRequest?
                                            ): Boolean {
                                                val scheme = request?.url?.scheme?.lowercase(Locale.US)
                                                return scheme != "https" && scheme != "about"
                                            }

                                            override fun shouldInterceptRequest(
                                                view: WebView?,
                                                request: WebResourceRequest?
                                            ): WebResourceResponse? {
                                                val url = request?.url ?: return null
                                                val scheme = url.scheme?.lowercase(Locale.US)
                                                val host = url.host?.lowercase(Locale.US)
                                                if (scheme != "https" || host != VIRTUAL_PREVIEW_HOST) {
                                                    return null
                                                }
                                                return serveVirtualWorkspaceFile(
                                                    rawPath = url.path,
                                                    index = virtualIndexRef.get()
                                                )
                                            }
                                        }

                                        webChromeClient = object : WebChromeClient() {
                                            override fun onConsoleMessage(consoleMessage: WebConsoleMessage?): Boolean {
                                                if (consoleMessage == null) return false
                                                val level = when (consoleMessage.messageLevel()) {
                                                    WebConsoleMessage.MessageLevel.ERROR -> ConsoleLevel.ERROR
                                                    WebConsoleMessage.MessageLevel.WARNING -> ConsoleLevel.WARN
                                                    else -> null
                                                }
                                                if (level != null) {
                                                    val rawMsg = (consoleMessage.message() ?: "").take(4000)
                                                    val lineNum = consoleMessage.lineNumber()
                                                    val formatted = if (lineNum > 0) {
                                                        "$rawMsg [${linePrefixRef.get()} $lineNum]"
                                                    } else {
                                                        rawMsg
                                                    }
                                                    mainHandler.post {
                                                        appendConsole(level, formatted)
                                                    }
                                                }
                                                return true
                                            }
                                        }

                                        addJavascriptInterface(
                                            PreviewConsoleBridge(appendConsole),
                                            "NoteMyConsole"
                                        )
                                        tag = reloadNonce
                                        loadDataWithBaseURL(
                                            VIRTUAL_PREVIEW_ORIGIN,
                                            htmlDocument,
                                            "text/html",
                                            "UTF-8",
                                            null
                                        )
                                        webViewRef = this
                                    }
                                },
                                update = { view ->
                                    if (view.tag != reloadNonce) {
                                        view.tag = reloadNonce
                                        view.loadDataWithBaseURL(
                                            VIRTUAL_PREVIEW_ORIGIN,
                                            htmlDocument,
                                            "text/html",
                                            "UTF-8",
                                            null
                                        )
                                    }
                                }
                            )
                        }
                    }

                    if (activeTab == PreviewTab.CONSOLE) {
                        Column(
                            modifier = Modifier
                                .fillMaxSize()
                                .background(Color(0xFF0D1117))
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 10.dp, vertical = 8.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Row(
                                    modifier = Modifier
                                        .weight(1f)
                                        .horizontalScroll(rememberScrollState()),
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    ConsoleFilterChip(
                                        label = strings.filterAll,
                                        selected = consoleFilter == null,
                                        onClick = { consoleFilter = null }
                                    )
                                    ConsoleFilterChip(
                                        label = "Log",
                                        selected = consoleFilter == ConsoleLevel.LOG,
                                        onClick = { consoleFilter = ConsoleLevel.LOG }
                                    )
                                    ConsoleFilterChip(
                                        label = "Info",
                                        selected = consoleFilter == ConsoleLevel.INFO,
                                        onClick = { consoleFilter = ConsoleLevel.INFO }
                                    )
                                    ConsoleFilterChip(
                                        label = "Warn",
                                        selected = consoleFilter == ConsoleLevel.WARN,
                                        onClick = { consoleFilter = ConsoleLevel.WARN }
                                    )
                                    ConsoleFilterChip(
                                        label = "Error",
                                        selected = consoleFilter == ConsoleLevel.ERROR,
                                        onClick = { consoleFilter = ConsoleLevel.ERROR }
                                    )
                                }

                                Row(
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(6.dp))
                                        .clickable { consoleMessages.clear() }
                                        .padding(horizontal = 8.dp, vertical = 4.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.DeleteOutline,
                                        contentDescription = strings.clearConsole,
                                        tint = Color(0xFF94A3B8),
                                        modifier = Modifier.size(14.dp)
                                    )
                                    Text(
                                        text = strings.clearConsole,
                                        color = Color(0xFF94A3B8),
                                        fontSize = 11.sp
                                    )
                                }
                            }

                            HorizontalDivider(thickness = 1.dp, color = Color(0xFF1E293B))

                            if (filteredLogs.isEmpty()) {
                                Box(
                                    modifier = Modifier
                                        .weight(1f)
                                        .fillMaxWidth()
                                        .padding(24.dp),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(
                                        text = strings.emptyConsoleHint,
                                        color = Color(0xFF64748B),
                                        fontSize = 12.sp,
                                        fontStyle = FontStyle.Italic
                                    )
                                }
                            } else {
                                LazyColumn(
                                    state = consoleListState,
                                    modifier = Modifier
                                        .weight(1f)
                                        .fillMaxWidth()
                                        .padding(10.dp),
                                    verticalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    items(filteredLogs, key = { it.id }) { msg ->
                                        ConsoleLogItemRow(msg)
                                    }
                                }
                            }

                            HorizontalDivider(thickness = 1.dp, color = Color(0xFF1E293B))

                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .background(Color(0xFF161B22))
                                    .padding(horizontal = 10.dp, vertical = 8.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Text(
                                    text = ">",
                                    color = theme.accentColor,
                                    fontFamily = FontFamily.Monospace,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 14.sp
                                )

                                Box(
                                    modifier = Modifier.weight(1f),
                                    contentAlignment = Alignment.CenterStart
                                ) {
                                    if (replInput.isEmpty()) {
                                        Text(
                                            text = strings.replPlaceholder,
                                            color = Color(0xFF64748B),
                                            fontSize = 12.sp,
                                            fontFamily = FontFamily.Monospace
                                        )
                                    }
                                    BasicTextField(
                                        value = replInput,
                                        onValueChange = { replInput = it },
                                        singleLine = true,
                                        textStyle = TextStyle(
                                            color = Color.White,
                                            fontSize = 12.sp,
                                            fontFamily = FontFamily.Monospace
                                        ),
                                        cursorBrush = SolidColor(theme.accentColor),
                                        modifier = Modifier.fillMaxWidth()
                                    )
                                }

                                Surface(
                                    onClick = {
                                        val code = replInput.trim()
                                        if (code.isNotEmpty()) {
                                            appendConsole(ConsoleLevel.INFO, "> $code")
                                            val quoted = JSONObject.quote(code)
                                            val js = """
                                                (function() {
                                                  try {
                                                    var r = eval($quoted);
                                                    var out = (typeof r === 'object' && r !== null) ? JSON.stringify(r, null, 2) : String(r);
                                                    if (window.NoteMyConsole) window.NoteMyConsole.post('log', '=> ' + out);
                                                  } catch (err) {
                                                    if (window.NoteMyConsole) window.NoteMyConsole.post('error', 'Eval Error: ' + (err && err.message ? err.message : String(err)));
                                                  }
                                                })();
                                            """.trimIndent()
                                            webViewRef?.evaluateJavascript(js, null)
                                            replInput = ""
                                        }
                                    },
                                    enabled = replInput.isNotBlank(),
                                    shape = RoundedCornerShape(6.dp),
                                    color = if (replInput.isNotBlank()) theme.accentColor else theme.accentColor.copy(alpha = 0.3f),
                                    modifier = Modifier.size(30.dp)
                                ) {
                                    Box(contentAlignment = Alignment.Center) {
                                        Icon(
                                            imageVector = Icons.AutoMirrored.Rounded.Send,
                                            contentDescription = strings.runJsDesc,
                                            tint = Color(0xFF0B1120),
                                            modifier = Modifier.size(15.dp)
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun PreviewTabButton(
    selected: Boolean,
    label: String,
    icon: @Composable () -> Unit,
    onClick: () -> Unit
) {
    val theme = LocalNoteMyTheme.current
    Row(
        modifier = Modifier
            .clip(RoundedCornerShape(7.dp))
            .background(if (selected) theme.accentColor else Color.Transparent)
            .clickable(onClick = onClick)
            .padding(horizontal = 10.dp, vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(5.dp)
    ) {
        androidx.compose.runtime.CompositionLocalProvider(
            androidx.compose.material3.LocalContentColor provides if (selected) Color(0xFF0B1120) else theme.tabText
        ) {
            icon()
            Text(
                text = label,
                fontSize = 11.sp,
                fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                maxLines = 1
            )
        }
    }
}

@Composable
private fun ViewportToggleIcon(
    selected: Boolean,
    onClick: () -> Unit,
    icon: @Composable () -> Unit
) {
    val theme = LocalNoteMyTheme.current
    Box(
        modifier = Modifier
            .size(28.dp)
            .clip(RoundedCornerShape(6.dp))
            .background(if (selected) theme.accentColor.copy(alpha = 0.22f) else Color.Transparent)
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center
    ) {
        androidx.compose.runtime.CompositionLocalProvider(
            androidx.compose.material3.LocalContentColor provides if (selected) theme.accentColor else theme.tabText
        ) {
            icon()
        }
    }
}

@Composable
private fun ConsoleFilterChip(
    label: String,
    selected: Boolean,
    onClick: () -> Unit
) {
    val theme = LocalNoteMyTheme.current
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(6.dp),
        color = if (selected) theme.accentColor else Color.White.copy(alpha = 0.06f)
    ) {
        Text(
            text = label,
            color = if (selected) Color(0xFF0B1120) else Color(0xFF94A3B8),
            fontSize = 11.sp,
            fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
        )
    }
}

@Composable
private fun ConsoleLogItemRow(msg: ConsoleMessage) {
    val bgColor = when (msg.level) {
        ConsoleLevel.ERROR -> Color(0xFFEF4444).copy(alpha = 0.14f)
        ConsoleLevel.WARN -> Color(0xFFF59E0B).copy(alpha = 0.14f)
        else -> Color.White.copy(alpha = 0.04f)
    }
    val textColor = when (msg.level) {
        ConsoleLevel.ERROR -> Color(0xFFFCA5A5)
        ConsoleLevel.WARN -> Color(0xFFFCD34D)
        else -> Color(0xFFE2E8F0)
    }

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(6.dp))
            .background(bgColor)
            .padding(horizontal = 8.dp, vertical = 6.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalAlignment = Alignment.Top
    ) {
        when (msg.level) {
            ConsoleLevel.ERROR -> Icon(
                imageVector = Icons.Rounded.ErrorOutline,
                contentDescription = null,
                tint = Color(0xFFF87171),
                modifier = Modifier.size(14.dp)
            )
            ConsoleLevel.WARN -> Icon(
                imageVector = Icons.Rounded.WarningAmber,
                contentDescription = null,
                tint = Color(0xFFFBBF24),
                modifier = Modifier.size(14.dp)
            )
            ConsoleLevel.INFO -> Icon(
                imageVector = Icons.Rounded.Info,
                contentDescription = null,
                tint = Color(0xFF38BDF8),
                modifier = Modifier.size(14.dp)
            )
            ConsoleLevel.LOG -> Text(
                text = "LOG",
                color = Color(0xFF64748B),
                fontSize = 10.sp,
                fontFamily = FontFamily.Monospace,
                fontWeight = FontWeight.Bold
            )
        }

        Text(
            text = msg.text,
            color = textColor,
            fontSize = 11.sp,
            fontFamily = FontFamily.Monospace,
            lineHeight = 16.sp,
            modifier = Modifier.weight(1f)
        )

        Text(
            text = msg.timestamp,
            color = Color(0xFF64748B),
            fontSize = 10.sp,
            fontFamily = FontFamily.Monospace
        )
    }
}

private fun escapeHtml(raw: String): String {
    return raw
        .replace("&", "&amp;")
        .replace("<", "&lt;")
        .replace(">", "&gt;")
        .replace("\"", "&quot;")
}

private fun buildVirtualWorkspaceIndex(files: List<FileItem>): VirtualWorkspaceIndex {
    val byId = files.associateBy { it.id }
    val byRelativePath = mutableMapOf<String, FileItem>()
    val byLowerRelativePath = mutableMapOf<String, FileItem>()
    val nameGroups = mutableMapOf<String, MutableList<FileItem>>()

    fun resolveRelativePath(file: FileItem): String {
        val segments = ArrayDeque<String>()
        val visited = mutableSetOf<String>()
        var current: FileItem? = file
        while (current != null && visited.add(current.id)) {
            val cleaned = current.name.trim().trim('/')
            if (cleaned.isNotEmpty()) {
                segments.addFirst(cleaned)
            }
            current = current.parentId?.let { byId[it] }
        }
        return segments.joinToString("/")
    }

    files.filter { !it.isFolder }.forEach { file ->
        val relPath = resolveRelativePath(file)
        if (relPath.isNotEmpty()) {
            byRelativePath[relPath] = file
            byLowerRelativePath[relPath.lowercase(Locale.US)] = file
        }
        val lowerName = file.name.trim().lowercase(Locale.US)
        if (lowerName.isNotEmpty()) {
            nameGroups.getOrPut(lowerName) { mutableListOf() }.add(file)
        }
    }

    val uniqueByLowerName = nameGroups
        .filterValues { it.size == 1 }
        .mapValues { it.value.first() }

    return VirtualWorkspaceIndex(
        byRelativePath = byRelativePath,
        byLowerRelativePath = byLowerRelativePath,
        uniqueByLowerName = uniqueByLowerName
    )
}

private fun serveVirtualWorkspaceFile(
    rawPath: String?,
    index: VirtualWorkspaceIndex
): WebResourceResponse? {
    val path = rawPath?.trim() ?: return null
    if (path.isEmpty() || path == "/") return null

    val segments = path.split('/').filter { it.isNotEmpty() && it != "." }
    if (segments.isEmpty() || segments.any { it == ".." }) {
        return createNotFoundResponse()
    }

    val normalized = segments.joinToString("/")
    val normalizedLower = normalized.lowercase(Locale.US)
    val matchedFile = index.byRelativePath[normalized]
        ?: index.byLowerRelativePath[normalizedLower]
        ?: if (segments.size == 1) index.uniqueByLowerName[normalizedLower] else null
    val file = matchedFile ?: return createNotFoundResponse()

    val mimeType = guessPreviewMimeType(file)
    val bytes = file.content.toByteArray(Charsets.UTF_8)
    val headers = mapOf(
        "Access-Control-Allow-Origin" to "*",
        "Cache-Control" to "no-store"
    )
    return WebResourceResponse(
        mimeType,
        "UTF-8",
        200,
        "OK",
        headers,
        ByteArrayInputStream(bytes)
    )
}

private fun createNotFoundResponse(): WebResourceResponse {
    return WebResourceResponse(
        "text/plain",
        "UTF-8",
        404,
        "Not Found",
        mapOf("Cache-Control" to "no-store"),
        ByteArrayInputStream(ByteArray(0))
    )
}

private fun guessPreviewMimeType(file: FileItem): String {
    val ext = file.name.substringAfterLast('.', "").lowercase(Locale.US)
    return when (ext) {
        "js", "mjs", "cjs" -> "application/javascript"
        "css" -> "text/css"
        "html", "htm" -> "text/html"
        "json", "map" -> "application/json"
        "svg" -> "image/svg+xml"
        "xml" -> "application/xml"
        "gltf" -> "model/gltf+json"
        "glsl", "vert", "frag", "wgsl", "obj", "mtl", "txt", "md", "csv" -> "text/plain"
        else -> when (file.language.lowercase(Locale.US)) {
            "javascript", "jsx", "typescript", "tsx" -> "application/javascript"
            "css", "scss" -> "text/css"
            "html" -> "text/html"
            "json" -> "application/json"
            "xml" -> "application/xml"
            else -> "text/plain"
        }
    }
}

private fun buildBundledPreviewHtml(
    files: List<FileItem>,
    strings: AppStrings
): String {
    val htmlFile = files.firstOrNull { !it.isFolder && it.name.equals("index.html", ignoreCase = true) }
        ?: files.firstOrNull { !it.isFolder && it.language.equals("html", ignoreCase = true) }

    if (htmlFile == null) {
        val safeTitle = escapeHtml(strings.noHtmlTitle)
        val safeDesc = escapeHtml(strings.noHtmlDesc)
            .replace("index.html", "<code>index.html</code>")
        return """<!DOCTYPE html><html><body style="font-family:sans-serif;padding:24px;background:#0f172a;color:#94a3b8;text-align:center;">
          <h3 style="color:#f8fafc;">$safeTitle</h3>
          <p>$safeDesc</p>
        </body></html>"""
    }

    var doc = htmlFile.content
    val linePrefixJs = JSONObject.quote(" [" + strings.consoleLinePrefix + " ")

    val bridgeScript = """
    <script>
      (function() {
        var linePrefix = $linePrefixJs;
        function fmt(arg) {
          if (typeof arg === 'object' && arg !== null) {
            try { return JSON.stringify(arg, null, 2); } catch(e) { return String(arg); }
          }
          return String(arg);
        }
        function emit(type, args) {
          try {
            if (window.NoteMyConsole) {
              window.NoteMyConsole.post(type, Array.from(args).map(fmt).join(' '));
            }
          } catch(e) {}
        }
        var oLog = console.log, oInfo = console.info, oWarn = console.warn, oErr = console.error;
        console.log = function() { emit('log', arguments); };
        console.info = function() { emit('info', arguments); };
        console.warn = function() { emit('warn', arguments); };
        console.error = function() { emit('error', arguments); };
        window.onerror = function(msg, url, line) {
          emit('error', [msg + (line ? linePrefix + line + ']' : '')]);
        };
        window.addEventListener('unhandledrejection', function(e) {
          var reason = e && e.reason ? (e.reason.message || e.reason) : 'Unknown';
          emit('error', ['Promise Rejection: ' + reason]);
        });
      })();
    </script>
    """.trimIndent()

    val headMatch = Regex("<head\\b[^>]*>", RegexOption.IGNORE_CASE).find(doc)
    doc = if (headMatch != null) {
        doc.replaceRange(headMatch.range, "${headMatch.value}$bridgeScript")
    } else {
        bridgeScript + doc
    }

    // Fail CSS yang dirujuk melalui <link href="..."> dan semua <script> (termasuk type="module" Three.js)
    // dilayan secara terus melalui pelayan maya dalam-memori https://notemy.local/ (shouldInterceptRequest).
    // Hanya fail CSS yang tidak dirujuk oleh sebarang tag <link> disuntik automatik sebagai sandaran.
    files.filter { !it.isFolder && it.language.equals("css", ignoreCase = true) }
        .forEach { cssFile ->
            val escapedName = Regex.escape(cssFile.name)
            val linkRegex = Regex(
                """<link[^>]+href=["'](\.?/|[^"']*/)?$escapedName["'][^>]*>""",
                RegexOption.IGNORE_CASE
            )
            if (!linkRegex.containsMatchIn(doc)) {
                val styleTag = "<style>/* ${cssFile.name} */\n${cssFile.content}\n</style>"
                val closeHeadMatch = Regex("</head>", RegexOption.IGNORE_CASE).find(doc)
                doc = if (closeHeadMatch != null) {
                    doc.replaceRange(closeHeadMatch.range, "$styleTag${closeHeadMatch.value}")
                } else {
                    "$styleTag\n$doc"
                }
            }
        }

    return doc
}
