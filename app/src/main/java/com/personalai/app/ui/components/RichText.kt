package com.personalai.app.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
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
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.LinkAnnotation
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextLinkStyles
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.withLink
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.personalai.app.ui.i18n.t

/**
 * Dependency-free rich-text renderer for model output (Gemma 4's flavour
 * of Markdown). Renders: fenced code blocks (monospace card + copy), pipe
 * tables as a real grid with horizontal scrolling, headings, block quotes,
 * horizontal rules, task lists, ordered/unordered lists, **bold**, *italic*,
 * ~~strikethrough~~, `inline code` and [links](url).
 *
 * Gemma control tokens (`<|turn|>`, `<|think|>`, `<|channel|>`, `<start_of_turn>` …)
 * are stripped before rendering, and thinking-channel content collapses
 * into an expandable "Model thoughts" card instead of polluting the reply.
 *
 * [MarkdownText.toPlain] converts the same markdown to clean plain text —
 * used by the per-message copy action when "copy as clean text" is on.
 */

// ---------------------------------------------------------------------------
// Entry points
// ---------------------------------------------------------------------------

@Composable
fun RichMessageText(
    text: String,
    modifier: Modifier = Modifier,
    color: Color = MaterialTheme.colorScheme.onSurface,
) {
    val blocks = remember(text) { MarkdownText.parse(text) }
    SelectionContainer {
        Column(modifier, verticalArrangement = Arrangement.spacedBy(6.dp)) {
            blocks.forEach { block -> RenderBlock(block, color) }
        }
    }
}

// ---------------------------------------------------------------------------
// Domain model
// ---------------------------------------------------------------------------

sealed class MdBlock {
    /** Collapsible model-reasoning channel (Gemma "thought"). */
    data class Thought(val content: String) : MdBlock()
    data class Code(val lang: String, val code: String) : MdBlock()
    data class Table(val header: List<String>, val rows: List<List<String>>) : MdBlock()
    data class Quote(val text: String) : MdBlock()
    data class Heading(val level: Int, val inline: String) : MdBlock()
    /** checked == null → regular bullet; true/false → task checkbox. */
    data class ListItem(val bullet: String, val checked: Boolean?, val inline: String) : MdBlock()
    object Rule : MdBlock()
    data class Paragraph(val inline: String) : MdBlock()
}

object MarkdownText {

    /** Gemma-style thinking channels → Thought blocks. */
    private val THINK_TAGS = Regex("""<think>([\s\S]*?)</think>""", RegexOption.IGNORE_CASE)
    private val THINK_CHANNEL = Regex(
        """<\|channel\|>\s*thought([\s\S]*?)(?=<\|channel\|>|<\|end\|>|$)""",
        RegexOption.IGNORE_CASE,
    )

    /** Any remaining control tokens are stripped from display. */
    val CONTROL_TOKENS = Regex(
        """<\|[^<>\n|]*\|>|</?(?:start_of_turn|end_of_turn|think|thought|channel|turn|message|tool_call|tool_response|system|user|model|assistant|end|pad|img|im_start|im_end|eot)\s*/?>""",
        RegexOption.IGNORE_CASE,
    )

    private val FENCE_LINE = Regex("""^\s*```([a-zA-Z0-9_+-]*)\s*$""")
    private val TABLE_DIVIDER = Regex("""^\s*\|?\s*:?-{2,}:?\s*(\|\s*:?-{2,}:?\s*)*\|?\s*$""")
    private val HEADING = Regex("""^(#{1,6})\s+(.*)$""")
    private val HR = Regex("""^\s{0,3}((-\s*){3,}|(\*\s*){3,}|(_\s*){3,})$""")
    private val TASK_ITEM = Regex("""^\s*[-*+]\s+\[([ xX])]\s+(.*)$""")
    private val BULLET_ITEM = Regex("""^\s*[-*+]\s+(.*)$""")
    private val ORDERED_ITEM = Regex("""^\s*(\d+)[.)]\s+(.*)$""")
    private val QUOTE_LINE = Regex("""^\s*>\s?(.*)$""")

    private const val THOUGHT_SENTINEL_PREFIX = "\u0000THOUGHT_"

    fun parse(raw: String): List<MdBlock> {
        // 1. Lift out thinking channels, leaving sentinels in their place.
        val thoughts = mutableListOf<String>()
        var text = raw
        text = THINK_TAGS.replace(text) { m ->
            thoughts += m.groupValues[1].trim()
            "\n${THOUGHT_SENTINEL_PREFIX}${thoughts.size - 1}\n"
        }
        text = THINK_CHANNEL.replace(text) { m ->
            thoughts += m.groupValues[1].trim()
            "\n${THOUGHT_SENTINEL_PREFIX}${thoughts.size - 1}\n"
        }
        // 2. Strip control tokens.
        text = text.replace(CONTROL_TOKENS, "")

        // 3. Line-based block parsing.
        val out = mutableListOf<MdBlock>()
        val lines = text.lines()
        var paragraph = mutableListOf<String>()

        fun flushParagraph() {
            if (paragraph.isNotEmpty()) {
                out += MdBlock.Paragraph(paragraph.joinToString("\n").trim())
                paragraph = mutableListOf()
            }
        }

        var i = 0
        while (i < lines.size) {
            val line = lines[i]

            // Thought sentinel
            if (line.startsWith(THOUGHT_SENTINEL_PREFIX)) {
                flushParagraph()
                val idx = line.removePrefix(THOUGHT_SENTINEL_PREFIX).toIntOrNull() ?: -1
                if (idx in thoughts.indices) out += MdBlock.Thought(thoughts[idx])
                i++
                continue
            }
            // Fenced code
            FENCE_LINE.find(line)?.let { m ->
                flushParagraph()
                val lang = m.groupValues[1]
                val code = StringBuilder()
                i++
                while (i < lines.size && !lines[i].trimStart().startsWith("```")) {
                    if (code.isNotEmpty()) code.append('\n')
                    code.append(lines[i])
                    i++
                }
                i++ // skip closing fence (or EOF)
                out += MdBlock.Code(lang, code.toString())
                continue
            }
            // Table: header line + divider line
            if (line.count { it == '|' } >= 2 && i + 1 < lines.size && TABLE_DIVIDER.matches(lines[i + 1])) {
                flushParagraph()
                val header = splitRow(line)
                i += 2
                val rows = mutableListOf<List<String>>()
                while (i < lines.size && lines[i].count { it == '|' } >= 2) {
                    rows += splitRow(lines[i])
                    i++
                }
                out += MdBlock.Table(header, rows)
                continue
            }
            // Blank line
            if (line.isBlank()) {
                flushParagraph()
                i++
                continue
            }
            // Horizontal rule
            if (HR.matches(line)) {
                flushParagraph()
                out += MdBlock.Rule
                i++
                continue
            }
            // Heading
            HEADING.find(line)?.let { m ->
                flushParagraph()
                out += MdBlock.Heading(m.groupValues[1].length, m.groupValues[2].trim())
                i++
                continue
            }
            // Quote run
            QUOTE_LINE.find(line)?.let {
                flushParagraph()
                val quote = StringBuilder()
                while (i < lines.size) {
                    val qm = QUOTE_LINE.find(lines[i]) ?: break
                    if (quote.isNotEmpty()) quote.append('\n')
                    quote.append(qm.groupValues[1])
                    i++
                }
                out += MdBlock.Quote(quote.toString())
                continue
            }
            // Task list item
            TASK_ITEM.find(line)?.let { m ->
                flushParagraph()
                out += MdBlock.ListItem(
                    bullet = "",
                    checked = m.groupValues[1].equals("x", ignoreCase = true),
                    inline = m.groupValues[2],
                )
                i++
                continue
            }
            // Bullet item
            BULLET_ITEM.find(line)?.let { m ->
                flushParagraph()
                out += MdBlock.ListItem(bullet = "•", checked = null, inline = m.groupValues[1])
                i++
                continue
            }
            // Ordered item
            ORDERED_ITEM.find(line)?.let { m ->
                flushParagraph()
                out += MdBlock.ListItem(bullet = m.groupValues[1] + ".", checked = null, inline = m.groupValues[2])
                i++
                continue
            }
            paragraph += line.trimEnd()
            i++
        }
        flushParagraph()
        return out
    }

    private fun splitRow(line: String): List<String> =
        line.trim().trim('|').split('|').map { it.trim() }

    /** Clean plain-text version for the "copy as clean text" setting. */
    fun toPlain(raw: String): String {
        val sb = StringBuilder()
        parse(raw).forEach { block ->
            when (block) {
                is MdBlock.Thought -> Unit // reasoning is never copied
                is MdBlock.Code -> {
                    sb.appendLine(block.code)
                }
                is MdBlock.Table -> {
                    sb.appendLine(block.header.joinToString(" | "))
                    block.rows.forEach { sb.appendLine(it.joinToString(" | ")) }
                }
                is MdBlock.Quote -> sb.appendLine(block.text.lines().joinToString("\n") { "> $it" })
                is MdBlock.Heading -> sb.appendLine(block.inline)
                is MdBlock.ListItem -> sb.appendLine(
                    (block.bullet.ifBlank { if (block.checked == true) "[x]" else "[ ]" }) + " " + plainInline(block.inline)
                )
                MdBlock.Rule -> sb.appendLine("---")
                is MdBlock.Paragraph -> sb.appendLine(plainInline(block.inline))
            }
        }
        return sb.toString().trim()
    }

    private fun plainInline(s: String): String = s
        .replace(Regex("`([^`\\n]+)`"), "$1")
        .replace(Regex("\\[([^\\]\\n]*)]\\(([^)\\s]+)\\)"), "$1 ($2)")
        .replace("***", "").replace("**", "")
        .replace(Regex("\\*([^*\\n]+)\\*"), "$1")
        .replace(Regex("~~([^~\\n]+)~~"), "$1")
}

// ---------------------------------------------------------------------------
// Inline markdown → AnnotatedString
// ---------------------------------------------------------------------------

private val INLINE = Regex(
    """(`[^`\n]+`)|(\[[^\]\n]*\]\([^)\s]+(?:\s"[^"]*")?\))|(\*\*\*[^*\n]+\*\*\*)|(\*\*[^*\n]+\*\*)|(\*[^*\n]+\*)|(~~[^~\n]+~~)""",
)

/** Inline markdown: bold, italic, bold-italic, strikethrough, code, links.
 *  @Composable because links read the platform URI handler. */
@OptIn(androidx.compose.ui.text.ExperimentalTextApi::class)
@Composable
private fun annotate(
    line: String,
    color: Color,
    linkColor: Color,
): AnnotatedString {
    val uriHandler = LocalUriHandler.current
    return buildAnnotatedString {
        var i = 0
        for (match in INLINE.findAll(line)) {
            if (match.range.first > i) append(line.substring(i, match.range.first))
            val token = match.value
            when {
                token.startsWith("`") -> {
                    pushStyle(
                        SpanStyle(
                            fontFamily = FontFamily.Monospace,
                            background = color.copy(alpha = 0.10f),
                        )
                    )
                    append(token.removePrefix("`").removeSuffix("`"))
                    pop()
                }
                token.startsWith("[") -> {
                    val m = Regex("""\[([^\]]*)\]\(([^)\s]+)(?:\s"[^"]*")?\)""").find(token)
                    val label = m?.groupValues?.get(1)?.ifBlank { m.groupValues[2] } ?: token
                    val url = m?.groupValues?.get(2)
                    if (url != null) {
                        withLink(
                            LinkAnnotation.Clickable(
                                tag = url,
                                styles = TextLinkStyles(
                                    SpanStyle(color = linkColor, textDecoration = TextDecoration.Underline)
                                ),
                            ) {
                                runCatching { uriHandler.openUri(url) }
                            }
                        ) { append(label) }
                    } else append(token)
                }
                token.startsWith("***") -> {
                    pushStyle(SpanStyle(fontWeight = FontWeight.Bold, fontStyle = FontStyle.Italic))
                    append(token.trim('*'))
                    pop()
                }
                token.startsWith("**") -> {
                    pushStyle(SpanStyle(fontWeight = FontWeight.Bold))
                    append(token.removePrefix("**").removeSuffix("**"))
                    pop()
                }
                token.startsWith("~~") -> {
                    pushStyle(SpanStyle(textDecoration = TextDecoration.LineThrough))
                    append(token.removePrefix("~~").removeSuffix("~~"))
                    pop()
                }
                else -> { // *italic*
                    pushStyle(SpanStyle(fontStyle = FontStyle.Italic))
                    append(token.trim('*'))
                    pop()
                }
            }
            i = match.range.last + 1
        }
        if (i < line.length) append(line.substring(i))
        if (length > 0) addStyle(SpanStyle(color = color), 0, length)
    }
}

// ---------------------------------------------------------------------------
// Block renderers
// ---------------------------------------------------------------------------

@Composable
private fun RenderBlock(block: MdBlock, color: Color) {
    when (block) {
        is MdBlock.Thought -> ThoughtCard(block.content)
        is MdBlock.Code -> CodeBlock(block.lang, block.code)
        is MdBlock.Table -> TableBlock(block.header, block.rows, color)
        is MdBlock.Quote -> QuoteBlock(block.text, color)
        is MdBlock.Heading -> Text(
            annotate(block.inline, color, MaterialTheme.colorScheme.primary),
            style = when (block.level) {
                1 -> MaterialTheme.typography.titleLarge
                2 -> MaterialTheme.typography.titleMedium
                else -> MaterialTheme.typography.titleSmall
            },
            fontWeight = FontWeight.Bold,
            color = color,
        )
        is MdBlock.ListItem -> ListItemRow(block, color)
        MdBlock.Rule -> HorizontalDivider(
            color = MaterialTheme.colorScheme.outline.copy(alpha = 0.35f),
            modifier = Modifier.padding(vertical = 2.dp),
        )
        is MdBlock.Paragraph -> Text(
            annotate(block.inline, color, MaterialTheme.colorScheme.primary),
            style = MaterialTheme.typography.bodyMedium,
            color = color,
        )
    }
}

@Composable
private fun ListItemRow(item: MdBlock.ListItem, color: Color) {
    Row {
        when (item.checked) {
            null -> Text(
                item.bullet + "  ",
                color = color,
                style = MaterialTheme.typography.bodyMedium,
            )
            else -> CheckboxMark(checked = item.checked, tint = color)
        }
        Text(
            annotate(item.inline, color, MaterialTheme.colorScheme.primary),
            style = MaterialTheme.typography.bodyMedium.copy(
                textDecoration = if (item.checked == true) TextDecoration.LineThrough else null
            ),
            color = color,
        )
    }
}

/** Small drawn checkbox (no Material checkbox inside bubbles). */
@Composable
private fun CheckboxMark(checked: Boolean, tint: Color) {
    val borderColor = MaterialTheme.colorScheme.primary
    Box(
        modifier = Modifier
            .padding(top = 4.dp, end = 8.dp)
            .size(14.dp)
            .clip(RoundedCornerShape(3.dp))
            .background(if (checked) borderColor else androidx.compose.ui.graphics.Color.Transparent)
            .border(1.dp, borderColor, RoundedCornerShape(3.dp)),
        contentAlignment = Alignment.Center,
    ) {
        if (checked) {
            Box(
                modifier = Modifier
                    .size(5.dp)
                    .clip(CircleShape)
                    .background(tint)
            )
        }
    }
}

@Composable
private fun ThoughtCard(content: String) {
    var expanded by remember { mutableStateOf(false) }
    Surface(
        shape = RoundedCornerShape(10.dp),
        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f),
        border = androidx.compose.foundation.BorderStroke(
            1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.25f),
        ),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(Modifier.padding(10.dp)) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable { expanded = !expanded },
            ) {
                Icon(
                    Icons.Rounded.KeyboardArrowDown,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(16.dp),
                )
                Spacer(Modifier.width(6.dp))
                Text(
                    t("richtext.thoughts"),
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            AnimatedVisibility(visible = expanded, enter = expandVertically(), exit = shrinkVertically()) {
                Text(
                    content,
                    style = MaterialTheme.typography.bodySmall,
                    fontStyle = FontStyle.Italic,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(top = 6.dp),
                )
            }
        }
    }
}

@Composable
private fun QuoteBlock(text: String, color: Color) {
    Surface(
        shape = RoundedCornerShape(topStart = 2.dp, bottomStart = 2.dp, topEnd = 8.dp, bottomEnd = 8.dp),
        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.35f),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Row {
            Box(
                Modifier
                    .width(3.dp)
                    .height(IntrinsicSize.Max)
                    .background(MaterialTheme.colorScheme.primary.copy(alpha = 0.7f))
            )
            Text(
                annotate(text, color, MaterialTheme.colorScheme.primary),
                style = MaterialTheme.typography.bodyMedium,
                fontStyle = FontStyle.Italic,
                color = color,
                modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
            )
        }
    }
}

@Composable
private fun TableBlock(header: List<String>, rows: List<List<String>>, color: Color) {
    val columnCount = header.size.coerceAtLeast(rows.maxOfOrNull { it.size } ?: 0)
    if (columnCount == 0) return
    // Rough column width from the longest cell per column (chars → dp).
    val widths = (0 until columnCount).map { c ->
        val longest = (header.getOrNull(c)?.length ?: 0).coerceAtLeast(
            rows.maxOfOrNull { it.getOrNull(c)?.length ?: 0 } ?: 0
        )
        (longest.coerceIn(3, 24) * 8).coerceIn(48, 200)
    }
    Surface(
        shape = RoundedCornerShape(10.dp),
        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f),
        border = androidx.compose.foundation.BorderStroke(
            1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.2f),
        ),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(Modifier.padding(2.dp).horizontalScroll(rememberScrollState())) {
            // Header
            Row {
                header.forEachIndexed { c, cell ->
                    Text(
                        annotate(cell, color, MaterialTheme.colorScheme.primary),
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.SemiBold,
                        color = color,
                        modifier = Modifier
                            .width(widths[c].dp)
                            .padding(horizontal = 8.dp, vertical = 6.dp),
                    )
                }
            }
            HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.3f))
            rows.forEach { row ->
                Row {
                    (0 until columnCount).forEach { c ->
                        Text(
                            annotate(row.getOrNull(c) ?: "", color, MaterialTheme.colorScheme.primary),
                            style = MaterialTheme.typography.bodySmall,
                            color = color,
                            modifier = Modifier
                                .width(widths[c].dp)
                                .padding(horizontal = 8.dp, vertical = 5.dp),
                        )
                    }
                }
                HorizontalDivider(
                    color = MaterialTheme.colorScheme.outline.copy(alpha = 0.12f),
                )
            }
        }
    }
}

@Composable
private fun CodeBlock(lang: String, content: String) {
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
                    text = lang.ifBlank { t("richtext.code") },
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

// ---------------------------------------------------------------------------
// Animated typing dots (used by the streaming bubble in ChatScreen)
// ---------------------------------------------------------------------------

/** Three pulsing dots for the "model is thinking" state. */
@Composable
fun TypingDots() {
    val transition = rememberInfiniteTransition(label = "typing")
    val alphas = (0..2).map { index ->
        transition.animateFloat(
            initialValue = 0.25f,
            targetValue = 1f,
            animationSpec = infiniteRepeatable(
                animation = tween(durationMillis = 480, delayMillis = index * 160, easing = LinearEasing),
                repeatMode = RepeatMode.Reverse,
            ),
            label = "dot$index",
        )
    }
    Row(horizontalArrangement = Arrangement.spacedBy(5.dp), verticalAlignment = Alignment.CenterVertically) {
        alphas.forEach { alpha ->
            Box(
                modifier = Modifier
                    .size(7.dp)
                    .clip(CircleShape)
                    .background(MaterialTheme.colorScheme.primary.copy(alpha = 0.9f * alpha.value)),
            )
        }
    }
}
