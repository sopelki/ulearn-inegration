package com.jetbrains.rider.plugins.ulearnintegration.ui

import com.intellij.util.ui.JBUI
import java.awt.Dimension
import java.awt.Rectangle
import javax.swing.JComponent
import javax.swing.JPanel
import javax.swing.Scrollable
import javax.swing.SwingConstants

/**
 * Прижимает содержимое к левому краю и не даёт ему быть шире maxWidth.
 * Ширина содержимого = min(ширина окна, maxWidth), рамки при этом не меняются.
 */
class WidthLimitedPanel(
    private val content: JComponent,
    private val maxWidth: Int,   // в физических пикселях
) : JPanel(null), Scrollable {

    init {
        add(content)
    }

    override fun doLayout() {
        val w = contentWidth()
        content.setBounds(0, 0, w, contentHeight(w))
    }

    override fun getPreferredSize(): Dimension {
        val w = contentWidth()
        return Dimension(w, contentHeight(w))
    }

    private fun contentWidth(): Int = maxOf(minOf(width, maxWidth), content.minimumSize.width)

    // Высота текста зависит от ширины: сначала задаём ширину, потом спрашиваем высоту
    private fun contentHeight(w: Int): Int {
        content.setSize(w, Short.MAX_VALUE.toInt())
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