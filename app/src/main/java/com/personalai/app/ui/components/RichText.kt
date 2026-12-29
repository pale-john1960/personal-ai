package com.personalai.app.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.LinkAnnotation
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextLinkStyles
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.personalai.app.R
import com.personalai.app.domain.ResolvedDirection
import com.personalai.app.domain.TextDirectionDetector
import com.personalai.app.ui.LocalUseVazirmatn
import com.personalai.app.ui.theme.Vazirmatn

/**
 * Dependency-free Markdown renderer for chat bubbles.
 *
 * Supported: headings, **bold**, *italic*, ***both***, ~~strike~~, `code`,
 * [links](url), > quotes, bullet / numbered / task lists, --- dividers,
 * fenced code blocks with a copy button, $math$, and real pipe tables.
 *
 * Design rules:
 * - Tables become a proper grid (header + hairlines + padding) inside a
 *   horizontally scrollable card, so wide tables never squeeze the bubble.
 * - Every block detects its own text direction, so a Persian table in an
 *   English thread still aligns and wraps correctly.
 * - Wide code lines scroll horizontally instead of wrapping.
 */
@Composable
fun RichMessageText(text: String, modifier: Modifier = Modifier) {
    val blocks = remember(text) { parseBlocks(text) }
    Column(modifier = modifier, verticalArrangement = Arrangement.spacedBy(6.dp)) {
        blocks.forEach { block -> RenderBlock(block) }
    }
}

private sealed class Block {
    data class Paragraph(val spans: List<Span>) : Block()
    data class Heading(val level: Int, val spans: List<Span>) : Block()
    data class Code(val language: String?, val code: String) : Block()
    data class Quote(val spans: List<Span>) : Block()
    data object Divider : Block()
    data class Table(val header: List<List<Span>>, val rows: List<List<List<Span>>>) : Block()
    data class ListBlock(val items: List<ListItem>, val ordered: Boolean) : Block()
}

private data class ListItem(val spans: List<Span>, val level: Int, val checked: Boolean? = null)

private data class Span(
    val text: String,
    val bold: Boolean = false,
    val italic: Boolean = false,
    val strike: Boolean = false,
    val code: Boolean = false,
    val link: String? = null,
    val math: Boolean = false,
)

private fun parseBlocks(text: String): List<Block> {
    val lines = text.replace("\r\n", "\n").split('\n')
    val blocks = mutableListOf<Block>()
    var i = 0
    while (i < lines.size) {
        val line = lines[i]
        val trimmed = line.trim()

        // Fenced code ------------------------------------------------------
        if (trimmed.startsWith("```")) {
            val language = trimmed.removePrefix("```").trim().takeIf { it.isNotBlank() }
            val body = mutableListOf<String>()
            i++
            while (i < lines.size && !lines[i].trim().startsWith("```")) {
                body += lines[i]
                i++
            }
            i++ // closing fence
            blocks += Block.Code(language, body.joinToString("\n"))
            continue
        }

        // Horizontal rule --------------------------------------------------
        if (trimmed.matches(Regex("^(-{3,}|\\*{3,}|_{3,})$"))) {
            blocks += Block.Divider
            i++
            continue
        }

        // Heading ----------------------------------------------------------
        val heading = Regex("^(#{1,6})\\s+(.*)$").find(trimmed)
        if (heading != null) {
            val level = heading.groupValues[1].length
            blocks += Block.Heading(level, parseInline(heading.groupValues[2]))
            i++
            continue
        }

        // Pipe table -------------------------------------------------------
        if (MarkdownLike.isTableRow(trimmed) && i + 1 < lines.size &&
            MarkdownLike.isTableDivider(lines[i + 1].trim())
        ) {
            val header = tableRow(trimmed)
            val rows = mutableListOf<List<List<Span>>>()
            i += 2
            while (i < lines.size && MarkdownLike.isTableRow(lines[i].trim())) {
                rows += tableRow(lines[i].trim())
                i++
            }
            if (header.isNotEmpty()) blocks += Block.Table(header, rows)
            continue
        }

        // Blockquote -------------------------------------------------------
        if (trimmed.startsWith(">")) {
            val inner = mutableListOf<String>()
            while (i < lines.size && lines[i].trim().startsWith(">")) {
                inner += lines[i].trim().removePrefix(">").removePrefix(" ")
                i++
            }
            blocks += Block.Quote(parseInline(inner.joinToString("\n")))
            continue
        }

        // Lists ------------------------------------------------------------
        if (trimmed.matches(Regex("^([-*+]|\\d+\\.)\\s+.*")) ||
            trimmed.matches(Regex("^\\s*[-*+]\\s+\\[[ xX]\\]\\s+.*"))
        ) {
            val items = mutableListOf<ListItem>()
            val ordered = trimmed.matches(Regex("^\\d+\\.\\s+.*"))
            while (i < lines.size) {
                val raw = lines[i]
                val match = Regex("^(\\s*)([-*+]|\\d+\\.)\\s+(.*)$").find(raw) ?: break
                val indent = match.groupValues[1].length
                val level = (indent / 2).coerceAtMost(3)
                var body = match.groupValues[3]
                var checked: Boolean? = null
                val task = Regex("^\\[([ xX])]\\s+(.*)$").find(body)
                if (task != null) {
                    checked = task.groupValues[1].equals("x", ignoreCase = true)
                    body = task.groupValues[2]
                }
                items += ListItem(parseInline(body), level, checked)
                i++
            }
            blocks += Block.ListBlock(items, ordered)
            continue
        }

        // Blank line -------------------------------------------------------
        if (trimmed.isEmpty()) {
            i++
            continue
        }

        // Paragraph --------------------------------------------------------
        val body = mutableListOf<String>()
        while (i < lines.size) {
            val t = lines[i].trim()
            if (t.isEmpty() || t.startsWith("```") || t.startsWith("#") || t.startsWith(">") ||
                t.matches(Regex("^(-{3,}|\\*{3,}|_{3,})$")) ||
                MarkdownLike.isTableRow(t) ||
                t.matches(Regex("^([-*+]|\\d+\\.)\\s+.*"))
            ) {
                break
            }
            body += lines[i]
            i++
        }
        if (body.isNotEmpty()) blocks += Block.Paragraph(parseInline(body.joinToString("\n")))
    }
    return blocks
}

private object MarkdownLike {
    fun isTableRow(line: String): Boolean = line.count { it == '|' } >= 2

    fun isTableDivider(line: String): Boolean =
        line.matches(Regex("^\\|?\\s*:?-{2,}:?\\s*(\\|\\s*:?-{2,}:?\\s*)+\\|?"))
}

private fun tableRow(line: String): List<List<Span>> {
    var body = line.trim()
    if (body.startsWith("|")) body = body.substring(1)
    if (body.endsWith("|")) body = body.dropLast(1)
    return body.split("|").map { parseInline(it.trim()) }
}

/** Inline parser: emphasis, code, links, math. Returns styled spans. */
private fun parseInline(text: String): List<Span> {
    val spans = mutableListOf<Span>()
    var i = 0
    val bold = Regex("\\*\\*(.+?)\\*\\*")
    val italic = Regex("(?<![*\\w])\\*([^*]+)\\*(?![\\w*])")
    val strike = Regex("~~(.+?)~~")
    val code = Regex("`([^`]+)`")
    val link = Regex("\\[([^]]+)]\\(([^)]+)\\)")
    val math = Regex("\\$([^$]+)\\$")

    fun pushPlain(s: String) {
        if (s.isNotEmpty()) spans += Span(s)
    }

    while (i < text.length) {
        val rest = text.substring(i)
        val next = listOf(bold, italic, strike, code, link, math)
            .map { it.find(rest)?.let { f -> f to f.range.first } }
            .filterNotNull()
            .minByOrNull { it.second }

        if (next == null) {
            pushPlain(rest)
            break
        }
        val (match, offset) = next
        pushPlain(rest.substring(0, offset))
        val value = match.groupValues[1]
        when (match) {
            code -> spans += Span(value, code = true)
            link -> spans += Span(value, link = match.groupValues[2])
            math -> spans += Span(value, math = true)
            strike -> spans += Span(value, strike = true)
            bold -> spans += Span(value, bold = true)
            italic -> spans += Span(value, italic = true)
            else -> spans += Span(value)
        }
        i += offset + match.value.length
    }
    return spans
}

@Composable
private fun RenderBlock(block: Block) {
    when (block) {
        is Block.Paragraph -> StyledText(block.spans, MaterialTheme.typography.bodyMedium)
        is Block.Heading -> {
            val style = when (block.level) {
                1 -> MaterialTheme.typography.titleLarge
                2 -> MaterialTheme.typography.titleMedium
                else -> MaterialTheme.typography.titleSmall
            }
            StyledText(block.spans, style.copy(fontWeight = FontWeight.SemiBold))
        }
        is Block.Code -> CodeBlock(block.language, block.code)
        is Block.Quote -> {
            Row(Modifier.fillMaxWidth()) {
                Box(
                    Modifier
                        .width(3.dp)
                        .heightIn(min = 20.dp)
                        .background(MaterialTheme.colorScheme.primary.copy(alpha = 0.6f)),
                )
                Spacer(Modifier.width(10.dp))
                StyledText(
                    block.spans,
                    MaterialTheme.typography.bodyMedium.copy(
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        fontStyle = FontStyle.Italic,
                    ),
                    modifier = Modifier.weight(1f),
                )
            }
        }
        is Block.Divider -> HorizontalDivider(
            Modifier.padding(vertical = 4.dp),
            color = MaterialTheme.colorScheme.outline.copy(alpha = 0.35f),
        )
        is Block.Table -> TableBlock(block)
        is Block.ListBlock -> {
            Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
                block.items.forEachIndexed { index, item ->
                    Row(Modifier.fillMaxWidth()) {
                        Spacer(Modifier.width((item.level * 14).dp))
                        val bullet = when {
                            item.checked == true -> "☑"
                            item.checked == false -> "☐"
                            block.ordered -> "${index + 1}."
                            else -> "•"
                        }
                        Text(
                            bullet,
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.widthIn(min = 18.dp),
                        )
                        StyledText(item.spans, MaterialTheme.typography.bodyMedium, Modifier.weight(1f))
                    }
                }
            }
        }
    }
}

@Composable
private fun StyledText(
    spans: List<Span>,
    style: TextStyle,
    modifier: Modifier = Modifier,
    forceBold: Boolean = false,
) {
    val direction = TextDirectionDetector.detect(spans.joinToString("") { it.text })
    val isRtl = direction == ResolvedDirection.RTL
    val useVazir = LocalUseVazirmatn.current && isRtl
    val linkColor = MaterialTheme.colorScheme.primary

    val annotated = buildAnnotatedString {
        spans.forEach { span ->
            val spanStyle = SpanStyle(
                fontWeight = when {
                    span.bold || forceBold -> FontWeight.Bold
                    else -> null
                },
                fontStyle = if (span.italic) FontStyle.Italic else null,
                fontFamily = when {
                    span.code -> FontFamily.Monospace
                    useVazir -> Vazirmatn
                    else -> null
                },
                background = if (span.code) MaterialTheme.colorScheme.surfaceVariant else Color.Unspecified,
                textDecoration = if (span.strike) TextDecoration.LineThrough else null,
                color = if (span.link != null) linkColor else Color.Unspecified,
            )
            if (span.link != null) {
                val start = length
                pushStyle(spanStyle)
                append(span.text)
                pop()
                addLink(
                    LinkAnnotation.Url(
                        span.link,
                        TextLinkStyles(SpanStyle(color = linkColor)),
                    ),
                    start,
                    length,
                )
            } else {
                pushStyle(spanStyle)
                append(span.text)
                pop()
            }
        }
    }

    val resolvedStyle = style.copy(
        fontFamily = if (useVazir) Vazirmatn else style.fontFamily,
        textAlign = if (isRtl) TextAlign.Start else style.textAlign,
    )

    // LinkAnnotation makes links tappable through the standard Text
    // interaction (no deprecated ClickableText), and LocalUriHandler opens them.
    Text(text = annotated, style = resolvedStyle, modifier = modifier)
}

@Composable
private fun CodeBlock(language: String?, code: String) {
    val clipboard = LocalClipboardManager.current
    Surface(
        shape = RoundedCornerShape(10.dp),
        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.2f)),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(Modifier.padding(10.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    text = language ?: "code",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.weight(1f),
                )
                Icon(
                    Icons.Rounded.ContentCopy,
                    contentDescription = stringResource(R.string.chat_copy_code),
                    modifier = Modifier
                        .size(16.dp)
                        .clickable { clipboard.setText(AnnotatedString(code)) },
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            Spacer(Modifier.heightIn(min = 4.dp))
            Text(
                text = code,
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

/**
 * A real table: header row, hairline separators and padded cells inside a
 * horizontally scrollable card. Column widths come from the longest cell so
 * a wide table scrolls instead of crushing every cell.
 */
@Composable
private fun TableBlock(table: Block.Table) {
    val allRows = listOf(table.header) + table.rows
    if (allRows.isEmpty() || table.header.isEmpty()) return
    val columns = allRows.maxOf { it.size }
    val widths = remember(table) {
        List(columns) { col ->
            allRows.maxOf { row ->
                row.getOrNull(col)?.joinToString("") { it.text }?.length ?: 0
            }.coerceIn(3, 28)
        }
    }
    Surface(
        shape = RoundedCornerShape(10.dp),
        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.35f),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.2f)),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(Modifier.padding(8.dp).horizontalScroll(rememberScrollState())) {
            allRows.forEachIndexed { rowIndex, row ->
                if (rowIndex > 0) {
                    HorizontalDivider(
                        color = MaterialTheme.colorScheme.outline.copy(alpha = 0.25f),
                        modifier = Modifier.padding(vertical = 2.dp),
                    )
                }
                Row(Modifier.height(IntrinsicSize.Min)) {
                    repeat(columns) { col ->
                        val cell = row.getOrNull(col) ?: emptyList()
                        Box(
                            Modifier
                                .width((widths[col] * 8).dp)
                                .fillMaxHeight()
                                .padding(horizontal = 6.dp, vertical = 4.dp),
                        ) {
                            StyledText(
                                cell,
                                MaterialTheme.typography.bodySmall.copy(
                                    fontWeight = if (rowIndex == 0) FontWeight.SemiBold else null,
                                ),
                            )
                        }
                    }
                }
            }
        }
    }
}
