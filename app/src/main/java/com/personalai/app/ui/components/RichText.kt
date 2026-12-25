package com.personalai.app.ui.components

import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.personalai.app.ui.i18n.t

/**
 * Lightweight rich-text renderer for model output — no dependencies.
 * Handles fenced code blocks (monospace card + copy), pipe tables
 * (monospace card), bullet lists, headings, **bold** and `inline code`.
 * Wrapped in a SelectionContainer so any reply can be selected/copied.
 */
@Composable
fun RichMessageText(
    text: String,
    modifier: Modifier = Modifier,
    color: androidx.compose.ui.graphics.Color = MaterialTheme.colorScheme.onSurface,
) {
    val segments = remember(text) { parseSegments(text) }
    SelectionContainer {
        Column(modifier, verticalArrangement = Arrangement.spacedBy(6.dp)) {
            segments.forEach { segment ->
                when (segment) {
                    is Segment.Code -> CodeBlock(segment.content)
                    is Segment.Table -> CodeBlock(segment.content)
                    is Segment.Prose -> ProseBlock(segment.content, color)
                }
            }
        }
    }
}

private sealed class Segment {
    data class Code(val content: String) : Segment()
    data class Table(val content: String) : Segment()
    data class Prose(val content: String) : Segment()
}

private val FENCE = Regex("```[a-zA-Z0-9_-]*\\n?([\\s\\S]*?)```")

private fun parseSegments(text: String): List<Segment> {
    val out = mutableListOf<Segment>()
    var i = 0
    for (match in FENCE.findAll(text)) {
        if (match.range.first > i) out += tableAware(text.substring(i, match.range.first))
        out += Segment.Code(match.groupValues[1].trimEnd())
        i = match.range.last + 1
    }
    if (i < text.length) out += tableAware(text.substring(i))
    return out
}

/** Splits prose from pipe-table line runs inside a non-fenced region. */
private fun tableAware(region: String): List<Segment> {
    val lines = region.lines()
    val out = mutableListOf<Segment>()
    val prose = mutableListOf<String>()
    val table = mutableListOf<String>()
    fun flushProse() {
        if (prose.isNotEmpty()) {
            out += Segment.Prose(prose.joinToString("\n"))
            prose.clear()
        }
    }
    fun flushTable() {
        if (table.size >= 2) {
            out += Segment.Table(table.joinToString("\n"))
        } else {
            prose.addAll(table)
        }
        table.clear()
    }
    for (line in lines) {
        val pipeCount = line.count { it == '|' }
        if (pipeCount >= 2) table += line else { flushTable(); prose += line }
    }
    flushTable()
    flushProse()
    return out
}

/** Inline markdown: **bold** and `code`, headings, bullet lines. */
private fun annotate(line: String): AnnotatedString = buildAnnotatedString {
    var i = 0
    while (i < line.length) {
        when {
            line.startsWith("**", i) -> {
                val end = line.indexOf("**", i + 2)
                if (end > i) {
                    pushStyle(SpanStyle(fontWeight = FontWeight.Bold))
                    append(line.substring(i + 2, end))
                    pop()
                    i = end + 2
                } else { append(line[i]); i++ }
            }
            line[i] == '`' -> {
                val end = line.indexOf('`', i + 1)
                if (end > i) {
                    pushStyle(SpanStyle(fontFamily = FontFamily.Monospace))
                    append(line.substring(i + 1, end))
                    pop()
                    i = end + 1
                } else { append(line[i]); i++ }
            }
            else -> { append(line[i]); i++ }
        }
    }
}

@Composable
private fun ProseBlock(content: String, baseColor: androidx.compose.ui.graphics.Color) {
    val bulletRegex = Regex("^\\s*[-*•]\\s+(.*)$")
    val numberedRegex = Regex("^\\s*\\d+[.)]\\s+(.*)$")
    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
        content.lines().forEach { raw ->
            val line = raw.trimEnd()
            when {
                line.isBlank() -> Spacer(Modifier.heightIn(min = 4.dp))
                line.startsWith("#") -> Text(
                    annotate(line.trimStart('#').trim()),
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    color = baseColor,
                )
                bulletRegex.matches(line) -> Row {
                    Text("•  ", color = baseColor, style = MaterialTheme.typography.bodyMedium)
                    Text(
                        annotate(bulletRegex.find(line)!!.groupValues[1]),
                        style = MaterialTheme.typography.bodyMedium,
                        color = baseColor,
                    )
                }
                numberedRegex.matches(line) -> Row {
                    val m = numberedRegex.find(line)!!
                    Text(
                        m.groupValues[0].trim().substringBefore(' ') + "  ",
                        color = baseColor,
                        style = MaterialTheme.typography.bodyMedium,
                    )
                    Text(annotate(m.groupValues[1]), style = MaterialTheme.typography.bodyMedium, color = baseColor)
                }
                else -> Text(
                    annotate(line),
                    style = MaterialTheme.typography.bodyMedium,
                    color = baseColor,
                )
            }
        }
    }
}

@Composable
private fun CodeBlock(content: String) {
    val clipboard = LocalClipboardManager.current
    Surface(
        shape = RoundedCornerShape(10.dp),
        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f),
        border = androidx.compose.foundation.BorderStroke(
            1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.2f),
        ),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(Modifier.padding(10.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    text = t("richtext.code"),
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.weight(1f),
                )
                Icon(
                    Icons.Rounded.ContentCopy,
                    contentDescription = t("richtext.copyCode"),
                    modifier = Modifier
                        .size(16.dp)
                        .clickable { clipboard.setText(AnnotatedString(content)) },
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            Spacer(Modifier.heightIn(min = 4.dp))
            Text(
                text = content,
                fontFamily = FontFamily.Monospace,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurface,
                modifier = Modifier.horizontalScroll(rememberScrollState()),
                softWrap = false,
                overflow = TextOverflow.Visible,
            )
        }
    }
}
