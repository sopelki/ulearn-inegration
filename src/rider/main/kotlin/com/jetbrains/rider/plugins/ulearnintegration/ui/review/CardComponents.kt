package com.jetbrains.rider.plugins.ulearnintegration.ui.review

import com.intellij.ide.BrowserUtil
import com.intellij.ui.ColorUtil
import com.intellij.ui.JBColor
import com.intellij.ui.components.JBLabel
import com.intellij.ui.components.JBTextArea
import com.intellij.util.ui.HTMLEditorKitBuilder
import com.intellij.util.ui.JBFont
import com.intellij.util.ui.JBUI
import com.intellij.util.ui.UIUtil
import com.jetbrains.rider.plugins.ulearnintegration.ui.user.FitImagesExtension
import com.jetbrains.rider.plugins.ulearnintegration.ui.practice.PracticeHtml
import java.awt.*
import java.net.URI
import javax.swing.*
import javax.swing.event.HyperlinkEvent
import javax.swing.text.html.HTMLDocument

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

    override fun addLayoutComponent(name: String?, comp: Component?) = Unit
    override fun removeLayoutComponent(comp: Component?) = Unit
}

fun verticalStack(gap: Int = 0): JPanel = JPanel(VerticalStackLayout(JBUI.scale(gap))).apply { isOpaque = false }

open class RoundedCard(gap: Int = 6, private val rounded: Boolean = true) : JPanel(VerticalStackLayout(JBUI.scale(gap))) {

    init {
        isOpaque = false
        border = JBUI.Borders.empty(12, 14)
    }

    override fun paintComponent(g: Graphics) {
        val g2 = g.create() as Graphics2D
        try {
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON)
            g2.color = background()
            if (rounded) {
                val arc = JBUI.scale(ARC)
                g2.fillRoundRect(0, 0, width, height, arc, arc)
            } else {
                g2.fillRect(0, 0, width, height)
            }
        } finally {
            g2.dispose()
        }
        super.paintComponent(g)
    }

    companion object {
        private const val ARC = 12
        private const val CONTRAST = 0.05

        fun background(): Color = ColorUtil.mix(UIUtil.getPanelBackground(), UIUtil.getLabelForeground(), CONTRAST)
    }
}

class PillLabel(text: String, private val fill: Color) : JBLabel(text) {

    init {
        isOpaque = false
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
        super.paintComponent(g)
    }
}

fun cardButton(text: String, action: () -> Unit): JButton = JButton(text).apply {
    isOpaque = false
    background = RoundedCard.background()
    putClientProperty("JButton.backgroundColor", RoundedCard.background())
    putClientProperty("JButton.textColor", JBUI.CurrentTheme.Link.Foreground.ENABLED)
    addActionListener { action() }
}

fun htmlText(html: String): JComponent = JEditorPane().apply {
    editorKit = HTMLEditorKitBuilder()
        .withViewFactoryExtensions(FitImagesExtension, CodeExtension)
        .build()
    isEditable = false
    isOpaque = false
    border = JBUI.Borders.empty()
    (document as HTMLDocument).base = URI(ULEARN_URL).toURL()
    text = "<html><head><style>${PracticeHtml.css()}$TIGHT_CSS</style></head><body>$html</body></html>"
    addHyperlinkListener { e ->
        if (e.eventType == HyperlinkEvent.EventType.ACTIVATED) e.url?.let { BrowserUtil.browse(it) }
    }
}

private const val ULEARN_URL = "https://ulearn.me/"

private const val TIGHT_CSS = " p { margin-bottom: 4px; } "

fun replyForm(send: (String, (String?) -> Unit) -> Unit, onLayoutChanged: (() -> Unit)? = null): JComponent {
    val textArea = JBTextArea(3, 0).apply {
        font = JBFont.label()
        lineWrap = true
        wrapStyleWord = true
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
    val root = verticalStack().apply { border = JBUI.Borders.emptyTop(4) }
    val replyButton = cardButton("Ответить") {}
    val sendButton = cardButton("Отправить") {}
    val cancelButton = cardButton("Отмена") {}

    fun setExpanded(expanded: Boolean) {
        form.isVisible = expanded
        replyButton.isVisible = !expanded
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

    root.add(JPanel(FlowLayout(FlowLayout.LEFT, 0, 0)).apply {
        isOpaque = false
        add(replyButton)
    })
    root.add(form)
    return root
}
