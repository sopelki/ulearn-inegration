package com.jetbrains.rider.plugins.ulearnintegration.ui

import com.intellij.icons.AllIcons
import com.intellij.ide.HelpTooltip
import com.intellij.openapi.fileChooser.FileChooser
import com.intellij.openapi.fileChooser.FileChooserDescriptorFactory
import com.intellij.openapi.project.Project
import com.intellij.openapi.vfs.LocalFileSystem
import com.intellij.openapi.vfs.VfsUtil
import com.intellij.ui.AnimatedIcon
import com.intellij.ui.ColorUtil
import com.intellij.ui.JBColor
import com.intellij.ui.components.JBLabel
import com.intellij.ui.components.JBScrollPane
import com.intellij.ui.components.JBTextArea
import com.intellij.ui.dsl.builder.BottomGap
import com.intellij.ui.dsl.builder.panel
import com.intellij.util.ui.JBFont
import com.intellij.util.ui.JBUI
import com.intellij.util.ui.UIUtil
import com.jetbrains.rd.ide.model.PracticeInfo
import com.jetbrains.rd.ide.model.SubmitResponse
import com.jetbrains.rider.plugins.ulearnintegration.UlearnEvents
import com.jetbrains.rider.plugins.ulearnintegration.UlearnPracticeService
import java.awt.*
import java.awt.event.HierarchyEvent
import javax.swing.JButton
import javax.swing.JComponent
import javax.swing.JPanel
import javax.swing.SwingConstants

/** Вкладка отправки решения выбранной практики (файл .ulearn) на проверку в Ulearn. */
class SubmitTab(private val project: Project) : UlearnTab {

    override val title: String = "Отправка"

    override fun createComponent(): JComponent {
        HelpTooltip().setDescription(
            """
        <span style="font-family: 'Inter'; font-size: 13px;">
            Эти баллы останутся в ведомости курса.
        </span>
        """.trimIndent()
        ).installOn(hintLabel)
        return component
    }

    private val titleLabel = JBLabel().apply { font = JBFont.h3().asBold() }
    private val fileLabel = JBLabel().apply { foreground = JBColor.GRAY }
    private val submitButton = JButton("Отправить решение").apply { isEnabled = false }
    private val chooseButton = JButton("Выбрать файл…")
    private val resetButton = JButton("Сбросить").apply { isVisible = false }

    private val hintLabel =
        JBLabel("", AllIcons.General.Information, SwingConstants.LEFT).apply {
            foreground = JBColor.GRAY
            border = JBUI.Borders.empty(10, 4, 6, 4)
            iconTextGap = JBUI.scale(6)
        }

    // Рядом с кнопкой: итоговые баллы, показываются всегда
//    private val statusLabel = JBLabel().apply { iconTextGap = JBUI.scale(8) }

    // Под кнопкой: «Отправка…», верно / неверно / ошибка
    private val verdictLabel = JBLabel().apply { iconTextGap = JBUI.scale(6) }

    // Вывод тестов: моноширинный шрифт, чтобы отступы не ехали
    private val resultArea = JBTextArea().apply {
        isEditable = false
        isFocusable = true
        lineWrap = true
        wrapStyleWord = true
        font = Font(Font.MONOSPACED, Font.PLAIN, UIUtil.getLabelFont().size)
        isOpaque = false
        border = JBUI.Borders.empty(8)
    }

    // Вывод может быть длинным, поэтому он в прокрутке; пока текста нет, прячем
    private val resultScroll = object : JBScrollPane(resultArea) {
        override fun getPreferredSize(): Dimension {
            val pref = super.getPreferredSize()
            val maxHeight = (parent?.parent?.height ?: 0) - JBUI.scale(8)   // теперь parent это обёртка
            if (maxHeight > 0 && pref.height > maxHeight) pref.height = maxHeight
            return pref
        }
    }.apply {
        border = JBUI.Borders.empty(4) // чтобы текст и скроллбар не залезали на скруглённые углы
        isOpaque = false
        viewport.isOpaque = false
    }

    private val resultBox = RoundedBackgroundPanel().apply {
        add(resultScroll, BorderLayout.CENTER)
        isVisible = false
    }

    private val resultContainer: JComponent = JPanel(BorderLayout()).apply {
        isOpaque = false
        border = JBUI.Borders.empty(0, SIDE_PADDING, 8, SIDE_PADDING)
        add(resultBox, BorderLayout.NORTH)
    }

    private val header: JComponent = panel {
        row { cell(titleLabel) }
        row { cell(fileLabel) }.bottomGap(BottomGap.MEDIUM)
        row {
            cell(submitButton)
            cell(hintLabel)
//            cell(statusLabel)
        }.bottomGap(BottomGap.SMALL)
        row { cell(chooseButton); cell(resetButton) }.bottomGap(BottomGap.SMALL)
        row { cell(verdictLabel) }
    }.apply { border = JBUI.Borders.empty(6, SIDE_PADDING, 16, SIDE_PADDING) }

    private val component: JComponent = JPanel(BorderLayout()).apply {
        add(header, BorderLayout.NORTH)
        add(resultContainer, BorderLayout.CENTER)
    }

    /** Контейнер со скруглённым фоном и рамкой. */
    private class RoundedBackgroundPanel(private val arc: Int = 12) : JPanel(BorderLayout()) {
        init {
            isOpaque = false
        }

        override fun paintComponent(g: Graphics) {
            val g2 = g.create() as Graphics2D
            try {
                g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON)
                val a = JBUI.scale(arc)
                g2.color = ColorUtil.mix(UIUtil.getPanelBackground(), UIUtil.getLabelForeground(), 0.03)
                g2.fillRoundRect(0, 0, width - 1, height - 1, a, a)
                g2.color = JBColor.border()
                g2.drawRoundRect(0, 0, width - 1, height - 1, a, a)
            } finally {
                g2.dispose()
            }
        }
    }

    // Практика, которую вкладка показывает и которую отправит
    private var practice: PracticeInfo? = null
    private var busy = false
    private var requestId = 0

    private val manualFileBySlide = HashMap<String, String>()
    private fun manualFile(): String? = practice?.let { manualFileBySlide[key(it)] }

    // Баллы из ответов сервера на отправку (накопленный итог за слайд). Хранятся, пока открыта IDE.
    private data class Progress(val score: Int, val waitingForReview: Boolean)

    private val progressBySlide = HashMap<String, Progress>()

    private fun key(info: PracticeInfo) = "${info.courseId}/${info.id}"

    init {
        submitButton.addActionListener { submit() }
        chooseButton.addActionListener { chooseFile() }
        resetButton.addActionListener {
            practice?.let { manualFileBySlide.remove(key(it)) }
            updateFileLabel(); updateButton()
        }

        // Как в PracticeTab: узнаём, какая практика выбрана, каждый раз при показе вкладки
        component.addHierarchyListener { e ->
            val showingChanged = (e.changeFlags and HierarchyEvent.SHOWING_CHANGED.toLong()) != 0L
            if (showingChanged && component.isShowing) {
                UlearnEvents.tabShown("submit")
                loadPractice()
            }
        }

        fileLabel.text = "Загрузка…"
    }

    private fun chooseFile() {
        val info = practice ?: return
        val baseDir = project.basePath
            ?.let { LocalFileSystem.getInstance().findFileByPath(it) } ?: return
        val descriptor = FileChooserDescriptorFactory.createSingleFileDescriptor("cs")
            .withRoots(baseDir)
            .withTitle("Файл для отправки")

        FileChooser.chooseFile(descriptor, project, null) { file ->
            val relative = VfsUtil.getRelativePath(file, baseDir, '/') ?: return@chooseFile
            manualFileBySlide[key(info)] = relative
            updateFileLabel(); updateButton()
        }
    }

    private fun updateFileLabel() {
        val info = practice ?: return
        val manual = manualFile()
        resetButton.isVisible = manual != null
        chooseButton.isEnabled = !busy
        fileLabel.text = when {
            manual != null -> "Будет отправлен файл: $manual (выбран вручную)"
            info.solutionFileName != null -> "Будет отправлен файл: ${info.solutionFileName}"
            else -> "Не удалось определить файл автоматически. Выберите его вручную."
        }
    }

    private fun updateButton() {
        submitButton.isEnabled = !busy && (manualFile() != null || practice?.solutionFileName != null)
        chooseButton.isEnabled = !busy && practice != null
    }

    //    private fun updateButton() {
//        submitButton.isEnabled = !busy && practice?.solutionFileName != null
//    }

    private fun showPractice(info: PracticeInfo) {
        // Другая практика (другой курс или слайд): старый результат не нужен
        if (practice?.id != info.id || practice?.courseId != info.courseId) clearResult()
        practice = info
        titleLabel.text = info.title
        fileLabel.text = info.solutionFileName
            ?.let { "Будет отправлен файл: $it" }
            ?: "Не удалось определить файл для отправки: на слайде нет задачи"
        showScore(info)
        updateButton()
    }

    private fun loadPractice() {
        if (busy) return   // во время отправки не трогаем состояние
        val id = ++requestId

        UlearnPracticeService.getInstance(project).loadPractice(refresh = false) { response ->
            if (id != requestId) return@loadPractice

            val info = response.practice
            when {
                !response.isSuccess -> showProblem("Не удалось загрузить практику: ${response.message}")
                info == null -> showProblem(response.message)   // в solution нет файла .ulearn
                else -> showPractice(info)
            }
        }
    }

    private fun showProblem(text: String) {
        practice = null
        titleLabel.text = ""
        fileLabel.text = text
        hintLabel.text = ""
        updateButton()
    }


    private fun submit() {
        val current = practice ?: return
        busy = true
        updateButton()
        clearResult()
        verdictLabel.icon = AnimatedIcon.Default.INSTANCE
        verdictLabel.foreground = UIUtil.getLabelForeground()
        verdictLabel.text = "Отправка…"

        UlearnPracticeService.getInstance(project)
            .submitSolution(current.courseId, current.id, manualFile()) { response ->
                busy = false
                updateButton()
                showResult(response, current)
            }
    }

    private fun showResult(response: SubmitResponse, info: PracticeInfo) {
        val submission = response.submission
        when {
            // Баллы при ошибке не трогаем: остаётся то, что было известно раньше
            !response.isSuccess -> showVerdict(Verdict.ERROR, "Не удалось отправить решение", response.message)

            submission == null -> showVerdict(Verdict.ERROR, "Сервер не вернул результат", "")

            else -> {
                progressBySlide[key(info)] = Progress(submission.score, submission.waitingForManualChecking)
                showScore(info)

                UlearnEvents.submitResult(info.courseId, info.id)

                when (submission.isRightAnswer) {
                    true -> showVerdict(Verdict.RIGHT, "Решение верное", "")

                    // Тесты показываем только при неверном решении
                    false -> {
                        val title = submission.checkingResult
                            ?.takeIf { it.isNotBlank() }
                            ?: "Решение неверное"
                        showVerdict(
                            Verdict.WRONG,
                            title,
                            submission.output?.takeIf { it.isNotBlank() } ?: "Результаты тестов не найдены"
                        )
                    }

                    null -> showVerdict(Verdict.NEUTRAL, "Результат тестов неизвестен", submission.message)
                }
            }
        }
    }

    /** Итоговые баллы показываются всегда и не зависят от вердикта последней отправки. */
    private fun showScore(info: PracticeInfo) {
        val progress = progressBySlide[key(info)]
        val score = progress?.score ?: info.score
        hintLabel.text = "Итоговые баллы: ${formatScore(score, info.maxScore)}"
    }

    /** Строка под кнопкой: верно / неверно и вывод тестов. */
    private fun showVerdict(verdict: Verdict, text: String, details: String) {
        verdictLabel.icon = when (verdict) {
            Verdict.RIGHT -> null   // у верного решения зелёный символ в тексте
            Verdict.WRONG, Verdict.ERROR -> AllIcons.General.Error
            Verdict.NEUTRAL -> AllIcons.General.Information
        }
        verdictLabel.foreground = when (verdict) {
            Verdict.RIGHT -> SUCCESS_COLOR
            Verdict.WRONG, Verdict.ERROR -> JBColor.RED
            Verdict.NEUTRAL -> UIUtil.getLabelForeground()
        }
        verdictLabel.text = when (verdict) {
            Verdict.RIGHT -> "✔ $text"
            else -> text
        }
        setResultText(details)
    }

    private fun setResultText(text: String) {
        resultArea.text = text
        resultArea.caretPosition = 0
        resultBox.isVisible = text.isNotEmpty()
        resultContainer.revalidate()
        resultContainer.repaint()
    }

    /** Сбрасывает вердикт и вывод тестов. Баллы не трогает: они показываются всегда. */
    private fun clearResult() {
        verdictLabel.icon = null
        verdictLabel.text = ""
        setResultText("")
    }

    /** Например, "10/10". Если максимум неизвестен (0), показываем только баллы. */
    private fun formatScore(score: Int, maxScore: Int): String =
        if (maxScore > 0) "$score/$maxScore" else "$score"

    private enum class Verdict { RIGHT, WRONG, ERROR, NEUTRAL }

    private companion object {
        const val SIDE_PADDING = 16

        // Зелёный, читаемый и в светлой, и в тёмной теме
        val SUCCESS_COLOR = JBColor(Color(0x2E7D32), Color(0x6AAB73))
    }
}