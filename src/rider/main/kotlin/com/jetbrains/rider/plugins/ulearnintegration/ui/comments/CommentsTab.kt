package com.jetbrains.rider.plugins.ulearnintegration.ui.comments

import com.intellij.openapi.project.Project
import com.intellij.ui.JBColor
import com.intellij.ui.components.JBLabel
import com.intellij.ui.components.JBScrollPane
import com.intellij.util.ui.JBUI
import com.intellij.util.ui.UIUtil
import com.jetbrains.rd.ide.model.SlideCommentInfo
import com.jetbrains.rd.ide.model.SlideCommentsResponse
import com.jetbrains.rider.plugins.ulearnintegration.application.UlearnEvents
import com.jetbrains.rider.plugins.ulearnintegration.application.UlearnPracticeService
import com.jetbrains.rider.plugins.ulearnintegration.ui.UlearnTab
import com.jetbrains.rider.plugins.ulearnintegration.ui.common.TabContent
import com.jetbrains.rider.plugins.ulearnintegration.ui.common.WidthLimitedPanel
import com.jetbrains.rider.plugins.ulearnintegration.ui.common.keepScroll
import com.jetbrains.rider.plugins.ulearnintegration.ui.common.replyForm
import com.jetbrains.rider.plugins.ulearnintegration.ui.common.verticalStack
import java.awt.BorderLayout
import java.awt.FlowLayout
import java.awt.event.HierarchyEvent
import javax.swing.JButton
import javax.swing.JComponent
import javax.swing.JPanel

class CommentsTab(private val project: Project) : UlearnTab {

    override val title: String = "Комментарии"

    override fun createComponent(): JComponent = component

    private val newCommentForm = replyForm(
        send = { text, onDone -> sendComment(text, onDone) },
        openButtonText = "Оставить комментарий",
    )

    private val statusLabel = JBLabel().apply {
        foreground = UIUtil.getContextHelpForeground()
        border = JBUI.Borders.compound(
            JBUI.Borders.customLine(JBColor.border(), 0, 0, 1, 0),
            JBUI.Borders.empty(6, 4, 8, 4),
        )
    }

    private val cardsList = verticalStack(gap = 10)

    private val listWithHeader = verticalStack(gap = 10).apply {
        border = JBUI.Borders.empty(4, SIDE_PADDING, 10, SIDE_PADDING)
        add(newCommentForm)
        add(statusLabel)
        add(cardsList)
    }

    private val scrollPane = JBScrollPane(WidthLimitedPanel(listWithHeader, JBUI.scale(MAX_WIDTH))).apply {
        border = JBUI.Borders.empty()
    }

    private val moreButton = JButton("Показать ещё").apply { isVisible = false }

    private val component = TabContent(JPanel(BorderLayout()).apply {
        add(scrollPane, BorderLayout.CENTER)
        add(JPanel(FlowLayout(FlowLayout.LEFT, SIDE_PADDING, 8)).apply {
            border = JBUI.Borders.customLine(JBColor.border(), 1, 0, 0, 0)
            add(moreButton)
        }, BorderLayout.SOUTH)
    })

    private var loadedCount = 0
    private var totalCount = 0

    private var requestId = 0

    init {
        moreButton.addActionListener { loadMore() }

        component.addHierarchyListener { e ->
            val showingChanged = (e.changeFlags and HierarchyEvent.SHOWING_CHANGED.toLong()) != 0L
            if (showingChanged && component.isShowing) {
                UlearnEvents.tabShown("comments")
                reload()
            }
        }
    }

    private fun reload() {
        val id = ++requestId
        if (component.isShowingMessage) component.showMessage("Загрузка…") else statusLabel.text = "Загрузка…"
        moreButton.isVisible = false

        UlearnPracticeService.getInstance(project).loadComments(offset = 0, count = PAGE_SIZE) { response ->
            if (id != requestId) return@loadComments
            clearCards()
            handle(response)
            keepScroll(scrollPane, 0)
        }
    }

    private fun loadMore() {
        val id = ++requestId
        moreButton.isEnabled = false

        UlearnPracticeService.getInstance(project).loadComments(offset = loadedCount, count = PAGE_SIZE) { response ->
            if (id != requestId) return@loadComments
            moreButton.isEnabled = true
            val position = scrollPane.verticalScrollBar.value
            handle(response)
            keepScroll(scrollPane, position)
        }
    }

    private fun handle(response: SlideCommentsResponse) {
        if (!response.isSuccess) {
            if (loadedCount == 0) {
                component.showMessage(response.message)
            } else {
                statusLabel.text = response.message
            }
            moreButton.isVisible = loadedCount > 0
            return
        }
        if (response.message.isNotEmpty()) {
            clearCards()
            component.showMessage(response.message)
            moreButton.isVisible = false
            return
        }

        for (comment in response.comments) cardsList.add(createCard(comment))
        loadedCount += response.comments.size
        totalCount = response.totalCount
        cardsList.revalidate()
        cardsList.repaint()

        // Даже без комментариев показываем содержимое, а не сообщение: иначе негде оставить первый
        statusLabel.text = if (totalCount == 0) "Комментариев пока нет" else commentsCountText(totalCount)
        component.showContent()
        moreButton.isVisible = loadedCount < totalCount
    }

    private fun createCard(comment: SlideCommentInfo, showAllReplies: Boolean = false): CommentCard =
        CommentCard(
            comment,
            onReply = { text, onDone -> sendReply(comment.id, text, onDone) },
            showAllRepliesAtStart = showAllReplies,
        )

    private fun sendComment(text: String, onDone: (String?) -> Unit) {
        UlearnPracticeService.getInstance(project).addComment(text) { response ->
            if (!response.isSuccess) {
                onDone(response.message.ifEmpty { "Не удалось отправить комментарий" })
                return@addComment
            }

            UlearnEvents.commentSent()
            onDone(null)
            // Новый комментарий может встать не в начало списка (закреплённые идут первыми),
            // поэтому проще загрузить первую страницу заново
            reload()
        }
    }

    private fun sendReply(commentId: Int, text: String, onDone: (String?) -> Unit) {
        val service = UlearnPracticeService.getInstance(project)
        service.replyToComment(commentId, text) { response ->
            if (!response.isSuccess) {
                onDone(response.message.ifEmpty { "Не удалось отправить ответ" })
                return@replyToComment
            }

            UlearnEvents.commentReplySent()
            onDone(null)

            val index = cardsList.components.indexOfFirst { (it as? CommentCard)?.commentId == commentId }
            if (index < 0) return@replyToComment
            service.loadComments(offset = index, count = 1) { page ->
                val updated = page.comments.firstOrNull()
                if (!page.isSuccess || updated == null || updated.id != commentId) {
                    reload()
                    return@loadComments
                }
                val position = scrollPane.verticalScrollBar.value
                cardsList.remove(index)
                cardsList.add(createCard(updated, showAllReplies = true), index)
                cardsList.revalidate()
                cardsList.repaint()
                keepScroll(scrollPane, position)
            }
        }
    }

    private fun clearCards() {
        cardsList.removeAll()
        loadedCount = 0
        cardsList.revalidate()
        cardsList.repaint()
    }

    private companion object {
        const val PAGE_SIZE = 20
        const val SIDE_PADDING = 20
        const val MAX_WIDTH = 640

        fun commentsCountText(count: Int): String {
            val word = when {
                count % 100 in 11..14 -> "комментариев"
                count % 10 == 1 -> "комментарий"
                count % 10 in 2..4 -> "комментария"
                else -> "комментариев"
            }
            return "$count $word"
        }
    }
}
