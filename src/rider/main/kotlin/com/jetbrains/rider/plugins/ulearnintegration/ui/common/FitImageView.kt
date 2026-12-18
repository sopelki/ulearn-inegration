package com.jetbrains.rider.plugins.ulearnintegration.ui.common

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

internal class FitImageView(element: Element) : ImageView(element) {

    private data class CacheKey(val image: Image, val width: Int, val height: Int, val sysScale: Float)

    private var cache: BufferedImage? = null
    private var cacheKey: CacheKey? = null

    private fun contentSize(): Dimension? {
        val loaded = image ?: return null
        val width = loaded.getWidth(null)
        val height = loaded.getHeight(null)
        return if (width > 0 && height > 0) Dimension(width, height) else null
    }

    private fun insetX(size: Dimension) = ((super.getPreferredSpan(X_AXIS) - size.width) / 2).coerceAtLeast(0f)
    private fun insetY(size: Dimension) = ((super.getPreferredSpan(Y_AXIS) - size.height) / 2).coerceAtLeast(0f)

    private fun scale(): Float {
        val size = contentSize() ?: return 1f
        val maxWidth = JBUIScale.scale(MAX_IMAGE_WIDTH)
        return if (size.width > maxWidth) maxWidth / size.width else 1f
    }

    fun drawnBounds(allocation: Shape): Rectangle {
        val bounds = allocation.bounds
        val size = contentSize() ?: return bounds
        val scale = scale()
        return Rectangle(
            bounds.x + insetX(size).roundToInt(),
            bounds.y + insetY(size).roundToInt(),
            (size.width * scale).roundToInt(),
            (size.height * scale).roundToInt()
        )
    }

    override fun getPreferredSpan(axis: Int): Float {
        val size = contentSize() ?: return super.getPreferredSpan(axis)
        val scale = scale()
        return if (axis == X_AXIS) size.width * scale + 2 * insetX(size)
        else size.height * scale + 2 * insetY(size)
    }

    override fun getMinimumSpan(axis: Int): Float = getPreferredSpan(axis)
    override fun getMaximumSpan(axis: Int): Float = getPreferredSpan(axis)

    override fun paint(g: Graphics, allocation: Shape) {
        val loaded = image
        if (loaded == null || contentSize() == null) {
            super.paint(g, allocation)
            return
        }
        val rect = drawnBounds(allocation)
        val g2 = g.create() as Graphics2D
        try {
            val key = CacheKey(loaded, rect.width, rect.height, JBUIScale.sysScale(g2))
            var buffer = if (key == cacheKey) cache else null
            if (buffer == null) {
                val (rendered, complete) = render(g2, loaded, rect.width, rect.height)
                buffer = rendered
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

    // Рисует картинку со скруглёнными углами в отдельный буфер. Второе значение: дорисовалась ли она целиком
    private fun render(g: Graphics2D, source: Image, width: Int, height: Int): Pair<BufferedImage, Boolean> {
        val buffer = ImageUtil.createImage(g, width, height, BufferedImage.TYPE_INT_ARGB)
        val bufferGraphics = buffer.createGraphics()
        val complete: Boolean
        try {
            bufferGraphics.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON)
            bufferGraphics.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_BICUBIC)
            bufferGraphics.setRenderingHint(RenderingHints.KEY_RENDERING, RenderingHints.VALUE_RENDER_QUALITY)

            val arc = JBUI.scale(CORNER_RADIUS) * 2
            bufferGraphics.color = Color.WHITE
            bufferGraphics.fillRoundRect(0, 0, width, height, arc, arc)

            bufferGraphics.composite = AlphaComposite.SrcIn
            complete = bufferGraphics.drawImage(source, 0, 0, width, height, null)
        } finally {
            bufferGraphics.dispose()
        }
        return buffer to complete
    }

    private companion object {
        const val MAX_IMAGE_WIDTH = 575f
        const val CORNER_RADIUS = 8
    }
}

val FitImagesExtension = object : ExtendableHTMLViewFactory.Extension {
    override fun invoke(elem: Element, view: View): View? =
        if (elem.attributes.getAttribute(StyleConstants.NameAttribute) == HTML.Tag.IMG) FitImageView(elem) else null
}
