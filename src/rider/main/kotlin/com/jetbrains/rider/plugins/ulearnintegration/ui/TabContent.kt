package com.jetbrains.rider.plugins.ulearnintegration.ui

import com.intellij.ui.components.JBTextArea
import com.intellij.util.ui.JBFont
import com.intellij.util.ui.JBUI
import com.intellij.util.ui.UIUtil
import com.jetbrains.rider.plugins.ulearnintegration.ui.review.verticalStack
import java.awt.BorderLayout
import java.awt.CardLayout
import java.awt.FlowLayout
import javax.swing.JButton
import javax.swing.JComponent
import javax.swing.JPanel

/**
 * Содержимое вкладки или вместо него одно сообщение («Загрузка…», «нет файла .ulearn», ошибка).
 * Все вкладки показывают сообщения через этот класс, поэтому выглядят они одинаково.
 */
class TabContent(content: JComponent) : JPanel(CardLayout()) {

    private val textArea = JBTextArea().apply {
        isEditable = false
        isFocusable = false
        isOpaque = false
        lineWrap = true
        wrapStyleWord = true
        font = JBFont.label()
        foreground = UIUtil.getLabelForeground()
        border = JBUI.Borders.empty()
    }

    private val actionButton = JButton()

    private val actionRow = JPanel(FlowLayout(FlowLayout.LEFT, 0, 0)).apply {
        isOpaque = false
        add(actionButton)
    }

    private var action: (() -> Unit)? = null

    var isShowingMessage = false
        private set

    init {
        actionButton.addActionListener { action?.invoke() }

        val message = JPanel(BorderLayout()).apply {
            add(verticalStack(gap = 10).apply {
                border = JBUI.Borders.empty(12, SIDE_PADDING)
                add(textArea)
                add(actionRow)
            }, BorderLayout.NORTH)
        }
        add(message, MESSAGE)
        add(content, CONTENT)
        showMessage("Загрузка…")
    }

    /** Показывает сообщение вместо содержимого. Кнопка под ним появляется, только если задан actionText. */
    fun showMessage(text: String, actionText: String? = null, onAction: (() -> Unit)? = null) {
        textArea.text = text
        action = onAction
        actionButton.text = actionText.orEmpty()
        actionRow.isVisible = actionText != null && onAction != null
        isShowingMessage = true
        (layout as CardLayout).show(this, MESSAGE)
        revalidate()
        repaint()
    }

    fun showContent() {
        isShowingMessage = false
        (layout as CardLayout).show(this, CONTENT)
    }

    private companion object {
        const val MESSAGE = "message"
        const val CONTENT = "content"
        const val SIDE_PADDING = 16
    }
}
