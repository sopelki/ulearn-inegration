package com.jetbrains.rider.plugins.ulearnintegration.ui

import com.intellij.ui.scale.JBUIScale
import com.intellij.util.ui.ExtendableHTMLViewFactory
import java.awt.Graphics
import java.awt.Graphics2D
import java.awt.RenderingHints
import java.awt.Shape
import javax.swing.text.Element
import javax.swing.text.StyleConstants
import javax.swing.text.View
import javax.swing.text.html.HTML
import javax.swing.text.html.ImageView

/** Картинка шире MAX_IMAGE_WIDTH уменьшается до неё с сохранением пропорций. Остальные не меняются. */
private class FitImageView(elem: Element) : ImageView(elem) {

    /** Коэффициент масштаба. Зависит только от исходной ширины картинки, не от размера вкладки. */
    private fun scale(): Float {
        val naturalWidth = super.getPreferredSpan(X_AXIS)
        val max = JBUIScale.scale(MAX_IMAGE_WIDTH)
        return if (naturalWidth > max) max / naturalWidth else 1f
    }

    override fun getPreferredSpan(axis: Int): Float =
        super.getPreferredSpan(axis) * scale()

    override fun getMinimumSpan(axis: Int): Float =
        super.getMinimumSpan(axis) * scale()

    override fun getMaximumSpan(axis: Int): Float =
        super.getMaximumSpan(axis) * scale()

    override fun paint(g: Graphics, a: Shape) {
        val scale = scale()
        val img = image
        if (img == null || scale >= 1f) {
            super.paint(g, a)
            return
        }
        val rect = a.bounds
        val w = (super.getPreferredSpan(X_AXIS) * scale).toInt()
        val h = (super.getPreferredSpan(Y_AXIS) * scale).toInt()

        val g2 = g.create() as Graphics2D
        try {
            g2.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_BICUBIC)
            g2.setRenderingHint(RenderingHints.KEY_RENDERING, RenderingHints.VALUE_RENDER_QUALITY)
            g2.drawImage(img, rect.x, rect.y, w, h, null)
        } finally {
            g2.dispose()
        }
    }

    private companion object {
        const val MAX_IMAGE_WIDTH = 600f   // максимальная ширина картинки в логических пикселях
    }
}

/** Подключается к редактору: для тегов img отдаёт FitImageView, остальное оставляет по умолчанию. */
val FitImagesExtension = object : ExtendableHTMLViewFactory.Extension {
    override fun invoke(elem: Element, view: View): View? =
        if (elem.attributes.getAttribute(StyleConstants.NameAttribute) == HTML.Tag.IMG) FitImageView(elem) else null
}