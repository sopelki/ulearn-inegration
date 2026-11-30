package com.jetbrains.rider.plugins.ulearnintegration.ui

import com.intellij.icons.AllIcons
import com.intellij.openapi.project.Project
import com.intellij.ui.AnimatedIcon
import com.intellij.ui.ColorUtil
import com.intellij.ui.JBColor
import com.intellij.ui.components.JBLabel
import com.intellij.ui.components.JBTextArea
import com.intellij.ui.dsl.builder.BottomGap
import com.intellij.ui.dsl.builder.panel
import com.intellij.util.ui.JBFont
import com.intellij.util.ui.JBUI
import com.intellij.util.ui.UIUtil
import com.jetbrains.rd.ide.model.PracticeInfo
import com.jetbrains.rd.ide.model.SubmitResponse
import com.jetbrains.rider.plugins.ulearnintegration.UlearnPracticeService
import java.awt.BorderLayout
import java.awt.event.HierarchyEvent
import javax.swing.JButton
import javax.swing.JComponent
import javax.swing.JPanel

/** Вкладка отправки решения выбранной практики (файл .ulearn) на проверку в Ulearn. */
class SubmitTab(private val project: Project) : UlearnTab {

    override val title: String = "Отправка"

    override fun createComponent(): JComponent = component

    private val titleLabel = JBLabel().apply { font = JBFont.h3().asBold() }
    private val fileLabel = JBLabel().apply { foreground = JBColor.GRAY }
    private val submitButton = JButton("Отправить решение").apply { isEnabled = false }
    private val statusLabel = JBLabel().apply {
        iconTextGap = JBUI.scale(8)
    }

    private val resultArea = JBTextArea().apply {
        isEditable = false
        isFocusable = false
        isVisible = false
        lineWrap = true
        wrapStyleWord = true
        background = JBColor.lazy { ColorUtil.mix(UIUtil.getPanelBackground(), UIUtil.getLabelForeground(), 0.03) }
        border = JBUI.Borders.empty(8)
    }

    private val resultContainer: JComponent = JPanel(BorderLayout()).apply {
        isOpaque = false
        border = JBUI.Borders.empty(0, SIDE_PADDING)
        add(resultArea, BorderLayout.NORTH)
    }


    private val header: JComponent = panel {
        row { cell(titleLabel) }
        row { cell(fileLabel) }.bottomGap(BottomGap.MEDIUM)
        row {
            cell(submitButton)
            cell(statusLabel)
        }.bottomGap(BottomGap.SMALL)
    }.apply { border = JBUI.Borders.empty(6, SIDE_PADDING, 16, SIDE_PADDING) }

    private val component: JComponent = JPanel(BorderLayout()).apply {
        add(header, BorderLayout.NORTH)
        add(resultContainer, BorderLayout.CENTER)
    }

    // Практика, которую вкладка показывает и которую отправит
    private var practice: PracticeInfo? = null
    private var busy = false
    private var requestId = 0

    init {
        submitButton.addActionListener { submit() }

        // Как в PracticeTab: узнаём, какая практика выбрана, каждый раз при показе вкладки
        component.addHierarchyListener { e ->
            val showingChanged = (e.changeFlags and HierarchyEvent.SHOWING_CHANGED.toLong()) != 0L
            if (showingChanged && component.isShowing) loadPractice()
        }

        fileLabel.text = "Загрузка…"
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
        updateButton()
    }

    private fun showPractice(info: PracticeInfo) {
        // Другая практика (другой курс или слайд): старый результат не нужен
        if (practice?.id != info.id || practice?.courseId != info.courseId) clearResult()
        practice = info
        titleLabel.text = info.title
        fileLabel.text = info.solutionFileName
            ?.let { "Будет отправлен файл: $it" }
            ?: "Не удалось определить файл для отправки: на слайде нет задачи"
        updateButton()
    }

    private fun updateButton() {
        submitButton.isEnabled = !busy && practice?.solutionFileName != null
    }

    private fun submit() {
        val current = practice ?: return
        busy = true
        updateButton()
        clearResult()
        statusLabel.icon = AnimatedIcon.Default.INSTANCE
        statusLabel.text = "Отправка…"

        UlearnPracticeService.getInstance(project).submitSolution(current.courseId, current.id) { response ->
            busy = false
            updateButton()
            showResult(response, current.maxScore)
        }
    }

    private fun showResult(response: SubmitResponse, maxScore: Int) {
        val submission = response.submission
        when {
            !response.isSuccess -> showStatus(
                error = true, status = "Не удалось отправить решение", details = response.message
            )

            submission == null -> showStatus(
                error = true, status = "Сервер не вернул результат", details = ""
            )

            else -> {
                val score = formatScore(submission.score, maxScore)
                val waiting = if (submission.waitingForManualChecking) " · ждёт проверки преподавателем" else ""
                showStatus(error = false, status = "Баллы: $score$waiting", details = submission.message)
            }
        }
    }

    private fun setResultText(text: String) {
        resultArea.text = text
        resultArea.caretPosition = 0
        resultArea.isVisible = text.isNotEmpty()
        resultContainer.revalidate()
        resultContainer.repaint()
    }

    private fun showStatus(error: Boolean, status: String, details: String) {
        statusLabel.icon = if (error) AllIcons.General.Error else AllIcons.General.Information
        statusLabel.foreground = if (error) JBColor.RED else UIUtil.getLabelForeground()
        statusLabel.text = status
        setResultText(details)
    }

    private fun clearResult() {
        statusLabel.icon = null
        statusLabel.text = ""
        setResultText("")
    }

    /** Например, "10/10". Если максимум неизвестен (0), показываем только баллы. */
    private fun formatScore(score: Int, maxScore: Int): String =
        if (maxScore > 0) "$score/$maxScore" else "$score"

    private companion object {
        const val SIDE_PADDING = 16
    }
}