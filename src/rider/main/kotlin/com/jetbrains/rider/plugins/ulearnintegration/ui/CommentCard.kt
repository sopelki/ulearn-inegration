package com.jetbrains.rider.plugins.ulearnintegration.ui

import com.intellij.icons.AllIcons
import com.intellij.ui.ColorUtil
import com.intellij.ui.JBColor
import com.intellij.ui.components.JBLabel
import com.intellij.util.ui.JBFont
import com.intellij.util.ui.JBUI
import com.intellij.util.ui.UIUtil
import com.jetbrains.rd.ide.model.SlideCommentInfo
import java.awt.BorderLayout
import java.awt.FlowLayout
import java.awt.GridBagLayout
import javax.swing.JButton
import javax.swing.JComponent
import javax.swing.JPanel
import javax.swing.JScrollPane
import javax.swing.SwingUtilities

/**
 * Ставит прокрутку [scroll] в положение [position] после того, как Swing обработает уже поставленные в очередь события.
 *
 * Зачем: каждый HTML-текст в карточке (JEditorPane) после установки текста ставит курсор в конец
 * и через очередь событий просит прокрутить к нему. Новые карточки и ответы добавляются ниже,
 * поэтому вкладка уезжала вниз. Наш вызов встаёт в очередь после этих просьб и возвращает прокрутку на место.
 */
fun keepScroll(scroll: JScrollPane, position: Int) {
    // invokeLater: выполнить позже в UI-потоке, когда очередь дойдёт (как Dispatcher.BeginInvoke в WPF)
    SwingUtilities.invokeLater { scroll.verticalScrollBar.value = position }
}

/**
 * Карточка комментария под практикой: аватарка и автор (и пометка «Закреплён»), текст, дата и лайки,
 * затем, если есть ответы, кнопка «Скрыть ответы» / «Показать ответы» с их количеством и сами ответы.
 *
 * Ответы: сначала видны первые [FIRST_REPLIES]. Если их больше, под ними кнопка «Показать все ответы»,
 * после нажатия видны все, а кнопка пропадает. «Скрыть ответы» убирает блок ответов целиком.
 */
class CommentCard(
    private val comment: SlideCommentInfo,
    // Отправка ответа: текст и функция, которую надо вызвать по итогу (текст ошибки или null). null - отвечать нельзя
    onReply: ((text: String, onDone: (error: String?) -> Unit) -> Unit)? = null,
    // Сразу показать все ответы (после своего ответа: он последний и иначе был бы скрыт)
    showAllRepliesAtStart: Boolean = false,
) : RoundedCard(gap = 10) {

    /** id комментария: по нему вкладка находит карточку, чтобы заменить её после ответа. */
    val commentId: Int get() = comment.id

    // Состояние блока ответов. var: меняется по кнопкам
    private var repliesVisible = true
    private var showAllReplies = showAllRepliesAtStart

    private val toggleButton: JButton = cardButton("") {
        repliesVisible = !repliesVisible
        updateReplies()
    }

    // Блок ответов: линия сверху, отступ слева, внутри ответы и, если нужно, «Показать все ответы»
    private val repliesPanel = verticalStack(gap = 14).apply {
        // customLine(цвет, сверху, слева, снизу, справа): линия только сверху; compound: линия, а под ней отступы
        border = JBUI.Borders.compound(
            JBUI.Borders.customLine(JBColor.border(), 1, 0, 0, 0),
            JBUI.Borders.empty(14, REPLY_INDENT, 0, 0),
        )
    }

    init {
        add(header())
        add(htmlText(PracticeHtml.prepare(comment.html)))
        add(metaLabel(comment.publishTime, comment.likesCount))

        if (comment.replies.isNotEmpty()) {
            add(repliesToggleRow())
            add(repliesPanel)
            updateReplies()
        }
        // Форма ответа внизу карточки, как у ревью
        onReply?.let { add(replyForm(it)) }
    }

    /** Аватарка и имя автора слева, пометка «Закреплён» справа. */
    private fun header(): JComponent = JPanel(BorderLayout()).apply {
        isOpaque = false
        add(author(comment.authorName, comment.authorAvatarUrl, AVATAR_SIZE, JBFont.label().biggerOn(2f).asBold()),
            BorderLayout.WEST)
        if (comment.isPinned) {
            val pin = PillLabel("Закреплён", ColorUtil.mix(RoundedCard.background(), UIUtil.getLabelForeground(), 0.08))
            pin.icon = AllIcons.General.Pin
            pin.foreground = UIUtil.getContextHelpForeground()
            // GridBagLayout держит плашку в её размере и по центру по высоте, а не растянутой до высоты аватарки
            add(JPanel(GridBagLayout()).apply {
                isOpaque = false
                add(pin)
            }, BorderLayout.EAST)
        }
    }

    /** Кнопка «Скрыть/Показать ответы» и рядом «2 ответа». */
    private fun repliesToggleRow(): JComponent = JPanel(FlowLayout(FlowLayout.LEFT, 0, 0)).apply {
        isOpaque = false
        add(toggleButton)
        add(JBLabel(repliesCountText(comment.replies.size)).apply {
            font = JBFont.label().asBold()
            foreground = JBUI.CurrentTheme.Link.Foreground.ENABLED
            border = JBUI.Borders.emptyLeft(12)
        })
    }

    /** Перестраивает блок ответов по текущему состоянию кнопок, не сдвигая прокрутку вкладки. */
    private fun updateReplies() {
        // Прокрутка, внутри которой лежит карточка (null, пока карточка ещё не добавлена на экран)
        val scroll = SwingUtilities.getAncestorOfClass(JScrollPane::class.java, this) as? JScrollPane
        val position = scroll?.verticalScrollBar?.value
        rebuildReplies()
        if (scroll != null && position != null) keepScroll(scroll, position)
    }

    private fun rebuildReplies() {
        toggleButton.text = if (repliesVisible) "Скрыть ответы" else "Показать ответы"
        repliesPanel.isVisible = repliesVisible
        repliesPanel.removeAll()

        val replies = comment.replies
        // take(n): первые n элементов (как Take в LINQ)
        val shown = if (showAllReplies) replies.toList() else replies.take(FIRST_REPLIES)
        for (reply in shown) {
            repliesPanel.add(verticalStack(gap = 6).apply {
                add(author(reply.authorName, reply.authorAvatarUrl, REPLY_AVATAR_SIZE, JBFont.label().biggerOn(1f).asBold()))
                add(htmlText(PracticeHtml.prepare(reply.html)))
                add(metaLabel(reply.publishTime, reply.likesCount))
            })
        }
        if (!showAllReplies && replies.size > FIRST_REPLIES) {
            val showAllButton = cardButton("Показать все ответы") {
                showAllReplies = true
                updateReplies()
            }
            // FlowLayout: кнопка своей ширины, а не растянута на всю карточку
            repliesPanel.add(JPanel(FlowLayout(FlowLayout.LEFT, 0, 0)).apply {
                isOpaque = false
                add(showAllButton)
            })
        }
        // Размер карточки поменялся: просим раскладку пересчитаться и перерисовать
        revalidate()
        repaint()
    }

    private companion object {
        const val FIRST_REPLIES = 2
        const val REPLY_INDENT = 40
        const val AVATAR_SIZE = 32
        const val REPLY_AVATAR_SIZE = 24

        /** Аватарка и рядом имя, по центру по высоте. */
        fun author(name: String, avatarUrl: String?, avatarSize: Int, nameFont: JBFont): JComponent =
            // BorderLayout(отступ по горизонтали, по вертикали)
            JPanel(BorderLayout(JBUI.scale(10), 0)).apply {
                isOpaque = false
                add(AvatarView(name, avatarUrl, avatarSize), BorderLayout.WEST)
                add(JBLabel(name).apply { font = nameFont }, BorderLayout.CENTER)
            }

        /** Серая строка «03.05.2022 22:45   ♡ 186». */
        fun metaLabel(time: String, likes: Int): JComponent = JBLabel("$time     ♡ $likes").apply {
            foreground = UIUtil.getContextHelpForeground()
        }

        /** «1 ответ», «2 ответа», «5 ответов», «21 ответ». */
        fun repliesCountText(count: Int): String {
            val word = when {
                count % 100 in 11..14 -> "ответов"
                count % 10 == 1 -> "ответ"
                count % 10 in 2..4 -> "ответа"
                else -> "ответов"
            }
            return "$count $word"
        }
    }
}
