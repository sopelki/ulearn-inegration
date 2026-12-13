package com.jetbrains.rider.plugins.ulearnintegration.ui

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

/**
 * Синхронная прокрутка кода посылки и файла решения, когда они открыты рядом:
 * листаешь одну сторону, вторая встаёт на соответствующее место.
 *
 * Код после посылки мог измениться (строки добавлены или удалены), поэтому строки сопоставляются
 * через сравнение текстов, как в окне diff. Совпадающие куски идут строка в строку, а внутри изменённого
 * куска позиция переносится пропорционально.
 *
 * Сторона 1 - файл решения, сторона 2 - код посылки (так их принимает ComparisonManager).
 */
class ReviewScrollSync(private val project: Project, parent: Disposable) {

    // Документы, которые сейчас синхронизируем; null - синхронизировать нечего
    private var solutionDocument: Document? = null
    private var reviewDocument: Document? = null

    // Пока прокручиваем вторую сторону сами, её событие прокрутки не должно прокручивать первую обратно
    private var syncing = false

    // Результат сравнения текстов. Пересчитываем, только если файл решения изменился (код посылки не меняется)
    private var cachedFragments: List<LineFragment>? = null
    private var cachedStamp = -1L
    private var cachedReview: Document? = null

    init {
        // Новые редакторы этих документов (открыли вкладку, перенесли в другую половину окна) тоже подключаем
        EditorFactory.getInstance().addEditorFactoryListener(object : EditorFactoryListener {
            override fun editorCreated(event: EditorFactoryEvent) = attach(event.editor)
        }, parent)
    }

    /** Синхронизировать эти два документа (вместо прежних). Уже открытые их редакторы подключаются сразу. */
    fun pair(solution: Document?, review: Document?) {
        solutionDocument = solution
        reviewDocument = review
        cachedFragments = null
        cachedReview = null
        // listOfNotNull: список без null-элементов
        for (document in listOfNotNull(solution, review)) {
            EditorFactory.getInstance().getEditors(document, project).forEach { attach(it) }
        }
    }

    private fun attach(editor: Editor) {
        val document = editor.document
        if (document !== solutionDocument && document !== reviewDocument) return
        // Пометка на самом редакторе: подписываемся на его прокрутку только один раз
        if (editor.getUserData(ATTACHED) == true) return
        editor.putUserData(ATTACHED, true)
        // Подписка живёт, пока жив редактор. Если пару потом сменят, onScrolled просто ничего не сделает
        editor.scrollingModel.addVisibleAreaListener { onScrolled(editor) }
    }

    private fun onScrolled(source: Editor) {
        if (syncing) return
        val solution = solutionDocument ?: return
        val review = reviewDocument ?: return
        // when как switch в C#: с какой стороны прокрутили
        val fromReview = when (source.document) {
            review -> true
            solution -> false
            else -> return
        }
        // Невидимые вкладки не трогаем: синхронизация нужна, только когда обе стороны на экране
        if (!source.contentComponent.isShowing) return
        val fragments = fragments(solution, review) ?: return

        // Верхняя видимая строка источника и насколько пикселей она уже уехала вверх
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
                // Без анимации: иначе вторая сторона «догоняет» с задержкой
                editor.scrollingModel.disableAnimation()
                editor.scrollingModel.scrollVertically(y)
                editor.scrollingModel.enableAnimation()
            }
        } finally {
            syncing = false
        }
    }

    /** Отличающиеся куски двух текстов (null, если тексты слишком большие для сравнения). */
    private fun fragments(solution: Document, review: Document): List<LineFragment>? {
        if (cachedFragments != null && cachedStamp == solution.modificationStamp && cachedReview === review) {
            return cachedFragments
        }
        val fragments = try {
            // TRIM_WHITESPACES: строки, отличающиеся только отступами по краям, считаются одинаковыми
            ComparisonManager.getInstance().compareLines(
                solution.immutableCharSequence,
                review.immutableCharSequence,
                ComparisonPolicy.TRIM_WHITESPACES,
                DumbProgressIndicator.INSTANCE,
            )
        } catch (e: DiffTooBigException) {
            null
        }
        cachedFragments = fragments
        cachedStamp = solution.modificationStamp
        cachedReview = review
        return fragments
    }

    // companion object: аналог static в C#
    private companion object {
        val ATTACHED: Key<Boolean> = Key.create("ulearn.review.scrollSync.attached")

        /**
         * Номер строки на другой стороне. [fragments] - отличающиеся куски по порядку.
         * До очередного куска разница между сторонами постоянна, внутри куска переносим пропорционально.
         */
        fun mapLine(line: Int, fragments: List<LineFragment>, fromSide1: Boolean): Int {
            var delta = 0
            for (f in fragments) {
                // Деструктуризация в val (a, b, c, d) = ... работает и с обычным списком, как в C# с кортежем
                val (start, end, otherStart, otherEnd) =
                    if (fromSide1) listOf(f.startLine1, f.endLine1, f.startLine2, f.endLine2)
                    else listOf(f.startLine2, f.endLine2, f.startLine1, f.endLine1)

                if (line < start) return line + (otherStart - start)   // строка до куска: совпадающая часть
                if (line < end) {
                    // Строка внутри изменённого куска: переносим пропорционально его размерам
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
