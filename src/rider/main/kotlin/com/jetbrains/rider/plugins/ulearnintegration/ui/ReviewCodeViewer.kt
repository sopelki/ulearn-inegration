package com.jetbrains.rider.plugins.ulearnintegration.ui

import com.intellij.icons.AllIcons
import com.intellij.openapi.actionSystem.AnAction
import com.intellij.openapi.editor.Document
import com.intellij.openapi.editor.Editor
import com.intellij.openapi.editor.ScrollType
import com.intellij.openapi.editor.event.EditorMouseEvent
import com.intellij.openapi.editor.event.EditorMouseListener
import com.intellij.openapi.editor.event.EditorMouseMotionListener
import com.intellij.openapi.editor.ex.EditorEx
import com.intellij.openapi.editor.impl.DocumentMarkupModel
import com.intellij.openapi.editor.markup.GutterIconRenderer
import com.intellij.openapi.editor.markup.HighlighterLayer
import com.intellij.openapi.editor.markup.HighlighterTargetArea
import com.intellij.openapi.editor.markup.RangeHighlighter
import com.intellij.openapi.editor.markup.TextAttributes
import com.intellij.openapi.fileEditor.FileEditorManager
import com.intellij.openapi.fileEditor.OpenFileDescriptor
import com.intellij.openapi.project.DumbAwareAction
import com.intellij.openapi.project.Project
import com.intellij.openapi.ui.popup.JBPopupFactory
import com.intellij.openapi.util.text.StringUtil
import com.intellij.testFramework.LightVirtualFile
import com.intellij.ui.JBColor
import com.intellij.ui.awt.RelativePoint
import com.intellij.ui.components.JBScrollPane
import com.intellij.util.ui.JBUI
import com.jetbrains.rd.ide.model.ReviewComment
import com.jetbrains.rd.ide.model.SubmissionVersion
import java.awt.Color
import java.awt.Cursor
import java.awt.Dimension
import java.awt.event.MouseEvent
import javax.swing.Icon

/**
 * Показывает код посылки во вкладке редактора только для чтения и подсвечивает участки, к которым есть замечания.
 * Клик по жёлтому тексту или по значку на полях открывает окно с замечанием и ответами.
 * Вкладка одна: при показе другой версии старая закрывается и открывается новая.
 *
 * Файл живёт только в памяти (LightVirtualFile): на диск не пишется и в решение не попадает.
 */
class ReviewCodeViewer(private val project: Project) {

    // Открытый сейчас файл и id посылки в нём. var: меняются при показе другой версии
    private var file: LightVirtualFile? = null
    private var shownVersionId: Long? = null

    // Подсветки открытой версии и их замечания: по ним ищем, во что попал клик
    private var highlights: List<Pair<RangeHighlighter, ReviewComment>> = emptyList()

    /** Открыта ли вкладка с кодом (пользователь мог её закрыть). */
    val isOpen: Boolean
        get() = file?.let { FileEditorManager.getInstance(project).isFileOpen(it) } ?: false

    /**
     * Открывает код версии [version]. Если передано замечание [review], ставит курсор на его начало.
     * Вызывать из UI-потока.
     */
    fun show(version: SubmissionVersion, review: ReviewComment? = null) {
        val editorManager = FileEditorManager.getInstance(project)
        val current = file

        val editor: Editor = if (current != null && shownVersionId == version.id && isOpen) {
            // Эта версия уже открыта: просто переключаемся на её вкладку
            editorManager.openTextEditor(OpenFileDescriptor(project, current), true) ?: return
        } else {
            // ?.let { } выполнится, только если current не null (как if (current != null) в C#)
            current?.let { editorManager.closeFile(it) }

            // В документах редактора переводы строк только \n, поэтому \r\n из посылки заменяем
            val code = StringUtil.convertLineSeparators(version.code)
            // Файл не помечаем как «нельзя записать»: тогда Rider пытается снять запрет и пишет
            // «Failed to make … writable». Вместо этого ниже включаем у редактора режим просмотра.
            val newFile = LightVirtualFile(fileName(version), code)
            file = newFile
            shownVersionId = version.id

            val opened = editorManager.openTextEditor(OpenFileDescriptor(project, newFile), true) ?: return
            setUp(opened, version.reviews)
            opened
        }

        if (review != null) {
            editor.caretModel.moveToOffset(offset(editor.document, review.startLine, review.startPosition))
            editor.scrollingModel.scrollToCaret(ScrollType.CENTER)
        }
    }

    private fun setUp(editor: Editor, reviews: Array<ReviewComment>) {
        // Режим просмотра: печатать нельзя, при попытке платформа сама пишет «This view is read-only».
        // as? - безопасное приведение типа (как as в C#): null, если редактор не EditorEx
        (editor as? EditorEx)?.isViewer = true

        highlights = highlight(editor.document, reviews)

        editor.addEditorMouseListener(object : EditorMouseListener {
            override fun mouseClicked(event: EditorMouseEvent) {
                if (event.mouseEvent.button != MouseEvent.BUTTON1) return
                val review = reviewAt(event) ?: return
                showPopup(review, RelativePoint(event.mouseEvent))
            }
        })

        // Курсор «рука» над подсвеченным текстом, чтобы было видно, что туда можно нажать
        editor.addEditorMouseMotionListener(object : EditorMouseMotionListener {
            override fun mouseMoved(event: EditorMouseEvent) {
                val cursor = if (reviewAt(event) != null) Cursor.getPredefinedCursor(Cursor.HAND_CURSOR) else null
                // null снимает наш курсор, и редактор возвращает свой
                (editor as? EditorEx)?.setCustomCursor(this@ReviewCodeViewer, cursor)
            }
        })
    }

    /** Замечание под мышью или null. Только если мышь над самим текстом, а не на пустом месте справа от строки. */
    private fun reviewAt(event: EditorMouseEvent): ReviewComment? {
        if (!event.isOverText) return null
        val offset = event.offset
        // firstOrNull { }: первый подходящий элемент или null (как FirstOrDefault в C#)
        return highlights.firstOrNull { (highlighter, _) ->
            offset >= highlighter.startOffset && offset < highlighter.endOffset
        }?.second
    }

    private fun highlight(document: Document, reviews: Array<ReviewComment>): List<Pair<RangeHighlighter, ReviewComment>> {
        // Разметка документа, а не конкретного редактора: подсветка видна и при разделении окна (split)
        val markup = DocumentMarkupModel.forDocument(document, project, true)

        // map { }: превращает каждое замечание в пару (подсветка, замечание), как Select в C#
        return reviews.map { review ->
            var start = offset(document, review.startLine, review.startPosition)
            var end = offset(document, review.finishLine, review.finishPosition)
            if (end <= start) {
                // Пустой участок: подсвечиваем строку целиком, иначе выделения не будет видно
                val line = document.getLineNumber(start)
                start = document.getLineStartOffset(line)
                end = document.getLineEndOffset(line)
            }

            val attributes = TextAttributes().apply { backgroundColor = REVIEW_BACKGROUND }
            val highlighter = markup.addRangeHighlighter(
                start, end, HighlighterLayer.WARNING, attributes, HighlighterTargetArea.EXACT_RANGE
            )
            val tooltip = tooltipHtml(review)
            highlighter.gutterIconRenderer = ReviewGutterIcon(tooltip) { point -> showPopup(review, point) }
            // Отметка на полосе справа от текста (как у ошибок и предупреждений).
            // Обычный вызов, а не "= ": у этого свойства в Java нет парного геттера без параметров
            highlighter.setErrorStripeMarkColor(REVIEW_STRIPE)
            highlighter.errorStripeTooltip = tooltip
            highlighter to review   // to: создаёт пару, как (a, b) в C#
        }
    }

    /** Окно с карточкой замечания (та же карточка, что во вкладке «Ревью», только без кнопки). */
    private fun showPopup(review: ReviewComment, point: RelativePoint) {
        val width = JBUI.scale(POPUP_WIDTH)
        val card = ReviewCard(review, onShowInCode = null)
        val content = WidthLimitedPanel(card, width)

        // Высота по содержимому, но не больше POPUP_MAX_HEIGHT: дальше прокрутка
        card.setSize(width, Short.MAX_VALUE.toInt())
        val height = minOf(card.preferredSize.height, JBUI.scale(POPUP_MAX_HEIGHT))
        val scroll = JBScrollPane(content).apply {
            border = JBUI.Borders.empty()
            preferredSize = Dimension(width, height)
        }

        JBPopupFactory.getInstance()
            .createComponentPopupBuilder(scroll, null)
            .setResizable(true)
            .setMovable(true)
            .setRequestFocus(true)
            .createPopup()
            .show(point)
    }

    /** Смещение в документе по строке и позиции с сервера (обе с нуля). Выход за границы обрезаем. */
    private fun offset(document: Document, line: Int, position: Int): Int {
        if (document.lineCount == 0) return 0
        val safeLine = line.coerceIn(0, document.lineCount - 1)
        val lineStart = document.getLineStartOffset(safeLine)
        val lineEnd = document.getLineEndOffset(safeLine)
        return (lineStart + position.coerceAtLeast(0)).coerceAtMost(lineEnd)
    }

    private fun tooltipHtml(review: ReviewComment): String = buildString {
        append("<html><b>").append(StringUtil.escapeXmlEntities(authorName(review))).append("</b>")
        if (review.addingTime.isNotEmpty()) append(" ").append(review.addingTime)
        // renderedComment с сервера уже HTML
        append("<br>").append(review.renderedComment)
        if (review.comments.isNotEmpty()) append("<br><i>Ответов: ").append(review.comments.size).append("</i>")
        append("</html>")
    }

    /**
     * Значок на полях слева от строки с замечанием. Наведение: подсказка; клик: окно с замечанием.
     * [onClick] получает точку, где показать окно.
     */
    private class ReviewGutterIcon(
        private val tooltip: String,
        private val onClick: (RelativePoint) -> Unit,
    ) : GutterIconRenderer() {
        override fun getIcon(): Icon = AllIcons.General.Balloon
        override fun getTooltipText(): String = tooltip

        override fun getClickAction(): AnAction = DumbAwareAction.create { e ->
            // Клик по значку приходит как событие мыши: окно показываем там, где кликнули
            val mouse = e.inputEvent as? MouseEvent ?: return@create
            onClick(RelativePoint(mouse))
        }

        // Платформа сравнивает значки, чтобы не перерисовывать одинаковые, поэтому equals/hashCode обязательны
        override fun equals(other: Any?): Boolean = other is ReviewGutterIcon && other.tooltip == tooltip
        override fun hashCode(): Int = tooltip.hashCode()
    }

    // companion object: аналог static-членов класса в C#
    companion object {
        /** Подпись замечания: у автоматической проверки автора нет. */
        fun authorName(review: ReviewComment): String = review.author?.visibleName ?: BOT_NAME

        const val BOT_NAME = "Юрий Юлернович"

        private const val FILE_EXTENSION = ".cs"
        private const val POPUP_WIDTH = 420
        private const val POPUP_MAX_HEIGHT = 400

        // Жёлтый фон, как на сайте: светлый для светлой темы, приглушённый для тёмной
        private val REVIEW_BACKGROUND = JBColor(Color(0xFFF1BF), Color(0x5C4D1C))
        private val REVIEW_STRIPE = JBColor(Color(0xE0B000), Color(0xC9A227))

        // "30 сентября 2025 в 09:45, 1 замечание" -> "Посылка 30 сентября 2025 в 09-45.cs"
        private fun fileName(version: SubmissionVersion): String {
            val time = version.title.substringBefore(", ").replace(':', '-')
            return "Посылка $time$FILE_EXTENSION"
        }
    }
}
