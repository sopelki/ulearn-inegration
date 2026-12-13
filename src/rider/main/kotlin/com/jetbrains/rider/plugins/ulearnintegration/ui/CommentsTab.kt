package com.jetbrains.rider.plugins.ulearnintegration.ui

import com.intellij.openapi.project.Project
import com.intellij.ui.JBColor
import com.intellij.ui.components.JBLabel
import com.intellij.ui.components.JBScrollPane
import com.intellij.util.ui.JBUI
import com.intellij.util.ui.UIUtil
import com.jetbrains.rd.ide.model.SlideCommentInfo
import com.jetbrains.rd.ide.model.SlideCommentsResponse
import com.jetbrains.rider.plugins.ulearnintegration.UlearnEvents
import com.jetbrains.rider.plugins.ulearnintegration.UlearnPracticeService
import java.awt.BorderLayout
import java.awt.FlowLayout
import java.awt.event.HierarchyEvent
import javax.swing.JButton
import javax.swing.JComponent
import javax.swing.JPanel

/**
 * Вкладка с комментариями под практикой, выбранной в текущем solution (файл .ulearn). Только чтение.
 * Каждый комментарий - отдельная карточка (CommentCard) со своими кнопками ответов.
 */
class CommentsTab(private val project: Project) : UlearnTab {

    override val title: String = "Комментарии"

    override fun createComponent(): JComponent = component

    // Сверху: «Загрузка…», ошибка или «115 комментариев»
    private val statusLabel = JBLabel().apply {
        foreground = UIUtil.getContextHelpForeground()
        // Линия под надписью, как на макете
        border = JBUI.Borders.compound(
            JBUI.Borders.customLine(JBColor.border(), 0, 0, 1, 0),
            JBUI.Borders.empty(8, 0),
        )
    }

    // Карточки друг под другом; «Показать ещё» добавляет новые в конец, уже показанные не трогаем
    private val cardsList = verticalStack(gap = 10)

    private val listWithHeader = verticalStack(gap = 10).apply {
        border = JBUI.Borders.empty(4, SIDE_PADDING, 10, SIDE_PADDING)
        add(statusLabel)
        add(cardsList)
    }

    private val scrollPane = JBScrollPane(WidthLimitedPanel(listWithHeader, JBUI.scale(MAX_WIDTH))).apply {
        border = JBUI.Borders.empty()
    }

    private val moreButton = JButton("Показать ещё").apply { isVisible = false }

    private val component: JComponent = JPanel(BorderLayout()).apply {
        add(scrollPane, BorderLayout.CENTER)
        add(JPanel(FlowLayout(FlowLayout.LEFT, SIDE_PADDING, 8)).apply {
            border = JBUI.Borders.customLine(JBColor.border(), 1, 0, 0, 0)
            add(moreButton)
        }, BorderLayout.SOUTH)
    }

    // Сколько комментариев верхнего уровня уже показано: с этого места догружаем следующую страницу
    private var loadedCount = 0
    private var totalCount = 0

    // Номер последнего запроса: ответы на устаревшие запросы игнорируем (как в PracticeTab)
    private var requestId = 0

    init {
        moreButton.addActionListener { loadMore() }

        // Как в остальных вкладках: перезагружаем при каждом показе вкладки
        component.addHierarchyListener { e ->
            val showingChanged = (e.changeFlags and HierarchyEvent.SHOWING_CHANGED.toLong()) != 0L
            if (showingChanged && component.isShowing) {
                UlearnEvents.tabShown("comments")
                reload()
            }
        }
    }

    /** Загружает первую страницу заново. */
    private fun reload() {
        val id = ++requestId
        statusLabel.text = "Загрузка…"
        moreButton.isVisible = false

        UlearnPracticeService.getInstance(project).loadComments(offset = 0, count = PAGE_SIZE) { response ->
            if (id != requestId) return@loadComments
            clearCards()
            handle(response)
            keepScroll(scrollPane, 0)
        }
    }

    /** Догружает следующие PAGE_SIZE комментариев в конец списка. */
    private fun loadMore() {
        val id = ++requestId
        moreButton.isEnabled = false

        UlearnPracticeService.getInstance(project).loadComments(offset = loadedCount, count = PAGE_SIZE) { response ->
            if (id != requestId) return@loadComments
            moreButton.isEnabled = true
            // Новые карточки добавляются ниже: остаёмся там, где читали
            val position = scrollPane.verticalScrollBar.value
            handle(response)
            keepScroll(scrollPane, position)
        }
    }

    private fun handle(response: SlideCommentsResponse) {
        if (!response.isSuccess) {
            statusLabel.text = "Не удалось загрузить комментарии: ${response.message}"
            moreButton.isVisible = loadedCount > 0   // уже показанное оставляем, можно попробовать ещё раз
            return
        }
        // Пустое сообщение при успехе: всё хорошо. Непустое: в solution нет .ulearn
        if (response.message.isNotEmpty()) {
            clearCards()
            statusLabel.text = response.message
            moreButton.isVisible = false
            return
        }

        for (comment in response.comments) cardsList.add(createCard(comment))
        loadedCount += response.comments.size
        totalCount = response.totalCount
        cardsList.revalidate()
        cardsList.repaint()

        statusLabel.text = if (totalCount == 0) "Комментариев пока нет" else commentsCountText(totalCount)
        moreButton.isVisible = loadedCount < totalCount
    }

    /** Карточка комментария с формой ответа. */
    private fun createCard(comment: SlideCommentInfo, showAllReplies: Boolean = false): CommentCard =
        CommentCard(
            comment,
            onReply = { text, onDone -> sendReply(comment.id, text, onDone) },
            showAllRepliesAtStart = showAllReplies,
        )

    /**
     * Отправляет ответ на комментарий [commentId], затем заново загружает только этот комментарий
     * и заменяет его карточку: остальные карточки, прокрутка и раскрытые ответы не трогаются.
     */
    private fun sendReply(commentId: Int, text: String, onDone: (String?) -> Unit) {
        val service = UlearnPracticeService.getInstance(project)
        service.replyToComment(commentId, text) { response ->
            if (!response.isSuccess) {
                onDone(response.message.ifEmpty { "Не удалось отправить ответ" })
                return@replyToComment
            }
            onDone(null)

            // Где сейчас карточка: её номер в списке = её смещение на сервере (комментарии верхнего уровня)
            val index = cardsList.components.indexOfFirst { (it as? CommentCard)?.commentId == commentId }
            if (index < 0) return@replyToComment
            service.loadComments(offset = index, count = 1) { page ->
                val updated = page.comments.firstOrNull()
                // Пока отвечали, сверху мог появиться новый комментарий и всё сдвинулось: тогда загружаем заново
                if (!page.isSuccess || updated == null || updated.id != commentId) {
                    reload()
                    return@loadComments
                }
                val position = scrollPane.verticalScrollBar.value
                cardsList.remove(index)
                // Свой ответ последний: показываем все ответы, иначе его не будет видно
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
        const val SIDE_PADDING = 16
        const val MAX_WIDTH = 720

        /** «1 комментарий», «3 комментария», «115 комментариев». */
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
