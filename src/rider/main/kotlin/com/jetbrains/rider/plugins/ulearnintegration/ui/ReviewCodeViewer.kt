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
import java.awt.Color
import java.awt.Cursor
import java.awt.Dimension
import java.awt.Point
import java.awt.event.MouseEvent
import java.nio.file.Path
import javax.swing.Icon
import javax.swing.SwingConstants
import javax.swing.SwingUtilities

/**
 * Показывает код посылки во вкладке редактора только для чтения и подсвечивает участки, к которым есть замечания.
 *
 * Подсветка в два состояния: все участки с замечаниями слегка выделены, а участок открытого замечания
 * (окно по клику или кнопка «Показать в коде») выделен чуть сильнее, пока окно не закрыто.
 * Участки внутри другого участка (int внутри выделенного метода) обведены рамкой, и клик по ним
 * открывает именно их замечание: берётся самый узкий участок под мышью.
 *
 * Вкладку можно перетащить в соседнюю половину окна: Rider при этом создаёт для того же файла новый редактор.
 * Поэтому настройка (только чтение, клики, курсор) делается для КАЖДОГО редактора с этим документом,
 * через подписку на создание редакторов, а не один раз после открытия.
 *
 * Вкладка одна: при показе другой версии старая закрывается и открывается новая.
 * Файл живёт только в памяти (LightVirtualFile): на диск не пишется и в решение не попадает.
 *
 * Сервис проекта (@Service): один экземпляр на проект, платформа сама создаёт его и уничтожает с проектом.
 * Disposable: при уничтожении платформа снимает подписки, привязанные к this.
 */
@Service(Service.Level.PROJECT)
class ReviewCodeViewer(private val project: Project) : Disposable {

    /** Замечание и его подсветка в документе. */
    // review - var: после ответа замечание приходит с сервера заново (с новым ответом), подсветка остаётся та же
    private class ReviewMark(var review: ReviewComment, val highlighter: RangeHighlighter) {
        val start: Int get() = highlighter.startOffset
        val end: Int get() = highlighter.endOffset
        val length: Int get() = end - start
    }

    // Открытый сейчас файл, его документ и id посылки. var: меняются при показе другой версии
    private var file: LightVirtualFile? = null
    private var document: Document? = null
    private var shownVersionId: Long? = null

    // Подсветки открытой версии: по ним ищем, во что попал клик
    private var marks: List<ReviewMark> = emptyList()

    // Выделение открытого замечания (поверх бледного); null, если окно не открыто
    private var activeHighlighter: RangeHighlighter? = null

    /**
     * Полный путь к файлу решения в solution (приходит с бэкенда вместе с посылками).
     * Если файл есть, код посылки открывается справа от него, и прокрутка двух сторон синхронна.
     */
    var solutionFilePath: String? = null

    // Синхронная прокрутка; подписки привязаны к this и снимутся вместе с сервисом
    private val scrollSync = ReviewScrollSync(project, this)

    init {
        // Любой новый редактор с нашим документом (в том числе после переноса вкладки в другую половину окна)
        // настраиваем так же, как первый. Подписка снимется сама, когда сервис уничтожат (второй аргумент this)
        EditorFactory.getInstance().addEditorFactoryListener(object : EditorFactoryListener {
            override fun editorCreated(event: EditorFactoryEvent) {
                val editor = event.editor
                // === сравнивает ссылки (как ReferenceEquals в C#): это ровно наш документ
                if (editor.document === document) setUpEditor(editor)
            }
        }, this)
    }

    // Подписка привязана к this, отдельно освобождать нечего
    override fun dispose() = Unit

    /**
     * Кто ещё хочет получить свежий список ревью после ответа (вкладка «Ревью» перерисовывает карточки).
     * Функция в переменной - как событие/делегат в C#; null - никто не подписан.
     */
    var onReviewsLoaded: ((ReviewsResponse) -> Unit)? = null

    // После ответа из всплывающего окна: в каком редакторе и для какого замечания открыть окно снова
    private var reopenEditor: Editor? = null
    private var reopenReviewId: Int? = null

    /**
     * Отправляет ответ на замечание [reviewId]. [onDone] получает текст ошибки или null, если всё прошло.
     * После успешной отправки загружает ревью заново: новый ответ появится и в карточках, и во всплывающем окне.
     */
    fun reply(reviewId: Int, text: String, onDone: (error: String?) -> Unit) {
        val service = UlearnPracticeService.getInstance(project)
        service.replyToReview(reviewId, text) { response ->
            if (!response.isSuccess) {
                onDone(response.message.ifEmpty { "Не удалось отправить ответ" })
                return@replyToReview
            }
            onDone(null)
            service.loadReviews { reviews ->
                onReviewsLoaded?.invoke(reviews)
                // find: первый подходящий элемент или null (как FirstOrDefault в LINQ)
                reviews.submissions.find { it.id == shownVersionId }?.let { refresh(it) }
            }
        }
    }

    /**
     * Обновляет тексты замечаний открытой версии (например, появился ответ), не переоткрывая вкладку.
     * Если версия другая или вкладка закрыта, ничего не делает.
     */
    fun refresh(version: SubmissionVersion) {
        if (version.id != shownVersionId || !isOpen) return
        val byId = version.reviews.associateBy { it.id }   // словарь id -> замечание (как ToDictionary)
        for (mark in marks) byId[mark.review.id]?.let { mark.review = it }

        // Окно закрылось при отправке ответа: открываем его снова, уже с новым ответом
        val editor = reopenEditor
        val mark = marks.firstOrNull { it.review.id == reopenReviewId }
        reopenEditor = null
        reopenReviewId = null
        if (editor != null && !editor.isDisposed && mark != null) showPopup(editor, mark, null)
    }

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

        if (current == null || shownVersionId != version.id || !isOpen) {
            // Половина окна, где открыта прежняя версия (null - нигде не открыта).
            // ?.let { } выполнится, только если current не null (как if (current != null) в C#)
            val oldWindow = current?.let { old ->
                FileEditorManagerEx.getInstanceEx(project).windows.firstOrNull { it.isFileOpen(old) }
            }
            prepare(version)

            // Сначала открываем новую версию в той же половине, и только потом закрываем старую.
            // Иначе половина на миг пустеет, Rider её убирает и раскладка окна ломается
            val newFile = file
            if (oldWindow != null && newFile != null) {
                oldWindow.setAsCurrentWindow(true)
                editorManager.openFile(newFile, true)
            }
            current?.let { editorManager.closeFile(it) }
        }
        val openFile = file ?: return

        // Если вкладки ещё нет, файл решения нашёлся и в настройках включён показ рядом: делим окно
        val solution = findSolutionFile()
        val settings = service<UlearnSettings>().state
        if (settings.reviewSideBySide && solution != null && !editorManager.isFileOpen(openFile)) {
            openSideBySide(solution, openFile, settings.reviewPosition)
        }
        scrollSync.pair(solution?.let { FileDocumentManager.getInstance().getDocument(it) }, document)

        // Редактор создаётся здесь (или уже создан при разделении окна); его настройку
        // (только чтение, клики) делает подписка из init
        val editor = editorManager.openTextEditor(OpenFileDescriptor(project, openFile), true) ?: return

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

    /** Файл решения на диске, если бэкенд его нашёл и он ещё существует. */
    private fun findSolutionFile(): VirtualFile? {
        val path = solutionFilePath ?: return null
        // refresh: файл могли создать уже после запуска Rider, тогда без обновления платформа его не знает
        return LocalFileSystem.getInstance().refreshAndFindFileByNioFile(Path.of(path))
    }

    /**
     * Открывает код посылки и файл решения в двух половинах окна; посылка встаёт в сторону [position].
     *
     * Окно ещё не разделено: делим его. split() всегда кладёт новую половину справа или снизу,
     * поэтому для «справа/снизу» в новую половину идёт посылка, а для «слева/сверху» файл решения.
     * Окно уже разделено: раскладку не трогаем, посылку кладём в крайнюю половину с нужной стороны.
     */
    private fun openSideBySide(solution: VirtualFile, review: VirtualFile, position: ReviewPosition) {
        val editorManager = FileEditorManagerEx.getInstanceEx(project)
        val windows = editorManager.windows

        if (windows.size >= 2) {
            // Сортируем половины так, что последняя ближе всего к нужной стороне, а первая дальше всего
            val sorted = windows.sortedBy { sideCoordinate(it, position) }
            // setAsCurrentWindow: следующее openFile откроет файл именно в этой половине
            sorted.first().setAsCurrentWindow(true)
            editorManager.openFile(solution, false)
            sorted.last().setAsCurrentWindow(true)
            editorManager.openFile(review, true)
            closeIfOpen(solution, sorted.last())
            return
        }

        val current = editorManager.currentWindow ?: return
        // VERTICAL - вертикальный разделитель (половины рядом), HORIZONTAL - горизонтальный (одна над другой)
        val orientation = when (position) {
            ReviewPosition.LEFT, ReviewPosition.RIGHT -> SwingConstants.VERTICAL
            ReviewPosition.TOP, ReviewPosition.BOTTOM -> SwingConstants.HORIZONTAL
        }
        // forceSplit = true: делить, даже если файл уже открыт; последний аргумент - перевести ли фокус в новую половину
        when (position) {
            ReviewPosition.RIGHT, ReviewPosition.BOTTOM -> {
                editorManager.openFile(solution, false)
                // split возвращает новую половину (или null, если разделить не вышло)
                val reviewWindow = current.split(orientation, true, review, true)
                if (reviewWindow != null) closeIfOpen(solution, reviewWindow)
            }
            ReviewPosition.LEFT, ReviewPosition.TOP -> {
                editorManager.openFile(review, true)
                current.split(orientation, true, solution, false)
                // Файл решения был открыт в этой половине и до разделения; теперь он во второй, здесь лишний
                closeIfOpen(solution, current)
            }
        }
    }

    /** Закрывает вкладку [file] только в половине [window] (в других половинах она остаётся). */
    private fun closeIfOpen(file: VirtualFile, window: EditorWindow) {
        if (window.isFileOpen(file)) FileEditorManagerEx.getInstanceEx(project).closeFile(file, window)
    }

    /**
     * Насколько половина окна близка к стороне [position]: чем больше число, тем ближе.
     * Берём положение её панели вкладок на экране.
     */
    private fun sideCoordinate(window: EditorWindow, position: ReviewPosition): Int {
        val component = window.tabbedPane.component
        // locationOnScreen бросает исключение у невидимого компонента, поэтому проверяем isShowing
        val point = if (component.isShowing) component.locationOnScreen else Point(0, 0)
        return when (position) {
            ReviewPosition.RIGHT -> point.x
            ReviewPosition.LEFT -> -point.x
            ReviewPosition.BOTTOM -> point.y
            ReviewPosition.TOP -> -point.y
        }
    }

    /** Создаёт файл с кодом версии и подсвечивает замечания. Сами вкладки ещё не открыты. */
    private fun prepare(version: SubmissionVersion) {
        // В документах редактора переводы строк только \n, поэтому \r\n из посылки заменяем
        val code = StringUtil.convertLineSeparators(version.code)
        // Файл не помечаем как «нельзя записать»: тогда Rider пытается снять запрет и пишет
        // «Failed to make … writable». Вместо этого у каждого редактора включаем режим просмотра.
        val newFile = LightVirtualFile(fileName(version), code)
        val newDocument = FileDocumentManager.getInstance().getDocument(newFile)

        file = newFile
        document = newDocument
        shownVersionId = version.id
        activeHighlighter = null
        // Подсветка живёт в документе, а не в редакторе: она одна на все его редакторы
        marks = if (newDocument != null) highlight(newDocument, version.reviews) else emptyList()
    }

    private fun setUpEditor(editor: Editor) {
        // Режим просмотра: печатать нельзя, при попытке платформа сама пишет «This view is read-only».
        // as? - безопасное приведение типа (как as в C#): null, если редактор не EditorEx
        (editor as? EditorEx)?.isViewer = true

        editor.addEditorMouseListener(object : EditorMouseListener {
            override fun mouseClicked(event: EditorMouseEvent) {
                if (event.mouseEvent.button != MouseEvent.BUTTON1) return
                val mark = markAt(event) ?: return
                showPopup(editor, mark, clickPoint(editor, event.mouseEvent))
            }
        })

        // Курсор «рука» над подсвеченным, чтобы было видно, что туда можно нажать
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
     *
     * Пустое место справа от конца строки тоже считается: event.offset там равен концу строки,
     * и если участок продолжается на следующую строку (жёлтое тянется до края), конец строки внутри участка.
     * На последней строке участка жёлтого справа нет, и конец этой строки уже за участком.
     */
    private fun markAt(event: EditorMouseEvent): ReviewMark? {
        // Клики по полям слева (номера строк, значки) обрабатывает сам значок
        if (event.area != EditorMouseEventArea.EDITING_AREA) return null
        val offset = event.offset
        // filter = Where, minByOrNull = MinBy в C# (null, если подходящих нет)
        return marks.filter { offset >= it.start && offset < it.end }.minByOrNull { it.length }
    }

    private fun highlight(document: Document, reviews: Array<ReviewComment>): List<ReviewMark> {
        val markup = markupOf(document)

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
            highlighter.gutterIconRenderer = ReviewGutterIcon(tooltip) { editor, mouse ->
                // Значок стоит на полях: по высоте берём место клика, по горизонтали начало участка
                val click = mouse?.let { clickPoint(editor, it) }
                    ?.let { Point(editor.offsetToXY(mark.start).x, it.y) }
                showPopup(editor, mark, click)
            }
            // Отметка на полосе справа от текста (как у ошибок и предупреждений).
            // Обычный вызов, а не "= ": у этого свойства в Java нет парного геттера без параметров
            highlighter.setErrorStripeMarkColor(MARK_COLOR)
            highlighter.errorStripeTooltip = tooltip
            mark
        }
    }

    // Разметка документа, а не конкретного редактора: подсветка видна во всех его редакторах (и в split)
    private fun markupOf(document: Document): MarkupModel = DocumentMarkupModel.forDocument(document, project, true)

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

    /** Выделяет участок открытого замечания, снимая выделение с предыдущего. */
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
     * Окно с карточкой замечания (автор, текст, время, ответы). Пока окно открыто, участок выделен сильнее.
     * Ставим окно так, чтобы оно не закрывало участок: под последней строкой участка,
     * а если снизу не помещается в видимую часть редактора, то над первой.
     * Если участок такой большой, что не помещается ни так, ни так, окно встаёт у места клика
     * (иначе платформа сдвигает его в угол экрана).
     * [click]: точка клика в координатах текста редактора; null - клика не было (кнопка «Показать в коде»),
     * тогда вместо неё берём начало участка.
     */
    private fun showPopup(editor: Editor, mark: ReviewMark, click: Point?) {
        val width = JBUI.scale(POPUP_WIDTH)
        // Окно создаётся ниже, а карточке оно нужно уже сейчас (закрыть после ответа, подогнать размер).
        // Поэтому переменная, которую заполним позже; лямбды карточки прочитают её уже заполненной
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
                        // Окно закрываем, а когда ревью загрузится заново, refresh откроет его уже с ответом
                        reopenEditor = editor
                        reopenReviewId = mark.review.id
                        popupRef?.cancel()
                    }
                }
            },
            // Поле ответа раскрылось или свернулось: подгоняем высоту окна под карточку
            onLayoutChanged = {
                scroll.preferredSize = Dimension(width, popupHeight(card, width))
                popupRef?.pack(false, true)
            },
        )
        val content = WidthLimitedPanel(card, width)

        val height = popupHeight(card, width)
        scroll = JBScrollPane(content).apply {
            border = JBUI.Borders.empty()
            preferredSize = Dimension(width, height)
        }

        // offsetToXY: точка в тексте редактора (левый верх символа) по смещению в документе
        val start = editor.offsetToXY(mark.start)
        val end = editor.offsetToXY(mark.end)
        val gap = JBUI.scale(POPUP_GAP)
        val visible = editor.scrollingModel.visibleArea

        // ?: - «если слева null, взять правое» (как ?? в C#). Без клика опорная точка - начало участка
        val anchor = click ?: Point(start.x, start.y + editor.lineHeight)
        val x = anchor.x

        val below = end.y + editor.lineHeight + gap
        val above = start.y - height - gap
        val y = when {
            below + height <= visible.y + visible.height -> below   // снизу помещается
            above >= visible.y -> above                             // сверху помещается
            else -> anchor.y + gap                                  // нигде целиком: у места клика
        }

        val markup = markupOf(editor.document)
        activate(markup, mark)

        val popup = JBPopupFactory.getInstance()
            .createComponentPopupBuilder(scroll, null)
            .setResizable(true)
            .setMovable(true)
            .setRequestFocus(true)
            .createPopup()
        popupRef = popup

        // object : Интерфейс { } - анонимный класс (в C# пришлось бы объявить класс или подписаться на событие)
        popup.addListener(object : JBPopupListener {
            override fun onClosed(event: LightweightWindowEvent) {
                // Снимаем выделение, только если это всё ещё наше (могли уже открыть другое окно)
                if (activeHighlighter?.startOffset == mark.start && activeHighlighter?.endOffset == mark.end) {
                    deactivate(markup)
                }
            }
        })
        popup.show(RelativePoint(editor.contentComponent, Point(x, y)))
    }

    /** Высота окна по содержимому карточки, но не больше POPUP_MAX_HEIGHT: дальше прокрутка. */
    private fun popupHeight(card: ReviewCard, width: Int): Int {
        card.setSize(width, Short.MAX_VALUE.toInt())
        return minOf(card.preferredSize.height, JBUI.scale(POPUP_MAX_HEIGHT))
    }

    /** Точка клика в координатах текста редактора (событие мыши приходит в координатах своего компонента). */
    private fun clickPoint(editor: Editor, mouse: MouseEvent): Point =
        SwingUtilities.convertPoint(mouse.component, mouse.point, editor.contentComponent)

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
     * [onClick] получает редактор, в котором кликнули (их может быть несколько: вкладка в двух половинах окна),
     * и событие мыши (null, если значок «нажали» не мышью).
     */
    private class ReviewGutterIcon(
        private val tooltip: String,
        private val onClick: (Editor, MouseEvent?) -> Unit,
    ) : GutterIconRenderer() {
        override fun getIcon(): Icon = AllIcons.General.Balloon
        override fun getTooltipText(): String = tooltip

        override fun getClickAction(): AnAction = DumbAwareAction.create { e ->
            // Редактор, по полям которого кликнули, платформа кладёт в данные события
            val editor = e.getData(CommonDataKeys.EDITOR) ?: return@create
            onClick(editor, e.inputEvent as? MouseEvent)
        }

        // Платформа сравнивает значки, чтобы не перерисовывать одинаковые, поэтому equals/hashCode обязательны
        override fun equals(other: Any?): Boolean = other is ReviewGutterIcon && other.tooltip == tooltip
        override fun hashCode(): Int = tooltip.hashCode()
    }

    // companion object: аналог static-членов класса в C#
    companion object {
        /** Сервис этого проекта. service<T>() - как получение зависимости из контейнера в C#. */
        fun getInstance(project: Project): ReviewCodeViewer = project.service()

        /** Подпись замечания: у автоматической проверки автора нет. */
        fun authorName(review: ReviewComment): String = review.author?.visibleName ?: BOT_NAME

        const val BOT_NAME = "Юрий Юлернович"

        private const val FILE_EXTENSION = ".cs"
        private const val POPUP_WIDTH = 420
        private const val POPUP_GAP = 4
        private const val POPUP_MAX_HEIGHT = 400

        // Бледно-жёлтый для всех замечаний и чуть плотнее для открытого;
        // первый цвет для светлой темы, второй для тёмной.
        // ACTIVE_BACKGROUND internal (виден во всём модуле): им же закрашена плашка «Строки …» в карточке,
        // чтобы она визуально связывалась с подсветкой в редакторе
        private val FAINT_BACKGROUND = JBColor(Color(0xFFF7DA), Color(0x3A3422))
        internal val ACTIVE_BACKGROUND = JBColor(Color(0xFFF0B8), Color(0x4A4126))
        // Рамка вложенных участков и отметки на полосе справа
        private val MARK_COLOR = JBColor(Color(0xE0B000), Color(0xC9A227))

        // "24 сентября 2025 в 19:22, 3 замечания" -> "Ревью 24 сентября 2025 в 19-22.cs"
        // Двоеточие заменяем: в именах файлов оно запрещено (Windows), даже если файл только в памяти
        private fun fileName(version: SubmissionVersion): String {
            val time = version.title.substringBefore(", ").replace(':', '-')
            return "Ревью $time$FILE_EXTENSION"
        }
    }
}
