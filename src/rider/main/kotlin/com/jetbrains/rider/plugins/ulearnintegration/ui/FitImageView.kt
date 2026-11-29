package com.jetbrains.rider.plugins.ulearnintegration.ui

import com.intellij.util.ui.ExtendableHTMLViewFactory
import javax.swing.text.Element
import javax.swing.text.StyleConstants
import javax.swing.text.View
import javax.swing.text.html.HTML
import javax.swing.text.html.ImageView

/** Картинка, которая не шире доступной области: большие уменьшаются с сохранением пропорций. */
private class FitImageView(elem: Element) : ImageView(elem) {

    override fun getPreferredSpan(axis: Int): Float {
        val width = super.getPreferredSpan(View.X_AXIS)
        val span = if (axis == View.X_AXIS) width else super.getPreferredSpan(View.Y_AXIS)

        val c = container ?: return span
        val max = (c.width - c.insets.left - c.insets.right).toFloat()
        // Ширина ещё неизвестна или картинка помещается: оставляем как есть
        if (max <= 0f || width <= max) return span
        return span * (max / width)
    }
}

/** Подключается к редактору: для тегов img отдаёт FitImageView, остальное оставляет по умолчанию. */
val FitImagesExtension = object : ExtendableHTMLViewFactory.Extension {
    override fun invoke(elem: Element, view: View): View? =
        if (elem.attributes.getAttribute(StyleConstants.NameAttribute) == HTML.Tag.IMG) FitImageView(elem) else null
}