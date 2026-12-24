package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ui.theme.HubTheme

private sealed interface AiBlock {
    data class Heading(val text: String, val level: Int) : AiBlock
    data object Divider : AiBlock
    data class Bullet(val indent: Int, val text: String) : AiBlock
    data class Numbered(val number: String, val indent: Int, val text: String) : AiBlock
    data class Callout(val label: String, val body: String, val tone: CalloutTone) : AiBlock
    data class Paragraph(val text: String) : AiBlock
}

private enum class CalloutTone { ROSE, TEAL, AMBER, BLUE }

private val CALLOUT_PREFIXES: List<Pair<Regex, CalloutTone>> = listOf(
    Regex("""^\*{0,2}(CBU Study Tip|Study Tip|Exam Tip|Tip|Monitoring|Precaution|Note|Verify|Reminder)\s*:?\*{0,2}\s*:?\s*(.*)$""", RegexOption.IGNORE_CASE) to CalloutTone.AMBER,
    Regex("""^\*{0,2}(Side Effects?|Adverse Effects?|Contraindications?|Warnings?|Red Flags?|Caution|Toxicity|Safety Alert)\s*:?\*{0,2}\s*:?\s*(.*)$""", RegexOption.IGNORE_CASE) to CalloutTone.ROSE,
    Regex("""^\*{0,2}(High[- ]Yield(?:[^:]*)|Clinical Pearl|Key Point|Key Takeaway|Mechanism(?: of Action)?|MOA|Model Answer|Core Concept|Bottom Line)\s*:?\*{0,2}\s*:?\s*(.*)$""", RegexOption.IGNORE_CASE) to CalloutTone.TEAL,
    Regex("""^\*{0,2}(Summary|Overview|Differential|Management|Treatment|Diagnosis|Pathophysiology)\s*:\*{0,2}\s*(.*)$""", RegexOption.IGNORE_CASE) to CalloutTone.BLUE
)

private val HEADING_REGEX = Regex("""^(#{1,4})\s+(.*)$""")
private val DIVIDER_REGEX = Regex("""^([-*_]){3,}$""")
private val BULLET_REGEX = Regex("""^(\s*)[*\-•]\s+(.*)$""")
private val NUMBERED_REGEX = Regex("""^(\s*)(\d+)[.)]\s+(.*)$""")
private val STANDALONE_EMPH_HEADER_REGEX = Regex("""^\*{1,2}([^*]{3,80}?):?\*{1,2}:?$""")

private fun parseAiBlocks(raw: String): List<AiBlock> {
    val lines = raw.replace("\r\n", "\n").split("\n")
    val blocks = mutableListOf<AiBlock>()
    val paraBuf = mutableListOf<String>()

    fun flushPara() {
        if (paraBuf.isNotEmpty()) {
            val joined = paraBuf.joinToString(" ").trim()
            if (joined.isNotEmpty()) {
                blocks.add(AiBlock.Paragraph(joined))
            }
            paraBuf.clear()
        }
    }

    for (rawLine in lines) {
        val trimmed = rawLine.trim()
        if (trimmed.isEmpty()) {
            flushPara()
            continue
        }

        if (DIVIDER_REGEX.matches(trimmed)) {
            flushPara()
            blocks.add(AiBlock.Divider)
            continue
        }

        HEADING_REGEX.matchEntire(trimmed)?.let { m ->
            flushPara()
            val level = m.groupValues[1].length.coerceIn(1, 3)
            blocks.add(AiBlock.Heading(cleanRawMarkers(m.groupValues[2]), level))
            continue
        }

        // Check standalone bold/italic section titles (e.g. "*High-Yield Pharmacological Pearls:*")
        STANDALONE_EMPH_HEADER_REGEX.matchEntire(trimmed)?.let { m ->
            val candidate = m.groupValues[1].trim()
            if (!candidate.contains("  ") && candidate.length <= 68 && !trimmed.contains(". ")) {
                flushPara()
                blocks.add(AiBlock.Heading(candidate.removeSuffix(":").trim(), 2))
                continue
            }
        }

        // Check callout lines (e.g. "*CBU Study Tip:* ...")
        var matchedCallout: AiBlock.Callout? = null
        for ((regex, tone) in CALLOUT_PREFIXES) {
            val m = regex.matchEntire(trimmed)
            if (m != null) {
                val label = m.groupValues[1].trim().removeSuffix(":").trim()
                val body = m.groupValues[2].trim()
                if (body.isNotEmpty()) {
                    matchedCallout = AiBlock.Callout(label, body, tone)
                    break
                } else {
                    flushPara()
                    blocks.add(AiBlock.Heading(label, 2))
                    matchedCallout = AiBlock.Callout("", "", tone)
                    break
                }
            }
        }
        if (matchedCallout != null) {
            if (matchedCallout.body.isNotEmpty()) {
                flushPara()
                blocks.add(matchedCallout)
            }
            continue
        }

        NUMBERED_REGEX.matchEntire(rawLine)?.let { m ->
            flushPara()
            val indent = (m.groupValues[1].length / 2).coerceIn(0, 2)
            blocks.add(AiBlock.Numbered(m.groupValues[2], indent, m.groupValues[3].trim()))
            continue
        }

        BULLET_REGEX.matchEntire(rawLine)?.let { m ->
            flushPara()
            val indent = (m.groupValues[1].length / 2).coerceIn(0, 2)
            blocks.add(AiBlock.Bullet(indent, m.groupValues[2].trim()))
            continue
        }

        paraBuf.add(trimmed)
    }
    flushPara()
    return blocks
}

private fun cleanRawMarkers(text: String): String {
    return text
        .replace("**", "")
        .replace("__", "")
        .replace("`", "")
        .trim()
}

private val INLINE_TOKEN_REGEX = Regex(
    """\*\*(.+?)\*\*|__(.+?)__|`([^`]+)`|\*([^*]+?)\*"""
)

private fun buildRichInline(
    input: String,
    baseColor: Color,
    boldColor: Color,
    accentColor: Color,
    roseColor: Color,
    amberColor: Color,
    tealColor: Color,
    codeBg: Color
): AnnotatedString = buildAnnotatedString {
    var cursor = 0
    val matches = INLINE_TOKEN_REGEX.findAll(input).toList()

    fun appendWithKeywordTint(raw: String, baseStyle: SpanStyle) {
        val cleaned = raw.replace("**", "").replace("*", "")
        append(cleaned)
        if (cleaned.isNotEmpty()) {
            addStyle(baseStyle, length - cleaned.length, length)
        }
    }

    for (m in matches) {
        if (m.range.first > cursor) {
            appendWithKeywordTint(input.substring(cursor, m.range.first), SpanStyle(color = baseColor))
        }
        val boldA = m.groupValues[1]
        val boldB = m.groupValues[2]
        val code = m.groupValues[3]
        val italic = m.groupValues[4]

        when {
            boldA.isNotEmpty() || boldB.isNotEmpty() -> {
                val content = (boldA.ifEmpty { boldB }).replace("**", "")
                val lower = content.lowercase()
                val tint = when {
                    lower.contains("side effect") || lower.contains("adverse") ||
                        lower.contains("contraindic") || lower.contains("warning") ||
                        lower.contains("toxicity") || lower.contains("optic neuritis") -> roseColor
                    lower.contains("tip") || lower.contains("monitor") ||
                        lower.contains("precaution") -> amberColor
                    content.length <= 2 -> accentColor
                    else -> boldColor
                }
                val start = length
                append(content)
                addStyle(SpanStyle(color = tint, fontWeight = FontWeight.Bold), start, length)
            }
            code.isNotEmpty() -> {
                val start = length
                append(code)
                addStyle(
                    SpanStyle(
                        color = tealColor,
                        background = codeBg,
                        fontFamily = FontFamily.Monospace,
                        fontWeight = FontWeight.Medium
                    ),
                    start,
                    length
                )
            }
            italic.isNotEmpty() -> {
                val lower = italic.lowercase().trimEnd(':')
                val isClinicalLabel = lower in setOf(
                    "side effect", "side effects", "adverse effect", "adverse effects",
                    "contraindication", "contraindications", "monitoring", "mechanism",
                    "moa", "pearl", "clinical pearl", "warning", "caution",
                    "high-yield", "tip", "study tip", "cbu study tip", "note",
                    "drug interaction", "interactions", "indication", "indications"
                )
                val start = length
                val display = italic.replace("*", "")
                append(display)
                if (isClinicalLabel) {
                    val labelColor = when {
                        lower.contains("side") || lower.contains("adverse") ||
                            lower.contains("contra") || lower.contains("warn") ||
                            lower.contains("caution") -> roseColor
                        lower.contains("tip") || lower.contains("monitor") ||
                            lower.contains("note") -> amberColor
                        else -> tealColor
                    }
                    addStyle(
                        SpanStyle(
                            color = labelColor,
                            fontWeight = FontWeight.Bold,
                            background = labelColor.copy(alpha = 0.14f)
                        ),
                        start,
                        length
                    )
                } else {
                    addStyle(SpanStyle(color = baseColor, fontStyle = FontStyle.Italic), start, length)
                }
            }
        }
        cursor = m.range.last + 1
    }
    if (cursor < input.length) {
        appendWithKeywordTint(input.substring(cursor), SpanStyle(color = baseColor))
    }
}

@Composable
fun AiFormattedMessage(
    text: String,
    modifier: Modifier = Modifier,
    fontSize: TextUnit = 13.5.sp,
    lineHeight: TextUnit = 20.sp
) {
    val p = HubTheme.palette
    val isDark = p.isDark
    val blocks = remember(text) { parseAiBlocks(text) }

    val tealTone = if (isDark) Color(0xFF4FD1C5) else Color(0xFF0D9488)
    val roseTone = if (isDark) Color(0xFFFB7185) else Color(0xFFE11D48)
    val amberTone = if (isDark) Color(0xFFFBBF24) else Color(0xFFD97706)
    val blueTone = if (isDark) Color(0xFF60A5FA) else Color(0xFF2563EB)
    val boldColor = if (isDark) Color(0xFFF8FAFC) else Color(0xFF0F172A)
    val codeBg = tealTone.copy(alpha = if (isDark) 0.16f else 0.11f)

    Column(
        modifier = modifier,
        verticalArrangement = Arrangement.spacedBy(7.dp)
    ) {
        blocks.forEach { block ->
            when (block) {
                is AiBlock.Divider -> {
                    HorizontalDivider(
                        modifier = Modifier.padding(vertical = 4.dp),
                        thickness = 1.dp,
                        color = tealTone.copy(alpha = 0.25f)
                    )
                }

                is AiBlock.Heading -> {
                    val hColor = when (block.level) {
                        1 -> tealTone
                        2 -> if (isDark) Color(0xFF7DD3FC) else Color(0xFF0284C7)
                        else -> p.text
                    }
                    Row(
                        modifier = Modifier.padding(top = 4.dp, bottom = 1.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(7.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .width(3.dp)
                                .height(if (block.level == 1) 18.dp else 14.dp)
                                .background(hColor, RoundedCornerShape(2.dp))
                        )
                        Text(
                            text = block.text,
                            color = hColor,
                            fontSize = if (block.level == 1) 15.sp else 13.5.sp,
                            fontWeight = FontWeight.Bold,
                            lineHeight = 19.sp
                        )
                    }
                }

                is AiBlock.Callout -> {
                    val (toneColor, bgAlpha) = when (block.tone) {
                        CalloutTone.ROSE -> roseTone to if (isDark) 0.13f else 0.08f
                        CalloutTone.TEAL -> tealTone to if (isDark) 0.13f else 0.08f
                        CalloutTone.AMBER -> amberTone to if (isDark) 0.13f else 0.09f
                        CalloutTone.BLUE -> blueTone to if (isDark) 0.13f else 0.08f
                    }
                    Surface(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(10.dp),
                        color = toneColor.copy(alpha = bgAlpha),
                        border = BorderStroke(1.dp, toneColor.copy(alpha = 0.35f))
                    ) {
                        Row(modifier = Modifier.fillMaxWidth()) {
                            Box(
                                modifier = Modifier
                                    .width(3.dp)
                                    .fillMaxHeight()
                                    .background(toneColor)
                            )
                            Column(modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp)) {
                                Text(
                                    text = block.label.uppercase(),
                                    color = toneColor,
                                    fontSize = 10.sp,
                                    fontWeight = FontWeight.ExtraBold,
                                    letterSpacing = 0.6.sp
                                )
                                Spacer(Modifier.height(2.dp))
                                Text(
                                    text = buildRichInline(
                                        block.body, p.text, boldColor, tealTone, roseTone, amberTone, tealTone, codeBg
                                    ),
                                    fontSize = 12.5.sp,
                                    lineHeight = 18.sp
                                )
                            }
                        }
                    }
                }

                is AiBlock.Bullet -> {
                    val dotColor = if (block.indent == 0) tealTone else blueTone.copy(alpha = 0.85f)
                    val dotSize = if (block.indent == 0) 6.dp else 5.dp
                    val startPad = (block.indent * 16).dp
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(start = startPad),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.Top
                    ) {
                        Box(
                            modifier = Modifier
                                .padding(top = 7.dp)
                                .size(dotSize)
                                .background(dotColor, CircleShape)
                        )
                        Text(
                            text = buildRichInline(
                                block.text, p.text, boldColor, tealTone, roseTone, amberTone, tealTone, codeBg
                            ),
                            fontSize = fontSize,
                            lineHeight = lineHeight,
                            modifier = Modifier.weight(1f)
                        )
                    }
                }

                is AiBlock.Numbered -> {
                    val startPad = (block.indent * 16).dp
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(start = startPad),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.Top
                    ) {
                        Surface(
                            shape = RoundedCornerShape(6.dp),
                            color = tealTone.copy(alpha = if (isDark) 0.18f else 0.12f)
                        ) {
                            Text(
                                text = block.number,
                                color = tealTone,
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold,
                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 1.dp)
                            )
                        }
                        Text(
                            text = buildRichInline(
                                block.text, p.text, boldColor, tealTone, roseTone, amberTone, tealTone, codeBg
                            ),
                            fontSize = fontSize,
                            lineHeight = lineHeight,
                            modifier = Modifier.weight(1f)
                        )
                    }
                }

                is AiBlock.Paragraph -> {
                    Text(
                        text = buildRichInline(
                            block.text, p.text, boldColor, tealTone, roseTone, amberTone, tealTone, codeBg
                        ),
                        fontSize = fontSize,
                        lineHeight = lineHeight
                    )
                }
            }
        }
    }
}
