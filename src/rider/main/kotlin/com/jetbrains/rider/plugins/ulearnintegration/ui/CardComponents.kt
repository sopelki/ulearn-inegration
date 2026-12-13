package com.jetbrains.rider.plugins.ulearnintegration.ui

import com.intellij.ide.BrowserUtil
import com.intellij.ui.ColorUtil
import com.intellij.ui.JBColor
import com.intellij.ui.components.JBLabel
import com.intellij.ui.components.JBTextArea
import com.intellij.util.ui.HTMLEditorKitBuilder
import com.intellij.util.ui.JBFont
import com.intellij.util.ui.JBUI
import com.intellij.util.ui.UIUtil
import java.awt.BorderLayout
import java.awt.Color
import java.awt.Container
import java.awt.Dimension
import java.awt.FlowLayout
import java.awt.Graphics
import java.awt.Graphics2D
import java.awt.LayoutManager
import java.awt.RenderingHints
import java.net.URI
import javax.swing.Box
import javax.swing.JButton
import javax.swing.JComponent
import javax.swing.JEditorPane
import javax.swing.JPanel
import javax.swing.event.HyperlinkEvent
import javax.swing.text.html.HTMLDocument

// Общие кусочки для «карточек» (ревью, в будущем комментарии): раскладка, скруглённый фон, HTML-текст.

/**
 * Раскладывает детей друг под другом на всю ширину контейнера с промежутком [gap].
 *
 * Обычный BoxLayout не годится для текста с переносами: высота текста зависит от ширины,
 * а BoxLayout спрашивает высоту, ещё не задав ширину. Здесь сначала ставим ширину, потом спрашиваем высоту
 * (тот же приём, что в WidthLimitedPanel).
 */
class VerticalStackLayout(private val gap: Int) : LayoutManager {

    override fun preferredLayoutSize(parent: Container): Dimension {
        val insets = parent.insets
        val width = parent.width - insets.left - insets.right
        var height = 0
        var maxWidth = 0
        val children = parent.components.filter { it.isVisible }
        for (child in children) {
            if (width > 0) child.setSize(width, Short.MAX_VALUE.toInt())
            val size = child.preferredSize
            height += size.height
            maxWidth = maxOf(maxWidth, size.width)
        }
        height += gap * maxOf(children.size - 1, 0)
        // Пока ширина неизвестна (width <= 0), отдаём ширину самого широкого ребёнка
        val resultWidth = if (width > 0) width else maxWidth
        return Dimension(resultWidth + insets.left + insets.right, height + insets.top + insets.bottom)
    }

    override fun minimumLayoutSize(parent: Container): Dimension = Dimension(0, 0)

    override fun layoutContainer(parent: Container) {
        val insets = parent.insets
        val width = parent.width - insets.left - insets.right
        var y = insets.top
        for (child in parent.components.filter { it.isVisible }) {
            child.setSize(width, Short.MAX_VALUE.toInt())
            val height = child.preferredSize.height
            child.setBounds(insets.left, y, width, height)
            y += height + gap
        }
    }

    // Методы интерфейса, которые нам не нужны: Unit - аналог void, тело пустое
    override fun addLayoutComponent(name: String?, comp: java.awt.Component?) = Unit
    override fun removeLayoutComponent(comp: java.awt.Component?) = Unit
}

/** Панель, дети которой идут сверху вниз (см. [VerticalStackLayout]). Прозрачная. */
fun verticalStack(gap: Int = 0): JPanel = JPanel(VerticalStackLayout(JBUI.scale(gap))).apply { isOpaque = false }

/**
 * Карточка со скруглённым фоном, чуть светлее (в тёмной теме) или темнее (в светлой) окна.
 * open: в Kotlin классы по умолчанию закрыты для наследования (как sealed в C#), а от этого наследуется ReviewCard.
 */
open class RoundedCard(gap: Int = 6) : JPanel(VerticalStackLayout(JBUI.scale(gap))) {

    init {
        isOpaque = false   // фон рисуем сами, со скруглением
        border = JBUI.Borders.empty(12, 14)
    }

    override fun paintComponent(g: Graphics) {
        // g.create(): копия «кисти», чтобы наши настройки не повлияли на остальную отрисовку
        val g2 = g.create() as Graphics2D
        try {
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON)
            g2.color = background()
            val arc = JBUI.scale(ARC)
            g2.fillRoundRect(0, 0, width, height, arc, arc)
        } finally {
            g2.dispose()
        }
        super.paintComponent(g)
    }

    // companion object: аналог static в C#
    companion object {
        private const val ARC = 12
        private const val CONTRAST = 0.05

        /** Цвет карточки считается из темы при каждой отрисовке, поэтому смена темы подхватывается сама. */
        fun background(): Color = ColorUtil.mix(UIUtil.getPanelBackground(), UIUtil.getLabelForeground(), CONTRAST)
    }
}

/**
 * Надпись на скруглённой «плашке» цвета [fill] (как метка или тег). Нужна, чтобы важная короткая информация
 * (например, «Строки 11–25») выделялась среди серых подписей.
 */
class PillLabel(text: String, private val fill: Color) : JBLabel(text) {

    init {
        isOpaque = false   // фон рисуем сами, со скруглением
        border = JBUI.Borders.empty(2, 8)
    }

    override fun paintComponent(g: Graphics) {
        val g2 = g.create() as Graphics2D
        try {
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON)
            g2.color = fill
            val arc = JBUI.scale(8)
            g2.fillRoundRect(0, 0, width, height, arc, arc)
        } finally {
            g2.dispose()
        }
        super.paintComponent(g)   // текст поверх фона
    }
}

/**
 * Кнопка для карточки: без своей тёмной заливки (фон как у карточки), только рамка и текст цвета ссылки.
 * Обычная кнопка темы заливается цветом окна, и на светлой карточке выглядит чёрным пятном.
 * "JButton.backgroundColor" и "JButton.textColor" - свойства, которые читает отрисовщик кнопок Rider (DarculaButtonUI).
 */
fun cardButton(text: String, action: () -> Unit): JButton = JButton(text).apply {
    // Непрозрачная кнопка сначала заливает весь свой прямоугольник цветом темы, и тёмные уголки
    // видны вокруг скруглённой рамки. Прозрачная рисует только рамку и заливку внутри неё
    isOpaque = false
    background = RoundedCard.background()
    putClientProperty("JButton.backgroundColor", RoundedCard.background())
    putClientProperty("JButton.textColor", JBUI.CurrentTheme.Link.Foreground.ENABLED)
    // SAM-лямбда: { } превращается в ActionListener (как делегат в C#)
    addActionListener { action() }
}

/**
 * Прозрачный нередактируемый HTML-текст с переносом строк. Стили как у текста практики (PracticeHtml).
 * [html] уже должен быть подготовлен (PracticeHtml.prepare) и экранирован, где нужно.
 */
fun htmlText(html: String, background: Color = RoundedCard.background()): JComponent = JEditorPane().apply {
    editorKit = HTMLEditorKitBuilder()
        .withViewFactoryExtensions(FitImagesExtension, CodeExtension)
        .build()
    isEditable = false
    isOpaque = false
    border = JBUI.Borders.empty()
    // Относительные ссылки (/Account/...) в тексте с сервера считаем от ulearn.me
    (document as HTMLDocument).base = URI(ULEARN_URL).toURL()
    text = "<html><head><style>${PracticeHtml.css(background)}$TIGHT_CSS</style></head><body>$html</body></html>"
    addHyperlinkListener { e ->
        if (e.eventType == HyperlinkEvent.EventType.ACTIVATED) e.url?.let { BrowserUtil.browse(it) }
    }
}

private const val ULEARN_URL = "https://ulearn.me/"

// В карточке абзацы плотнее, чем в тексте практики
private const val TIGHT_CSS = " p { margin-bottom: 4px; } "

/**
 * Кнопка «Ответить», а по нажатию на её месте поле для текста и кнопки «Отправить» / «Отмена».
 * Общая для карточек ревью и комментариев. После успешной отправки поле очищается и сворачивается;
 * сам ответ появится, когда данные загрузятся заново.
 *
 * [send]: отправить текст; по итогу вызвать переданную функцию с текстом ошибки или null.
 * [onLayoutChanged]: форма раскрылась или свернулась (всплывающему окну надо подогнать размер).
 */
fun replyForm(send: (String, (String?) -> Unit) -> Unit, onLayoutChanged: (() -> Unit)? = null): JComponent {
    val textArea = JBTextArea(3, 0).apply {
        // У текстовой области по умолчанию свой шрифт; берём шрифт интерфейса (в новом UI Rider это Inter)
        font = JBFont.label()
        lineWrap = true          // переносить длинные строки
        wrapStyleWord = true     // переносить по словам, а не посреди слова
        border = JBUI.Borders.empty(6)
    }
    val textBox = JPanel(BorderLayout()).apply {
        border = JBUI.Borders.customLine(JBColor.border(), 1)
        add(textArea, BorderLayout.CENTER)
    }
    val errorLabel = JBLabel().apply {
        foreground = JBColor.namedColor("Label.errorForeground", JBColor.RED)
        isVisible = false
    }
    val form = verticalStack(gap = 6).apply { isVisible = false }
    // Весь блок: кнопка «Ответить» и форма
    val root = verticalStack().apply { border = JBUI.Borders.emptyTop(4) }
    val replyButton = cardButton("Ответить") {}
    val sendButton = cardButton("Отправить") {}
    val cancelButton = cardButton("Отмена") {}

    // Локальная функция (внутри функции, как local function в C#): показать форму или кнопку «Ответить»
    fun setExpanded(expanded: Boolean) {
        form.isVisible = expanded
        replyButton.isVisible = !expanded
        // revalidate поднимается вверх по родителям: карточка тоже пересчитает свою высоту
        root.revalidate()
        root.repaint()
        onLayoutChanged?.invoke()
        if (expanded) textArea.requestFocusInWindow()
    }

    replyButton.addActionListener { setExpanded(true) }
    cancelButton.addActionListener {
        errorLabel.isVisible = false
        setExpanded(false)
    }
    sendButton.addActionListener {
        val text = textArea.text.trim()
        if (text.isEmpty()) return@addActionListener
        // Пока ответ отправляется, повторно отправить или поменять текст нельзя
        sendButton.isEnabled = false
        cancelButton.isEnabled = false
        textArea.isEditable = false
        sendButton.text = "Отправка…"
        errorLabel.isVisible = false

        send(text) { error ->
            sendButton.isEnabled = true
            cancelButton.isEnabled = true
            textArea.isEditable = true
            sendButton.text = "Отправить"
            if (error != null) {
                errorLabel.text = "Не удалось отправить: $error"
                errorLabel.isVisible = true
                root.revalidate()
                onLayoutChanged?.invoke()
            } else {
                textArea.text = ""
                setExpanded(false)
            }
        }
    }

    form.add(textBox)
    form.add(errorLabel)
    form.add(JPanel(FlowLayout(FlowLayout.LEFT, 0, 0)).apply {
        isOpaque = false
        add(sendButton)
        add(Box.createHorizontalStrut(JBUI.scale(8)))
        add(cancelButton)
    })

    // FlowLayout: кнопка своей ширины, а не на всю карточку
    root.add(JPanel(FlowLayout(FlowLayout.LEFT, 0, 0)).apply {
        isOpaque = false
        add(replyButton)
    })
    root.add(form)
    return root
}
