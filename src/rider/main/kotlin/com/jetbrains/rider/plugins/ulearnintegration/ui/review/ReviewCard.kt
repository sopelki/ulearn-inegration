package com.jetbrains.rider.plugins.ulearnintegration.ui.review

import com.intellij.openapi.util.text.StringUtil
import com.intellij.ui.JBColor
import com.intellij.ui.components.JBLabel
import com.intellij.util.ui.JBFont
import com.intellij.util.ui.JBUI
import com.intellij.util.ui.UIUtil
import com.jetbrains.rd.ide.model.ReviewComment
import com.jetbrains.rider.plugins.ulearnintegration.ui.practice.PracticeHtml
import com.jetbrains.rider.plugins.ulearnintegration.ui.user.AvatarView
import java.awt.BorderLayout
import java.awt.Dimension
import java.awt.GridBagLayout
import javax.swing.JComponent
import javax.swing.JPanel

class ReviewCard(
    review: ReviewComment,
    onShowInCode: (() -> Unit)?,
    showCode: Boolean = false,
    onReply: ((text: String, onDone: (error: String?) -> Unit) -> Unit)? = null,
    private val onLayoutChanged: (() -> Unit)? = null,
    rounded: Boolean = true,
) : RoundedCard(gap = 8, rounded = rounded) {

    init {
        add(authorHeader(
            name = ReviewCodeViewer.authorName(review),
            avatarUrl = review.author?.avatarUrl,
            time = review.addingTime,
            avatarSize = AVATAR_SIZE,
            nameFont = JBFont.label().biggerOn(1f).asBold(),
        ))
        add(htmlText(PracticeHtml.prepare(review.renderedComment)))

        onShowInCode?.let { action ->
            add(linesRow(review, action))
            if (showCode && review.codeFragment.isNotBlank()) {
                val code = "<pre><code>${StringUtil.escapeXmlEntities(review.codeFragment)}</code></pre>"
                add(htmlText(PracticeHtml.prepare(code)))
            }
        }

        if (review.comments.isNotEmpty()) add(replies(review))
        onReply?.let { add(replyForm(it, onLayoutChanged)) }
    }

    private fun linesRow(review: ReviewComment, onShowInCode: () -> Unit): JComponent {
        val first = review.startLine + 1
        val last = review.finishLine + 1
        val lines = if (first == last) "Строка $first" else "Строки $first–$last"

        return WrappingRow(
            left = PillLabel(lines, ReviewCodeViewer.ACTIVE_BACKGROUND),
            right = cardButton("Показать в коде") { onShowInCode() },
        )
    }

    // Плашка слева, кнопка справа. Если ширины на обе не хватает,
    // кнопка переезжает на следующую строку под плашку (вместо наложения, как было с BorderLayout)
    private class WrappingRow(
        private val left: JComponent,
        private val right: JComponent,
    ) : JPanel(null) {

        init {
            isOpaque = false
            add(left)
            add(right)
        }

        private fun fitsInOneLine(width: Int): Boolean =
            left.preferredSize.width + JBUI.scale(GAP) + right.preferredSize.width <= width

        override fun getPreferredSize(): Dimension {
            val l = left.preferredSize
            val r = right.preferredSize
            // Пока ширина неизвестна (0), просим место под одну строку
            return if (width == 0 || fitsInOneLine(width)) {
                Dimension(l.width + JBUI.scale(GAP) + r.width, maxOf(l.height, r.height))
            } else {
                Dimension(maxOf(l.width, r.width), l.height + JBUI.scale(GAP) + r.height)
            }
        }

        override fun getMinimumSize(): Dimension =
            Dimension(maxOf(left.preferredSize.width, right.preferredSize.width), 0)

        override fun doLayout() {
            val l = left.preferredSize
            val r = right.preferredSize
            if (fitsInOneLine(width)) {
                val h = maxOf(l.height, r.height)
                left.setBounds(0, (h - l.height) / 2, l.width, l.height)
                right.setBounds(width - r.width, (h - r.height) / 2, r.width, r.height)
            } else {
                left.setBounds(0, 0, l.width, l.height)
                right.setBounds(0, l.height + JBUI.scale(GAP), r.width, r.height)
            }
        }

        companion object {
            private const val GAP = 8
        }
    }

    private fun replies(review: ReviewComment): JComponent {
        val list = verticalStack(gap = 12).apply {
            border = JBUI.Borders.empty(8, 20, 0, 0)
            add(JBLabel(repliesTitle(review.comments.size)).apply {
                foreground = JBColor.namedColor("Link.activeForeground", JBColor.BLUE)
                font = JBFont.small()
            })
            for (reply in review.comments) {
                add(verticalStack(gap = 6).apply {
                    add(authorHeader(
                        name = reply.author.visibleName,
                        avatarUrl = reply.author.avatarUrl,
                        time = reply.publishTime,
                        avatarSize = REPLY_AVATAR_SIZE,
                        nameFont = JBFont.label().asBold(),
                    ))
                    add(htmlText(PracticeHtml.prepare(reply.renderedText)))
                })
            }
        }
        return verticalStack().apply {
            border = JBUI.Borders.customLineTop(JBColor.border())
            add(list)
        }
    }

    private companion object {
        const val AVATAR_SIZE = 32
        const val REPLY_AVATAR_SIZE = 24

        fun authorHeader(name: String, avatarUrl: String?, time: String, avatarSize: Int, nameFont: JBFont): JComponent {
            val texts = verticalStack(gap = 0).apply {
                add(JBLabel(name).apply { font = nameFont })
                if (time.isNotEmpty()) {
                    add(JBLabel(time).apply {
                        font = JBFont.small()
                        foreground = UIUtil.getContextHelpForeground()
                    })
                }
            }
            val avatar = JPanel(GridBagLayout()).apply {
                isOpaque = false
                add(AvatarView(name, avatarUrl, avatarSize))
            }
            return JPanel(BorderLayout(JBUI.scale(10), 0)).apply {
                isOpaque = false
                add(avatar, BorderLayout.WEST)
                add(texts, BorderLayout.CENTER)
            }
        }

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
