package com.aca.vega.domain.markdown

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.sp

object MarkdownHelper {

    const val WIKI_LINK_TAG = "WIKI_LINK"

    private val wikiLinkRegex = Regex("""\[\[([^\[\]\r\n]+?)\]\]""")
    private val checkboxLineRegex = Regex("""^(\s*[-*]\s*\[)([ xX])(\]\s*)(.*)$""")
    private val inlineTokenRegex = Regex("""(\[\[[^\[\]\r\n]+?\]\]|`[^`\r\n]+`|\*\*[^*\r\n]+\*\*|\*[^*\r\n]+\*)""")

    data class WikiAutoCompleteContext(
        val query: String,
        val openBracketIndex: Int,
        val cursorIndex: Int
    )

    sealed interface MarkdownBlock {
        data class Heading(val level: Int, val text: String, val lineIndex: Int) : MarkdownBlock
        data class Checkbox(val checked: Boolean, val text: String, val lineIndex: Int) : MarkdownBlock
        data class Quote(val text: String, val lineIndex: Int) : MarkdownBlock
        data class BulletItem(val text: String, val lineIndex: Int) : MarkdownBlock
        data class CodeBlock(val code: String, val language: String, val startLineIndex: Int) : MarkdownBlock
        data class Paragraph(val text: String, val lineIndex: Int) : MarkdownBlock
        data object Divider : MarkdownBlock
    }

    enum class DiffLineType {
        UNCHANGED,
        ADDED,
        REMOVED
    }

    data class DiffLine(
        val type: DiffLineType,
        val text: String,
        val oldLineNumber: Int? = null,
        val newLineNumber: Int? = null
    )

    fun extractWikiLinks(markdown: String): List<String> {
        if (markdown.isBlank()) return emptyList()
        return wikiLinkRegex.findAll(markdown)
            .map { it.groupValues[1].trim() }
            .filter { it.isNotEmpty() }
            .distinctBy { it.lowercase() }
            .toList()
    }

    fun detectWikiAutoComplete(text: String, cursorPosition: Int): WikiAutoCompleteContext? {
        if (text.isEmpty() || cursorPosition < 2 || cursorPosition > text.length) return null
        val beforeCursor = text.substring(0, cursorPosition)
        val lastOpen = beforeCursor.lastIndexOf("[[")
        if (lastOpen == -1) return null

        val between = beforeCursor.substring(lastOpen + 2)
        if (between.contains("]]") || between.contains("\n") || between.contains("[")) {
            return null
        }

        return WikiAutoCompleteContext(
            query = between.trimStart(),
            openBracketIndex = lastOpen,
            cursorIndex = cursorPosition
        )
    }

    fun applyWikiAutoComplete(
        text: String,
        context: WikiAutoCompleteContext,
        selectedTitle: String
    ): Pair<String, Int> {
        val safeStart = context.openBracketIndex.coerceIn(0, text.length)
        val safeEnd = context.cursorIndex.coerceIn(safeStart, text.length)
        val prefix = text.substring(0, safeStart)
        val suffix = text.substring(safeEnd)
        val cleanSuffix = if (suffix.startsWith("]]")) suffix.substring(2) else suffix
        val replacement = "[[${selectedTitle.trim()}]]"
        val newText = prefix + replacement + cleanSuffix
        val newCursor = (prefix.length + replacement.length).coerceAtMost(newText.length)
        return newText to newCursor
    }

    fun toggleCheckboxAtLine(markdown: String, lineIndex: Int): String {
        val lines = markdown.lines().toMutableList()
        if (lineIndex !in lines.indices) return markdown
        val line = lines[lineIndex]
        val match = checkboxLineRegex.matchEntire(line) ?: return markdown
        val prefix = match.groupValues[1]
        val currentState = match.groupValues[2]
        val middle = match.groupValues[3]
        val rest = match.groupValues[4]
        val nextState = if (currentState.equals("x", ignoreCase = true)) " " else "x"
        lines[lineIndex] = "$prefix$nextState$middle$rest"
        return lines.joinToString("\n")
    }

    fun insertMarkdownSnippet(
        currentText: String,
        selectionStart: Int,
        selectionEnd: Int,
        snippetType: SnippetType
    ): Pair<String, Int> {
        val start = minOf(selectionStart, selectionEnd).coerceIn(0, currentText.length)
        val end = maxOf(selectionStart, selectionEnd).coerceIn(0, currentText.length)
        val before = currentText.substring(0, start)
        val selected = currentText.substring(start, end)
        val after = currentText.substring(end)
        val needsLeadingNewline = before.isNotEmpty() && !before.endsWith("\n")

        return when (snippetType) {
            SnippetType.HEADING_1 -> {
                val prefix = if (needsLeadingNewline) "\n# " else "# "
                val updated = before + prefix + selected + after
                updated to (before.length + prefix.length + selected.length)
            }
            SnippetType.HEADING_2 -> {
                val prefix = if (needsLeadingNewline) "\n## " else "## "
                val updated = before + prefix + selected + after
                updated to (before.length + prefix.length + selected.length)
            }
            SnippetType.CHECKBOX -> {
                val prefix = if (needsLeadingNewline) "\n- [ ] " else "- [ ] "
                val updated = before + prefix + selected + after
                updated to (before.length + prefix.length + selected.length)
            }
            SnippetType.QUOTE -> {
                val prefix = if (needsLeadingNewline) "\n> " else "> "
                val updated = before + prefix + selected + after
                updated to (before.length + prefix.length + selected.length)
            }
            SnippetType.CODE_BLOCK -> {
                val lead = if (needsLeadingNewline) "\n```\n" else "```\n"
                val body = selected.ifEmpty { "" }
                val tail = "\n```\n"
                val updated = before + lead + body + tail + after
                updated to (before.length + lead.length + body.length)
            }
            SnippetType.BOLD -> {
                val body = selected.ifEmpty { "metin" }
                val wrapped = "**$body**"
                val updated = before + wrapped + after
                updated to (before.length + wrapped.length)
            }
            SnippetType.WIKI_LINK -> {
                if (selected.isNotEmpty()) {
                    val wrapped = "[[$selected]]"
                    val updated = before + wrapped + after
                    updated to (before.length + wrapped.length)
                } else {
                    val trigger = "[["
                    val updated = before + trigger + after
                    updated to (before.length + trigger.length)
                }
            }
        }
    }

    enum class SnippetType {
        HEADING_1,
        HEADING_2,
        CHECKBOX,
        QUOTE,
        CODE_BLOCK,
        BOLD,
        WIKI_LINK
    }

    fun parseBlocks(markdown: String): List<MarkdownBlock> {
        if (markdown.isBlank()) return emptyList()
        val lines = markdown.lines()
        val blocks = mutableListOf<MarkdownBlock>()
        var i = 0

        while (i < lines.size) {
            val rawLine = lines[i]
            val trimmed = rawLine.trim()

            if (trimmed.startsWith("```")) {
                val language = trimmed.removePrefix("```").trim()
                val startLine = i
                i++
                val codeLines = mutableListOf<String>()
                while (i < lines.size && !lines[i].trim().startsWith("```")) {
                    codeLines.add(lines[i])
                    i++
                }
                blocks.add(
                    MarkdownBlock.CodeBlock(
                        code = codeLines.joinToString("\n"),
                        language = language,
                        startLineIndex = startLine
                    )
                )
                i++
                continue
            }

            if (trimmed == "---" || trimmed == "***") {
                blocks.add(MarkdownBlock.Divider)
                i++
                continue
            }

            val checkboxMatch = checkboxLineRegex.matchEntire(rawLine)
            if (checkboxMatch != null) {
                val isChecked = checkboxMatch.groupValues[2].equals("x", ignoreCase = true)
                val itemText = checkboxMatch.groupValues[4]
                blocks.add(
                    MarkdownBlock.Checkbox(
                        checked = isChecked,
                        text = itemText,
                        lineIndex = i
                    )
                )
                i++
                continue
            }

            when {
                trimmed.startsWith("### ") -> {
                    blocks.add(MarkdownBlock.Heading(3, trimmed.removePrefix("### ").trim(), i))
                }
                trimmed.startsWith("## ") -> {
                    blocks.add(MarkdownBlock.Heading(2, trimmed.removePrefix("## ").trim(), i))
                }
                trimmed.startsWith("# ") -> {
                    blocks.add(MarkdownBlock.Heading(1, trimmed.removePrefix("# ").trim(), i))
                }
                trimmed.startsWith("> ") || trimmed == ">" -> {
                    blocks.add(MarkdownBlock.Quote(trimmed.removePrefix(">").trimStart(), i))
                }
                trimmed.startsWith("- ") || trimmed.startsWith("* ") -> {
                    blocks.add(MarkdownBlock.BulletItem(trimmed.substring(2).trim(), i))
                }
                trimmed.isEmpty() -> {
                    // Empty line spacing is naturally handled between blocks
                }
                else -> {
                    blocks.add(MarkdownBlock.Paragraph(rawLine, i))
                }
            }
            i++
        }

        return blocks
    }

    fun buildInlineAnnotatedString(
        text: String,
        linkColor: Color,
        codeBackground: Color,
        codeTextColor: Color,
        strikethrough: Boolean = false
    ): AnnotatedString {
        return buildAnnotatedString {
            if (strikethrough) {
                pushStyle(SpanStyle(textDecoration = TextDecoration.LineThrough))
            }

            var lastIndex = 0
            for (match in inlineTokenRegex.findAll(text)) {
                if (match.range.first > lastIndex) {
                    append(text.substring(lastIndex, match.range.first))
                }
                val token = match.value
                when {
                    token.startsWith("[[") && token.endsWith("]]") -> {
                        val targetTitle = token.substring(2, token.length - 2).trim()
                        pushStringAnnotation(tag = WIKI_LINK_TAG, annotation = targetTitle)
                        withStyle(
                            SpanStyle(
                                color = linkColor,
                                fontWeight = FontWeight.SemiBold,
                                textDecoration = TextDecoration.Underline
                            )
                        ) {
                            append("[[$targetTitle]]")
                        }
                        pop()
                    }
                    token.startsWith("`") && token.endsWith("`") && token.length >= 2 -> {
                        val codeContent = token.substring(1, token.length - 1)
                        withStyle(
                            SpanStyle(
                                fontFamily = FontFamily.Monospace,
                                background = codeBackground,
                                color = codeTextColor,
                                fontSize = 13.sp
                            )
                        ) {
                            append(" $codeContent ")
                        }
                    }
                    token.startsWith("**") && token.endsWith("**") && token.length >= 4 -> {
                        val boldContent = token.substring(2, token.length - 2)
                        withStyle(SpanStyle(fontWeight = FontWeight.Bold)) {
                            append(boldContent)
                        }
                    }
                    token.startsWith("*") && token.endsWith("*") && token.length >= 2 -> {
                        val italicContent = token.substring(1, token.length - 1)
                        withStyle(SpanStyle(fontStyle = FontStyle.Italic)) {
                            append(italicContent)
                        }
                    }
                    else -> append(token)
                }
                lastIndex = match.range.last + 1
            }

            if (lastIndex < text.length) {
                append(text.substring(lastIndex))
            }

            if (strikethrough) {
                pop()
            }
        }
    }

    fun computeLineDiff(oldText: String, newText: String): List<DiffLine> {
        val oldLines = if (oldText.isEmpty()) emptyList() else oldText.lines()
        val newLines = if (newText.isEmpty()) emptyList() else newText.lines()

        val n = oldLines.size
        val m = newLines.size

        // Guard against huge matrices on mobile by using a sliding window fallback if very large
        if (n * m > 250_000) {
            return computeSimpleFallbackDiff(oldLines, newLines)
        }

        val dp = Array(n + 1) { IntArray(m + 1) }
        for (i in n - 1 downTo 0) {
            for (j in m - 1 downTo 0) {
                if (oldLines[i] == newLines[j]) {
                    dp[i][j] = 1 + dp[i + 1][j + 1]
                } else {
                    dp[i][j] = maxOf(dp[i + 1][j], dp[i][j + 1])
                }
            }
        }

        val result = mutableListOf<DiffLine>()
        var i = 0
        var j = 0
        while (i < n && j < m) {
            if (oldLines[i] == newLines[j]) {
                result.add(
                    DiffLine(
                        type = DiffLineType.UNCHANGED,
                        text = oldLines[i],
                        oldLineNumber = i + 1,
                        newLineNumber = j + 1
                    )
                )
                i++
                j++
            } else if (dp[i + 1][j] >= dp[i][j + 1]) {
                result.add(
                    DiffLine(
                        type = DiffLineType.REMOVED,
                        text = oldLines[i],
                        oldLineNumber = i + 1,
                        newLineNumber = null
                    )
                )
                i++
            } else {
                result.add(
                    DiffLine(
                        type = DiffLineType.ADDED,
                        text = newLines[j],
                        oldLineNumber = null,
                        newLineNumber = j + 1
                    )
                )
                j++
            }
        }

        while (i < n) {
            result.add(
                DiffLine(
                    type = DiffLineType.REMOVED,
                    text = oldLines[i],
                    oldLineNumber = i + 1,
                    newLineNumber = null
                )
            )
            i++
        }

        while (j < m) {
            result.add(
                DiffLine(
                    type = DiffLineType.ADDED,
                    text = newLines[j],
                    oldLineNumber = null,
                    newLineNumber = j + 1
                )
            )
            j++
        }

        return result
    }

    private fun computeSimpleFallbackDiff(oldLines: List<String>, newLines: List<String>): List<DiffLine> {
        val result = mutableListOf<DiffLine>()
        val maxLen = maxOf(oldLines.size, newLines.size)
        for (idx in 0 until maxLen) {
            val oldLine = oldLines.getOrNull(idx)
            val newLine = newLines.getOrNull(idx)
            when {
                oldLine == newLine && oldLine != null -> {
                    result.add(DiffLine(DiffLineType.UNCHANGED, oldLine, idx + 1, idx + 1))
                }
                oldLine != null && newLine != null -> {
                    result.add(DiffLine(DiffLineType.REMOVED, oldLine, idx + 1, null))
                    result.add(DiffLine(DiffLineType.ADDED, newLine, null, idx + 1))
                }
                oldLine != null -> {
                    result.add(DiffLine(DiffLineType.REMOVED, oldLine, idx + 1, null))
                }
                newLine != null -> {
                    result.add(DiffLine(DiffLineType.ADDED, newLine, null, idx + 1))
                }
            }
        }
        return result
    }
}