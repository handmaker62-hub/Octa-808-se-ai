package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Code
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ui.theme.JetBrainsMonoFontFamily

sealed interface MessageSegment {
    data class TextBlock(val text: String) : MessageSegment
    data class CodeBlock(val language: String, val code: String) : MessageSegment
}

fun parseMessageSegments(rawText: String): List<MessageSegment> {
    if (rawText.isEmpty()) return emptyList()

    val segments = mutableListOf<MessageSegment>()
    val lines = rawText.lines()
    val textBuffer = StringBuilder()
    val codeBuffer = StringBuilder()
    var inCodeBlock = false
    var currentLanguage = ""

    for (line in lines) {
        val trimmed = line.trimStart()
        if (!inCodeBlock && trimmed.startsWith("```")) {
            if (textBuffer.isNotEmpty()) {
                val flushed = textBuffer.toString().trim()
                if (flushed.isNotEmpty()) {
                    segments.add(MessageSegment.TextBlock(flushed))
                }
                textBuffer.clear()
            }
            inCodeBlock = true
            currentLanguage = trimmed.removePrefix("```").trim()
        } else if (inCodeBlock && trimmed.startsWith("```")) {
            segments.add(
                MessageSegment.CodeBlock(
                    language = currentLanguage.ifBlank { "CODE" },
                    code = codeBuffer.toString().trimEnd('\n')
                )
            )
            codeBuffer.clear()
            currentLanguage = ""
            inCodeBlock = false
        } else if (inCodeBlock) {
            if (codeBuffer.isNotEmpty()) codeBuffer.append('\n')
            codeBuffer.append(line)
        } else {
            if (textBuffer.isNotEmpty()) textBuffer.append('\n')
            textBuffer.append(line)
        }
    }

    if (inCodeBlock) {
        // Gracefully render streaming/unclosed fenced code block
        segments.add(
            MessageSegment.CodeBlock(
                language = currentLanguage.ifBlank { "CODE" },
                code = codeBuffer.toString().trimEnd('\n')
            )
        )
    } else if (textBuffer.isNotEmpty()) {
        val flushed = textBuffer.toString().trim()
        if (flushed.isNotEmpty()) {
            segments.add(MessageSegment.TextBlock(flushed))
        }
    }

    return segments
}

@Composable
fun OctaMessageContent(
    text: String,
    textColor: Color,
    onCopyCode: (String) -> Unit,
    modifier: Modifier = Modifier,
    isSelectable: Boolean = true
) {
    val segments = remember(text) { parseMessageSegments(text) }

    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        segments.forEachIndexed { index, segment ->
            when (segment) {
                is MessageSegment.TextBlock -> {
                    val formatted = remember(segment.text, textColor) {
                        formatInlineMarkdown(segment.text)
                    }
                    if (isSelectable) {
                        SelectionContainer {
                            Text(
                                text = formatted,
                                style = MaterialTheme.typography.bodyLarge,
                                color = textColor
                            )
                        }
                    } else {
                        Text(
                            text = formatted,
                            style = MaterialTheme.typography.bodyLarge,
                            color = textColor
                        )
                    }
                }
                is MessageSegment.CodeBlock -> {
                    CodeBlockCard(
                        language = segment.language,
                        code = segment.code,
                        isSelectable = isSelectable,
                        onCopy = { onCopyCode(segment.code) },
                        modifier = Modifier.testTag("code_block_$index")
                    )
                }
            }
        }
    }
}

@Composable
private fun CodeBlockCard(
    language: String,
    code: String,
    isSelectable: Boolean,
    onCopy: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        shape = RoundedCornerShape(14.dp),
        color = Color(0xFF0A1936),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.35f)),
        modifier = modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(Color(0xFF102652))
                    .padding(start = 12.dp, end = 4.dp, top = 2.dp, bottom = 2.dp),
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
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(16.dp)
                    )
                    Text(
                        text = language.uppercase(),
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.primary
                    )
                }

                IconButton(
                    onClick = onCopy,
                    modifier = Modifier.minimumInteractiveComponentSize()
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.ContentCopy,
                            contentDescription = "Salin kode $language",
                            tint = Color(0xFFCBD5E1),
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.width(2.dp))
                    }
                }
            }

            if (isSelectable) {
                SelectionContainer {
                    Text(
                        text = code.ifEmpty { "..." },
                        fontFamily = JetBrainsMonoFontFamily,
                        fontSize = 13.sp,
                        lineHeight = 19.sp,
                        color = Color(0xFFE2E8F0),
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState())
                            .padding(14.dp)
                    )
                }
            } else {
                Text(
                    text = code.ifEmpty { "..." },
                    fontFamily = JetBrainsMonoFontFamily,
                    fontSize = 13.sp,
                    lineHeight = 19.sp,
                    color = Color(0xFFE2E8F0),
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState())
                        .padding(14.dp)
                )
            }
        }
    }
}

private fun formatInlineMarkdown(input: String): AnnotatedString = buildAnnotatedString {
    val lines = input.lines()
    lines.forEachIndexed { lineIdx, rawLine ->
        val cleanLine = when {
            rawLine.startsWith("### ") -> rawLine.removePrefix("### ")
            rawLine.startsWith("## ") -> rawLine.removePrefix("## ")
            rawLine.startsWith("# ") -> rawLine.removePrefix("# ")
            else -> rawLine
        }
        val isHeading = rawLine.startsWith("#") && rawLine.contains(" ")

        if (isHeading) {
            pushStyle(SpanStyle(fontWeight = FontWeight.Bold))
        }

        var cursor = 0
        while (cursor < cleanLine.length) {
            val boldStart = cleanLine.indexOf("**", cursor)
            val codeStart = cleanLine.indexOf('`', cursor)

            val nextToken = listOfNotNull(
                boldStart.takeIf { it >= 0 }?.let { it to "**" },
                codeStart.takeIf { it >= 0 }?.let { it to "`" }
            ).minByOrNull { it.first }

            if (nextToken == null) {
                append(cleanLine.substring(cursor))
                break
            }

            val (pos, marker) = nextToken
            if (pos > cursor) {
                append(cleanLine.substring(cursor, pos))
            }

            val closePos = cleanLine.indexOf(marker, pos + marker.length)
            if (closePos < 0) {
                append(cleanLine.substring(pos))
                break
            }

            val inner = cleanLine.substring(pos + marker.length, closePos)
            if (marker == "**") {
                pushStyle(SpanStyle(fontWeight = FontWeight.Bold))
                append(inner)
                pop()
            } else {
                pushStyle(
                    SpanStyle(
                        fontFamily = JetBrainsMonoFontFamily,
                        fontWeight = FontWeight.Medium,
                        background = Color(0x3364748B)
                    )
                )
                append(" $inner ")
                pop()
            }
            cursor = closePos + marker.length
        }

        if (isHeading) {
            pop()
        }
        if (lineIdx < lines.lastIndex) {
            append('\n')
        }
    }
}
