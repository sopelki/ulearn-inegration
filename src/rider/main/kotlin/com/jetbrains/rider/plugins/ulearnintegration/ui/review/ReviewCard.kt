package com.jetbrains.rider.plugins.ulearnintegration.ui.review

import com.intellij.openapi.util.text.StringUtil
import com.intellij.ui.JBColor
import com.intellij.ui.components.JBLabel
import com.intellij.util.ui.JBFont
import com.intellij.util.ui.JBUI
import com.intellij.util.ui.UIUtil
import com.jetbrains.rd.ide.model.ReviewComment
import com.jetbrains.rider.plugins.ulearnintegration.ui.common.AvatarView
import com.jetbrains.rider.plugins.ulearnintegration.ui.common.PillLabel
import com.jetbrains.rider.plugins.ulearnintegration.ui.common.RoundedCard
import com.jetbrains.rider.plugins.ulearnintegration.ui.common.cardButton
import com.jetbrains.rider.plugins.ulearnintegration.ui.common.htmlText
import com.jetbrains.rider.plugins.ulearnintegration.ui.common.replyForm
import com.jetbrains.rider.plugins.ulearnintegration.ui.common.verticalStack
import com.jetbrains.rider.plugins.ulearnintegration.ui.practice.PracticeHtml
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
    copyable: Boolean = false,
) : RoundedCard(gap = 8, rounded = rounded) {

    init {
        val header = authorHeader(
            name = ReviewCodeViewer.authorName(review),
            avatarUrl = review.author?.avatarUrl,
            time = review.addingTime,
            avatarSize = AVATAR_SIZE,
            nameFont = JBFont.label().biggerOn(1f).asBold(),
        )
        add(if (copyable) withCopyIcon(header, review) else header)
        add(htmlText(PracticeHtml.prepare(review.renderedComment)))

        onShowInCode?.let { action ->
            add(linesRow(review, action))
            if (showCode && review.codeFragment.isNotBlank()) {
                val code = "<pre><code>${StringUtil.escapeXmlEntities(review.codeFragment)}</code></pre>"
                add(htmlText(PracticeHtml.prepare(code)))
            }
        }

        if (review.comments.isNotEmpty()) add(replies(review))
        // Замечания бота (у них нет автора) ответов не принимают
        val isBotReview = review.author == null
        if (!isBotReview) onReply?.let { add(replyForm(it, onLayoutChanged)) }
    }

    // Шапка с автором, а в правом верхнем углу маленькая иконка «Копировать замечание»
    private fun withCopyIcon(header: JComponent, review: ReviewComment): JComponent {
        val corner = JPanel(BorderLayout()).apply {
            isOpaque = false
            add(copyIconButton("Копировать замечание") { ReviewCopyText.of(review) }, BorderLayout.NORTH)
        }
        return JPanel(BorderLayout(JBUI.scale(8), 0)).apply {
            isOpaque = false
            add(header, BorderLayout.CENTER)
            add(corner, BorderLayout.EAST)
        }
    }

    private fun linesRow(review: ReviewComment, onShowInCode: () -> Unit): JComponent =
        WrappingRow(
            left = PillLabel(ReviewCopyText.linesText(review), ReviewCodeViewer.ACTIVE_BACKGROUND),
            right = cardButton("Показать в коде") { onShowInCode() },
        )

    // Плашка слева, кнопка справа. Если ширины на всё не хватает,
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
            val leftSize = left.preferredSize
            val rightSize = right.preferredSize
            // Пока ширина неизвестна (0), просим место под одну строку
            return if (width == 0 || fitsInOneLine(width)) {
                Dimension(
                    leftSize.width + JBUI.scale(GAP) + rightSize.width,
                    maxOf(leftSize.height, rightSize.height),
                )
            } else {
                Dimension(
                    maxOf(leftSize.width, rightSize.width),
                    leftSize.height + JBUI.scale(GAP) + rightSize.height,
                )
            }
        }

        override fun getMinimumSize(): Dimension =
            Dimension(maxOf(left.preferredSize.width, right.preferredSize.width), 0)

        override fun doLayout() {
            val leftSize = left.preferredSize
            val rightSize = right.preferredSize
            if (fitsInOneLine(width)) {
                val rowHeight = maxOf(leftSize.height, rightSize.height)
                left.setBounds(0, (rowHeight - leftSize.height) / 2, leftSize.width, leftSize.height)
                right.setBounds(
                    width - rightSize.width, (rowHeight - rightSize.height) / 2, rightSize.width, rightSize.height
                )
            } else {
                left.setBounds(0, 0, leftSize.width, leftSize.height)
                right.setBounds(0, leftSize.height + JBUI.scale(GAP), rightSize.width, rightSize.height)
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
