package com.jetbrains.rider.plugins.ulearnintegration.ui

import com.intellij.ide.BrowserUtil
import com.intellij.openapi.project.Project
import com.intellij.openapi.util.text.StringUtil
import com.intellij.ui.JBColor
import com.intellij.ui.components.JBLabel
import com.intellij.ui.components.JBScrollPane
import com.intellij.ui.dsl.builder.AlignX
import com.intellij.ui.dsl.builder.panel
import com.intellij.util.ui.HTMLEditorKitBuilder
import com.intellij.util.ui.JBFont
import com.intellij.util.ui.JBUI
import com.jetbrains.rd.ide.model.PracticeInfo
import com.jetbrains.rd.ide.model.PracticeResponse
import com.jetbrains.rider.plugins.ulearnintegration.UlearnPracticeService
import java.awt.BorderLayout
import java.awt.CardLayout
import java.awt.event.ComponentAdapter
import java.awt.event.ComponentEvent
import java.awt.event.HierarchyEvent
import java.net.URI
import javax.swing.BorderFactory
import javax.swing.JButton
import javax.swing.JComponent
import javax.swing.JEditorPane
import javax.swing.JPanel
import javax.swing.event.HyperlinkEvent
import javax.swing.text.html.HTMLDocument

/** Вкладка с текстом практики, выбранной в текущем solution (файл .ulearn). */
class PracticeTab(private val project: Project) : UlearnTab {

    override val title: String = "Задание"

    override fun createComponent(): JComponent = component

    private val titleLabel = JBLabel().apply { font = JBFont.h3().asBold() }

    // Пометка «показана сохранённая версия»: появляется, когда обновить не удалось
    private val noteLabel = JBLabel("Не удалось обновить: показана сохранённая версия").apply {
        foreground = JBColor.GRAY
        isVisible = false
    }

    private val messageLabel = JBLabel().apply { isAllowAutoWrapping = true }
    private val retryButton = JButton("Повторить")

    private val messagePanel: JComponent = panel {
        row { cell(messageLabel).align(AlignX.FILL) }
        row { cell(retryButton) }
    }.apply {
        border = JBUI.Borders.empty(8, SIDE_PADDING)
    }

    // JEditorPane не выполняет скрипты из HTML, поэтому безопасен для текста с сервера.
    private val practicePane = JEditorPane().apply {
        editorKit = HTMLEditorKitBuilder().build()
        isEditable = false
        border = JBUI.Borders.empty(4, 8)
        addHyperlinkListener { e ->
            if (e.eventType == HyperlinkEvent.EventType.ACTIVATED) {
                e.url?.let { BrowserUtil.browse(it) }
            }
        }
    }

    private val scrollPane = JBScrollPane(practicePane).apply {
        border = JBUI.Borders.empty()
        viewport.addComponentListener(object : ComponentAdapter() {
            override fun componentResized(e: ComponentEvent) = updateTextMargins(viewport.width)
        })
    }

    /** Ширина текста не больше MAX_TEXT_WIDTH: всё, что шире, уходит в правый отступ. */
    private fun updateTextMargins(viewWidth: Int) {
        val side = JBUI.scale(SIDE_PADDING)
        val maxWidth = JBUI.scale(MAX_TEXT_WIDTH)
        val right = maxOf(side, viewWidth - side - maxWidth)
        val top = JBUI.scale(4)
        practicePane.border = BorderFactory.createEmptyBorder(top, side, top, right)
    }

    private val cardLayout = CardLayout()
    private val cards = JPanel(cardLayout).apply {
        add(messagePanel, MESSAGE)
        add(scrollPane, CONTENT)
    }

    private val component: JComponent = JPanel(BorderLayout()).apply {
        add(JPanel(BorderLayout()).apply {
            border = JBUI.Borders.empty(6, SIDE_PADDING)
            add(titleLabel, BorderLayout.CENTER)
            add(noteLabel, BorderLayout.SOUTH)
        }, BorderLayout.NORTH)
        add(cards, BorderLayout.CENTER)
    }

    // Номер последнего запроса: ответы на устаревшие запросы игнорируем.
    private var requestId = 0

    // Показан ли сейчас настоящий текст практики (а не сообщение)
    private var hasContent = false

    // HTML, который сейчас в панели: если новый такой же, текст не трогаем (сохраняется прокрутка)
    private var shownHtml: String? = null

    init {
        retryButton.addActionListener { load() }

        // Загружаем каждый раз, когда вкладка становится видимой на экране
        component.addHierarchyListener { e ->
            val showingChanged = (e.changeFlags and HierarchyEvent.SHOWING_CHANGED.toLong()) != 0L
            if (showingChanged && component.isShowing) load()
        }

        showMessage("Загрузка…")
    }

    private fun load() {
        val id = ++requestId
        // Если текст уже на экране, не заменяем его надписью «Загрузка…»
        if (!hasContent) showMessage("Загрузка…")

        val service = UlearnPracticeService.getInstance(project)
        service.loadPractice(refresh = true) { fresh ->
            if (id != requestId) return@loadPractice

            if (fresh.isSuccess) {
                handle(fresh, stale = false)
                return@loadPractice
            }
            // Обновить не вышло: просим то, что есть в кэше бэкенда
            service.loadPractice(refresh = false) { cached ->
                if (id != requestId) return@loadPractice
                handle(cached, stale = true)
            }
        }
    }

    private fun handle(response: PracticeResponse, stale: Boolean) {
        val practice = response.practice
        when {
            response.isSuccess && practice != null -> {
                showPractice(practice)
                noteLabel.isVisible = stale
            }

            response.isSuccess -> showMessage(response.message)   // в solution нет файла .ulearn
            hasContent -> noteLabel.isVisible = true              // оставляем то, что на экране
            else -> showMessage("Не удалось загрузить практику.\n${response.message}", canRetry = true)
        }
    }

    private fun showMessage(text: String, canRetry: Boolean = false) {
        hasContent = false
        shownHtml = null
        titleLabel.text = ""
        noteLabel.isVisible = false
        messageLabel.text = "<html>${StringUtil.escapeXmlEntities(text).replace("\n", "<br>")}</html>"
        retryButton.isVisible = canRetry
        cardLayout.show(cards, MESSAGE)
    }

    private fun showPractice(practice: PracticeInfo) {
        titleLabel.text = practice.title
        hasContent = true

        val html = buildHtml(practice)
        if (html != shownHtml) {
            // Относительные ссылки и картинки из HTML Ulearn разрешаем относительно сайта.
            (practicePane.document as HTMLDocument).base = URI(BASE_URL).toURL()
            practicePane.text = html
            practicePane.caretPosition = 0   // иначе JEditorPane прокручивается в конец текста
            shownHtml = html
        }
        cardLayout.show(cards, CONTENT)
    }

    private fun buildHtml(practice: PracticeInfo): String = buildString {
        append("<html><head><style>").append(PracticeHtml.css()).append("</style></head><body>")
        append(PracticeHtml.prepare(practice.html))
        if (practice.hints.isNotEmpty()) {
            append("<h3>Подсказки</h3><ol>")
            practice.hints.forEach { append("<li>").append(PracticeHtml.prepare(it)).append("</li>") }
            append("</ol>")
        }
        append("</body></html>")
    }

    private companion object {
        const val MESSAGE = "message"
        const val CONTENT = "content"
        const val BASE_URL = "https://ulearn.me/"
        const val SIDE_PADDING = 16      // отступ от края вкладки до текста
        const val MAX_TEXT_WIDTH = 620   // максимальная ширина строки текста
    }
}