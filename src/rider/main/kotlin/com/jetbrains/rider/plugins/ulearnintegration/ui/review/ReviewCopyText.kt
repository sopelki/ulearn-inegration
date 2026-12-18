package com.jetbrains.rider.plugins.ulearnintegration.ui.review

import com.intellij.icons.AllIcons
import com.intellij.openapi.ide.CopyPasteManager
import com.intellij.ui.InplaceButton
import com.intellij.openapi.util.text.StringUtil
import com.jetbrains.rd.ide.model.ReviewComment
import com.jetbrains.rider.plugins.ulearnintegration.ui.common.cardButton
import java.awt.datatransfer.StringSelection
import javax.swing.JButton
import javax.swing.JComponent
import javax.swing.Timer

/**
 * Текст замечаний для буфера обмена:
 *
 *     1. Строка 32
 *
 *     ```
 *     stopwatch.Stop();
 *     ```
 *
 *     Комментарий: ...
 */
object ReviewCopyText {

    /** Одно замечание. [number] нужен, когда замечания копируются списком. */
    fun of(review: ReviewComment, number: Int? = null): String = buildString {
        if (number != null) append(number).append(". ")
        append(linesText(review))
        if (review.codeFragment.isNotBlank()) {
            append("\n\n```\n").append(review.codeFragment.trimEnd()).append("\n```")
        }
        append("\n\nКомментарий: ").append(commentText(review))
    }

    /** Все замечания версии нумерованным списком. */
    fun ofAll(reviews: List<ReviewComment>): String =
        reviews.mapIndexed { index, review -> of(review, index + 1) }.joinToString("\n\n\n")

    fun linesText(review: ReviewComment): String {
        val first = review.startLine + 1
        val last = review.finishLine + 1
        return if (first == last) "Строка $first" else "Строки $first–$last"
    }

    // Обычно сервер присылает исходный текст замечания. Если его нет, убираем теги из HTML
    private fun commentText(review: ReviewComment): String =
        review.text.trim().ifEmpty {
            StringUtil.unescapeXmlEntities(StringUtil.removeHtmlTags(review.renderedComment)).trim()
        }
}

/** Кнопка, которая кладёт текст в буфер обмена и на секунду с небольшим пишет «Скопировано». */
fun copyButton(label: String, text: () -> String): JButton {
    lateinit var button: JButton
    val restore = Timer(COPIED_LABEL_MS) { button.text = label }.apply { isRepeats = false }
    button = cardButton(label) {
        CopyPasteManager.getInstance().setContents(StringSelection(text()))
        button.text = "Скопировано"
        restore.restart()
    }
    return button
}

/** Маленькая иконка копирования. После нажатия на секунду с небольшим превращается в галочку. */
fun copyIconButton(tooltip: String, text: () -> String): JComponent {
    lateinit var button: InplaceButton
    val restore = Timer(COPIED_LABEL_MS) { button.setIcon(AllIcons.Actions.Copy) }.apply { isRepeats = false }
    button = InplaceButton(tooltip, AllIcons.Actions.Copy) {
        CopyPasteManager.getInstance().setContents(StringSelection(text()))
        button.setIcon(AllIcons.Actions.Checked)
        restore.restart()
    }
    return button
}

private const val COPIED_LABEL_MS = 1500
