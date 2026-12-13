package com.jetbrains.rider.plugins.ulearnintegration.ui

import com.intellij.ide.BrowserUtil
import com.intellij.openapi.application.ApplicationManager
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
import com.jetbrains.rider.plugins.ulearnintegration.UlearnEvents
import com.jetbrains.rider.plugins.ulearnintegration.UlearnPracticeService
import java.awt.*
import java.awt.event.HierarchyEvent
import java.awt.event.MouseAdapter
import java.awt.event.MouseEvent
import java.net.URI
import java.net.URL
import javax.imageio.ImageIO
import javax.swing.JButton
import javax.swing.JComponent
import javax.swing.JEditorPane
import javax.swing.JPanel
import javax.swing.event.HyperlinkEvent
import javax.swing.plaf.basic.BasicTextUI
import javax.swing.text.View
import javax.swing.text.html.HTML
import javax.swing.text.html.HTMLDocument
import javax.swing.text.html.ImageView


/** Вкладка с текстом практики, выбранной в текущем solution (файл .ulearn). */
class PracticeTab(private val project: Project) : UlearnTab {

    override val title: String = "Задание"

    override fun createComponent(): JComponent = component

    private val titleLabel = JBLabel().apply {
        font = JBFont.h3().asBold()
//        border = JBUI.Borders.emptyBottom(5)
        border = JBUI.Borders.empty(6, 0, 5, 0)
    }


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

    private var hoveringImage = false

    private val practicePane: JEditorPane = JEditorPane().apply {
        editorKit = HTMLEditorKitBuilder()
            .withViewFactoryExtensions(FitImagesExtension, CodeExtension)
            .build()
        isEditable = false
        border = JBUI.Borders.empty(4, SIDE_PADDING)
        caret.blinkRate = 0
        addHyperlinkListener { e ->
            if (e.eventType == HyperlinkEvent.EventType.ACTIVATED) {
                e.url?.let { BrowserUtil.browse(it) }
            }
        }
        addMouseListener(object : MouseAdapter() {
            override fun mouseClicked(e: MouseEvent) {
                if (e.button != MouseEvent.BUTTON1) return
                imageUrlAt(e.point)?.let { openImage(it) }
            }
        })
        addMouseMotionListener(object : MouseAdapter() {
            override fun mouseMoved(e: MouseEvent) {
                val over = imageUrlAt(e.point) != null
                if (over == hoveringImage) return
                hoveringImage = over
                e.component.cursor = Cursor.getPredefinedCursor(
                    if (over) Cursor.HAND_CURSOR else Cursor.TEXT_CURSOR
                )
            }
        })
    }

    /** Адрес картинки под точкой (в координатах practicePane) или null. */
    private fun imageUrlAt(p: Point): URL? {
        val ui = practicePane.ui as? BasicTextUI ?: return null
        val root = ui.getRootView(practicePane) ?: return null
        val insets = practicePane.insets
        val alloc = Rectangle(
            insets.left, insets.top,
            practicePane.width - insets.left - insets.right,
            practicePane.height - insets.top - insets.bottom
        )
        val src = findImageSrc(root, alloc, p) ?: return null
        return runCatching {
            val base = (practicePane.document as HTMLDocument).base.toURI()
            base.resolve(src).toURL()
        }.getOrNull()
    }

    /** Идёт по дереву view, вычисляя область каждого потомка так же, как при отрисовке. */
    private fun findImageSrc(view: View, alloc: Shape, p: Point): String? {
        if (view is ImageView) {
            val bounds = (view as? FitImageView)?.drawnBounds(alloc) ?: alloc.bounds
            return if (bounds.contains(p)) {
                view.element.attributes.getAttribute(HTML.Attribute.SRC) as? String
            } else null
        }
        for (i in 0 until view.viewCount) {
            val childAlloc = view.getChildAllocation(i, alloc) ?: continue
            findImageSrc(view.getView(i), childAlloc, p)?.let { return it }
        }
        return null
    }

    private val scrollPane = JBScrollPane(
        WidthLimitedPanel(practicePane, JBUI.scale(MAX_TEXT_WIDTH + 2 * SIDE_PADDING))
    ).apply { border = JBUI.Borders.empty() }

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
            if (showingChanged && component.isShowing) {
                UlearnEvents.tabShown("practice")
                load()
            }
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
        append("<html><head><style>").append(PracticeHtml.css(practicePane.background)).append("</style></head><body>")
        append(PracticeHtml.prepare(practice.html))
        if (practice.hints.isNotEmpty()) {
            append("<h3>Подсказки</h3><ol>")
            practice.hints.forEach { append("<li>").append(PracticeHtml.prepareHint(it)).append("</li>") }
            append("</ol>")
        }
        append("</body></html>")
    }

    /** Загружает картинку в фоне и показывает в диалоге. Если формат не читается, открываем в браузере. */
    private fun openImage(url: URL) {
        ApplicationManager.getApplication().executeOnPooledThread {
            val image = runCatching { ImageIO.read(url) }.getOrNull()
            ApplicationManager.getApplication().invokeLater {
                if (image != null) ImageDialog(project, image).show() else BrowserUtil.browse(url)
            }
        }
    }

    private companion object {
        const val MESSAGE = "message"
        const val CONTENT = "content"
        const val BASE_URL = "https://ulearn.me/"
        const val SIDE_PADDING = 16      // отступ от края вкладки до текста
        const val MAX_TEXT_WIDTH = 620   // максимальная ширина строки текста
    }
}