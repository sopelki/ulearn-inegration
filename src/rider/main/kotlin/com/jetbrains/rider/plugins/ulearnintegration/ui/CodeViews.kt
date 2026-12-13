package com.jetbrains.rider.plugins.ulearnintegration.ui

import com.intellij.ui.ColorUtil
import com.intellij.ui.JBColor
import com.intellij.util.ui.ExtendableHTMLViewFactory
import com.intellij.util.ui.JBUI
import com.intellij.util.ui.UIUtil
import java.awt.Graphics
import java.awt.Graphics2D
import java.awt.RenderingHints
import java.awt.Shape
import javax.swing.text.Element
import javax.swing.text.StyleConstants
import javax.swing.text.View
import javax.swing.text.html.BlockView
import javax.swing.text.html.HTML

/** Блок кода (<div class="code">) со скруглёнными углами. */
internal class CodeBlockView(elem: Element) : BlockView(elem, Y_AXIS) {
    override fun paint(g: Graphics, a: Shape) {
        val r = a.bounds
        // allocation включает CSS-margin (4 сверху, 12 снизу), в заливку его не берём
        val top = JBUI.scale(4)
        val bottom = JBUI.scale(12)
        val base = container?.background ?: UIUtil.getPanelBackground()
        val g2 = g.create() as Graphics2D
        try {
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON)
            val arc = JBUI.scale(12)
            val h = r.height - top - bottom
            g2.color = ColorUtil.mix(base, UIUtil.getLabelForeground(), PracticeHtml.CODE_BLOCK_CONTRAST)
            g2.fillRoundRect(r.x, r.y + top, r.width - 1, h, arc, arc)
            g2.color = JBColor.border()
            g2.drawRoundRect(r.x, r.y + top, r.width - 1, h, arc, arc)
        } finally {
            g2.dispose()
        }
        super.paint(g, a)
    }
}

val CodeExtension = object : ExtendableHTMLViewFactory.Extension {
    override fun invoke(elem: Element, view: View): View? {
        val attrs = elem.attributes
        val isDiv = attrs.getAttribute(StyleConstants.NameAttribute) == HTML.Tag.DIV
        return if (isDiv && attrs.getAttribute(HTML.Attribute.CLASS) == "code") CodeBlockView(elem) else null
    }
}