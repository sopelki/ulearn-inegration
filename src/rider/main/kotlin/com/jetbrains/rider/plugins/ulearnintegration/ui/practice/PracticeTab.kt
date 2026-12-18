package com.jetbrains.rider.plugins.ulearnintegration.ui.practice

import com.intellij.ide.BrowserUtil
import com.intellij.openapi.application.ApplicationManager
import com.intellij.openapi.diagnostic.thisLogger
import com.intellij.openapi.project.Project
import com.intellij.ui.JBColor
import com.intellij.ui.components.JBLabel
import com.intellij.ui.components.JBScrollPane
import com.intellij.util.ui.HTMLEditorKitBuilder
import com.intellij.util.ui.JBFont
import com.intellij.util.ui.JBUI
import com.jetbrains.rd.ide.model.PracticeInfo
import com.jetbrains.rd.ide.model.PracticeResponse
import com.jetbrains.rider.plugins.ulearnintegration.application.UlearnEvents
import com.jetbrains.rider.plugins.ulearnintegration.application.UlearnPracticeService
import com.jetbrains.rider.plugins.ulearnintegration.ui.UlearnTab
import com.jetbrains.rider.plugins.ulearnintegration.ui.common.CodeExtension
import com.jetbrains.rider.plugins.ulearnintegration.ui.common.FitImageView
import com.jetbrains.rider.plugins.ulearnintegration.ui.common.FitImagesExtension
import com.jetbrains.rider.plugins.ulearnintegration.ui.common.RoundedCard
import com.jetbrains.rider.plugins.ulearnintegration.ui.common.TabContent
import com.jetbrains.rider.plugins.ulearnintegration.ui.common.VerticalStackLayout
import com.jetbrains.rider.plugins.ulearnintegration.ui.common.WidthLimitedPanel
import com.jetbrains.rider.plugins.ulearnintegration.ui.common.htmlText
import com.jetbrains.rider.plugins.ulearnintegration.ui.common.verticalStack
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
import javax.swing.SwingUtilities
import javax.swing.event.HyperlinkEvent
import javax.swing.plaf.basic.BasicTextUI
import javax.swing.text.View
import javax.swing.text.html.HTML
import javax.swing.text.html.HTMLDocument
import javax.swing.text.html.ImageView


class PracticeTab(private val project: Project) : UlearnTab {

    override val title: String = "Задание"

    override fun createComponent(): JComponent = component

    private val titleLabel = JBLabel().apply {
        font = JBFont.h3().asBold()
        border = JBUI.Borders.empty(6, 0, 5, 0)
    }


    private val noteLabel = JBLabel("Не удалось обновить: показана сохранённая версия").apply {
        foreground = JBColor.GRAY
        isVisible = false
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

    private fun imageUrlAt(point: Point): URL? {
        val ui = practicePane.ui as? BasicTextUI ?: return null
        val root = ui.getRootView(practicePane) ?: return null
        val insets = practicePane.insets
        val alloc = Rectangle(
            insets.left, insets.top,
            practicePane.width - insets.left - insets.right,
            practicePane.height - insets.top - insets.bottom
        )
        val src = findImageSrc(root, alloc, point) ?: return null
        return runCatching {
            val base = (practicePane.document as HTMLDocument).base.toURI()
            base.resolve(src).toURL()
        }.getOrNull()
    }

    private fun findImageSrc(view: View, alloc: Shape, point: Point): String? {
        if (view is ImageView) {
            val bounds = (view as? FitImageView)?.drawnBounds(alloc) ?: alloc.bounds
            return if (bounds.contains(point)) {
                view.element.attributes.getAttribute(HTML.Attribute.SRC) as? String
            } else null
        }
        for (i in 0 until view.viewCount) {
            val childAlloc = view.getChildAllocation(i, alloc) ?: continue
            findImageSrc(view.getView(i), childAlloc, point)?.let { return it }
        }
        return null
    }

    // Подсказки, как на сайте: кнопка под текстом открывает их по одной
    private var hints: List<String> = emptyList()
    private var hintsPracticeId: String? = null
    private var openedHints = 0

    private val hintButton = JButton("Подсказка").apply {
        addActionListener { openNextHint() }
    }

    private val hintsPanel = verticalStack(gap = 8).apply {
        border = JBUI.Borders.empty(4, SIDE_PADDING, 16, SIDE_PADDING)
        isVisible = false
    }

    // Текст задания и подсказки под ним. Фон берём у practicePane, чтобы подсказки не выделялись полосой
    private val pageContent = object : JPanel(VerticalStackLayout(0)) {
        override fun getBackground(): Color? = practicePane.background
    }.apply {
        add(practicePane)
        add(hintsPanel)
    }

    private val scrollPane = JBScrollPane(
        WidthLimitedPanel(pageContent, JBUI.scale(MAX_TEXT_WIDTH + 2 * SIDE_PADDING))
    ).apply { border = JBUI.Borders.empty() }

    private val content = TabContent(scrollPane)

    private val header = JPanel(BorderLayout()).apply {
        border = JBUI.Borders.empty(6, SIDE_PADDING)
        add(titleLabel, BorderLayout.CENTER)
        add(noteLabel, BorderLayout.SOUTH)
    }

    private val component: JComponent = JPanel(BorderLayout()).apply {
        add(header, BorderLayout.NORTH)
        add(content, BorderLayout.CENTER)
    }

    private var requestId = 0

    private var hasContent = false

    private var shownHtml: String? = null

    init {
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
        if (!hasContent) showMessage("Загрузка…")
        thisLogger().info("PracticeTab.load #$id, hasContent=$hasContent")

        val service = UlearnPracticeService.getInstance(project)
        service.loadPractice(refresh = true) { fresh ->
            if (id != requestId) return@loadPractice

            if (fresh.isSuccess) {
                handle(fresh, stale = false)
                return@loadPractice
            }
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

            response.isSuccess -> showMessage(response.message)
            hasContent -> noteLabel.isVisible = true
            else -> showMessage("Не удалось загрузить практику.\n${response.message}", canRetry = true)
        }
    }

    private fun showMessage(text: String, canRetry: Boolean = false) {
        hasContent = false
        shownHtml = null
        titleLabel.text = ""
        noteLabel.isVisible = false
        header.isVisible = false
        content.showMessage(text, if (canRetry) "Повторить" else null) { load() }
    }

    private fun showPractice(practice: PracticeInfo) {
        titleLabel.text = practice.title
        header.isVisible = true
        hasContent = true

        val html = buildHtml(practice)
        if (html != shownHtml) {
            (practicePane.document as HTMLDocument).base = URI(BASE_URL).toURL()
            practicePane.text = html
            practicePane.caretPosition = 0
            shownHtml = html
        }
        setHints(practice)
        content.showContent()
    }

    private fun buildHtml(practice: PracticeInfo): String = buildString {
        append("<html><head><style>").append(PracticeHtml.css()).append("</style></head><body>")
        append(PracticeHtml.prepare(practice.html))
        append("</body></html>")
    }

    private fun setHints(practice: PracticeInfo) {
        val newHints = practice.hints.toList()
        val otherPractice = practice.id != hintsPracticeId
        if (!otherPractice && newHints == hints) return

        // Открытые подсказки сбрасываются только при смене практики, а не при каждом обновлении вкладки
        if (otherPractice) openedHints = 0
        hintsPracticeId = practice.id
        hints = newHints
        openedHints = minOf(openedHints, hints.size)
        rebuildHints()
    }

    private fun openNextHint() {
        if (openedHints >= hints.size) return
        openedHints++
        UlearnEvents.hintOpened()
        rebuildHints()

        // Прокручиваем к только что открытой подсказке
        val opened = hintsPanel.getComponent(openedHints - 1) as? JComponent ?: return
        SwingUtilities.invokeLater { opened.scrollRectToVisible(Rectangle(0, 0, opened.width, opened.height)) }
    }

    private fun rebuildHints() {
        hintsPanel.removeAll()
        hints.take(openedHints).forEachIndexed { index, hint ->
            hintsPanel.add(RoundedCard(gap = 6).apply {
                add(JBLabel("Подсказка ${index + 1}").apply { font = JBFont.label().asBold() })
                add(htmlText(PracticeHtml.prepareHint(hint)))
            })
        }
        if (openedHints < hints.size) {
            hintButton.text = if (openedHints == 0) "Подсказка" else "Ещё подсказка"
            hintsPanel.add(JPanel(FlowLayout(FlowLayout.LEFT, 0, 0)).apply {
                isOpaque = false
                add(hintButton)
            })
        }
        hintsPanel.isVisible = hints.isNotEmpty()
        hintsPanel.revalidate()
        hintsPanel.repaint()
    }

    private fun openImage(url: URL) {
        ApplicationManager.getApplication().executeOnPooledThread {
            val image = runCatching { ImageIO.read(url) }.getOrNull()
            ApplicationManager.getApplication().invokeLater {
                if (image != null) ImageDialog(project, image).show() else BrowserUtil.browse(url)
            }
        }
    }

    private companion object {
        const val BASE_URL = "https://ulearn.me/"
        const val SIDE_PADDING = 16
        const val MAX_TEXT_WIDTH = 620
    }
}
