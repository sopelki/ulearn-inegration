package com.jetbrains.rider.plugins.ulearnintegration.ui.common

import com.intellij.ide.BrowserUtil
import com.intellij.ui.JBColor
import com.intellij.ui.components.JBLabel
import com.intellij.ui.components.JBTextArea
import com.intellij.util.ui.HTMLEditorKitBuilder
import com.intellij.util.ui.JBFont
import com.intellij.util.ui.JBUI
import com.jetbrains.rider.plugins.ulearnintegration.ui.practice.PracticeHtml
import java.awt.BorderLayout
import java.awt.FlowLayout
import java.net.URI
import javax.swing.Box
import javax.swing.JButton
import javax.swing.JComponent
import javax.swing.JEditorPane
import javax.swing.JPanel
import javax.swing.event.HyperlinkEvent
import javax.swing.text.html.HTMLDocument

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

fun replyForm(
    send: (String, (String?) -> Unit) -> Unit,
    onLayoutChanged: (() -> Unit)? = null,
    openButtonText: String = "Ответить",
): JComponent {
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
    val openButton = cardButton(openButtonText) {}
    val sendButton = cardButton("Отправить") {}
    val cancelButton = cardButton("Отмена") {}

    fun setExpanded(expanded: Boolean) {
        form.isVisible = expanded
        openButton.isVisible = !expanded
        root.revalidate()
        root.repaint()
        onLayoutChanged?.invoke()
        if (expanded) textArea.requestFocusInWindow()
    }

    openButton.addActionListener { setExpanded(true) }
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
                errorLabel.text = error
                    ?.takeIf { it.isNotBlank() }
                    ?: "Не удалось отправить. Попробуйте ещё раз."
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
        add(openButton)
    })
    root.add(form)
    return root
}
