package com.jetbrains.rider.plugins.ulearnintegration.ui

import com.intellij.openapi.application.ApplicationManager
import com.intellij.openapi.application.ModalityState
import com.intellij.ui.JBColor
import com.intellij.util.ui.JBFont
import com.intellij.util.ui.JBUI
import java.awt.AlphaComposite
import java.awt.Color
import java.awt.Dimension
import java.awt.Graphics
import java.awt.Graphics2D
import java.awt.RenderingHints
import java.awt.geom.Ellipse2D
import java.awt.image.BufferedImage
import java.net.URI
import java.util.concurrent.ConcurrentHashMap
import javax.imageio.ImageIO
import javax.swing.JComponent
import kotlin.math.ceil

/**
 * Круглая аватарка автора размером [sizePx] (до масштабирования под экран).
 * Пока картинка грузится, или если её нет либо не удалось скачать, рисуется базовая аватарка:
 * цветной круг с первой буквой имени, как на сайте. Цвет зависит от имени, поэтому у одного человека он всегда один.
 */
class AvatarView(private val name: String, url: String?, sizePx: Int) : JComponent() {

    private val size = JBUI.scale(sizePx)

    // Уже скачанная картинка из кэша; null - рисуем букву
    private var image: BufferedImage? = url?.let { cache[resolve(it)] }

    // Готовый круг под размер в настоящих пикселях экрана; пересчитывается, если поменялся масштаб или картинка
    private var rendered: BufferedImage? = null
    private var renderedFrom: BufferedImage? = null

    init {
        val dimension = Dimension(size, size)
        preferredSize = dimension
        minimumSize = dimension
        if (url != null && image == null) load(resolve(url))
    }

    override fun paintComponent(g: Graphics) {
        val g2 = g.create() as Graphics2D
        try {
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON)
            g2.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON)
            g2.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_BICUBIC)
            val circle = Ellipse2D.Float(0f, 0f, size.toFloat(), size.toFloat())

            val loaded = image
            if (loaded != null) {
                // Масштаб экрана (на 150% это 1.5): кружок в size логических точек занимает столько настоящих пикселей
                val devicePx = ceil(size * g2.transform.scaleX).toInt().coerceAtLeast(1)
                val circleImage = rendered?.takeIf { it.width == devicePx && renderedFrom === loaded }
                    ?: circleImage(loaded, devicePx).also {
                        rendered = it
                        renderedFrom = loaded
                    }
                // Картинка уже ровно нужного размера в пикселях экрана: рисуется один в один, без растягивания
                g2.drawImage(circleImage, 0, 0, size, size, null)
            } else {
                g2.color = colorFor(name)
                g2.fill(circle)
                // Первая буква по центру круга
                val letter = name.trim().firstOrNull()?.uppercase() ?: "?"
                g2.font = JBFont.label().asBold().deriveFont(size * 0.45f)
                g2.color = Color.WHITE
                val metrics = g2.fontMetrics
                val x = (size - metrics.stringWidth(letter)) / 2
                val y = (size - metrics.height) / 2 + metrics.ascent
                g2.drawString(letter, x, y)
            }
        } finally {
            g2.dispose()
        }
    }

    private fun load(url: String) {
        if (url in failed) return
        val app = ApplicationManager.getApplication()
        app.executeOnPooledThread {   // сеть не в UI-потоке
            // runCatching { } - как try/catch, который превращает исключение в результат; getOrNull: null при ошибке
            val loaded = runCatching { ImageIO.read(URI(url).toURL()) }.getOrNull()
            if (loaded == null) {
                failed.add(url)
                return@executeOnPooledThread
            }
            cache[url] = loaded
            // ModalityState.any(): выполнить, даже если открыто модальное окно (см. уроки в CLAUDE.local.md)
            app.invokeLater({
                image = loaded
                repaint()
            }, ModalityState.any())
        }
    }

    // companion object: аналог static в C#. Кэш общий для всех аватарок: вкладка «Ревью» перерисовывается
    // при каждом показе, и без кэша картинки скачивались бы каждый раз заново
    private companion object {
        val cache = ConcurrentHashMap<String, BufferedImage>()
        // Адреса, которые не удалось скачать: второй раз не пробуем, сразу рисуем букву
        val failed: MutableSet<String> = ConcurrentHashMap.newKeySet()

        // Цвета базовых аватарок (светлая тема, тёмная тема)
        val PALETTE = listOf(
            JBColor(Color(0xE48AAE), Color(0xB0577B)),
            JBColor(Color(0x7FA7E0), Color(0x4D72A8)),
            JBColor(Color(0x7CC4A0), Color(0x4A8F6D)),
            JBColor(Color(0xE0A86A), Color(0xA8743A)),
            JBColor(Color(0xA894DE), Color(0x7563A8)),
            JBColor(Color(0x6EC0C8), Color(0x3E8A92)),
        )

        /**
         * Круглая аватарка [px]×[px] настоящих пикселей из картинки любого размера и пропорций.
         *
         * Почему не просто drawImage(картинка, 0, 0, size, size): так неквадратная картинка растягивается,
         * а большая уменьшается за один шаг и выглядит пиксельной (теряется почти вся информация).
         * Здесь: 1) вырезаем квадрат из середины, 2) уменьшаем по шагам вдвое, 3) накладываем на сглаженный круг.
         */
        fun circleImage(source: BufferedImage, px: Int): BufferedImage {
            val side = minOf(source.width, source.height)
            val square = source.getSubimage((source.width - side) / 2, (source.height - side) / 2, side, side)
            val scaled = scaleSmooth(square, px)

            val result = BufferedImage(px, px, BufferedImage.TYPE_INT_ARGB)
            val g = result.createGraphics()
            try {
                g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON)
                g.fill(Ellipse2D.Float(0f, 0f, px.toFloat(), px.toFloat()))
                // SrcIn: картинка остаётся только там, где уже закрашено (внутри круга), края круга сглажены.
                // Обрезка через clip дала бы «лесенку» по краю
                g.composite = AlphaComposite.SrcIn
                g.drawImage(scaled, 0, 0, px, px, null)
            } finally {
                g.dispose()
            }
            return result
        }

        /** Уменьшает квадратную картинку до [px] шагами не больше чем вдвое: так уменьшение остаётся плавным. */
        private fun scaleSmooth(source: BufferedImage, px: Int): BufferedImage {
            var current = source
            var side = source.width
            // do-while, как в C#: хотя бы один шаг
            do {
                side = maxOf(side / 2, px)
                val next = BufferedImage(side, side, BufferedImage.TYPE_INT_ARGB)
                val g = next.createGraphics()
                try {
                    g.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_BILINEAR)
                    g.drawImage(current, 0, 0, side, side, null)
                } finally {
                    g.dispose()
                }
                current = next
            } while (side > px)
            return current
        }

        // floorMod, а не %: hashCode бывает отрицательным, а индекс нужен от 0
        fun colorFor(name: String): Color = PALETTE[Math.floorMod(name.hashCode(), PALETTE.size)]

        // Адрес может прийти относительным ("/Content/avatar.png"): тогда он от ulearn.me
        fun resolve(url: String): String =
            if (url.startsWith("http")) url else URI("https://ulearn.me/").resolve(url).toString()
    }
}
