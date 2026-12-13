package com.jetbrains.rider.plugins.ulearnintegration.ui

import com.intellij.ide.BrowserUtil
import com.intellij.ui.ColorUtil
import com.intellij.ui.components.JBLabel
import com.intellij.util.ui.HTMLEditorKitBuilder
import com.intellij.util.ui.JBUI
import com.intellij.util.ui.UIUtil
import java.awt.Color
import java.awt.Container
import java.awt.Dimension
import java.awt.Graphics
import java.awt.Graphics2D
import java.awt.LayoutManager
import java.awt.RenderingHints
import java.net.URI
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
    editorKit = HTMLEditorKitBuilder().build()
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
