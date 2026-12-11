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
 * Карточка одного замечания ревью, по виду как карточки комментариев.
 *
 * Во вкладке «Ревью» ([onShowInCode] передан): автор, текст, строка «Строки 11–25» с кнопкой «Показать в коде»,
 * фрагмент кода (только если [showCode]), время, ответы.
 * Во всплывающем окне в редакторе ([onShowInCode] = null): автор, текст, время, ответы.
 * Строк и кода там нет: участок и так подсвечен прямо рядом с окном.
 */
class ReviewCard(
    review: ReviewComment,
    onShowInCode: (() -> Unit)?,
    showCode: Boolean = false,
) : RoundedCard(gap = 6) {

    init {
        add(authorLabel(ReviewCodeViewer.authorName(review), big = true))
        add(htmlText(PracticeHtml.prepare(review.renderedComment)))

        // ?.let: этот блок выполнится, только если onShowInCode не null
        onShowInCode?.let { action ->
            add(linesRow(review, action))
            if (showCode && review.codeFragment.isNotBlank()) {
                // Через PracticeHtml.prepare, как блоки кода в тексте практики: длинные строки переносятся
                val code = "<pre><code>${StringUtil.escapeXmlEntities(review.codeFragment)}</code></pre>"
                add(htmlText(PracticeHtml.prepare(code)))
            }
        }

        timeLabel(review.addingTime)?.let { add(it) }

        if (review.comments.isNotEmpty()) add(replies(review))
    }

    /** «Строки 11–25» слева и кнопка «Показать в коде» справа. */
    private fun linesRow(review: ReviewComment, onShowInCode: () -> Unit): JComponent {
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
            add(JBLabel(repliesTitle(review.comments.size)).apply {
                foreground = JBColor.namedColor("Link.activeForeground", JBColor.BLUE)
            })
            for (reply in review.comments) {
                add(verticalStack(gap = 4).apply {
                    add(authorLabel(reply.author.visibleName, big = false))
                    add(htmlText(PracticeHtml.prepare(reply.renderedText)))
                    timeLabel(reply.publishTime)?.let { add(it) }
                })
            }
        }
        // Разделитель над ответами
        return verticalStack().apply {
            border = JBUI.Borders.customLineTop(JBColor.border())
            add(list)
        }
    }

    // companion object: аналог static в C#
    private companion object {
        fun authorLabel(name: String, big: Boolean): JComponent {
            val font = if (big) JBFont.label().biggerOn(2f).asBold() else JBFont.label().asBold()
            return JBLabel(name).apply { this.font = font }
        }

        /** Серая подпись со временем; null, если время неизвестно. */
        fun timeLabel(time: String): JComponent? =
            if (time.isEmpty()) null else JBLabel(time).apply { foreground = UIUtil.getContextHelpForeground() }

        // 1 ответ, 2 ответа, 5 ответов, 11 ответов, 21 ответ
        fun repliesTitle(count: Int): String {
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
