package com.jetbrains.rider.plugins.ulearnintegration.ui.practice

import com.intellij.openapi.util.text.StringUtil
import com.intellij.ui.ColorUtil
import com.intellij.ui.JBColor
import com.jetbrains.rider.plugins.ulearnintegration.ui.review.CSharpHighlighter
import java.awt.Color

object PracticeHtml {
    const val CODE_BLOCK_CONTRAST = 0.03

    private val PRE_BLOCK =
        Regex("<pre\\b[^>]*>(.*?)</pre\\s*>", setOf(RegexOption.IGNORE_CASE, RegexOption.DOT_MATCHES_ALL))
    private val LEADING_NEWLINES = Regex("^((?:<[^>]+>)*)[\\r\\n]+")
    private val TRAILING_NEWLINES = Regex("[\\r\\n]+(?=(?:</[^>]+>)*\\s*$)")
    private val SPACE_RUN = Regex(" {2,}")
    private val IMG_TAG = Regex("<img\\b", RegexOption.IGNORE_CASE)
    private val CODE_TAG = Regex("</?code\\b[^>]*>", RegexOption.IGNORE_CASE)
    private val INLINE_CODE_OPEN = Regex("<code\\b[^>]*>", RegexOption.IGNORE_CASE)
    private val INLINE_CODE_CLOSE = Regex("</code\\s*>", RegexOption.IGNORE_CASE)
    private val INLINE_CODE_TEXT = JBColor(Color(0xC7254E), Color(0xE388A1))
    private val INLINE_CODE_BACKGROUND = JBColor(Color(0xFBEAF0), Color(0x38252E))
    private val WHITESPACE = Regex("\\s+")
    private val ANY_TAG = Regex("<[^>]*>")

    fun prepare(html: String): String {
        val withCode = PRE_BLOCK.replace(html) { m ->
            "<div class=\"code\">" + wrapCode(m.groupValues[1]) + "</div>"
        }
        val padded = INLINE_CODE_OPEN.replace(withCode) { it.value + "&nbsp;" }
            .let { INLINE_CODE_CLOSE.replace(it, "&nbsp;</code>") }
        return IMG_TAG.replace(padded, "<img vspace=\"8\"")
    }

    fun prepareHint(html: String): String {
        val plain = PRE_BLOCK.replace(html) { m ->
            WHITESPACE.replace(CODE_TAG.replace(m.groupValues[1], "").trim(), " ")
        }
        return prepare(plain)
    }

    fun css(): String {
        val inlineBackground = hex(INLINE_CODE_BACKGROUND)
        val inlineText = hex(INLINE_CODE_TEXT)
        return """
        p  { margin-top: 0px; margin-bottom: 10px; }
        li { margin-bottom: 4px; }
        h1, h2, h3 { margin-top: 14px; margin-bottom: 6px; }
        div.code { margin-top: 4px; margin-bottom: 12px; padding: 6px; }
        code { color: $inlineText; background-color: $inlineBackground; }
    """.trimIndent()
    }

    private fun hex(color: Color) = "#" + ColorUtil.toHex(color)

    private fun wrapCode(inner: String): String {
        val trimmed = inner
            .replace(LEADING_NEWLINES) { it.groupValues[1] }
            .replace(TRAILING_NEWLINES, "")
        val plain = StringUtil.unescapeXmlEntities(ANY_TAG.replace(trimmed, ""))
            .replace("&nbsp;", " ")
            .replace("\r\n", "\n")
            .replace("\t", "    ")
        return highlight(plain)
    }

    internal fun highlight(code: String): String {
        val lines = mutableListOf(mutableListOf<CSharpHighlighter.Token>())
        for (t in CSharpHighlighter.tokenize(code)) {
            t.text.split("\n").forEachIndexed { i, part ->
                if (i > 0) lines.add(mutableListOf())
                if (part.isNotEmpty()) lines.last().add(CSharpHighlighter.Token(part, t.kind))
            }
        }
        return lines.joinToString("<br>") { renderLine(it) }
    }

    private fun renderLine(tokens: List<CSharpHighlighter.Token>): String = buildString {
        var atStart = true
        for (t in tokens) {
            val escaped = t.text.replace("&", "&amp;").replace("<", "&lt;").replace(">", "&gt;")
            val text = if (atStart && t.text.isBlank()) {
                escaped.replace(" ", "&nbsp;")
            } else {
                SPACE_RUN.replace(escaped) { "&nbsp;".repeat(it.value.length - 1) + " " }
            }
            atStart = false
            val color = CSharpHighlighter.color(t.kind)
            if (color == null) append(text) else append("<font color=\"").append(hex(color)).append("\">").append(text)
                .append("</font>")
        }
    }
}