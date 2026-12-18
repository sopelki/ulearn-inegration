package com.jetbrains.rider.plugins.ulearnintegration.ui.comments

import com.intellij.icons.AllIcons
import com.intellij.ui.ColorUtil
import com.intellij.ui.JBColor
import com.intellij.ui.components.JBLabel
import com.intellij.util.ui.JBFont
import com.intellij.util.ui.JBUI
import com.intellij.util.ui.UIUtil
import com.jetbrains.rd.ide.model.SlideCommentInfo
import com.jetbrains.rider.plugins.ulearnintegration.ui.practice.PracticeHtml
import com.jetbrains.rider.plugins.ulearnintegration.ui.review.PillLabel
import com.jetbrains.rider.plugins.ulearnintegration.ui.review.RoundedCard
import com.jetbrains.rider.plugins.ulearnintegration.ui.review.cardButton
import com.jetbrains.rider.plugins.ulearnintegration.ui.review.htmlText
import com.jetbrains.rider.plugins.ulearnintegration.ui.review.replyForm
import com.jetbrains.rider.plugins.ulearnintegration.ui.review.verticalStack
import com.jetbrains.rider.plugins.ulearnintegration.ui.user.AvatarView
import java.awt.BorderLayout
import java.awt.FlowLayout
import java.awt.GridBagLayout
import javax.swing.*

fun keepScroll(scroll: JScrollPane, position: Int) {
    SwingUtilities.invokeLater { scroll.verticalScrollBar.value = position }
}

class CommentCard(
    private val comment: SlideCommentInfo,
    onReply: ((text: String, onDone: (error: String?) -> Unit) -> Unit)? = null,
    showAllRepliesAtStart: Boolean = false,
) : RoundedCard(gap = 10) {

    val commentId: Int get() = comment.id

    private var repliesVisible = true
    private var showAllReplies = showAllRepliesAtStart

    private val toggleButton: JButton = cardButton("") {
        repliesVisible = !repliesVisible
        updateReplies()
    }

    private val repliesPanel = verticalStack(gap = 14).apply {
        border = JBUI.Borders.compound(
            JBUI.Borders.customLine(JBColor.border(), 1, 0, 0, 0),
            JBUI.Borders.empty(14, REPLY_INDENT, 0, 0),
        )
    }

    init {
        add(header())
        add(htmlText(PracticeHtml.prepare(comment.html)))
        add(metaLabel(comment.publishTime, comment.likesCount))

        if (comment.replies.isNotEmpty()) {
            add(repliesToggleRow())
            add(repliesPanel)
            updateReplies()
        }
        onReply?.let { add(replyForm(it)) }
    }

    private fun header(): JComponent = JPanel(BorderLayout()).apply {
        isOpaque = false
        add(author(comment.authorName, comment.authorAvatarUrl, AVATAR_SIZE, JBFont.label().biggerOn(2f).asBold()),
            BorderLayout.WEST)
        if (comment.isPinned) {
            val pin = PillLabel("Закреплён", ColorUtil.mix(background(), UIUtil.getLabelForeground(), 0.08))
            pin.icon = AllIcons.General.Pin
            pin.foreground = UIUtil.getContextHelpForeground()
            add(JPanel(GridBagLayout()).apply {
                isOpaque = false
                add(pin)
            }, BorderLayout.EAST)
        }
    }

    private fun repliesToggleRow(): JComponent = JPanel(FlowLayout(FlowLayout.LEFT, 0, 0)).apply {
        isOpaque = false
        add(toggleButton)
        add(JBLabel(repliesCountText(comment.replies.size)).apply {
            font = JBFont.label().asBold()
            foreground = JBUI.CurrentTheme.Link.Foreground.ENABLED
            border = JBUI.Borders.emptyLeft(12)
        })
    }

    private fun updateReplies() {
        val scroll = SwingUtilities.getAncestorOfClass(JScrollPane::class.java, this) as? JScrollPane
        val position = scroll?.verticalScrollBar?.value
        rebuildReplies()
        if (scroll != null && position != null) keepScroll(scroll, position)
    }

    private fun rebuildReplies() {
        toggleButton.text = if (repliesVisible) "Скрыть ответы" else "Показать ответы"
        repliesPanel.isVisible = repliesVisible
        repliesPanel.removeAll()

        val replies = comment.replies
        val shown = if (showAllReplies) replies.toList() else replies.take(FIRST_REPLIES)
        for (reply in shown) {
            repliesPanel.add(verticalStack(gap = 6).apply {
                add(author(reply.authorName, reply.authorAvatarUrl, REPLY_AVATAR_SIZE, JBFont.label().biggerOn(1f).asBold()))
                add(htmlText(PracticeHtml.prepare(reply.html)))
                add(metaLabel(reply.publishTime, reply.likesCount))
            })
        }
        if (!showAllReplies && replies.size > FIRST_REPLIES) {
            val showAllButton = cardButton("Показать все ответы") {
                showAllReplies = true
                updateReplies()
            }
            repliesPanel.add(JPanel(FlowLayout(FlowLayout.LEFT, 0, 0)).apply {
                isOpaque = false
                add(showAllButton)
            })
        }
        revalidate()
        repaint()
    }

    private companion object {
        const val FIRST_REPLIES = 2
        const val REPLY_INDENT = 40
        const val AVATAR_SIZE = 32
        const val REPLY_AVATAR_SIZE = 24

        fun author(name: String, avatarUrl: String?, avatarSize: Int, nameFont: JBFont): JComponent =
            JPanel(BorderLayout(JBUI.scale(10), 0)).apply {
                isOpaque = false
                add(AvatarView(name, avatarUrl, avatarSize), BorderLayout.WEST)
                add(JBLabel(name).apply { font = nameFont }, BorderLayout.CENTER)
            }

        fun metaLabel(time: String, likes: Int): JComponent = JBLabel("$time     ♡ $likes").apply {
            foreground = UIUtil.getContextHelpForeground()
        }

        fun repliesCountText(count: Int): String {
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
