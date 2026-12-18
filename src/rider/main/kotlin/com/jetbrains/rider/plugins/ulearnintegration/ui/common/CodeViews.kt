package com.jetbrains.rider.plugins.ulearnintegration.ui.common

import com.intellij.ui.ColorUtil
import com.intellij.ui.JBColor
import com.intellij.util.ui.ExtendableHTMLViewFactory
import com.intellij.util.ui.JBUI
import com.intellij.util.ui.UIUtil
import com.jetbrains.rider.plugins.ulearnintegration.ui.practice.PracticeHtml
import java.awt.Graphics
import java.awt.Graphics2D
import java.awt.RenderingHints
import java.awt.Shape
import javax.swing.text.Element
import javax.swing.text.StyleConstants
import javax.swing.text.View
import javax.swing.text.html.BlockView
import javax.swing.text.html.HTML

internal class CodeBlockView(element: Element) : BlockView(element, Y_AXIS) {
    override fun paint(g: Graphics, allocation: Shape) {
        val bounds = allocation.bounds
        val top = JBUI.scale(4)
        val bottom = JBUI.scale(12)
        val base = container?.background ?: UIUtil.getPanelBackground()
        val g2 = g.create() as Graphics2D
        try {
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON)
            val arc = JBUI.scale(12)
            val blockHeight = bounds.height - top - bottom
            g2.color = ColorUtil.mix(base, UIUtil.getLabelForeground(), PracticeHtml.CODE_BLOCK_CONTRAST)
            g2.fillRoundRect(bounds.x, bounds.y + top, bounds.width - 1, blockHeight, arc, arc)
            g2.color = JBColor.border()
            g2.drawRoundRect(bounds.x, bounds.y + top, bounds.width - 1, blockHeight, arc, arc)
        } finally {
            g2.dispose()
        }
        super.paint(g, allocation)
    }
}

val CodeExtension = object : ExtendableHTMLViewFactory.Extension {
    override fun invoke(elem: Element, view: View): View? {
        val attributes = elem.attributes
        val isDiv = attributes.getAttribute(StyleConstants.NameAttribute) == HTML.Tag.DIV
        return if (isDiv && attributes.getAttribute(HTML.Attribute.CLASS) == "code") CodeBlockView(elem) else null
    }
}
