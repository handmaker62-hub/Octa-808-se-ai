package com.example.ui.emulator

import android.annotation.SuppressLint
import android.os.Build
import android.webkit.ConsoleMessage
import android.webkit.RenderProcessGoneDetail
import android.webkit.WebChromeClient
import android.webkit.WebResourceRequest
import android.webkit.WebSettings
import android.webkit.WebView
import android.webkit.WebViewClient
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Code
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.Laptop
import androidx.compose.material.icons.rounded.PhoneAndroid
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Public
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Terminal
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import com.example.ui.components.MessageSegment
import com.example.ui.theme.JetBrainsMonoFontFamily

@Composable
fun WebEmulatorPane(
    sourceText: String,
    onSwitchToEditor: () -> Unit
) {
    val htmlContent = remember(sourceText) { buildRunnableWebHtml(sourceText) }
    var mobileViewport by remember { mutableStateOf(true) }
    var reloadNonce by remember { mutableIntStateOf(0) }
    val consoleLogs = remember(sourceText, reloadNonce) { mutableStateListOf<String>() }

    if (htmlContent == null) {
        EmptyEmulatorNotice(
            title = "Belum ada kode Website (HTML/CSS/JS)",
            description = "Hasil kode HTML/CSS/JS dari tab Pembuat Website akan langsung dirender di peramban mini ini, atau tempel kode HTML secara manual di Editor Kode.",
            onSwitchToEditor = onSwitchToEditor
        )
        return
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 12.dp, vertical = 8.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        // Browser Toolbar
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            FilterChip(
                selected = mobileViewport,
                onClick = { mobileViewport = true },
                label = { Text("HP") },
                leadingIcon = {
                    Icon(
                        imageVector = Icons.Rounded.PhoneAndroid,
                        contentDescription = null,
                        modifier = Modifier.size(16.dp)
                    )
                },
                modifier = Modifier.testTag("web_viewport_mobile")
            )
            FilterChip(
                selected = !mobileViewport,
                onClick = { mobileViewport = false },
                label = { Text("Penuh") },
                leadingIcon = {
                    Icon(
                        imageVector = Icons.Rounded.Laptop,
                        contentDescription = null,
                        modifier = Modifier.size(16.dp)
                    )
                },
                modifier = Modifier.testTag("web_viewport_full")
            )
            Spacer(modifier = Modifier.weight(1f))
            IconButton(
                onClick = { reloadNonce++ },
                modifier = Modifier
                    .minimumInteractiveComponentSize()
                    .testTag("web_reload_button")
            ) {
                Icon(
                    imageVector = Icons.Rounded.Refresh,
                    contentDescription = "Muat ulang pratinjau web",
                    tint = MaterialTheme.colorScheme.primary
                )
            }
        }

        // Browser Device Frame
        Box(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth(),
            contentAlignment = Alignment.TopCenter
        ) {
            Surface(
                shape = RoundedCornerShape(20.dp),
                color = MaterialTheme.colorScheme.surface,
                border = BorderStroke(1.5.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.45f)),
                shadowElevation = 3.dp,
                modifier = Modifier
                    .then(if (mobileViewport) Modifier.widthIn(max = 385.dp) else Modifier.fillMaxWidth())
                    .fillMaxSize()
                    .testTag("web_emulator_frame")
            ) {
                Column(modifier = Modifier.fillMaxSize()) {
                    // Address bar
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(MaterialTheme.colorScheme.surfaceContainerLow)
                            .padding(horizontal = 12.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Public,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(16.dp)
                        )
                        Surface(
                            shape = RoundedCornerShape(8.dp),
                            color = MaterialTheme.colorScheme.surface,
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                            modifier = Modifier.weight(1f)
                        ) {
                            Text(
                                text = "https://octa-808.local/preview",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                            )
                        }
                    }

                    SandboxedWebView(
                        html = htmlContent,
                        reloadNonce = reloadNonce,
                        onConsoleLog = { line ->
                            if (consoleLogs.size >= 40) consoleLogs.removeAt(0)
                            consoleLogs.add(line)
                        },
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxWidth()
                    )
                }
            }
        }

        // Live Web Console Output
        if (consoleLogs.isNotEmpty()) {
            Surface(
                shape = RoundedCornerShape(14.dp),
                color = Color(0xFF0A1936),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.35f)),
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(max = 120.dp)
            ) {
                Column(
                    modifier = Modifier
                        .verticalScroll(rememberScrollState())
                        .padding(10.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Text(
                        text = "KONSOL WEB",
                        style = MaterialTheme.typography.labelSmall,
                        color = Color(0xFF93C5FD),
                        fontWeight = FontWeight.Bold
                    )
                    consoleLogs.forEach { logLine ->
                        Text(
                            text = logLine,
                            fontFamily = JetBrainsMonoFontFamily,
                            fontSize = 11.sp,
                            color = Color(0xFFE2E8F0)
                        )
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun CodeEmulatorPane(
    sourceText: String,
    onCopyCode: (String) -> Unit,
    onSwitchToEditor: () -> Unit
) {
    val blocks = remember(sourceText) { extractEmulatorCodeBlocks(sourceText) }
    var selectedBlockIndex by remember(blocks) { mutableIntStateOf(0) }
    var runNonce by remember { mutableIntStateOf(0) }
    val jsLogs = remember(selectedBlockIndex, sourceText, runNonce) { mutableStateListOf<String>() }

    if (blocks.isEmpty()) {
        EmptyEmulatorNotice(
            title = "Belum ada potongan kode untuk dijalankan",
            description = "Buat kode lewat tab Penulisan Kode atau masukkan kode langsung pada Editor Kode.",
            onSwitchToEditor = onSwitchToEditor
        )
        return
    }

    val safeIndex = selectedBlockIndex.coerceIn(0, blocks.lastIndex)
    val selectedBlock = blocks[safeIndex]
    val analysis = remember(selectedBlock) { analyzeCodeStructure(selectedBlock) }
    val executionHtml = remember(selectedBlock) { buildCodeExecutionHtml(selectedBlock) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 14.dp, vertical = 10.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        if (blocks.size > 1) {
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                blocks.forEachIndexed { idx, block ->
                    FilterChip(
                        selected = idx == safeIndex,
                        onClick = { selectedBlockIndex = idx },
                        label = { Text("${idx + 1}. ${block.language.uppercase()}") }
                    )
                }
            }
        }

        // Metadata Summary Row
        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            InfoPill("Bahasa: ${analysis.language}")
            InfoPill("${analysis.lineCount} baris")
            InfoPill("${analysis.definitions.size} simbol")
        }

        // Live Runner for HTML / JavaScript
        if (executionHtml != null) {
            Surface(
                shape = RoundedCornerShape(18.dp),
                color = MaterialTheme.colorScheme.surfaceContainerLow,
                border = BorderStroke(1.5.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.45f)),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("code_live_runner")
            ) {
                Column(modifier = Modifier.fillMaxWidth()) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(MaterialTheme.colorScheme.surfaceContainer)
                            .padding(horizontal = 12.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Terminal,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(18.dp)
                            )
                            Text(
                                text = if (analysis.isJsRunnable) "Output Konsol JavaScript" else "Hasil Render Langsung",
                                style = MaterialTheme.typography.titleSmall,
                                color = MaterialTheme.colorScheme.primary,
                                fontWeight = FontWeight.Bold
                            )
                        }
                        TextButton(
                            onClick = { runNonce++ },
                            colors = ButtonDefaults.textButtonColors(contentColor = MaterialTheme.colorScheme.primary),
                            modifier = Modifier.minimumInteractiveComponentSize()
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.PlayArrow,
                                contentDescription = null,
                                modifier = Modifier.size(18.dp)
                            )
                            Text("Jalankan")
                        }
                    }

                    SandboxedWebView(
                        html = executionHtml,
                        reloadNonce = runNonce,
                        onConsoleLog = { line ->
                            if (jsLogs.size >= 40) jsLogs.removeAt(0)
                            jsLogs.add(line)
                        },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(if (analysis.isJsRunnable) 190.dp else 260.dp)
                    )
                }
            }
        } else {
            Surface(
                shape = RoundedCornerShape(14.dp),
                color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.45f),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
            ) {
                Text(
                    text = "Bahasa ${analysis.language} ditampilkan dalam mode inspeksi struktur & baris kode. Eksekusi langsung di perangkat tersedia untuk HTML, CSS, dan JavaScript.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onPrimaryContainer,
                    modifier = Modifier.padding(12.dp)
                )
            }
        }

        // Detected Symbols & Imports
        if (analysis.definitions.isNotEmpty() || analysis.imports.isNotEmpty()) {
            Surface(
                shape = RoundedCornerShape(16.dp),
                color = MaterialTheme.colorScheme.surfaceContainerLow,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        text = "Struktur Terdeteksi",
                        style = MaterialTheme.typography.titleSmall,
                        color = MaterialTheme.colorScheme.primary,
                        fontWeight = FontWeight.Bold
                    )
                    if (analysis.definitions.isNotEmpty()) {
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            analysis.definitions.forEach { def ->
                                InfoPill(def)
                            }
                        }
                    }
                    if (analysis.imports.isNotEmpty()) {
                        Text(
                            text = "Impor: ${analysis.imports.size} modul",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        }

        // Numbered Code Terminal Card
        NumberedCodeCard(
            block = selectedBlock,
            onCopy = { onCopyCode(selectedBlock.code) }
        )
    }
}

@Composable
private fun NumberedCodeCard(
    block: MessageSegment.CodeBlock,
    onCopy: () -> Unit
) {
    Surface(
        shape = RoundedCornerShape(16.dp),
        color = Color(0xFF0A1936),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.4f)),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(Color(0xFF102652))
                    .padding(horizontal = 12.dp, vertical = 4.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Code,
                        contentDescription = null,
                        tint = Color(0xFF93C5FD),
                        modifier = Modifier.size(16.dp)
                    )
                    Text(
                        text = block.language.uppercase(),
                        style = MaterialTheme.typography.labelMedium,
                        color = Color(0xFF93C5FD)
                    )
                }
                IconButton(
                    onClick = onCopy,
                    modifier = Modifier.minimumInteractiveComponentSize()
                ) {
                    Icon(
                        imageVector = Icons.Rounded.ContentCopy,
                        contentDescription = "Salin kode",
                        tint = Color.White,
                        modifier = Modifier.size(18.dp)
                    )
                }
            }

            val numberedCode = remember(block.code) {
                buildAnnotatedString {
                    val lines = block.code.lines()
                    lines.forEachIndexed { idx, line ->
                        withStyle(SpanStyle(color = Color(0xFF60A5FA).copy(alpha = 0.65f))) {
                            append((idx + 1).toString().padStart(2, ' '))
                            append("  ")
                        }
                        withStyle(SpanStyle(color = Color(0xFFF8FAFC))) {
                            append(line.ifEmpty { " " })
                        }
                        if (idx < lines.lastIndex) {
                            append('\n')
                        }
                    }
                }
            }

            SelectionContainer {
                Text(
                    text = numberedCode,
                    fontFamily = JetBrainsMonoFontFamily,
                    fontSize = 12.5.sp,
                    lineHeight = 19.sp,
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState())
                        .padding(12.dp)
                )
            }
        }
    }
}

@Composable
private fun InfoPill(text: String) {
    Surface(
        shape = RoundedCornerShape(50),
        color = MaterialTheme.colorScheme.primaryContainer,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
    ) {
        Text(
            text = text,
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onPrimaryContainer,
            fontWeight = FontWeight.SemiBold,
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
        )
    }
}

private val previewTitleRegex = Regex("""<title[^>]*>(.*?)</title>""", setOf(RegexOption.IGNORE_CASE, RegexOption.DOT_MATCHES_ALL))
private val previewStripBlockRegex = Regex("""<(script|style)[^>]*>.*?</\1>""", setOf(RegexOption.IGNORE_CASE, RegexOption.DOT_MATCHES_ALL))
private val previewHtmlTagRegex = Regex("""<[^>]+>""")

private fun extractNativeHtmlPreview(html: String): Pair<String, List<String>> {
    val title = previewTitleRegex.find(html)?.groupValues?.getOrNull(1)
        ?.replace(previewHtmlTagRegex, "")
        ?.trim()
        ?.takeIf { it.isNotEmpty() }
        ?: "Pratinjau Dokumen Web"
    val bodyLines = html
        .replace(previewStripBlockRegex, "\n")
        .replace(Regex("""</?(h[1-6]|p|div|li|button|br|tr)[^>]*>""", RegexOption.IGNORE_CASE), "\n")
        .replace(previewHtmlTagRegex, " ")
        .lines()
        .map { it.replace(Regex("""\s+"""), " ").trim() }
        .filter { it.isNotEmpty() }
        .distinct()
        .take(10)
    return title to bodyLines
}

@SuppressLint("SetJavaScriptEnabled")
@Composable
private fun SandboxedWebView(
    html: String,
    reloadNonce: Int,
    onConsoleLog: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    var manualReloadNonce by remember { mutableIntStateOf(0) }
    var rendererFailed by remember(html, reloadNonce, manualReloadNonce) { mutableStateOf(false) }

    if (rendererFailed) {
        val (previewTitle, previewLines) = remember(html) { extractNativeHtmlPreview(html) }
        Column(
            modifier = modifier
                .background(MaterialTheme.colorScheme.surfaceContainerLow)
                .verticalScroll(rememberScrollState())
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Surface(
                shape = RoundedCornerShape(12.dp),
                color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.45f),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.3f)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(12.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Text(
                        text = previewTitle,
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.primary
                    )
                    Text(
                        text = "Pratinjau dialihkan ke mode teks aman karena proses render WebView dihentikan sistem emulator.",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
            if (previewLines.isNotEmpty()) {
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = MaterialTheme.colorScheme.surface,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(12.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        previewLines.forEach { line ->
                            Text(
                                text = line,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                        }
                    }
                }
            }
            Button(
                onClick = {
                    manualReloadNonce++
                    rendererFailed = false
                },
                modifier = Modifier.minimumInteractiveComponentSize()
            ) {
                Text("Muat Ulang WebView")
            }
        }
        return
    }

    key(manualReloadNonce) {
        var lastLoadedSignature by remember { mutableStateOf("") }
        var isRendererGone by remember { mutableStateOf(false) }

        AndroidView(
            modifier = modifier,
            factory = { context ->
                WebView(context).apply {
                    setBackgroundColor(android.graphics.Color.WHITE)
                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                        setRendererPriorityPolicy(WebView.RENDERER_PRIORITY_IMPORTANT, false)
                        settings.safeBrowsingEnabled = false
                    }
                    settings.javaScriptEnabled = true
                    settings.domStorageEnabled = true
                    settings.databaseEnabled = false
                    settings.setGeolocationEnabled(false)
                    settings.cacheMode = WebSettings.LOAD_NO_CACHE
                    settings.allowFileAccess = false
                    settings.allowContentAccess = false
                    settings.useWideViewPort = true
                    settings.loadWithOverviewMode = true
                    webViewClient = object : WebViewClient() {
                        override fun shouldOverrideUrlLoading(
                            view: WebView?,
                            request: WebResourceRequest?
                        ): Boolean {
                            onConsoleLog("Navigasi ke ${request?.url} diblokir di mode pratinjau")
                            return true
                        }

                        override fun onRenderProcessGone(
                            view: WebView?,
                            detail: RenderProcessGoneDetail?
                        ): Boolean {
                            isRendererGone = true
                            onConsoleLog("[WARN] Renderer WebView dihentikan oleh sistem; beralih ke pratinjau aman.")
                            rendererFailed = true
                            return true
                        }
                    }
                    webChromeClient = object : WebChromeClient() {
                        override fun onConsoleMessage(consoleMessage: ConsoleMessage?): Boolean {
                            if (consoleMessage != null) {
                                onConsoleLog("[${consoleMessage.messageLevel()}] ${consoleMessage.message()}")
                            }
                            return true
                        }
                    }
                    val sig = "$reloadNonce:${html.hashCode()}"
                    lastLoadedSignature = sig
                    loadDataWithBaseURL("https://octa-808.local/", html, "text/html", "UTF-8", null)
                }
            },
            update = { webView ->
                if (!isRendererGone) {
                    val sig = "$reloadNonce:${html.hashCode()}"
                    if (sig != lastLoadedSignature) {
                        lastLoadedSignature = sig
                        webView.loadDataWithBaseURL("https://octa-808.local/", html, "text/html", "UTF-8", null)
                    }
                }
            },
            onRelease = { webView ->
                webView.webChromeClient = null
                if (!isRendererGone) {
                    webView.stopLoading()
                    webView.loadUrl("about:blank")
                }
                webView.removeAllViews()
                webView.destroy()
            }
        )
    }
}

@Composable
fun EmptyEmulatorNotice(
    title: String,
    description: String,
    onSwitchToEditor: () -> Unit
) {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .padding(24.dp),
        contentAlignment = Alignment.Center
    ) {
        Surface(
            shape = RoundedCornerShape(22.dp),
            color = MaterialTheme.colorScheme.surfaceContainerLow,
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
            modifier = Modifier.widthIn(max = 460.dp)
        ) {
            Column(
                modifier = Modifier.padding(22.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Icon(
                    imageVector = Icons.Rounded.Code,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(36.dp)
                )
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Text(
                    text = description,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                TextButton(
                    onClick = onSwitchToEditor,
                    modifier = Modifier.minimumInteractiveComponentSize()
                ) {
                    Text("Buka Editor Kode")
                }
            }
        }
    }
}
