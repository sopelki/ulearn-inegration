package com.jetbrains.rider.plugins.ulearnintegration.ui.common

import com.intellij.util.ui.JBUI
import java.awt.Dimension
import java.awt.Rectangle
import javax.swing.JComponent
import javax.swing.JPanel
import javax.swing.Scrollable
import javax.swing.SwingConstants

class WidthLimitedPanel(
    private val content: JComponent,
    private val maxWidth: Int,
) : JPanel(null), Scrollable {

    init {
        add(content)
    }

    override fun doLayout() {
        val columnWidth = contentWidth()
        content.setBounds(0, 0, columnWidth, contentHeight(columnWidth))
    }

    override fun getPreferredSize(): Dimension {
        val columnWidth = contentWidth()
        return Dimension(columnWidth, contentHeight(columnWidth))
    }

    private fun contentWidth(): Int = maxOf(minOf(width, maxWidth), content.minimumSize.width)

    private fun contentHeight(columnWidth: Int): Int {
        content.setSize(columnWidth, Short.MAX_VALUE.toInt())
        return content.preferredSize.height
    }

    override fun getPreferredScrollableViewportSize(): Dimension = preferredSize

    override fun getScrollableUnitIncrement(visibleRect: Rectangle, orientation: Int, direction: Int): Int =
        JBUI.scale(16)

    override fun getScrollableBlockIncrement(visibleRect: Rectangle, orientation: Int, direction: Int): Int =
        if (orientation == SwingConstants.VERTICAL) visibleRect.height else visibleRect.width

    override fun getScrollableTracksViewportWidth(): Boolean {
        val viewportWidth = (parent as? javax.swing.JViewport)?.width ?: width
        return viewportWidth >= content.minimumSize.width
    }

    override fun getScrollableTracksViewportHeight(): Boolean = false
}