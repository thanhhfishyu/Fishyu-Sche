package com.smartscheduler.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp

/**
 * Hiển thị phần trả lời Markdown của AI: tiêu đề, chữ đậm/nghiêng, gạch đầu dòng, danh sách số và bảng.
 * Chỉ hỗ trợ những gì AI hay dùng, không phải trình đọc Markdown đầy đủ.
 */
@Composable
fun MarkdownText(markdown: String, modifier: Modifier = Modifier, color: Color = Color.Unspecified) {
    val lines = markdown.replace("\r", "").lines()
    Column(modifier, verticalArrangement = Arrangement.spacedBy(6.dp)) {
        var i = 0
        while (i < lines.size) {
            val line = lines[i].trimEnd()
            val t = line.trim()
            when {
                t.isEmpty() || t.matches(Regex("^-{3,}$")) -> {}
                t.startsWith("|") -> {
                    val rows = mutableListOf<List<String>>()
                    while (i < lines.size && lines[i].trim().startsWith("|")) {
                        val cells = lines[i].trim().trim('|').split("|").map { it.trim() }
                        if (!cells.all { it.matches(Regex("^:?-{2,}:?$")) }) rows += cells
                        i++
                    }
                    MdTable(rows, color)
                    continue
                }
                t.startsWith("#") -> {
                    val level = t.takeWhile { it == '#' }.length
                    Text(
                        inline(t.drop(level).trim()),
                        style = if (level <= 2) MaterialTheme.typography.titleMedium else MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.padding(top = 6.dp)
                    )
                }
                t.matches(Regex("^[*\\-•]\\s+.*")) -> {
                    val indent = (line.length - line.trimStart().length) / 2
                    Bullet("•", t.drop(1).trim(), indent, color)
                }
                t.matches(Regex("^\\d+[.)]\\s+.*")) -> {
                    val num = t.takeWhile { it.isDigit() }
                    Bullet("$num.", t.dropWhile { it.isDigit() }.drop(1).trim(), 0, color)
                }
                else -> Text(inline(t), style = MaterialTheme.typography.bodyMedium, color = color)
            }
            i++
        }
    }
}

@Composable
private fun Bullet(mark: String, text: String, indent: Int, color: Color) {
    Row(Modifier.padding(start = (indent * 14).dp)) {
        Text(mark, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.primary,
            modifier = Modifier.width(22.dp))
        Text(inline(text), style = MaterialTheme.typography.bodyMedium, color = color)
    }
}

@Composable
private fun MdTable(rows: List<List<String>>, color: Color) {
    if (rows.isEmpty()) return
    val cols = rows.maxOf { it.size }
    Column(
        Modifier
            .clip(RoundedCornerShape(10.dp))
            .horizontalScroll(rememberScrollState())
    ) {
        rows.forEachIndexed { r, cells ->
            Row(
                Modifier.background(
                    if (r == 0) MaterialTheme.colorScheme.primaryContainer
                    else if (r % 2 == 0) MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f)
                    else Color.Transparent
                )
            ) {
                for (c in 0 until cols) {
                    Text(
                        inline(cells.getOrElse(c) { "" }),
                        style = MaterialTheme.typography.bodySmall,
                        fontWeight = if (r == 0) FontWeight.Bold else FontWeight.Normal,
                        color = if (r == 0) MaterialTheme.colorScheme.onPrimaryContainer else color,
                        modifier = Modifier.width(if (c == 0) 110.dp else 150.dp).padding(8.dp)
                    )
                }
            }
        }
    }
}

/** **đậm**, *nghiêng*, `code`. */
private fun inline(src: String): AnnotatedString = buildAnnotatedString {
    val re = Regex("\\*\\*(.+?)\\*\\*|(?<![*\\w])\\*(?!\\s)(.+?)(?<!\\s)\\*(?!\\w)|`(.+?)`")
    var last = 0
    for (m in re.findAll(src)) {
        append(src.substring(last, m.range.first))
        when {
            m.groupValues[1].isNotEmpty() -> withStyle(SpanStyle(fontWeight = FontWeight.Bold)) { append(m.groupValues[1]) }
            m.groupValues[2].isNotEmpty() -> withStyle(SpanStyle(fontStyle = FontStyle.Italic)) { append(m.groupValues[2]) }
            else -> withStyle(SpanStyle(fontWeight = FontWeight.Medium)) { append(m.groupValues[3]) }
        }
        last = m.range.last + 1
    }
    append(src.substring(last))
}
