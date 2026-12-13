package com.jetbrains.rider.plugins.ulearnintegration.ui

import com.intellij.ide.BrowserUtil
import com.intellij.openapi.application.ApplicationManager
import com.intellij.openapi.project.Project
import com.intellij.openapi.util.text.StringUtil
import com.intellij.ui.components.JBLabel
import com.intellij.ui.components.JBScrollPane
import com.intellij.util.ui.HTMLEditorKitBuilder
import com.intellij.util.ui.JBUI
import com.jetbrains.rd.ide.model.SlideCommentInfo
import com.jetbrains.rd.ide.model.SlideCommentsResponse
import com.jetbrains.rider.plugins.ulearnintegration.UlearnEvents
import com.jetbrains.rider.plugins.ulearnintegration.UlearnPracticeService
import java.awt.BorderLayout
import java.awt.FlowLayout
import java.awt.event.HierarchyEvent
import java.net.URI
import javax.swing.JButton
import javax.swing.JComponent
import javax.swing.JEditorPane
import javax.swing.JPanel
import javax.swing.event.HyperlinkEvent
import javax.swing.text.html.HTMLDocument

/** Вкладка с обсуждением под практикой, выбранной в текущем solution (файл .ulearn). Только чтение. */
class CommentsTab(private val project: Project) : UlearnTab {

    override val title: String = "Обсуждение"

    override fun createComponent(): JComponent = component

    // Сверху: «Загрузка…», ошибка или «Показано 20 из 159»
    private val statusLabel = JBLabel().apply { border = JBUI.Borders.empty(6, SIDE_PADDING) }

    private val commentsPane = JEditorPane().apply {
        editorKit = HTMLEditorKitBuilder().build()
        isEditable = false
        border = JBUI.Borders.empty(4, SIDE_PADDING)
        addHyperlinkListener { e ->
            if (e.eventType == HyperlinkEvent.EventType.ACTIVATED) {
                e.url?.let { BrowserUtil.browse(it) }
            }
        }
    }

    private val scrollPane = JBScrollPane(commentsPane).apply { border = JBUI.Borders.empty() }

    private val moreButton = JButton("Показать ещё").apply { isVisible = false }

    private val component: JComponent = JPanel(BorderLayout()).apply {
        add(statusLabel, BorderLayout.NORTH)
        add(scrollPane, BorderLayout.CENTER)
        add(JPanel(FlowLayout(FlowLayout.LEFT)).apply { add(moreButton) }, BorderLayout.SOUTH)
    }

    // Уже загруженные комментарии верхнего уровня (вместе с ответами)
    private val comments = ArrayList<SlideCommentInfo>()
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
            comments.clear()
            handle(response, scrollToTop = true)
        }
    }

    /** Догружает следующие PAGE_SIZE комментариев в конец списка. */
    private fun loadMore() {
        val id = ++requestId
        moreButton.isEnabled = false

        UlearnPracticeService.getInstance(project).loadComments(offset = comments.size, count = PAGE_SIZE) { response ->
            if (id != requestId) return@loadComments
            moreButton.isEnabled = true
            handle(response, scrollToTop = false)
        }
    }

    private fun handle(response: SlideCommentsResponse, scrollToTop: Boolean) {
        if (!response.isSuccess) {
            statusLabel.text = "Не удалось загрузить комментарии: ${response.message}"
            moreButton.isVisible = comments.isNotEmpty()   // уже показанное оставляем, можно попробовать ещё раз
            return
        }
        // Пустое сообщение при успехе: всё хорошо. Непустое: в solution нет .ulearn
        if (response.message.isNotEmpty()) {
            comments.clear()
            showComments(scrollToTop = true)
            statusLabel.text = response.message
            moreButton.isVisible = false
            return
        }

        comments.addAll(response.comments)
        totalCount = response.totalCount
        showComments(scrollToTop)

        statusLabel.text =
            if (totalCount == 0) "Комментариев пока нет"
            else "Показано ${comments.size} из $totalCount"
        moreButton.isVisible = comments.size < totalCount
    }

    private fun showComments(scrollToTop: Boolean) {
        // setText сбрасывает прокрутку: запоминаем позицию, чтобы после «Показать ещё» остаться на месте
        val position = scrollPane.viewport.viewPosition

        (commentsPane.document as HTMLDocument).base = URI(BASE_URL).toURL()
        commentsPane.text = buildHtml()

        ApplicationManager.getApplication().invokeLater {
            if (scrollToTop) commentsPane.caretPosition = 0
            else scrollPane.viewport.viewPosition = position
        }
    }

    private fun buildHtml(): String = buildString {
        append("<html><head><style>").append(PracticeHtml.css(commentsPane.background)).append("</style></head><body>")
        for (comment in comments) {
            appendComment(comment.authorName, comment.publishTime, comment.likesCount, comment.html, comment.isPinned)
            if (comment.replies.isNotEmpty()) {
                append("<div style=\"margin-left: 24px\">")
                for (reply in comment.replies) {
                    appendComment(reply.authorName, reply.publishTime, reply.likesCount, reply.html, isPinned = false)
                }
                append("</div>")
            }
            append("<hr>")
        }
        append("</body></html>")
    }

    private fun StringBuilder.appendComment(author: String, time: String, likes: Int, html: String, isPinned: Boolean) {
        append("<p><b>").append(StringUtil.escapeXmlEntities(author)).append("</b>")
        append(" <font color=\"gray\">").append(StringUtil.escapeXmlEntities(time))
        if (likes > 0) append(" · ♥ ").append(likes)
        if (isPinned) append(" · закреплён")
        append("</font></p>")
        // renderedText с сервера уже HTML (спецсимволы экранированы сервером)
        append("<div>").append(PracticeHtml.prepare(html)).append("</div>")
    }

    private companion object {
        const val PAGE_SIZE = 20
        const val BASE_URL = "https://ulearn.me/"
        const val SIDE_PADDING = 16
    }
}
