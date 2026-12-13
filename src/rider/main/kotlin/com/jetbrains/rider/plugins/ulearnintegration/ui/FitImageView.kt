package com.jetbrains.rider.plugins.ulearnintegration.ui

import com.intellij.ui.scale.JBUIScale
import com.intellij.util.ui.ExtendableHTMLViewFactory
import com.intellij.util.ui.ImageUtil
import com.intellij.util.ui.JBUI
import com.intellij.util.ui.UIUtil
import java.awt.*
import java.awt.image.BufferedImage
import javax.swing.text.Element
import javax.swing.text.StyleConstants
import javax.swing.text.View
import javax.swing.text.html.HTML
import javax.swing.text.html.ImageView
import kotlin.math.roundToInt

internal class FitImageView(elem: Element) : ImageView(elem) {

    private data class CacheKey(val image: Image, val width: Int, val height: Int, val sysScale: Float)

    private var cache: BufferedImage? = null
    private var cacheKey: CacheKey? = null

    /** Размер самой картинки без отступов (vspace/hspace/border). Null, пока картинка не загрузилась. */
    private fun contentSize(): Dimension? {
        val img = image ?: return null
        val w = img.getWidth(null)
        val h = img.getHeight(null)
        return if (w > 0 && h > 0) Dimension(w, h) else null
    }

    /** Отступы вокруг картинки: разница между полным размером вида и размером картинки, пополам. */
    private fun insetX(size: Dimension) = ((super.getPreferredSpan(X_AXIS) - size.width) / 2).coerceAtLeast(0f)
    private fun insetY(size: Dimension) = ((super.getPreferredSpan(Y_AXIS) - size.height) / 2).coerceAtLeast(0f)

    private fun scale(): Float {
        val size = contentSize() ?: return 1f
        val max = JBUIScale.scale(MAX_IMAGE_WIDTH)
        return if (size.width > max) max / size.width else 1f
    }

    /** Прямоугольник самой картинки на экране (без отступов). Его же используют paint и поиск картинки под курсором. */
    fun drawnBounds(a: Shape): Rectangle {
        val r = a.bounds
        val size = contentSize() ?: return r
        val s = scale()
        return Rectangle(
            r.x + insetX(size).roundToInt(),
            r.y + insetY(size).roundToInt(),
            (size.width * s).roundToInt(),
            (size.height * s).roundToInt()
        )
    }

    override fun getPreferredSpan(axis: Int): Float {
        val size = contentSize() ?: return super.getPreferredSpan(axis)
        val s = scale()
        return if (axis == X_AXIS) size.width * s + 2 * insetX(size)
        else size.height * s + 2 * insetY(size)
    }

    override fun getMinimumSpan(axis: Int): Float = getPreferredSpan(axis)
    override fun getMaximumSpan(axis: Int): Float = getPreferredSpan(axis)

    override fun paint(g: Graphics, a: Shape) {
        val img = image
        if (img == null || contentSize() == null) {
            super.paint(g, a)   // ещё грузится: штатная отрисовка (рамка-заглушка)
            return
        }
        val rect = drawnBounds(a)
        val g2 = g.create() as Graphics2D
        try {
            val key = CacheKey(img, rect.width, rect.height, JBUIScale.sysScale(g2))
            var buffer = if (key == cacheKey) cache else null
            if (buffer == null) {
                val (rendered, complete) = render(g2, img, rect.width, rect.height)
                buffer = rendered
                // Недогруженную картинку не кэшируем, иначе останется обрезанной
                if (complete) {
                    cache = rendered
                    cacheKey = key
                }
            }
            UIUtil.drawImage(g2, buffer, rect.x, rect.y, null)
        } finally {
            g2.dispose()
        }
    }

    private fun render(g: Graphics2D, img: Image, w: Int, h: Int): Pair<BufferedImage, Boolean> {
        // createImage учитывает HiDPI: буфер больше в sysScale раз, но рисуем мы в обычных координатах
        val buffer = ImageUtil.createImage(g, w, h, BufferedImage.TYPE_INT_ARGB)
        val bg = buffer.createGraphics()
        val complete: Boolean
        try {
            bg.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON)
            bg.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_BICUBIC)
            bg.setRenderingHint(RenderingHints.KEY_RENDERING, RenderingHints.VALUE_RENDER_QUALITY)

            // 1. Маска: сглаженный скруглённый прямоугольник
            val arc = JBUI.scale(CORNER_RADIUS) * 2   // в fillRoundRect это диаметр, а не радиус
            bg.color = Color.WHITE
            bg.fillRoundRect(0, 0, w, h, arc, arc)

            // 2. Картинка только там, где маска непрозрачна
            bg.composite = AlphaComposite.SrcIn
            complete = bg.drawImage(img, 0, 0, w, h, null)
        } finally {
            bg.dispose()
        }
        return buffer to complete
    }

    private companion object {
        const val MAX_IMAGE_WIDTH = 575f
        const val CORNER_RADIUS = 8
    }
}

/** Подключается к редактору: для тегов img отдаёт FitImageView, остальное оставляет по умолчанию. */
val FitImagesExtension = object : ExtendableHTMLViewFactory.Extension {
    override fun invoke(elem: Element, view: View): View? =
        if (elem.attributes.getAttribute(StyleConstants.NameAttribute) == HTML.Tag.IMG) FitImageView(elem) else null
}