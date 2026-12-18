package com.jetbrains.rider.plugins.ulearnintegration.ui.common

import com.intellij.util.ui.JBUI
import java.awt.Component
import java.awt.Container
import java.awt.Dimension
import java.awt.LayoutManager
import javax.swing.JPanel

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
