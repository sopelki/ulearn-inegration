package com.jetbrains.rider.plugins.ulearnintegration.ui

import com.intellij.openapi.project.Project
import com.intellij.openapi.ui.DialogWrapper
import com.intellij.ui.components.JBScrollPane
import com.intellij.util.ui.JBUI
import java.awt.Dimension
import java.awt.image.BufferedImage
import javax.swing.ImageIcon
import javax.swing.JComponent
import javax.swing.JLabel

/** Диалог с картинкой в натуральном размере. Если картинка большая, появляется прокрутка. */
class ImageDialog(project: Project, private val image: BufferedImage) : DialogWrapper(project) {

    init {
        title = "Изображение"
        init()
    }

    override fun createCenterPanel(): JComponent {
        val maxWidth = JBUI.scale(1200)
        val maxHeight = JBUI.scale(800)
        return JBScrollPane(JLabel(ImageIcon(image))).apply {
            preferredSize =
                Dimension(minOf((image.width * 1.01).toInt(), maxWidth), minOf((image.height * 1.01).toInt(), maxHeight))
        }
    }
}