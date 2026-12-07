package com.example.ui.emulator

import com.example.ui.components.MessageSegment
import com.example.ui.components.parseMessageSegments

data class CodeAnalysis(
    val language: String,
    val lineCount: Int,
    val charCount: Int,
    val imports: List<String>,
    val definitions: List<String>,
    val isWebRunnable: Boolean,
    val isJsRunnable: Boolean
)

sealed interface AndroidUiNode {
    data class Heading(val text: String) : AndroidUiNode
    data class BodyText(val text: String) : AndroidUiNode
    data class InputField(val label: String) : AndroidUiNode
    data class ActionButton(val label: String, val outlined: Boolean = false) : AndroidUiNode
    data class ToggleSwitch(val label: String, val initialChecked: Boolean = false) : AndroidUiNode
    data class InfoCard(val title: String, val subtitle: String = "") : AndroidUiNode
}

data class AndroidUiPreviewSpec(
    val screenTitle: String,
    val elements: List<AndroidUiNode>,
    val navItems: List<String>,
    val hasFab: Boolean,
    val detectedComponents: List<String>,
    val primaryCode: String
)

fun extractEmulatorCodeBlocks(rawText: String): List<MessageSegment.CodeBlock> {
    if (rawText.isBlank()) return emptyList()
    val fenced = parseMessageSegments(rawText).filterIsInstance<MessageSegment.CodeBlock>()
    if (fenced.isNotEmpty()) return fenced

    val trimmed = rawText.trim()
    val guessedLang = when {
        trimmed.contains("<html", ignoreCase = true) ||
            trimmed.contains("<!doctype", ignoreCase = true) ||
            trimmed.contains("<body", ignoreCase = true) -> "html"
        trimmed.contains("@Composable") ||
            trimmed.contains("fun ") ||
            trimmed.contains("Scaffold(") -> "kotlin"
        trimmed.contains("console.log") ||
            trimmed.contains("function ") -> "javascript"
        trimmed.contains("def ") ||
            trimmed.contains("print(") -> "python"
        trimmed.contains("SELECT ", ignoreCase = true) &&
            trimmed.contains("FROM ", ignoreCase = true) -> "sql"
        else -> "code"
    }
    return listOf(MessageSegment.CodeBlock(language = guessedLang, code = trimmed))
}

fun buildRunnableWebHtml(rawText: String): String? {
    val blocks = extractEmulatorCodeBlocks(rawText)
    if (blocks.isEmpty()) return null

    val htmlBlocks = blocks.filter {
        it.language.lowercase() in setOf("html", "htm", "svg")
    }
    val cssBlocks = blocks.filter { it.language.lowercase() == "css" }
    val jsBlocks = blocks.filter {
        it.language.lowercase() in setOf("js", "javascript")
    }

    val combinedCss = cssBlocks.joinToString("\n\n") { it.code }
    val combinedJs = jsBlocks.joinToString("\n\n") { it.code }

    if (htmlBlocks.isNotEmpty()) {
        var html = htmlBlocks.joinToString("\n\n") { it.code }

        if (!html.contains("<html", ignoreCase = true)) {
            html = """
                <!DOCTYPE html>
                <html lang="id">
                <head>
                  <meta charset="UTF-8" />
                  <meta name="viewport" content="width=device-width, initial-scale=1.0" />
                  <style>
                    body { font-family: system-ui, -apple-system, sans-serif; margin: 0; padding: 16px; background: #ffffff; color: #0a1a3a; }
                    $combinedCss
                  </style>
                </head>
                <body>
                  $html
                  ${if (combinedJs.isNotBlank()) "<script>\ntry {\n$combinedJs\n} catch(e) { console.error(e.toString()); }\n</script>" else ""}
                </body>
                </html>
            """.trimIndent()
            return html
        }

        if (combinedCss.isNotBlank()) {
            val styleTag = "<style>\n$combinedCss\n</style>"
            html = if (html.contains("</head>", ignoreCase = true)) {
                html.replace("</head>", "$styleTag\n</head>", ignoreCase = true)
            } else {
                "$styleTag\n$html"
            }
        }
        if (combinedJs.isNotBlank()) {
            val scriptTag = "<script>\ntry {\n$combinedJs\n} catch(e) { console.error(e.toString()); }\n</script>"
            html = if (html.contains("</body>", ignoreCase = true)) {
                html.replace("</body>", "$scriptTag\n</body>", ignoreCase = true)
            } else {
                "$html\n$scriptTag"
            }
        }
        return html
    }

    if (combinedCss.isNotBlank() || combinedJs.isNotBlank()) {
        return """
            <!DOCTYPE html>
            <html lang="id">
            <head>
              <meta charset="UTF-8" />
              <meta name="viewport" content="width=device-width, initial-scale=1.0" />
              <style>
                body { font-family: system-ui, -apple-system, sans-serif; padding: 16px; background: #ffffff; color: #0a1a3a; }
                $combinedCss
              </style>
            </head>
            <body>
              <div id="app"></div>
              <div id="root"></div>
              ${if (combinedJs.isNotBlank()) "<script>\ntry {\n$combinedJs\n} catch(e) { console.error(e.toString()); }\n</script>" else ""}
            </body>
            </html>
        """.trimIndent()
    }

    return null
}

fun buildCodeExecutionHtml(block: MessageSegment.CodeBlock): String? {
    val lang = block.language.lowercase()
    return when {
        lang in setOf("html", "htm", "svg") -> buildRunnableWebHtml(block.code)
        lang in setOf("js", "javascript") -> """
            <!DOCTYPE html>
            <html lang="id">
            <head>
              <meta charset="UTF-8" />
              <meta name="viewport" content="width=device-width, initial-scale=1.0" />
              <style>
                body { font-family: monospace; background: #0a1936; color: #e2e8f0; padding: 14px; margin: 0; font-size: 13px; line-height: 1.5; }
                .log { border-bottom: 1px solid #1e3a8a; padding: 4px 0; }
                .err { color: #fca5a5; }
              </style>
            </head>
            <body>
              <div id="console-out"></div>
              <script>
                (function() {
                  const out = document.getElementById('console-out');
                  const origLog = console.log;
                  const origErr = console.error;
                  function appendLine(text, isErr) {
                    const div = document.createElement('div');
                    div.className = isErr ? 'log err' : 'log';
                    div.textContent = text;
                    out.appendChild(div);
                  }
                  console.log = function() {
                    const msg = Array.from(arguments).map(a => typeof a === 'object' ? JSON.stringify(a) : String(a)).join(' ');
                    appendLine('> ' + msg, false);
                    origLog.apply(console, arguments);
                  };
                  console.error = function() {
                    const msg = Array.from(arguments).map(a => typeof a === 'object' ? JSON.stringify(a) : String(a)).join(' ');
                    appendLine('ERR: ' + msg, true);
                    origErr.apply(console, arguments);
                  };
                  try {
                    const result = (function() {
                      ${block.code}
                    })();
                    if (result !== undefined) {
                      console.log('Return:', result);
                    } else if (out.childElementCount === 0) {
                      appendLine('Eksekusi selesai tanpa output konsol.', false);
                    }
                  } catch (e) {
                    console.error(e && e.message ? e.message : String(e));
                  }
                })();
              </script>
            </body>
            </html>
        """.trimIndent()
        else -> null
    }
}

fun analyzeCodeStructure(block: MessageSegment.CodeBlock): CodeAnalysis {
    val lines = block.code.lines()
    val imports = lines.filter { line ->
        val t = line.trim()
        t.startsWith("import ") || t.startsWith("from ") || t.startsWith("using ") || t.startsWith("#include")
    }.take(12)

    val defRegex = Regex("""^\s*(?:@Composable\s+)?(?:suspend\s+)?(?:private\s+|public\s+|export\s+|async\s+)?(fun|class|data class|interface|object|def|function|const|CREATE TABLE)\s+([A-Za-z0-9_]+)""")
    val definitions = lines.mapNotNull { line ->
        defRegex.find(line)?.let { "${it.groupValues[1]} ${it.groupValues[2]}" }
    }.distinct().take(18)

    val lang = block.language.lowercase()
    val isWeb = lang in setOf("html", "htm", "svg")
    val isJs = lang in setOf("js", "javascript")

    return CodeAnalysis(
        language = block.language.uppercase(),
        lineCount = lines.size,
        charCount = block.code.length,
        imports = imports,
        definitions = definitions,
        isWebRunnable = isWeb,
        isJsRunnable = isJs
    )
}

fun parseAndroidUiSpec(rawText: String): AndroidUiPreviewSpec {
    val blocks = extractEmulatorCodeBlocks(rawText)
    val kotlinOrXml = blocks.filter {
        it.language.lowercase() in setOf("kotlin", "kt", "kts", "xml", "compose", "java", "code")
    }
    val combinedCode = (if (kotlinOrXml.isNotEmpty()) kotlinOrXml else blocks)
        .joinToString("\n\n") { it.code }

    val componentRegex = Regex("""@Composable\s+(?:private\s+)?fun\s+([A-Za-z0-9_]+)|class\s+([A-Za-z0-9_]+)""")
    val detectedComponents = componentRegex.findAll(combinedCode)
        .mapNotNull { match ->
            match.groupValues[1].ifBlank { match.groupValues[2] }.takeIf { it.isNotBlank() }
        }
        .distinct()
        .take(12)
        .toList()

    val hasFab = combinedCode.contains("FloatingActionButton", ignoreCase = false)

    // Extract TopAppBar / Screen title
    val topBarRegex = Regex("""TopAppBar\s*\([^)]*Text\s*\(\s*(?:text\s*=\s*)?"([^"]+)"\s*\)""", setOf(RegexOption.DOT_MATCHES_ALL))
    val androidLabelRegex = Regex("""android:label\s*=\s*"([^"]+)"""")
    val titleMatch = topBarRegex.find(combinedCode)?.groupValues?.getOrNull(1)
        ?: androidLabelRegex.find(combinedCode)?.groupValues?.getOrNull(1)
        ?: detectedComponents.firstOrNull { it.endsWith("Screen") }
        ?: "Pratinjau Layar Android"

    // Extract NavigationBarItem labels
    val navRegex = Regex("""NavigationBarItem\s*\([^)]*label\s*=\s*\{[^}]*Text\s*\(\s*(?:text\s*=\s*)?"([^"]+)"""", setOf(RegexOption.DOT_MATCHES_ALL))
    val navItems = navRegex.findAll(combinedCode)
        .map { it.groupValues[1] }
        .distinct()
        .take(5)
        .toList()

    // Walk lines/matches to assemble interactive Android UI nodes in readable order
    val nodes = mutableListOf<AndroidUiNode>()
    val seenLabels = mutableSetOf<String>()

    val buttonRegex = Regex("""(OutlinedButton|ElevatedButton|FilledTonalButton|TextButton|Button)\s*\([^)]*\)\s*\{[^}]*Text\s*\(\s*(?:text\s*=\s*)?"([^"]+)"""", setOf(RegexOption.DOT_MATCHES_ALL))
    val fieldRegex = Regex("""(OutlinedTextField|TextField|EditText)[\s\S]{0,240}?(?:label|placeholder|android:hint)\s*[=:]\s*(?:\{\s*Text\s*\(\s*(?:text\s*=\s*)?)?"([^"]+)"""")
    val switchRegex = Regex("""(Switch|Checkbox)\s*\([\s\S]{0,160}?checked\s*=\s*(true|false)""")
    val cardRegex = Regex("""(?:Card|ElevatedCard|OutlinedCard)\s*\([\s\S]{0,300}?Text\s*\(\s*(?:text\s*=\s*)?"([^"]+)"""")
    val textRegex = Regex("""Text\s*\(\s*(?:text\s*=\s*)?"([^"$\n]{2,80})"""")
    val xmlTextRegex = Regex("""android:text\s*=\s*"([^"@\n]{2,80})"""")

    val indexedNodes = mutableListOf<Pair<Int, AndroidUiNode>>()

    fieldRegex.findAll(combinedCode).forEach { m ->
        val label = m.groupValues[2].trim()
        if (label.isNotBlank() && seenLabels.add("field:$label")) {
            indexedNodes.add(m.range.first to AndroidUiNode.InputField(label))
        }
    }

    buttonRegex.findAll(combinedCode).forEach { m ->
        val kind = m.groupValues[1]
        val label = m.groupValues[2].trim()
        if (label.isNotBlank() && seenLabels.add("btn:$label")) {
            indexedNodes.add(
                m.range.first to AndroidUiNode.ActionButton(
                    label = label,
                    outlined = kind == "OutlinedButton" || kind == "TextButton"
                )
            )
        }
    }

    switchRegex.findAll(combinedCode).forEachIndexed { idx, m ->
        val checked = m.groupValues[2] == "true"
        indexedNodes.add(
            m.range.first to AndroidUiNode.ToggleSwitch(
                label = "Opsi Pengaturan ${idx + 1}",
                initialChecked = checked
            )
        )
    }

    cardRegex.findAll(combinedCode).forEach { m ->
        val title = m.groupValues[1].trim()
        if (title.isNotBlank() && title != titleMatch && seenLabels.add("card:$title")) {
            indexedNodes.add(m.range.first to AndroidUiNode.InfoCard(title = title))
        }
    }

    textRegex.findAll(combinedCode).forEach { m ->
        val txt = m.groupValues[1].trim()
        val alreadyUsed = txt == titleMatch ||
            seenLabels.contains("btn:$txt") ||
            seenLabels.contains("field:$txt") ||
            seenLabels.contains("card:$txt") ||
            navItems.contains(txt)
        if (!alreadyUsed && txt.isNotBlank() && seenLabels.add("txt:$txt")) {
            val isHeading = nodes.isEmpty() && indexedNodes.none { it.second is AndroidUiNode.Heading } && txt.length <= 42
            val node = if (isHeading) AndroidUiNode.Heading(txt) else AndroidUiNode.BodyText(txt)
            indexedNodes.add(m.range.first to node)
        }
    }

    xmlTextRegex.findAll(combinedCode).forEach { m ->
        val txt = m.groupValues[1].trim()
        if (txt.isNotBlank() && seenLabels.add("xml:$txt")) {
            indexedNodes.add(m.range.first to AndroidUiNode.BodyText(txt))
        }
    }

    indexedNodes.sortBy { it.first }
    nodes.addAll(indexedNodes.map { it.second }.take(16))

    return AndroidUiPreviewSpec(
        screenTitle = titleMatch,
        elements = nodes,
        navItems = navItems,
        hasFab = hasFab,
        detectedComponents = detectedComponents,
        primaryCode = combinedCode
    )
}
