package com.jetbrains.rider.plugins.ulearnintegration.ui

import com.intellij.openapi.util.text.StringUtil
import com.intellij.ui.JBColor
import com.intellij.ui.components.JBLabel
import com.intellij.util.ui.JBFont
import com.intellij.util.ui.JBUI
import com.intellij.util.ui.UIUtil
import com.jetbrains.rd.ide.model.ReviewComment
import java.awt.BorderLayout
import javax.swing.JButton
import javax.swing.JComponent
import javax.swing.JPanel

/**
 * Карточка одного замечания ревью, по виду как карточки комментариев:
 * шапка («Строка 13» и кнопка), фрагмент кода, автор, текст, серая дата под текстом, ниже ответы с отступом.
 *
 * [onShowInCode] - что делать по кнопке «Показать в коде». null: это всплывающее окно в редакторе,
 * тогда нет ни кнопки, ни шапки со строками, ни фрагмента кода: код и так подсвечен прямо под окном.
 */
class ReviewCard(review: ReviewComment, onShowInCode: (() -> Unit)?) : RoundedCard(gap = 6) {

    init {
        if (onShowInCode != null) add(header(review, onShowInCode))

        if (onShowInCode != null && review.codeFragment.isNotBlank()) {
            // Через PracticeHtml.prepare, как блоки кода в тексте практики: длинные строки переносятся
            val code = "<pre><code>${StringUtil.escapeXmlEntities(review.codeFragment)}</code></pre>"
            add(htmlText(PracticeHtml.prepare(code)))
        }

        add(message(ReviewCodeViewer.authorName(review), review.renderedComment, review.addingTime, bigAuthor = true))

        if (review.comments.isNotEmpty()) add(replies(review))
    }

    private fun header(review: ReviewComment, onShowInCode: () -> Unit): JComponent {
        // На сервере строки считаются с нуля, а в редакторе с единицы
        val first = review.startLine + 1
        val last = review.finishLine + 1
        val lines = if (first == last) "Строка $first" else "Строки $first–$last"

        return JPanel(BorderLayout()).apply {
            isOpaque = false
            add(JBLabel(lines).apply { foreground = UIUtil.getContextHelpForeground() }, BorderLayout.WEST)
            add(JButton("Показать в коде").apply { addActionListener { onShowInCode() } }, BorderLayout.EAST)
        }
    }

    private fun replies(review: ReviewComment): JComponent {
        val list = verticalStack(gap = 10).apply {
            // Отступ слева, как у ответов на макете
            border = JBUI.Borders.empty(4, 24, 0, 0)
            add(JBLabel(repliesTitle(review.comments.size)).apply { foreground = JBColor.namedColor("Link.activeForeground", JBColor.BLUE) })
            for (reply in review.comments) {
                add(message(reply.author.visibleName, reply.renderedText, reply.publishTime, bigAuthor = false))
            }
        }
        // Разделитель над ответами
        return verticalStack().apply {
            border = JBUI.Borders.customLineTop(JBColor.border())
            add(list)
        }
    }

    // companion object: аналог static в C#
    companion object {
        /** Автор, текст (HTML с сервера), серая дата под текстом. */
        fun message(author: String, html: String, time: String, bigAuthor: Boolean): JComponent =
            verticalStack(gap = 4).apply {
                val authorFont = if (bigAuthor) JBFont.label().biggerOn(2f).asBold() else JBFont.label().asBold()
                add(JBLabel(author).apply { font = authorFont })
                add(htmlText(PracticeHtml.prepare(html)))
                if (time.isNotEmpty()) add(JBLabel(time).apply { foreground = UIUtil.getContextHelpForeground() })
            }

        // 1 ответ, 2 ответа, 5 ответов, 11 ответов, 21 ответ
        private fun repliesTitle(count: Int): String {
            val word = when {
                count % 100 in 11..14 -> "ответов"
                count % 10 == 1 -> "ответ"
                count % 10 in 2..4 -> "ответа"
                else -> "ответов"
            }
            return "$count $word"
        }
    }
}
