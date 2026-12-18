package com.jetbrains.rider.plugins.ulearnintegration.ui.review

import com.intellij.diff.comparison.ComparisonManager
import com.intellij.diff.comparison.ComparisonPolicy
import com.intellij.diff.comparison.DiffTooBigException
import com.intellij.diff.fragments.LineFragment
import com.intellij.openapi.Disposable
import com.intellij.openapi.editor.Document
import com.intellij.openapi.editor.Editor
import com.intellij.openapi.editor.EditorFactory
import com.intellij.openapi.editor.LogicalPosition
import com.intellij.openapi.editor.event.EditorFactoryEvent
import com.intellij.openapi.editor.event.EditorFactoryListener
import com.intellij.openapi.progress.DumbProgressIndicator
import com.intellij.openapi.project.Project
import com.intellij.openapi.util.Key
import java.awt.Point

class ReviewScrollSync(private val project: Project, parent: Disposable) {

    private var solutionDocument: Document? = null
    private var reviewDocument: Document? = null

    private var syncing = false

    private var cachedFragments: List<LineFragment>? = null
    private var cachedStamp = -1L
    private var cachedReview: Document? = null

    init {
        EditorFactory.getInstance().addEditorFactoryListener(object : EditorFactoryListener {
            override fun editorCreated(event: EditorFactoryEvent) = attach(event.editor)
        }, parent)
    }

    fun pair(solution: Document?, review: Document?) {
        solutionDocument = solution
        reviewDocument = review
        cachedFragments = null
        cachedReview = null
        for (document in listOfNotNull(solution, review)) {
            EditorFactory.getInstance().getEditors(document, project).forEach { attach(it) }
        }
    }

    private fun attach(editor: Editor) {
        val document = editor.document
        if (document !== solutionDocument && document !== reviewDocument) return
        if (editor.getUserData(ATTACHED) == true) return
        editor.putUserData(ATTACHED, true)
        editor.scrollingModel.addVisibleAreaListener { onScrolled(editor) }
    }

    private fun onScrolled(source: Editor) {
        if (syncing) return
        val solution = solutionDocument ?: return
        val review = reviewDocument ?: return
        val fromReview = when (source.document) {
            review -> true
            solution -> false
            else -> return
        }
        if (!source.contentComponent.isShowing) return
        val fragments = fragments(solution, review) ?: return

        val top = source.scrollingModel.verticalScrollOffset
        val line = source.xyToLogicalPosition(Point(0, top)).line
        val shift = top - source.logicalPositionToXY(LogicalPosition(line, 0)).y

        val target = if (fromReview) solution else review
        val targetLine = mapLine(line, fragments, fromSide1 = !fromReview)
            .coerceIn(0, maxOf(target.lineCount - 1, 0))

        syncing = true
        try {
            for (editor in EditorFactory.getInstance().getEditors(target, project)) {
                if (!editor.contentComponent.isShowing) continue
                val y = editor.logicalPositionToXY(LogicalPosition(targetLine, 0)).y + shift
                editor.scrollingModel.disableAnimation()
                editor.scrollingModel.scrollVertically(y)
                editor.scrollingModel.enableAnimation()
            }
        } finally {
            syncing = false
        }
    }

    private fun fragments(solution: Document, review: Document): List<LineFragment>? {
        if (cachedFragments != null && cachedStamp == solution.modificationStamp && cachedReview === review) {
            return cachedFragments
        }
        val fragments = try {
            ComparisonManager.getInstance().compareLines(
                solution.immutableCharSequence,
                review.immutableCharSequence,
                ComparisonPolicy.TRIM_WHITESPACES,
                DumbProgressIndicator.INSTANCE,
            )
        } catch (_: DiffTooBigException) {
            null
        }
        cachedFragments = fragments
        cachedStamp = solution.modificationStamp
        cachedReview = review
        return fragments
    }

    private companion object {
        val ATTACHED: Key<Boolean> = Key.create("ulearn.review.scrollSync.attached")

        fun mapLine(line: Int, fragments: List<LineFragment>, fromSide1: Boolean): Int {
            var delta = 0
            for (f in fragments) {
                val (start, end, otherStart, otherEnd) =
                    if (fromSide1) listOf(f.startLine1, f.endLine1, f.startLine2, f.endLine2)
                    else listOf(f.startLine2, f.endLine2, f.startLine1, f.endLine1)

                if (line < start) return line + (otherStart - start)
                if (line < end) {
                    val otherLength = otherEnd - otherStart
                    if (otherLength == 0) return otherStart
                    val offset = (line - start) * otherLength / (end - start)
                    return otherStart + minOf(offset, otherLength - 1)
                }
                delta = otherEnd - end
            }
            return line + delta
        }
    }
}
