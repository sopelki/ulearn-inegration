package com.jetbrains.rider.plugins.ulearnintegration.ui

import com.intellij.ui.scale.JBUIScale
import com.intellij.util.ui.ExtendableHTMLViewFactory
import java.awt.*
import javax.swing.text.Element
import javax.swing.text.StyleConstants
import javax.swing.text.View
import javax.swing.text.html.HTML
import javax.swing.text.html.ImageView

/** Картинка шире MAX_IMAGE_WIDTH уменьшается до неё с сохранением пропорций. Остальные не меняются. */
internal class FitImageView(elem: Element) : ImageView(elem) {

    /** Коэффициент масштаба. Зависит только от исходной ширины картинки, не от размера вкладки. */
    private fun scale(): Float {
        val naturalWidth = super.getPreferredSpan(X_AXIS)
        val max = JBUIScale.scale(MAX_IMAGE_WIDTH)
        return if (naturalWidth > max) max / naturalWidth else 1f
    }

    /** Прямоугольник, который картинка занимает на экране. Совпадает с тем, что рисует paint. */
    fun drawnBounds(a: Shape): Rectangle {
        val r = a.bounds
        val s = scale()
        if (image == null || s >= 1f) return r
        return Rectangle(
            r.x, r.y,
            (super.getPreferredSpan(X_AXIS) * s).toInt(),
            (super.getPreferredSpan(Y_AXIS) * s).toInt()
        )
    }

    override fun getPreferredSpan(axis: Int): Float =
        super.getPreferredSpan(axis) * scale()

    override fun getMinimumSpan(axis: Int): Float =
        super.getMinimumSpan(axis) * scale()

    override fun getMaximumSpan(axis: Int): Float =
        super.getMaximumSpan(axis) * scale()

    override fun paint(g: Graphics, a: Shape) {
        val img = image
        if (img == null || scale() >= 1f) {
            super.paint(g, a)
            return
        }
        val rect = drawnBounds(a)
        val g2 = g.create() as Graphics2D
        try {
            g2.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_BICUBIC)
            g2.setRenderingHint(RenderingHints.KEY_RENDERING, RenderingHints.VALUE_RENDER_QUALITY)
            g2.drawImage(img, rect.x, rect.y, rect.width, rect.height, null)
        } finally {
            g2.dispose()
        }
    }

    private companion object {
        const val MAX_IMAGE_WIDTH = 575f
    }
}

/** Подключается к редактору: для тегов img отдаёт FitImageView, остальное оставляет по умолчанию. */
val FitImagesExtension = object : ExtendableHTMLViewFactory.Extension {
    override fun invoke(elem: Element, view: View): View? =
        if (elem.attributes.getAttribute(StyleConstants.NameAttribute) == HTML.Tag.IMG) FitImageView(elem) else null
}