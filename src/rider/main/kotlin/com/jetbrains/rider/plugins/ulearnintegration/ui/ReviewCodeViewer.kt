package com.jetbrains.rider.plugins.ulearnintegration.ui

import com.intellij.icons.AllIcons
import com.intellij.openapi.actionSystem.AnAction
import com.intellij.openapi.application.ApplicationManager
import com.intellij.openapi.editor.Document
import com.intellij.openapi.editor.Editor
import com.intellij.openapi.editor.ScrollType
import com.intellij.openapi.editor.event.EditorMouseEvent
import com.intellij.openapi.editor.event.EditorMouseListener
import com.intellij.openapi.editor.event.EditorMouseMotionListener
import com.intellij.openapi.editor.ex.EditorEx
import com.intellij.openapi.editor.impl.DocumentMarkupModel
import com.intellij.openapi.editor.markup.EffectType
import com.intellij.openapi.editor.markup.GutterIconRenderer
import com.intellij.openapi.editor.markup.HighlighterLayer
import com.intellij.openapi.editor.markup.HighlighterTargetArea
import com.intellij.openapi.editor.markup.MarkupModel
import com.intellij.openapi.editor.markup.RangeHighlighter
import com.intellij.openapi.editor.markup.TextAttributes
import com.intellij.openapi.fileEditor.FileEditorManager
import com.intellij.openapi.fileEditor.OpenFileDescriptor
import com.intellij.openapi.project.DumbAwareAction
import com.intellij.openapi.project.Project
import com.intellij.openapi.ui.popup.JBPopupFactory
import com.intellij.openapi.ui.popup.JBPopupListener
import com.intellij.openapi.ui.popup.LightweightWindowEvent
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
import java.awt.Point
import java.awt.event.MouseEvent
import javax.swing.Icon
import javax.swing.SwingUtilities

/**
 * Показывает код посылки во вкладке редактора только для чтения и подсвечивает участки, к которым есть замечания.
 *
 * Подсветка в два состояния: все участки с замечаниями слегка выделены, а участок открытого замечания
 * (окно по клику или кнопка «Показать в коде») выделен ярко, пока окно не закрыто.
 * Участки, лежащие внутри другого участка (например, int внутри выделенного метода), обведены рамкой,
 * и клик по ним открывает именно их замечание: выбирается самый узкий участок под мышью.
 *
 * Вкладка одна: при показе другой версии старая закрывается и открывается новая.
 * Файл живёт только в памяти (LightVirtualFile): на диск не пишется и в решение не попадает.
 */
class ReviewCodeViewer(private val project: Project) {

    /** Замечание и его подсветка в редакторе. */
    private class ReviewMark(val review: ReviewComment, val highlighter: RangeHighlighter) {
        val start: Int get() = highlighter.startOffset
        val end: Int get() = highlighter.endOffset
        val length: Int get() = end - start
    }

    // Открытый сейчас файл и id посылки в нём. var: меняются при показе другой версии
    private var file: LightVirtualFile? = null
    private var shownVersionId: Long? = null

    // Подсветки открытой версии: по ним ищем, во что попал клик
    private var marks: List<ReviewMark> = emptyList()

    // Яркая подсветка открытого замечания (поверх бледной); null, если окно не открыто
    private var activeHighlighter: RangeHighlighter? = null

    /** Открыта ли вкладка с кодом (пользователь мог её закрыть). */
    val isOpen: Boolean
        get() = file?.let { FileEditorManager.getInstance(project).isFileOpen(it) } ?: false

    /**
     * Открывает код версии [version]. Если передано замечание [review], переходит к нему
     * и сразу показывает окно с ним. Вызывать из UI-потока.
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
            activeHighlighter = null

            val opened = editorManager.openTextEditor(OpenFileDescriptor(project, newFile), true) ?: return
            setUp(opened, version.reviews)
            opened
        }

        if (review == null) return
        val mark = marks.firstOrNull { it.review.id == review.id } ?: return

        editor.caretModel.moveToOffset(mark.start)
        // Без анимации: окно ставится по положению текста на экране, а оно должно быть уже окончательным
        editor.scrollingModel.disableAnimation()
        editor.scrollingModel.scrollToCaret(ScrollType.CENTER)
        editor.scrollingModel.enableAnimation()

        // Окно показываем чуть позже: только что открытый редактор ещё может быть не разложен на экране
        ApplicationManager.getApplication().invokeLater {
            if (!editor.isDisposed) showPopup(editor, mark, null)
        }
    }

    private fun setUp(editor: Editor, reviews: Array<ReviewComment>) {
        // Режим просмотра: печатать нельзя, при попытке платформа сама пишет «This view is read-only».
        // as? - безопасное приведение типа (как as в C#): null, если редактор не EditorEx
        (editor as? EditorEx)?.isViewer = true

        marks = highlight(editor, reviews)

        editor.addEditorMouseListener(object : EditorMouseListener {
            override fun mouseClicked(event: EditorMouseEvent) {
                if (event.mouseEvent.button != MouseEvent.BUTTON1) return
                val mark = markAt(event) ?: return
                // Окно по горизонтали там, где кликнули (координаты переводим в систему текста редактора)
                val mouse = event.mouseEvent
                val x = SwingUtilities.convertPoint(mouse.component, mouse.point, editor.contentComponent).x
                showPopup(editor, mark, x)
            }
        })

        // Курсор «рука» над подсвеченным текстом, чтобы было видно, что туда можно нажать
        editor.addEditorMouseMotionListener(object : EditorMouseMotionListener {
            override fun mouseMoved(event: EditorMouseEvent) {
                val cursor = if (markAt(event) != null) Cursor.getPredefinedCursor(Cursor.HAND_CURSOR) else null
                // null снимает наш курсор, и редактор возвращает свой
                (editor as? EditorEx)?.setCustomCursor(this@ReviewCodeViewer, cursor)
            }
        })
    }

    /**
     * Замечание под мышью или null. Если под мышью несколько вложенных участков, берём самый узкий:
     * иначе на int внутри выделенного метода нельзя было бы нажать.
     * Только когда мышь над самим текстом, а не на пустом месте справа от строки.
     */
    private fun markAt(event: EditorMouseEvent): ReviewMark? {
        if (!event.isOverText) return null
        val offset = event.offset
        // filter = Where, minByOrNull = MinBy в C# (null, если список пуст)
        return marks.filter { offset >= it.start && offset < it.end }.minByOrNull { it.length }
    }

    private fun highlight(editor: Editor, reviews: Array<ReviewComment>): List<ReviewMark> {
        val document = editor.document
        // Разметка документа, а не конкретного редактора: подсветка видна и при разделении окна (split)
        val markup = DocumentMarkupModel.forDocument(document, project, true)

        // Сначала считаем участки, потом подсвечиваем: чтобы понять, вложен ли участок, нужны все остальные.
        // map { } = Select в C#; to создаёт пару (замечание, участок)
        val spans = reviews.map { review -> review to span(document, review) }

        // Деструктуризация пары в параметрах лямбды: (review, span) вместо pair.first / pair.second
        return spans.map { (review, span) ->
            // any { } = Any в C#: вложен ли участок в другой, более широкий
            val nested = spans.any { (_, other) -> other.contains(span) && other.length > span.length }

            val attributes = TextAttributes().apply {
                backgroundColor = FAINT_BACKGROUND
                if (nested) {
                    // Рамка видна даже внутри подсветки внешнего участка
                    effectType = EffectType.ROUNDED_BOX
                    effectColor = MARK_COLOR
                }
            }
            // Вложенные участки на слой выше: рисуются поверх широких
            val layer = HighlighterLayer.WARNING + if (nested) 1 else 0
            val highlighter = markup.addRangeHighlighter(
                span.start, span.end, layer, attributes, HighlighterTargetArea.EXACT_RANGE
            )
            val mark = ReviewMark(review, highlighter)

            val tooltip = tooltipHtml(review)
            // По клику на значок окно ставим у начала участка (x = null)
            highlighter.gutterIconRenderer = ReviewGutterIcon(tooltip) { showPopup(editor, mark, null) }
            // Отметка на полосе справа от текста (как у ошибок и предупреждений).
            // Обычный вызов, а не "= ": у этого свойства в Java нет парного геттера без параметров
            highlighter.setErrorStripeMarkColor(MARK_COLOR)
            highlighter.errorStripeTooltip = tooltip
            mark
        }
    }

    /**
     * Участок документа [start, end). data class: компилятор сам пишет equals/hashCode/toString,
     * как record в C#.
     */
    private data class Span(val start: Int, val end: Int) {
        val length: Int get() = end - start
        fun contains(other: Span): Boolean = start <= other.start && other.end <= end
    }

    /** Участок замечания в документе. Пустой участок расширяем до всей строки, иначе выделения не будет видно. */
    private fun span(document: Document, review: ReviewComment): Span {
        val start = offset(document, review.startLine, review.startPosition)
        val end = offset(document, review.finishLine, review.finishPosition)
        if (end > start) return Span(start, end)
        val line = document.getLineNumber(start)
        return Span(document.getLineStartOffset(line), document.getLineEndOffset(line))
    }

    /** Ярко выделяет участок открытого замечания, снимая выделение с предыдущего. */
    private fun activate(markup: MarkupModel, mark: ReviewMark) {
        deactivate(markup)
        val attributes = TextAttributes().apply { backgroundColor = ACTIVE_BACKGROUND }
        // Слой выше всех подсветок замечаний, но ниже выделения текста мышью
        activeHighlighter = markup.addRangeHighlighter(
            mark.start, mark.end, HighlighterLayer.SELECTION - 1, attributes, HighlighterTargetArea.EXACT_RANGE
        )
    }

    private fun deactivate(markup: MarkupModel) {
        activeHighlighter?.let { markup.removeHighlighter(it) }
        activeHighlighter = null
    }

    /**
     * Окно с карточкой замечания (автор, текст, ответы). Пока окно открыто, участок выделен ярко.
     * Ставим окно так, чтобы оно не закрывало участок: под последней строкой участка,
     * а если снизу не помещается в видимую часть редактора, то над первой.
     * [x]: горизонталь окна в координатах текста редактора; null - у начала участка.
     */
    private fun showPopup(editor: Editor, mark: ReviewMark, x: Int?) {
        val width = JBUI.scale(POPUP_WIDTH)
        val card = ReviewCard(mark.review, onShowInCode = null)
        val content = WidthLimitedPanel(card, width)

        // Высота по содержимому, но не больше POPUP_MAX_HEIGHT: дальше прокрутка
        card.setSize(width, Short.MAX_VALUE.toInt())
        val height = minOf(card.preferredSize.height, JBUI.scale(POPUP_MAX_HEIGHT))
        val scroll = JBScrollPane(content).apply {
            border = JBUI.Borders.empty()
            preferredSize = Dimension(width, height)
        }

        // offsetToXY: точка в тексте редактора (левый верх символа) по смещению в документе
        val start = editor.offsetToXY(mark.start)
        val end = editor.offsetToXY(mark.end)
        val gap = JBUI.scale(POPUP_GAP)
        val visible = editor.scrollingModel.visibleArea

        val below = end.y + editor.lineHeight + gap
        val above = start.y - height - gap
        val y = when {
            below + height <= visible.y + visible.height -> below   // снизу помещается
            above >= visible.y -> above                             // сверху помещается
            else -> below                                           // нигде целиком: всё равно снизу
        }

        val markup = DocumentMarkupModel.forDocument(editor.document, project, true)
        activate(markup, mark)

        val popup = JBPopupFactory.getInstance()
            .createComponentPopupBuilder(scroll, null)
            .setResizable(true)
            .setMovable(true)
            .setRequestFocus(true)
            .createPopup()

        // object : Интерфейс { } - анонимный класс (в C# пришлось бы объявить класс или подписаться на событие)
        popup.addListener(object : JBPopupListener {
            override fun onClosed(event: LightweightWindowEvent) {
                // Снимаем яркое выделение, только если это всё ещё наше (могли уже открыть другое окно)
                if (activeHighlighter?.startOffset == mark.start && activeHighlighter?.endOffset == mark.end) {
                    deactivate(markup)
                }
            }
        })
        popup.show(RelativePoint(editor.contentComponent, Point(x ?: start.x, y)))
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

    /** Значок на полях слева от строки с замечанием. Наведение: подсказка; клик: окно с замечанием. */
    private class ReviewGutterIcon(
        private val tooltip: String,
        private val onClick: () -> Unit,
    ) : GutterIconRenderer() {
        override fun getIcon(): Icon = AllIcons.General.Balloon
        override fun getTooltipText(): String = tooltip

        override fun getClickAction(): AnAction = DumbAwareAction.create { onClick() }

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
        private const val POPUP_GAP = 4
        private const val POPUP_MAX_HEIGHT = 400

        // Бледно-жёлтый для всех замечаний и ярко-жёлтый для открытого; первый цвет для светлой темы, второй для тёмной
        private val FAINT_BACKGROUND = JBColor(Color(0xFFF7DA), Color(0x3A3422))
        private val ACTIVE_BACKGROUND = JBColor(Color(0xFFE58A), Color(0x6B5A1E))
        // Рамка вложенных участков и отметки на полосе справа
        private val MARK_COLOR = JBColor(Color(0xE0B000), Color(0xC9A227))

        // "30 сентября 2025 в 09:45, 1 замечание" -> "Посылка 30 сентября 2025 в 09-45.cs"
        private fun fileName(version: SubmissionVersion): String {
            val time = version.title.substringBefore(", ").replace(':', '-')
            return "Посылка $time$FILE_EXTENSION"
        }
    }
}
