package com.jetbrains.rider.plugins.ulearnintegration.ui.common

import com.intellij.ui.ColorUtil
import com.intellij.util.ui.JBUI
import com.intellij.util.ui.UIUtil
import java.awt.Color
import java.awt.Graphics
import java.awt.Graphics2D
import java.awt.RenderingHints
import javax.swing.JPanel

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
