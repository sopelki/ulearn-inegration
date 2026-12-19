package com.jetbrains.rider.plugins.ulearnintegration.ui.review

import com.intellij.openapi.Disposable
import com.intellij.openapi.components.service
import com.intellij.openapi.project.Project
import com.intellij.openapi.ui.ComboBox
import com.intellij.ui.components.JBLabel
import com.intellij.ui.components.JBScrollPane
import com.intellij.util.ui.JBUI
import com.intellij.util.ui.UIUtil
import com.jetbrains.rd.ide.model.ReviewsResponse
import com.jetbrains.rd.ide.model.SubmissionVersion
import com.jetbrains.rider.plugins.ulearnintegration.application.UlearnEvents
import com.jetbrains.rider.plugins.ulearnintegration.application.UlearnPracticeService
import com.jetbrains.rider.plugins.ulearnintegration.application.UlearnSettings
import com.jetbrains.rider.plugins.ulearnintegration.ui.UlearnTab
import com.jetbrains.rider.plugins.ulearnintegration.ui.common.TabContent
import com.jetbrains.rider.plugins.ulearnintegration.ui.common.WidthLimitedPanel
import com.jetbrains.rider.plugins.ulearnintegration.ui.common.keepScroll
import com.jetbrains.rider.plugins.ulearnintegration.ui.common.verticalStack
import java.awt.BorderLayout
import java.awt.FlowLayout
import java.awt.event.HierarchyEvent
import javax.swing.JButton
import javax.swing.JComponent
import javax.swing.JPanel

class ReviewTab(private val project: Project, parent: Disposable) : UlearnTab {

    override val title: String = "Ревью"

    override fun createComponent(): JComponent = component

    private val codeViewer = ReviewCodeViewer.getInstance(project)

    private var versions: List<SubmissionVersion> = emptyList()

    private var fillingCombo = false

    private val versionCombo = ComboBox<String>().apply {
        addActionListener { if (!fillingCombo) onVersionSelected() }
    }

    private val openCodeButton = JButton("Открыть ревью").apply {
        addActionListener { selectedVersion?.let { codeViewer.show(it) } }
    }

    private val versionPanel = verticalStack(gap = 4).apply {
        add(JBLabel("Версия:"))
        add(versionCombo)
        add(JPanel(BorderLayout()).apply {
            isOpaque = false
            add(openCodeButton, BorderLayout.WEST)
        })
    }

    private val cardsList = verticalStack(gap = 10).apply {
        border = JBUI.Borders.empty(4, SIDE_PADDING, 12, SIDE_PADDING)
    }

    private val scrollPane = JBScrollPane(WidthLimitedPanel(cardsList, JBUI.scale(MAX_WIDTH))).apply {
        border = JBUI.Borders.empty()
    }

    private val component = TabContent(JPanel(BorderLayout()).apply {
        val top = verticalStack(gap = 6).apply {
            border = JBUI.Borders.empty(8, SIDE_PADDING, 8, SIDE_PADDING)
            add(versionPanel)
        }
        add(top, BorderLayout.NORTH)
        add(scrollPane, BorderLayout.CENTER)
    })

    private var requestId = 0

    private val selectedVersion: SubmissionVersion?
        get() = versions.getOrNull(versionCombo.selectedIndex)

    init {
        component.addHierarchyListener { e ->
            val showingChanged = (e.changeFlags and HierarchyEvent.SHOWING_CHANGED.toLong()) != 0L
            if (showingChanged && component.isShowing) {
                UlearnEvents.tabShown("review")
                reload()
            }
        }
        setVersions(emptyList())

        service<UlearnSettings>().onChanged(parent) {
            if (selectedVersion != null) showCards(selectedVersion, resetScroll = false)
        }

        codeViewer.onReviewsLoaded = { response ->
            ++requestId
            handle(response)
        }
    }

    private fun reload() {
        val id = ++requestId
        if (component.isShowingMessage) component.showMessage("Загрузка…")

        UlearnPracticeService.getInstance(project).loadReviews { response ->
            if (id != requestId) return@loadReviews
            handle(response)
        }
    }

    private fun handle(response: ReviewsResponse) {
        if (response.isSuccess) codeViewer.solutionFilePath = response.solutionFilePath
        when {
            !response.isSuccess -> {
                setVersions(emptyList())
                component.showMessage(response.message)
            }

            response.message.isNotEmpty() -> {
                setVersions(emptyList())
                component.showMessage(response.message)
            }

            response.submissions.isEmpty() -> {
                setVersions(emptyList())
                component.showMessage("Вы ещё не отправляли решение этой практики")
            }

            else -> {
                setVersions(response.submissions.toList())
                component.showContent()
            }
        }
    }

    private fun setVersions(newVersions: List<SubmissionVersion>) {
        val previousId = selectedVersion?.id
        versions = newVersions

        fillingCombo = true
        try {
            versionCombo.removeAllItems()
            newVersions.forEach { versionCombo.addItem(it.title) }

            val index = newVersions.indexOfFirst { it.id == previousId }.takeIf { it >= 0 }
                ?: newVersions.indexOfFirst { it.reviews.isNotEmpty() }.takeIf { it >= 0 }
                ?: 0
            if (newVersions.isNotEmpty()) versionCombo.selectedIndex = index
        } finally {
            fillingCombo = false
        }

        versionPanel.isVisible = newVersions.isNotEmpty()
        val sameVersion = previousId != null && selectedVersion?.id == previousId
        showCards(selectedVersion, resetScroll = !sameVersion)
        selectedVersion?.let { codeViewer.refresh(it) }
    }

    private fun onVersionSelected() {
        val version = selectedVersion ?: return
        showCards(version)
        if (codeViewer.isOpen) codeViewer.show(version)
    }

    private fun showCards(version: SubmissionVersion?, resetScroll: Boolean = true) {
        val position = scrollPane.verticalScrollBar.value
        cardsList.removeAll()
        val showCode = service<UlearnSettings>().state.showReviewCode
        if (version != null) {
            if (version.reviews.isEmpty()) {
                cardsList.add(JBLabel("К этой версии замечаний нет").apply {
                    foreground = UIUtil.getContextHelpForeground()
                })
            }
            for (review in version.reviews) {
                cardsList.add(
                    ReviewCard(
                        review,
                        onShowInCode = { codeViewer.show(version, review) },
                        showCode = showCode,
                        onReply = { text, onDone -> codeViewer.reply(review.id, text, onDone) },
                        copyable = true,
                    )
                )
            }
            if (version.reviews.isNotEmpty()) {
                val reviews = version.reviews.toList()
                cardsList.add(JPanel(FlowLayout(FlowLayout.LEFT, 0, 0)).apply {
                    isOpaque = false
                    add(copyButton("Копировать замечания") { ReviewCopyText.ofAll(reviews) })
                })
            }
        }
        cardsList.revalidate()
        cardsList.repaint()
        keepScroll(scrollPane, if (resetScroll) 0 else position)
    }

    private companion object {
        const val SIDE_PADDING = 16
        const val MAX_WIDTH = 640
    }
}
