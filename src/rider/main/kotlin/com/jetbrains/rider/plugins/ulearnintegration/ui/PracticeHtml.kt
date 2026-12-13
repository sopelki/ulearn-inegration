package com.jetbrains.rider.plugins.ulearnintegration.ui

import com.intellij.openapi.util.text.StringUtil
import com.intellij.ui.ColorUtil
import com.intellij.ui.JBColor
import java.awt.Color

/**
 * Подготовка HTML практики для JEditorPane.
 * Swing понимает урезанный CSS, поэтому часть желаемого делается правкой разметки.
 */
object PracticeHtml {
    const val CODE_BLOCK_CONTRAST = 0.03

    private val PRE_BLOCK =
        Regex("<pre\\b[^>]*>(.*?)</pre\\s*>", setOf(RegexOption.IGNORE_CASE, RegexOption.DOT_MATCHES_ALL))
    private val TAG_OR_TEXT = Regex("(<[^>]*>)|([^<]+)")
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

    /** Правки разметки: переносимые блоки кода и отступы у картинок. */
    fun prepare(html: String): String {
        val withCode = PRE_BLOCK.replace(html) { m ->
            "<div class=\"code\">" + wrapCode(m.groupValues[1]) + "</div>"
        }
        // Теги code в блоках уже убраны, остался только встроенный код
        val padded = INLINE_CODE_OPEN.replace(withCode) { it.value + "&nbsp;" }
            .let { INLINE_CODE_CLOSE.replace(it, "&nbsp;</code>") }
        return IMG_TAG.replace(padded, "<img vspace=\"8\"")
    }

    /** Подсказки: блоки <pre> разворачиваются в обычный текст абзаца. */
    fun prepareHint(html: String): String {
        val plain = PRE_BLOCK.replace(html) { m ->
            // Убираем теги кода и схлопываем переводы строк и отступы в одинарные пробелы
            WHITESPACE.replace(CODE_TAG.replace(m.groupValues[1], "").trim(), " ")
        }
        return prepare(plain)
    }

    /** Стили зависят от текущей темы IDE, поэтому считаются при каждой сборке страницы. */
    fun css(base: Color): String {
//        val border = hex(JBColor.border())
//        val codeBackground = hex(ColorUtil.mix(base, UIUtil.getLabelForeground(), CODE_BLOCK_CONTRAST))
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

    private fun preserveWhitespace(text: String): String =
        text.replace("\t", "    ")
            .replace("\r\n", "\n")
            .split("\n")
            .joinToString("<br>") { line ->
                val indent = line.length - line.trimStart(' ').length
                val rest = SPACE_RUN.replace(line.substring(indent)) { run ->
                    "&nbsp;".repeat(run.value.length - 1) + " "
                }
                "&nbsp;".repeat(indent) + rest
            }

    internal fun highlight(code: String): String {
        // Разбиваем токены по переводам строк, чтобы каждая строка собиралась отдельно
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
                escaped.replace(" ", "&nbsp;")                    // отступ в начале строки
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