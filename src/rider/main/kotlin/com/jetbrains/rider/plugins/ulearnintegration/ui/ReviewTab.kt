package com.jetbrains.rider.plugins.ulearnintegration.ui

import com.intellij.ide.BrowserUtil
import com.intellij.openapi.project.Project
import com.intellij.openapi.util.text.StringUtil
import com.intellij.ui.components.JBLabel
import com.intellij.ui.components.JBScrollPane
import com.intellij.util.ui.HTMLEditorKitBuilder
import com.intellij.util.ui.JBUI
import com.jetbrains.rd.ide.model.ReviewComment
import com.jetbrains.rd.ide.model.ReviewsResponse
import com.jetbrains.rider.plugins.ulearnintegration.UlearnPracticeService
import java.awt.BorderLayout
import java.awt.event.HierarchyEvent
import java.net.URI
import javax.swing.JComponent
import javax.swing.JEditorPane
import javax.swing.JPanel
import javax.swing.event.HyperlinkEvent
import javax.swing.text.html.HTMLDocument

/** Вкладка с комментариями ревью к последней посылке по практике из файла .ulearn. Только чтение. */
class ReviewTab(private val project: Project) : UlearnTab {

    override val title: String = "Ревью"

    override fun createComponent(): JComponent = component

    // Сверху: «Загрузка…», ошибка или «Ревью посылки от 14.10.2026 19:54»
    private val statusLabel = JBLabel().apply { border = JBUI.Borders.empty(6, SIDE_PADDING) }

    private val reviewsPane = JEditorPane().apply {
        editorKit = HTMLEditorKitBuilder().build()
        isEditable = false
        border = JBUI.Borders.empty(4, SIDE_PADDING)
        addHyperlinkListener { e ->
            if (e.eventType == HyperlinkEvent.EventType.ACTIVATED) {
                e.url?.let { BrowserUtil.browse(it) }
            }
        }
    }

    private val component: JComponent = JPanel(BorderLayout()).apply {
        add(statusLabel, BorderLayout.NORTH)
        add(JBScrollPane(reviewsPane).apply { border = JBUI.Borders.empty() }, BorderLayout.CENTER)
    }

    // Номер последнего запроса: ответы на устаревшие запросы игнорируем (как в PracticeTab)
    private var requestId = 0

    init {
        // Как в остальных вкладках: перезагружаем при каждом показе вкладки
        component.addHierarchyListener { e ->
            val showingChanged = (e.changeFlags and HierarchyEvent.SHOWING_CHANGED.toLong()) != 0L
            if (showingChanged && component.isShowing) reload()
        }
    }

    private fun reload() {
        val id = ++requestId
        statusLabel.text = "Загрузка…"

        UlearnPracticeService.getInstance(project).loadReviews { response ->
            if (id != requestId) return@loadReviews
            handle(response)
        }
    }

    private fun handle(response: ReviewsResponse) {
        when {
            !response.isSuccess -> {
                showReviews(emptyArray())
                statusLabel.text = "Не удалось загрузить ревью: ${response.message}"
            }
            // Непустое сообщение при успехе: в solution нет .ulearn
            response.message.isNotEmpty() -> {
                showReviews(emptyArray())
                statusLabel.text = response.message
            }
            response.reviews.isEmpty() -> {
                showReviews(emptyArray())
                statusLabel.text = "Ревью пока нет"
            }
            else -> {
                showReviews(response.reviews)
                statusLabel.text = "Ревью посылки от ${response.submissionTime}"
            }
        }
    }

    private fun showReviews(reviews: Array<ReviewComment>) {
        (reviewsPane.document as HTMLDocument).base = URI(BASE_URL).toURL()
        reviewsPane.text = buildHtml(reviews)
        reviewsPane.caretPosition = 0   // иначе JEditorPane прокручивается в конец текста
    }

    private fun buildHtml(reviews: Array<ReviewComment>): String = buildString {
        append("<html><head><style>").append(PracticeHtml.css(reviewsPane.background)).append("</style></head><body>")
        for (review in reviews) {
            // На сервере строки считаются с нуля, а в редакторе с единицы
            val first = review.startLine + 1
            val last = review.finishLine + 1
            val lines = if (first == last) "Строка $first" else "Строки $first–$last"
            append("<p><b>").append(lines).append("</b></p>")

            if (review.codeFragment.isNotBlank()) {
                // Через PracticeHtml.prepare, как блоки кода в тексте практики: длинные строки переносятся
                val code = "<pre><code>${StringUtil.escapeXmlEntities(review.codeFragment)}</code></pre>"
                append(PracticeHtml.prepare(code))
            }

            // ?.: author может быть null (замечание бота), тогда ?: подставляет подпись
            val author = review.author?.visibleName ?: "Автоматическая проверка"
            appendMessage(author, review.addingTime, review.renderedComment)

            if (review.comments.isNotEmpty()) {
                append("<div style=\"margin-left: 24px\">")
                for (reply in review.comments) {
                    appendMessage(reply.author.visibleName, reply.publishTime, reply.renderedText)
                }
                append("</div>")
            }
            append("<hr>")
        }
        append("</body></html>")
    }

    private fun StringBuilder.appendMessage(author: String, time: String, html: String) {
        append("<p><b>").append(StringUtil.escapeXmlEntities(author)).append("</b>")
        if (time.isNotEmpty()) append(" <font color=\"gray\">").append(StringUtil.escapeXmlEntities(time)).append("</font>")
        append("</p>")
        // renderedComment / renderedText с сервера уже HTML
        append("<div>").append(PracticeHtml.prepare(html)).append("</div>")
    }

    private companion object {
        const val BASE_URL = "https://ulearn.me/"
        const val SIDE_PADDING = 16
    }
}
