package com.jetbrains.rider.plugins.ulearnintegration.ui

import com.intellij.icons.AllIcons
import com.intellij.openapi.Disposable
import com.intellij.openapi.actionSystem.AnAction
import com.intellij.openapi.actionSystem.CommonDataKeys
import com.intellij.openapi.application.ApplicationManager
import com.intellij.openapi.components.Service
import com.intellij.openapi.components.service
import com.intellij.openapi.editor.Document
import com.intellij.openapi.editor.Editor
import com.intellij.openapi.editor.EditorFactory
import com.intellij.openapi.editor.ScrollType
import com.intellij.openapi.editor.event.EditorFactoryEvent
import com.intellij.openapi.editor.event.EditorFactoryListener
import com.intellij.openapi.editor.event.EditorMouseEvent
import com.intellij.openapi.editor.event.EditorMouseEventArea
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
import com.intellij.openapi.fileEditor.FileDocumentManager
import com.intellij.openapi.fileEditor.FileEditorManager
import com.intellij.openapi.fileEditor.OpenFileDescriptor
import com.intellij.openapi.fileEditor.ex.FileEditorManagerEx
import com.intellij.openapi.fileEditor.impl.EditorWindow
import com.jetbrains.rider.plugins.ulearnintegration.UlearnSettings
import com.jetbrains.rider.plugins.ulearnintegration.UlearnSettings.ReviewPosition
import com.intellij.openapi.vfs.LocalFileSystem
import com.intellij.openapi.vfs.VirtualFile
import com.intellij.openapi.project.DumbAwareAction
import com.intellij.openapi.project.Project
import com.intellij.openapi.ui.popup.JBPopup
import com.intellij.openapi.ui.popup.JBPopupFactory
import com.jetbrains.rd.ide.model.ReviewsResponse
import com.jetbrains.rider.plugins.ulearnintegration.UlearnPracticeService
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
import com.jetbrains.rider.plugins.ulearnintegration.UlearnEvents
import java.awt.Color
import java.awt.Cursor
import java.awt.Dimension
import java.awt.Point
import java.awt.event.MouseEvent
import java.nio.file.Path
import javax.swing.Icon
import javax.swing.SwingConstants
import javax.swing.SwingUtilities

@Service(Service.Level.PROJECT)
class ReviewCodeViewer(private val project: Project) : Disposable {

    private class ReviewMark(var review: ReviewComment, val highlighter: RangeHighlighter) {
        val start: Int get() = highlighter.startOffset
        val end: Int get() = highlighter.endOffset
        val length: Int get() = end - start
    }

    private var file: LightVirtualFile? = null
    private var document: Document? = null
    private var shownVersionId: Long? = null

    private var marks: List<ReviewMark> = emptyList()

    private var activeHighlighter: RangeHighlighter? = null

    var solutionFilePath: String? = null

    private val scrollSync = ReviewScrollSync(project, this)

    init {
        EditorFactory.getInstance().addEditorFactoryListener(object : EditorFactoryListener {
            override fun editorCreated(event: EditorFactoryEvent) {
                val editor = event.editor
                if (editor.document === document) setUpEditor(editor)
            }
        }, this)
    }

    override fun dispose() = Unit

    var onReviewsLoaded: ((ReviewsResponse) -> Unit)? = null

    private var reopenEditor: Editor? = null
    private var reopenReviewId: Int? = null

    fun reply(reviewId: Int, text: String, onDone: (error: String?) -> Unit) {
        val service = UlearnPracticeService.getInstance(project)
        service.replyToReview(reviewId, text) { response ->
            if (!response.isSuccess) {
                onDone(response.message.ifEmpty { "Не удалось отправить ответ" })
                return@replyToReview
            }

            UlearnEvents.reviewReplySent()
            onDone(null)
            service.loadReviews { reviews ->
                onReviewsLoaded?.invoke(reviews)
                reviews.submissions.find { it.id == shownVersionId }?.let { refresh(it) }
            }
        }
    }

    fun refresh(version: SubmissionVersion) {
        if (version.id != shownVersionId || !isOpen) return
        val byId = version.reviews.associateBy { it.id }
        for (mark in marks) byId[mark.review.id]?.let { mark.review = it }

        val editor = reopenEditor
        val mark = marks.firstOrNull { it.review.id == reopenReviewId }
        reopenEditor = null
        reopenReviewId = null
        if (editor != null && !editor.isDisposed && mark != null) showPopup(editor, mark, null)
    }

    val isOpen: Boolean
        get() = file?.let { FileEditorManager.getInstance(project).isFileOpen(it) } ?: false

    fun show(version: SubmissionVersion, review: ReviewComment? = null) {
        val editorManager = FileEditorManager.getInstance(project)
        val current = file

        if (current == null || shownVersionId != version.id || !isOpen) {
            val oldWindow = current?.let { old ->
                FileEditorManagerEx.getInstanceEx(project).windows.firstOrNull { it.isFileOpen(old) }
            }
            prepare(version)

            val newFile = file
            if (oldWindow != null && newFile != null) {
                oldWindow.setAsCurrentWindow(true)
                editorManager.openFile(newFile, true)
            }
            current?.let { editorManager.closeFile(it) }
        }
        val openFile = file ?: return

        val solution = findSolutionFile()
        val settings = service<UlearnSettings>().state
        if (settings.reviewSideBySide && solution != null && !editorManager.isFileOpen(openFile)) {
            openSideBySide(solution, openFile, settings.reviewPosition)
        }
        scrollSync.pair(solution?.let { FileDocumentManager.getInstance().getDocument(it) }, document)

        val editor = editorManager.openTextEditor(OpenFileDescriptor(project, openFile), true) ?: return

        if (review == null) return
        val mark = marks.firstOrNull { it.review.id == review.id } ?: return

        editor.caretModel.moveToOffset(mark.start)
        editor.scrollingModel.disableAnimation()
        editor.scrollingModel.scrollToCaret(ScrollType.CENTER)
        editor.scrollingModel.enableAnimation()

        ApplicationManager.getApplication().invokeLater {
            if (!editor.isDisposed) showPopup(editor, mark, null)
        }
    }

    private fun findSolutionFile(): VirtualFile? {
        val path = solutionFilePath ?: return null
        return LocalFileSystem.getInstance().refreshAndFindFileByNioFile(Path.of(path))
    }

    private fun openSideBySide(solution: VirtualFile, review: VirtualFile, position: ReviewPosition) {
        val editorManager = FileEditorManagerEx.getInstanceEx(project)
        val windows = editorManager.windows

        if (windows.size >= 2) {
            val sorted = windows.sortedBy { sideCoordinate(it, position) }
            sorted.first().setAsCurrentWindow(true)
            editorManager.openFile(solution, false)
            sorted.last().setAsCurrentWindow(true)
            editorManager.openFile(review, true)
            closeIfOpen(solution, sorted.last())
            return
        }

        val current = editorManager.currentWindow ?: return
        val orientation = when (position) {
            ReviewPosition.LEFT, ReviewPosition.RIGHT -> SwingConstants.VERTICAL
            ReviewPosition.TOP, ReviewPosition.BOTTOM -> SwingConstants.HORIZONTAL
        }
        when (position) {
            ReviewPosition.RIGHT, ReviewPosition.BOTTOM -> {
                editorManager.openFile(solution, false)
                val reviewWindow = current.split(orientation, true, review, true)
                if (reviewWindow != null) closeIfOpen(solution, reviewWindow)
            }
            ReviewPosition.LEFT, ReviewPosition.TOP -> {
                editorManager.openFile(review, true)
                current.split(orientation, true, solution, false)
                closeIfOpen(solution, current)
            }
        }
    }

    private fun closeIfOpen(file: VirtualFile, window: EditorWindow) {
        if (window.isFileOpen(file)) FileEditorManagerEx.getInstanceEx(project).closeFile(file, window)
    }

    private fun sideCoordinate(window: EditorWindow, position: ReviewPosition): Int {
        val component = window.tabbedPane.component
        val point = if (component.isShowing) component.locationOnScreen else Point(0, 0)
        return when (position) {
            ReviewPosition.RIGHT -> point.x
            ReviewPosition.LEFT -> -point.x
            ReviewPosition.BOTTOM -> point.y
            ReviewPosition.TOP -> -point.y
        }
    }

    private fun prepare(version: SubmissionVersion) {
        val code = StringUtil.convertLineSeparators(version.code)
        val newFile = LightVirtualFile(fileName(version), code)
        val newDocument = FileDocumentManager.getInstance().getDocument(newFile)

        file = newFile
        document = newDocument
        shownVersionId = version.id
        activeHighlighter = null
        marks = if (newDocument != null) highlight(newDocument, version.reviews) else emptyList()
    }

    private fun setUpEditor(editor: Editor) {
        (editor as? EditorEx)?.isViewer = true

        editor.addEditorMouseListener(object : EditorMouseListener {
            override fun mouseClicked(event: EditorMouseEvent) {
                if (event.mouseEvent.button != MouseEvent.BUTTON1) return
                val mark = markAt(event) ?: return
                showPopup(editor, mark, clickPoint(editor, event.mouseEvent))
            }
        })

        editor.addEditorMouseMotionListener(object : EditorMouseMotionListener {
            override fun mouseMoved(event: EditorMouseEvent) {
                val cursor = if (markAt(event) != null) Cursor.getPredefinedCursor(Cursor.HAND_CURSOR) else null
                (editor as? EditorEx)?.setCustomCursor(this@ReviewCodeViewer, cursor)
            }
        })
    }

    private fun markAt(event: EditorMouseEvent): ReviewMark? {
        if (event.area != EditorMouseEventArea.EDITING_AREA) return null
        val offset = event.offset
        return marks.filter { offset >= it.start && offset < it.end }.minByOrNull { it.length }
    }

    private fun highlight(document: Document, reviews: Array<ReviewComment>): List<ReviewMark> {
        val markup = markupOf(document)

        val spans = reviews.map { review -> review to span(document, review) }

        return spans.map { (review, span) ->
            val nested = spans.any { (_, other) -> other.contains(span) && other.length > span.length }

            val attributes = TextAttributes().apply {
                backgroundColor = FAINT_BACKGROUND
                if (nested) {
                    effectType = EffectType.ROUNDED_BOX
                    effectColor = MARK_COLOR
                }
            }
            val layer = HighlighterLayer.WARNING + if (nested) 1 else 0
            val highlighter = markup.addRangeHighlighter(
                span.start, span.end, layer, attributes, HighlighterTargetArea.EXACT_RANGE
            )
            val mark = ReviewMark(review, highlighter)

            val tooltip = tooltipHtml(review)
            highlighter.gutterIconRenderer = ReviewGutterIcon(tooltip) { editor, mouse ->
                val click = mouse?.let { clickPoint(editor, it) }
                    ?.let { Point(editor.offsetToXY(mark.start).x, it.y) }
                showPopup(editor, mark, click)
            }
            highlighter.setErrorStripeMarkColor(MARK_COLOR)
            highlighter.errorStripeTooltip = tooltip
            mark
        }
    }

    private fun markupOf(document: Document): MarkupModel = DocumentMarkupModel.forDocument(document, project, true)

    private data class Span(val start: Int, val end: Int) {
        val length: Int get() = end - start
        fun contains(other: Span): Boolean = start <= other.start && other.end <= end
    }

    private fun span(document: Document, review: ReviewComment): Span {
        val start = offset(document, review.startLine, review.startPosition)
        val end = offset(document, review.finishLine, review.finishPosition)
        if (end > start) return Span(start, end)
        val line = document.getLineNumber(start)
        return Span(document.getLineStartOffset(line), document.getLineEndOffset(line))
    }

    private fun activate(markup: MarkupModel, mark: ReviewMark) {
        deactivate(markup)
        val attributes = TextAttributes().apply { backgroundColor = ACTIVE_BACKGROUND }
        activeHighlighter = markup.addRangeHighlighter(
            mark.start, mark.end, HighlighterLayer.SELECTION - 1, attributes, HighlighterTargetArea.EXACT_RANGE
        )
    }

    private fun deactivate(markup: MarkupModel) {
        activeHighlighter?.let { markup.removeHighlighter(it) }
        activeHighlighter = null
    }

    private fun showPopup(editor: Editor, mark: ReviewMark, click: Point?) {
        val width = JBUI.scale(POPUP_WIDTH)
        var popupRef: JBPopup? = null
        lateinit var scroll: JBScrollPane

        lateinit var card: ReviewCard
        card = ReviewCard(
            mark.review,
            onShowInCode = null,
            onReply = { text, onDone ->
                reply(mark.review.id, text) { error ->
                    onDone(error)
                    if (error == null) {
                        reopenEditor = editor
                        reopenReviewId = mark.review.id
                        popupRef?.cancel()
                    }
                }
            },
            onLayoutChanged = {
                scroll.preferredSize = Dimension(width, popupHeight(card, width))
                popupRef?.pack(false, true)
            },
            rounded = false,
        )
        val content = WidthLimitedPanel(card, width)

        val height = popupHeight(card, width)
        scroll = JBScrollPane(content).apply {
            border = JBUI.Borders.empty()
            preferredSize = Dimension(width, height)
            viewport.background = RoundedCard.background()
        }

        val start = editor.offsetToXY(mark.start)
        val end = editor.offsetToXY(mark.end)
        val gap = JBUI.scale(POPUP_GAP)
        val visible = editor.scrollingModel.visibleArea

        val anchor = click ?: Point(start.x, start.y + editor.lineHeight)
        val x = anchor.x

        val below = end.y + editor.lineHeight + gap
        val above = start.y - height - gap
        val y = when {
            below + height <= visible.y + visible.height -> below
            above >= visible.y -> above
            else -> anchor.y + gap
        }

        val markup = markupOf(editor.document)
        activate(markup, mark)

        val popup = JBPopupFactory.getInstance()
            .createComponentPopupBuilder(scroll, null)
            .setResizable(false)
            .setMovable(false)
            .setRequestFocus(true)
            .createPopup()
        popupRef = popup

        popup.addListener(object : JBPopupListener {
            override fun onClosed(event: LightweightWindowEvent) {
                if (activeHighlighter?.startOffset == mark.start && activeHighlighter?.endOffset == mark.end) {
                    deactivate(markup)
                }
            }
        })
        popup.show(RelativePoint(editor.contentComponent, Point(x, y)))
    }

    private fun popupHeight(card: ReviewCard, width: Int): Int {
        card.setSize(width, Short.MAX_VALUE.toInt())
        return minOf(card.preferredSize.height, JBUI.scale(POPUP_MAX_HEIGHT))
    }

    private fun clickPoint(editor: Editor, mouse: MouseEvent): Point =
        SwingUtilities.convertPoint(mouse.component, mouse.point, editor.contentComponent)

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
        append("<br>").append(review.renderedComment)
        if (review.comments.isNotEmpty()) append("<br><i>Ответов: ").append(review.comments.size).append("</i>")
        append("</html>")
    }

    private class ReviewGutterIcon(
        private val tooltip: String,
        private val onClick: (Editor, MouseEvent?) -> Unit,
    ) : GutterIconRenderer() {
        override fun getIcon(): Icon = AllIcons.General.Balloon
        override fun getTooltipText(): String = tooltip

        override fun getClickAction(): AnAction = DumbAwareAction.create { e ->
            val editor = e.getData(CommonDataKeys.EDITOR) ?: return@create
            onClick(editor, e.inputEvent as? MouseEvent)
        }

        override fun equals(other: Any?): Boolean = other is ReviewGutterIcon && other.tooltip == tooltip
        override fun hashCode(): Int = tooltip.hashCode()
    }

    companion object {
        fun getInstance(project: Project): ReviewCodeViewer = project.service()

        fun authorName(review: ReviewComment): String = review.author?.visibleName ?: BOT_NAME

        const val BOT_NAME = "Юрий Юлернович"

        private const val FILE_EXTENSION = ".cs"
        private const val POPUP_WIDTH = 420
        private const val POPUP_GAP = 4
        private const val POPUP_MAX_HEIGHT = 400

        private val FAINT_BACKGROUND = JBColor(Color(0xFFF7DA), Color(0x3A3422))
        internal val ACTIVE_BACKGROUND = JBColor(Color(0xFFF0B8), Color(0x4A4126))
        private val MARK_COLOR = JBColor(Color(0xE0B000), Color(0xC9A227))

        private fun fileName(version: SubmissionVersion): String {
            val time = version.title.substringBefore(", ").replace(':', '-')
            return "Ревью $time$FILE_EXTENSION"
        }
    }
}
