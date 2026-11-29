package com.jetbrains.rider.plugins.ulearnintegration.ui

import com.intellij.ui.ColorUtil
import com.intellij.ui.JBColor
import com.intellij.util.ui.UIUtil
import java.awt.Color

/**
 * Подготовка HTML практики для JEditorPane.
 * Swing понимает урезанный CSS, поэтому часть желаемого делается правкой разметки.
 */
object PracticeHtml {

    private val PRE_BLOCK =
        Regex("<pre\\b[^>]*>(.*?)</pre\\s*>", setOf(RegexOption.IGNORE_CASE, RegexOption.DOT_MATCHES_ALL))
    private val TAG_OR_TEXT = Regex("(<[^>]*>)|([^<]+)")
    private val LEADING_NEWLINES = Regex("^((?:<[^>]+>)*)[\\r\\n]+")
    private val TRAILING_NEWLINES = Regex("[\\r\\n]+(?=(?:</[^>]+>)*\\s*$)")
    private val SPACE_RUN = Regex(" {2,}")
    private val IMG_TAG = Regex("<img\\b", RegexOption.IGNORE_CASE)

    /** Правки разметки: переносимые блоки кода и отступы у картинок. */
    fun prepare(html: String): String {
        val withCode = PRE_BLOCK.replace(html) { m ->
            "<div class=\"code\">" + wrapCode(m.groupValues[1]) + "</div>"
        }
        return IMG_TAG.replace(withCode, "<img vspace=\"8\"")
    }

    /** Стили зависят от текущей темы IDE, поэтому считаются при каждой сборке страницы. */
    fun css(): String {
        val border = hex(JBColor.border())
        val codeBackground = hex(UIUtil.getTextFieldBackground())
        return """
            p  { margin-top: 0px; margin-bottom: 10px; }
            li { margin-bottom: 4px; }
            h1, h2, h3 { margin-top: 14px; margin-bottom: 6px; }
            div.code { margin-top: 4px; margin-bottom: 12px; padding: 6px;
                       border: 1px solid $border; background-color: $codeBackground; }
        """.trimIndent()
    }

    private fun hex(color: Color) = "#" + ColorUtil.toHex(color)

    private fun wrapCode(inner: String): String {
        val trimmed = inner
            .replace(LEADING_NEWLINES) { it.groupValues[1] }   // первый перевод строки после <pre> браузеры игнорируют
            .replace(TRAILING_NEWLINES, "")                    // и пустая строка перед </pre> не нужна
        // Режем на теги и текст: пробелы и переводы строк правим только в тексте, не внутри тегов
        return TAG_OR_TEXT.replace(trimmed) { m ->
            val tag = m.groupValues[1]
            if (tag.isNotEmpty()) tag else preserveWhitespace(m.groupValues[2])
        }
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
}