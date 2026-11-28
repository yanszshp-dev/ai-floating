package com.example.core.ui

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import com.example.core.theme.CyanAccent
import com.example.core.theme.DeepNavy
import com.example.core.theme.ElectricPurple
import com.example.core.theme.GlassBorderBright
import com.example.core.theme.GlassBorderSubtle
import com.example.core.theme.GlassWhiteLow
import com.example.core.theme.JetBrainsMonoFamily
import com.example.core.theme.LocalLiquidThemeConfig
import com.example.core.theme.MidnightBlack
import com.example.core.theme.ObsidianSurface
import com.example.core.theme.PureWhite
import com.example.core.theme.SoftGray
import com.example.core.theme.accentColor
import com.example.core.theme.primaryColor
import com.example.core.theme.secondaryColor
import com.example.domain.model.ChatMessage
import com.example.domain.model.MessageSource

@Composable
fun GlassFloatingPanel(
    opacityPercent: Int,
    modifier: Modifier = Modifier,
    content: @Composable ColumnScope.() -> Unit
) {
    val theme = LocalLiquidThemeConfig.current
    val primaryGlow = theme.primaryColor()
    val accentGlow = theme.accentColor()
    val alpha = ((opacityPercent / 100f) * theme.glassOpacity).coerceIn(0.14f, 0.98f)
    val shape = RoundedCornerShape(26.dp)

    Column(
        modifier = modifier
            .shadow(
                elevation = (theme.shadowStrength * 1.6f).coerceIn(2f, 28f).dp,
                shape = shape,
                ambientColor = primaryGlow.copy(alpha = 0.35f),
                spotColor = accentGlow.copy(alpha = 0.35f)
            )
            .clip(shape)
            .background(
                Brush.verticalGradient(
                    listOf(
                        MidnightBlack.copy(alpha = (0.94f * alpha).coerceIn(0.24f, 0.96f)),
                        DeepNavy.copy(alpha = (0.90f * alpha).coerceIn(0.22f, 0.94f))
                    )
                )
            )
            .background(
                Brush.linearGradient(
                    listOf(
                        Color.White.copy(alpha = (theme.reflectionIntensity * 0.25f).coerceIn(0.01f, 0.14f)),
                        Color.Transparent
                    )
                )
            )
            .border(
                width = 1.2.dp,
                brush = Brush.linearGradient(
                    listOf(
                        primaryGlow.copy(alpha = (0.85f * theme.borderBrightness).coerceIn(0.2f, 0.95f)),
                        accentGlow.copy(alpha = (0.75f * theme.borderBrightness).coerceIn(0.2f, 0.95f)),
                        GlassBorderBright.copy(alpha = (0.45f * theme.borderBrightness).coerceIn(0.15f, 0.8f))
                    )
                ),
                shape = shape
            )
            .padding(14.dp),
        content = content
    )
}

@Composable
fun GlassChatBubble(
    message: ChatMessage,
    onCopy: (String) -> Unit,
    onRegenerate: (() -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    val theme = LocalLiquidThemeConfig.current
    val primaryGlow = theme.primaryColor()
    val secondaryGlow = theme.secondaryColor()
    val accentGlow = theme.accentColor()
    val isUser = message.role == "user"
    val bubbleShape = RoundedCornerShape(
        topStart = 20.dp,
        topEnd = 20.dp,
        bottomStart = if (isUser) 20.dp else 6.dp,
        bottomEnd = if (isUser) 6.dp else 20.dp
    )

    Column(
        modifier = modifier.fillMaxWidth(),
        horizontalAlignment = if (isUser) Alignment.End else Alignment.Start
    ) {
        if (isUser && message.source != MessageSource.USER_INPUT) {
            Surface(
                shape = RoundedCornerShape(8.dp),
                color = accentGlow.copy(alpha = 0.16f),
                border = BorderStroke(1.dp, accentGlow.copy(alpha = 0.4f)),
                modifier = Modifier.padding(bottom = 4.dp)
            ) {
                Text(
                    text = "Sumber: ${message.source.label}",
                    style = MaterialTheme.typography.labelSmall,
                    color = accentGlow,
                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                )
            }
        }

        Box(
            modifier = Modifier
                .widthIn(max = 310.dp)
                .clip(bubbleShape)
                .background(
                    if (isUser) {
                        Brush.linearGradient(
                            listOf(
                                primaryGlow.copy(alpha = 0.45f),
                                secondaryGlow.copy(alpha = 0.35f)
                            )
                        )
                    } else {
                        Brush.verticalGradient(
                            listOf(
                                ObsidianSurface.copy(alpha = (0.90f * theme.glassOpacity).coerceIn(0.45f, 0.95f)),
                                DeepNavy.copy(alpha = (0.84f * theme.glassOpacity).coerceIn(0.4f, 0.92f))
                            )
                        )
                    }
                )
                .border(
                    width = 1.dp,
                    color = if (isUser) primaryGlow.copy(alpha = 0.55f) else GlassBorderSubtle.copy(alpha = theme.borderBrightness.coerceIn(0.2f, 0.8f)),
                    shape = bubbleShape
                )
                .padding(horizontal = 14.dp, vertical = 10.dp)
        ) {
            Column {
                if (!message.sourceContext.isNullOrBlank() && isUser) {
                    Text(
                        text = message.sourceContext.take(180),
                        style = MaterialTheme.typography.bodySmall,
                        color = SoftGray,
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(10.dp))
                            .background(GlassWhiteLow)
                            .padding(8.dp)
                    )
                    Spacer(Modifier.height(6.dp))
                }

                if (isUser) {
                    Text(
                        text = message.content,
                        style = MaterialTheme.typography.bodyMedium,
                        color = PureWhite
                    )
                } else {
                    MarkdownText(
                        markdown = message.content,
                        onCopyCode = onCopy
                    )
                }

                Spacer(Modifier.height(6.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.End,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    IconButton(
                        onClick = { onCopy(message.content) },
                        modifier = Modifier.size(32.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.ContentCopy,
                            contentDescription = "Salin pesan",
                            tint = SoftGray,
                            modifier = Modifier.size(15.dp)
                        )
                    }
                    if (!isUser && onRegenerate != null) {
                        IconButton(
                            onClick = onRegenerate,
                            modifier = Modifier.size(32.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Refresh,
                                contentDescription = "Regenerate respons",
                                tint = CyanAccent,
                                modifier = Modifier.size(16.dp)
                            )
                        }
                    }
                }
            }
        }
    }
}

private sealed interface MarkdownSegment {
    data class TextBlock(val text: String) : MarkdownSegment
    data class CodeBlock(val language: String, val code: String) : MarkdownSegment
}

@Composable
fun MarkdownText(
    markdown: String,
    onCopyCode: ((String) -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    val clipboard = LocalClipboardManager.current
    val segments = remember(markdown) { parseMarkdownSegments(markdown) }

    Column(
        modifier = modifier,
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        segments.forEach { segment ->
            when (segment) {
                is MarkdownSegment.CodeBlock -> {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(12.dp))
                            .background(MidnightBlack.copy(alpha = 0.9f))
                            .border(1.dp, CyanAccent.copy(alpha = 0.35f), RoundedCornerShape(12.dp))
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .background(ObsidianSurface.copy(alpha = 0.9f))
                                .padding(horizontal = 10.dp, vertical = 6.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = segment.language.ifBlank { "code" },
                                style = MaterialTheme.typography.labelSmall,
                                color = CyanAccent
                            )
                            Row(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(8.dp))
                                    .clickable {
                                        clipboard.setText(AnnotatedString(segment.code))
                                        onCopyCode?.invoke(segment.code)
                                    }
                                    .padding(horizontal = 6.dp, vertical = 2.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.ContentCopy,
                                    contentDescription = "Salin kode",
                                    tint = SoftGray,
                                    modifier = Modifier.size(13.dp)
                                )
                                Spacer(Modifier.width(4.dp))
                                Text(
                                    text = "Salin",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = SoftGray
                                )
                            }
                        }
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .horizontalScroll(rememberScrollState())
                                .padding(10.dp)
                        ) {
                            Text(
                                text = segment.code,
                                fontFamily = JetBrainsMonoFamily,
                                style = MaterialTheme.typography.bodySmall,
                                color = Color(0xFFE2E8F0)
                            )
                        }
                    }
                }
                is MarkdownSegment.TextBlock -> {
                    val formatted = remember(segment.text) { formatInlineMarkdown(segment.text) }
                    Text(
                        text = formatted,
                        style = MaterialTheme.typography.bodyMedium,
                        color = PureWhite
                    )
                }
            }
        }
    }
}

private fun parseMarkdownSegments(input: String): List<MarkdownSegment> {
    val result = mutableListOf<MarkdownSegment>()
    val regex = Regex("```([a-zA-Z0-9_+-]*)\\n([\\s\\S]*?)```")
    var cursor = 0
    for (match in regex.findAll(input)) {
        if (match.range.first > cursor) {
            val textPart = input.substring(cursor, match.range.first).trim()
            if (textPart.isNotEmpty()) result.add(MarkdownSegment.TextBlock(textPart))
        }
        val lang = match.groupValues[1].trim()
        val code = match.groupValues[2].trimEnd()
        result.add(MarkdownSegment.CodeBlock(lang, code))
        cursor = match.range.last + 1
    }
    if (cursor < input.length) {
        val tail = input.substring(cursor).trim()
        if (tail.isNotEmpty()) result.add(MarkdownSegment.TextBlock(tail))
    }
    if (result.isEmpty() && input.isNotBlank()) {
        result.add(MarkdownSegment.TextBlock(input))
    }
    return result
}

private fun formatInlineMarkdown(text: String): AnnotatedString {
    return buildAnnotatedString {
        val lines = text.lines()
        lines.forEachIndexed { lineIdx, rawLine ->
            val line = when {
                rawLine.startsWith("### ") -> rawLine.removePrefix("### ")
                rawLine.startsWith("## ") -> rawLine.removePrefix("## ")
                rawLine.startsWith("# ") -> rawLine.removePrefix("# ")
                rawLine.startsWith("- ") || rawLine.startsWith("* ") -> "• ${rawLine.drop(2)}"
                else -> rawLine
            }
            val isHeading = rawLine.startsWith("#")
            if (isHeading) {
                withStyle(SpanStyle(fontWeight = FontWeight.Bold, color = CyanAccent)) {
                    append(line)
                }
            } else {
                appendStyledInline(line)
            }
            if (lineIdx < lines.lastIndex) append("\n")
        }
    }
}

private fun AnnotatedString.Builder.appendStyledInline(line: String) {
    val tokenRegex = Regex("""(\*\*[^*]+\*\*|`[^`]+`|\*[^*]+\*)""")
    var idx = 0
    for (match in tokenRegex.findAll(line)) {
        if (match.range.first > idx) {
            append(line.substring(idx, match.range.first))
        }
        val token = match.value
        when {
            token.startsWith("**") && token.endsWith("**") -> {
                withStyle(SpanStyle(fontWeight = FontWeight.Bold, color = PureWhite)) {
                    append(token.removeSurrounding("**"))
                }
            }
            token.startsWith("`") && token.endsWith("`") -> {
                withStyle(
                    SpanStyle(
                        fontFamily = JetBrainsMonoFamily,
                        color = CyanAccent,
                        background = MidnightBlack.copy(alpha = 0.65f)
                    )
                ) {
                    append(" ${token.removeSurrounding("`")} ")
                }
            }
            token.startsWith("*") && token.endsWith("*") -> {
                withStyle(SpanStyle(fontStyle = FontStyle.Italic)) {
                    append(token.removeSurrounding("*"))
                }
            }
            else -> append(token)
        }
        idx = match.range.last + 1
    }
    if (idx < line.length) {
        append(line.substring(idx))
    }
}
