package com.jetbrains.rider.plugins.ulearnintegration.ui.submit

import com.intellij.icons.AllIcons
import com.intellij.ide.HelpTooltip
import com.intellij.openapi.fileChooser.FileChooser
import com.intellij.openapi.fileChooser.FileChooserDescriptorFactory
import com.intellij.openapi.project.Project
import com.intellij.openapi.util.text.HtmlChunk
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
import com.jetbrains.rider.plugins.ulearnintegration.application.UlearnEvents
import com.jetbrains.rider.plugins.ulearnintegration.application.UlearnPracticeService
import com.jetbrains.rider.plugins.ulearnintegration.ui.UlearnTab
import com.jetbrains.rider.plugins.ulearnintegration.ui.common.TabContent
import com.jetbrains.rider.plugins.ulearnintegration.ui.review.ReviewCodeViewer
import java.awt.*
import java.awt.event.HierarchyEvent
import javax.swing.JButton
import javax.swing.JComponent
import javax.swing.JPanel
import javax.swing.SwingConstants

class SubmitTab(private val project: Project) : UlearnTab {

    override val title: String = "Отправка"

    override fun createComponent(): JComponent {
        HelpTooltip().setDescription(
            HtmlChunk.raw(
                """
                <span style="font-family: 'Inter'; font-size: 10px;">
                    Эти баллы останутся в ведомости курса.
                </span>
                """.trimIndent()
            )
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

    private val verdictLabel = JBLabel().apply { iconTextGap = JBUI.scale(6) }

    private val resultArea = JBTextArea().apply {
        isEditable = false
        isFocusable = true
        lineWrap = true
        wrapStyleWord = true
        font = monoFont(UIUtil.getLabelFont().size)
        isOpaque = false
        border = JBUI.Borders.empty(8)
    }

    private val resultScroll = object : JBScrollPane(resultArea) {
        override fun getPreferredSize(): Dimension {
            val pref = super.getPreferredSize()
            val maxHeight = (parent?.parent?.height ?: 0) - JBUI.scale(8)
            if (maxHeight > 0 && pref.height > maxHeight) pref.height = maxHeight
            return pref
        }
    }.apply {
        border = JBUI.Borders.empty(4)
        isOpaque = false
        viewport.isOpaque = false
    }

    private val resultBox = RoundedBackgroundPanel().apply {
        add(resultScroll, BorderLayout.CENTER)
        isVisible = false
    }

    // Блок результата прижат к верху и не шире колонки текста задания во вкладке «Задание».
    private val resultContainer: JComponent = object : JPanel(null) {
        override fun doLayout() {
            val insets = insets
            val width = minOf(width - insets.left - insets.right, JBUI.scale(MAX_RESULT_WIDTH)).coerceAtLeast(0)
            resultBox.setSize(width, resultBox.height)
            val height = minOf(resultBox.preferredSize.height, height - insets.top - insets.bottom).coerceAtLeast(0)
            resultBox.setBounds(insets.left, insets.top, width, height)
        }
    }.apply {
        isOpaque = false
        border = JBUI.Borders.empty(0, SIDE_PADDING, 8, SIDE_PADDING)
        add(resultBox)
    }

    private val header: JComponent = panel {
        row { cell(titleLabel) }
        row { cell(fileLabel) }.bottomGap(BottomGap.MEDIUM)
        row {
            cell(submitButton)
            cell(hintLabel)
        }.bottomGap(BottomGap.SMALL)
        row { cell(chooseButton); cell(resetButton) }.bottomGap(BottomGap.SMALL)
        row { cell(verdictLabel) }
    }.apply { border = JBUI.Borders.empty(6, SIDE_PADDING, 16, SIDE_PADDING) }

    private val component = TabContent(JPanel(BorderLayout()).apply {
        add(header, BorderLayout.NORTH)
        add(resultContainer, BorderLayout.CENTER)
    })

    private class RoundedBackgroundPanel(private val arc: Int = 12) : JPanel(BorderLayout()) {
        init {
            isOpaque = false
        }

        override fun paintComponent(g: Graphics) {
            val g2 = g.create() as Graphics2D
            try {
                g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON)
                val scaledArc = JBUI.scale(arc)
                g2.color = ColorUtil.mix(UIUtil.getPanelBackground(), UIUtil.getLabelForeground(), 0.03)
                g2.fillRoundRect(0, 0, width - 1, height - 1, scaledArc, scaledArc)
                g2.color = JBColor.border()
                g2.drawRoundRect(0, 0, width - 1, height - 1, scaledArc, scaledArc)
            } finally {
                g2.dispose()
            }
        }
    }

    private var practice: PracticeInfo? = null
    private var busy = false
    private var requestId = 0

    private val manualFileBySlide = HashMap<String, String>()
    private fun manualFile(): String? = practice?.let { manualFileBySlide[key(it)] }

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

        component.addHierarchyListener { e ->
            val showingChanged = (e.changeFlags and HierarchyEvent.SHOWING_CHANGED.toLong()) != 0L
            if (showingChanged && component.isShowing) {
                UlearnEvents.tabShown("submit")
                loadPractice()
            }
        }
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

    private fun showPractice(info: PracticeInfo) {
        if (practice?.id != info.id || practice?.courseId != info.courseId) clearResult()
        practice = info
        titleLabel.text = info.title
        fileLabel.text = info.solutionFileName
            ?.let { "Будет отправлен файл: $it" }
            ?: "Не удалось определить файл для отправки: на слайде нет задачи"
        showScore(info)
        updateButton()
        component.showContent()
    }

    private fun loadPractice() {
        if (busy) return
        val id = ++requestId

        UlearnPracticeService.getInstance(project).loadPractice(refresh = false) { response ->
            if (id != requestId) return@loadPractice

            val info = response.practice
            when {
                !response.isSuccess -> showProblem(response.message)
                info == null -> showProblem(response.message)
                else -> showPractice(info)
            }
        }
    }

    private fun showProblem(text: String) {
        practice = null
        updateButton()
        component.showMessage(text)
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
            !response.isSuccess -> showVerdict(
                Verdict.ERROR,
                response.message,
                ""
            )

            submission == null -> showVerdict(Verdict.ERROR, "Сервер не вернул результат", "")

            else -> {
                progressBySlide[key(info)] = Progress(submission.score, submission.waitingForManualChecking)
                showScore(info)

                UlearnEvents.submitResult(info.courseId, info.id)

                val botNote = botReviewsNote(submission.botReviewsCount)
                when (submission.isRightAnswer) {
                    true -> showVerdict(Verdict.RIGHT, "Решение верное", botNote)

                    false -> {
                        val rawResult = submission.checkingResult?.trim()?.takeIf { it.isNotEmpty() }
                        val title = translateCheckingResult(rawResult) ?: "Решение неверное"
                        val output = submission.output?.takeIf { it.isNotBlank() } ?: "Результаты тестов не найдены"
                        showVerdict(Verdict.WRONG, title, joinParagraphs(botNote, output))
                    }

                    null -> showVerdict(
                        Verdict.NEUTRAL,
                        "Результат тестов неизвестен",
                        joinParagraphs(botNote, submission.message),
                    )
                }
            }
        }
    }

    private fun botReviewsNote(count: Int): String {
        if (count <= 0) return ""
        val word = when {
            count % 100 in 11..14 -> "замечаний"
            count % 10 == 1 -> "замечание"
            count % 10 in 2..4 -> "замечания"
            else -> "замечаний"
        }
        return "${ReviewCodeViewer.BOT_NAME} оставил $count $word к коду. Они во вкладке «Ревью»."
    }

    private fun joinParagraphs(vararg parts: String): String =
        parts.filter { it.isNotBlank() }.joinToString("\n\n")

    private fun translateCheckingResult(result: String?): String? {
        if (result.isNullOrBlank()) return null
        return when (result) {
            "WrongAnswer" -> "Тесты не пройдены"
            "CompilationError" -> "Ошибка компиляции"
            else -> result
        }
    }

    private fun showScore(info: PracticeInfo) {
        val progress = progressBySlide[key(info)]
        val score = progress?.score ?: info.score
        val scoreText = formatScore(score, info.maxScore)
        hintLabel.text = "Итоговые баллы: $scoreText"
    }

    private fun showVerdict(verdict: Verdict, text: String, details: String) {
        verdictLabel.icon = when (verdict) {
            Verdict.RIGHT -> null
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

    private fun clearResult() {
        verdictLabel.icon = null
        verdictLabel.text = ""
        setResultText("")
    }

    private fun formatScore(score: Int?, maxScore: Int): String {
        val scoreText = score?.toString() ?: "-"
        return if (maxScore > 0) "$scoreText/$maxScore" else scoreText
    }

    private enum class Verdict { RIGHT, WRONG, ERROR, NEUTRAL }

    private companion object {
        const val SIDE_PADDING = 16
        const val MAX_RESULT_WIDTH = 620
        const val MONO_FONT = "JetBrains Mono"

        val SUCCESS_COLOR = JBColor(Color(0x2E7D32), Color(0x6AAB73))

        /** JetBrains Mono входит в поставку IDE; если шрифта вдруг нет, Java вернёт Dialog, и берём обычный моноширинный. */
        fun monoFont(size: Int): Font =
            Font(MONO_FONT, Font.PLAIN, size).takeIf { it.family == MONO_FONT } ?: Font(Font.MONOSPACED, Font.PLAIN, size)
    }
}