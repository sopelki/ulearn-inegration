package com.jetbrains.rider.plugins.ulearnintegration.ui

import com.intellij.openapi.util.text.StringUtil
import com.intellij.ui.JBColor
import com.intellij.ui.components.JBLabel
import com.intellij.ui.components.JBTextArea
import com.intellij.util.ui.JBFont
import com.intellij.util.ui.JBUI
import com.intellij.util.ui.UIUtil
import com.jetbrains.rd.ide.model.ReviewComment
import java.awt.BorderLayout
import java.awt.FlowLayout
import java.awt.GridBagLayout
import javax.swing.Box
import javax.swing.JComponent
import javax.swing.JPanel

/**
 * Карточка одного замечания ревью. Сверху вниз, от главного к второстепенному:
 *
 *  [аватарка]  Автор (жирный)            - шапка, как на сайте
 *              время (мелко, серым)
 *  Текст замечания (обычный цвет)
 *  [Строки 11–25] (жёлтая плашка)   [Показать в коде]
 *  фрагмент кода (если включён в настройках)
 *  ── ответы с отступом, у каждого своя шапка с аватаркой поменьше
 *
 * Во всплывающем окне в редакторе ([onShowInCode] = null) нет плашки со строками, кнопки и кода:
 * участок и так подсвечен прямо рядом с окном.
 */
class ReviewCard(
    review: ReviewComment,
    onShowInCode: (() -> Unit)?,
    showCode: Boolean = false,
    // Отправка ответа: текст и функция, которую надо вызвать по итогу (текст ошибки или null). null - отвечать нельзя
    private val onReply: ((text: String, onDone: (error: String?) -> Unit) -> Unit)? = null,
    // Карточка поменяла высоту (раскрылось поле ответа): всплывающему окну нужно подогнать размер
    private val onLayoutChanged: (() -> Unit)? = null,
) : RoundedCard(gap = 8) {

    init {
        add(authorHeader(
            name = ReviewCodeViewer.authorName(review),
            avatarUrl = review.author?.avatarUrl,   // ?.: у бота автора нет, тогда и адреса нет
            time = review.addingTime,
            avatarSize = AVATAR_SIZE,
            nameFont = JBFont.label().biggerOn(1f).asBold(),
        ))
        add(htmlText(PracticeHtml.prepare(review.renderedComment)))

        // ?.let: этот блок выполнится, только если onShowInCode не null
        onShowInCode?.let { action ->
            add(linesRow(review, action))
            if (showCode && review.codeFragment.isNotBlank()) {
                // Через PracticeHtml.prepare, как блоки кода в тексте практики: длинные строки переносятся
                val code = "<pre><code>${StringUtil.escapeXmlEntities(review.codeFragment)}</code></pre>"
                add(htmlText(PracticeHtml.prepare(code)))
            }
        }

        if (review.comments.isNotEmpty()) add(replies(review))
        onReply?.let { add(replyForm(it)) }
    }

    /**
     * Внизу карточки кнопка «Ответить». По нажатию на её месте поле для текста и кнопки «Отправить» / «Отмена».
     * После успешной отправки поле очищается и сворачивается; новый ответ появится, когда ревью загрузится заново.
     */
    private fun replyForm(send: (String, (String?) -> Unit) -> Unit): JComponent {
        val textArea = JBTextArea(3, 0).apply {
            lineWrap = true          // переносить длинные строки
            wrapStyleWord = true     // переносить по словам, а не посреди слова
            border = JBUI.Borders.empty(6)
        }
        val textBox = JPanel(BorderLayout()).apply {
            border = JBUI.Borders.customLine(JBColor.border(), 1)
            add(textArea, BorderLayout.CENTER)
        }
        val errorLabel = JBLabel().apply {
            foreground = JBColor.namedColor("Label.errorForeground", JBColor.RED)
            isVisible = false
        }
        val form = verticalStack(gap = 6).apply { isVisible = false }
        val replyButton = cardButton("Ответить") {}
        val sendButton = cardButton("Отправить") {}
        val cancelButton = cardButton("Отмена") {}

        // Показать форму или кнопку «Ответить»; высота карточки поменялась - сообщаем наружу
        fun setExpanded(expanded: Boolean) {
            form.isVisible = expanded
            replyButton.isVisible = !expanded
            revalidate()
            repaint()
            onLayoutChanged?.invoke()
            if (expanded) textArea.requestFocusInWindow()
        }

        replyButton.addActionListener { setExpanded(true) }
        cancelButton.addActionListener {
            errorLabel.isVisible = false
            setExpanded(false)
        }
        sendButton.addActionListener {
            val text = textArea.text.trim()
            if (text.isEmpty()) return@addActionListener
            // Пока ответ отправляется, повторно отправить или поменять текст нельзя
            sendButton.isEnabled = false
            cancelButton.isEnabled = false
            textArea.isEditable = false
            sendButton.text = "Отправка…"
            errorLabel.isVisible = false

            send(text) { error ->
                sendButton.isEnabled = true
                cancelButton.isEnabled = true
                textArea.isEditable = true
                sendButton.text = "Отправить"
                if (error != null) {
                    errorLabel.text = "Не удалось отправить: $error"
                    errorLabel.isVisible = true
                    onLayoutChanged?.invoke()
                } else {
                    textArea.text = ""
                    setExpanded(false)
                }
            }
        }

        form.add(textBox)
        form.add(errorLabel)
        form.add(JPanel(FlowLayout(FlowLayout.LEFT, 0, 0)).apply {
            isOpaque = false
            add(sendButton)
            add(Box.createHorizontalStrut(JBUI.scale(8)))
            add(cancelButton)
        })

        return verticalStack().apply {
            border = JBUI.Borders.emptyTop(4)
            // FlowLayout: кнопка своей ширины, а не на всю карточку
            add(JPanel(FlowLayout(FlowLayout.LEFT, 0, 0)).apply {
                isOpaque = false
                add(replyButton)
            })
            add(form)
        }
    }

    /** Жёлтая плашка «Строки 11–25» слева (цвет как у подсветки в редакторе) и кнопка справа. */
    private fun linesRow(review: ReviewComment, onShowInCode: () -> Unit): JComponent {
        // На сервере строки считаются с нуля, а в редакторе с единицы
        val first = review.startLine + 1
        val last = review.finishLine + 1
        val lines = if (first == last) "Строка $first" else "Строки $first–$last"

        // GridBagLayout без настроек держит плашку в её естественном размере и по центру по высоте,
        // иначе BorderLayout растянул бы её до высоты кнопки
        val pill = JPanel(GridBagLayout()).apply {
            isOpaque = false
            add(PillLabel(lines, ReviewCodeViewer.ACTIVE_BACKGROUND))
        }
        return JPanel(BorderLayout()).apply {
            isOpaque = false
            add(pill, BorderLayout.WEST)
            add(cardButton("Показать в коде") { onShowInCode() }, BorderLayout.EAST)
        }
    }

    private fun replies(review: ReviewComment): JComponent {
        val list = verticalStack(gap = 12).apply {
            // Отступ слева, как у ответов на сайте
            border = JBUI.Borders.empty(8, 20, 0, 0)
            add(JBLabel(repliesTitle(review.comments.size)).apply {
                foreground = JBColor.namedColor("Link.activeForeground", JBColor.BLUE)
                font = JBFont.small()
            })
            for (reply in review.comments) {
                add(verticalStack(gap = 6).apply {
                    add(authorHeader(
                        name = reply.author.visibleName,
                        avatarUrl = reply.author.avatarUrl,
                        time = reply.publishTime,
                        avatarSize = REPLY_AVATAR_SIZE,
                        nameFont = JBFont.label().asBold(),
                    ))
                    add(htmlText(PracticeHtml.prepare(reply.renderedText)))
                })
            }
        }
        // Разделитель над ответами
        return verticalStack().apply {
            border = JBUI.Borders.customLineTop(JBColor.border())
            add(list)
        }
    }

    // companion object: аналог static в C#
    private companion object {
        const val AVATAR_SIZE = 32
        const val REPLY_AVATAR_SIZE = 24

        /** Аватарка слева, справа имя и под ним мелкое серое время (если известно). */
        fun authorHeader(name: String, avatarUrl: String?, time: String, avatarSize: Int, nameFont: JBFont): JComponent {
            val texts = verticalStack(gap = 0).apply {
                add(JBLabel(name).apply { font = nameFont })
                if (time.isNotEmpty()) {
                    add(JBLabel(time).apply {
                        font = JBFont.small()
                        foreground = UIUtil.getContextHelpForeground()
                    })
                }
            }
            // Аватарку тоже кладём через GridBagLayout, чтобы BorderLayout не растянул её по высоте
            val avatar = JPanel(GridBagLayout()).apply {
                isOpaque = false
                add(AvatarView(name, avatarUrl, avatarSize))
            }
            // BorderLayout(отступ по горизонтали, по вертикали)
            return JPanel(BorderLayout(JBUI.scale(10), 0)).apply {
                isOpaque = false
                add(avatar, BorderLayout.WEST)
                add(texts, BorderLayout.CENTER)
            }
        }

        // 1 ответ, 2 ответа, 5 ответов, 11 ответов, 21 ответ
        fun repliesTitle(count: Int): String {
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
