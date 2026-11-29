package com.jetbrains.rider.plugins.ulearnintegration.ui

import com.intellij.util.ui.ExtendableHTMLViewFactory
import java.awt.Graphics
import java.awt.Shape
import javax.swing.text.Element
import javax.swing.text.StyleConstants
import javax.swing.text.View
import javax.swing.text.html.HTML
import javax.swing.text.html.ImageView

/** Картинка, которая не шире доступной области: большие уменьшаются с сохранением пропорций. */
private class FitImageView(elem: Element) : ImageView(elem) {

    /** Коэффициент масштабирования: 1 — без изменений, меньше 1 — уменьшение. */
    private fun fitScale(): Float {
        val naturalWidth = super.getPreferredSpan(View.X_AXIS)
        val c = container ?: return 1f
        val max = (c.width - c.insets.left - c.insets.right).toFloat()
        // Ширина ещё неизвестна или картинка помещается: оставляем как есть
        if (max <= 0f || naturalWidth <= max) return 1f
        return max / naturalWidth
    }

    override fun getPreferredSpan(axis: Int): Float =
        super.getPreferredSpan(axis) * fitScale()

    override fun paint(g: Graphics, a: Shape) {
        val scale = fitScale()
        val img = image
        if (img == null || scale >= 1f) {
            super.paint(g, a)
            return
        }
        val rect = a.bounds
        val w = (super.getPreferredSpan(View.X_AXIS) * scale).toInt()
        val h = (super.getPreferredSpan(View.Y_AXIS) * scale).toInt()
        g.drawImage(img, rect.x, rect.y, w, h, null)
    }
}

/** Подключается к редактору: для тегов img отдаёт FitImageView, остальное оставляет по умолчанию. */
val FitImagesExtension = object : ExtendableHTMLViewFactory.Extension {
    override fun invoke(elem: Element, view: View): View? =
        if (elem.attributes.getAttribute(StyleConstants.NameAttribute) == HTML.Tag.IMG) FitImageView(elem) else null
}