package com.jetbrains.rider.plugins.ulearnintegration.ui

import com.intellij.openapi.components.service
import com.intellij.openapi.project.Project
import com.intellij.openapi.ui.ComboBox
import com.intellij.ui.components.JBLabel
import com.intellij.ui.components.JBScrollPane
import com.intellij.util.ui.JBUI
import com.intellij.util.ui.UIUtil
import com.jetbrains.rd.ide.model.ReviewsResponse
import com.jetbrains.rd.ide.model.SubmissionVersion
import com.jetbrains.rider.plugins.ulearnintegration.UlearnEvents
import com.jetbrains.rider.plugins.ulearnintegration.UlearnPracticeService
import com.jetbrains.rider.plugins.ulearnintegration.UlearnSettings
import java.awt.BorderLayout
import java.awt.event.HierarchyEvent
import javax.swing.JButton
import javax.swing.JComponent
import javax.swing.JPanel

/**
 * Вкладка с ревью посылок по практике из файла .ulearn. Только чтение.
 * Сверху выбор версии (посылки), как на сайте; ниже карточки замечаний к выбранной версии.
 * Код версии с подсвеченными замечаниями открывается в редакторе (ReviewCodeViewer).
 */
class ReviewTab(private val project: Project) : UlearnTab {

    override val title: String = "Ревью"

    override fun createComponent(): JComponent = component

    // Один на проект (сервис): за вкладкой с кодом следит он, а не вкладка «Ревью»
    private val codeViewer = ReviewCodeViewer.getInstance(project)

    // Посылки из последнего ответа, от новых к старым. Индекс в списке = индекс в выпадающем списке
    private var versions: List<SubmissionVersion> = emptyList()

    // Пока заполняем выпадающий список сами, его событие выбора игнорируем
    private var fillingCombo = false

    // «Загрузка…», ошибка или «Посылок пока нет». Скрыта, когда всё хорошо
    private val statusLabel = JBLabel()

    private val versionCombo = ComboBox<String>().apply {
        // Лямбда вместо ActionListener: Kotlin сам превращает её в Java-интерфейс с одним методом (SAM)
        addActionListener { if (!fillingCombo) onVersionSelected() }
    }

    private val openCodeButton = JButton("Открыть код версии").apply {
        addActionListener { selectedVersion?.let { codeViewer.show(it) } }
    }

    // Подпись, выпадающий список на всю ширину, под ним кнопка (кнопка не растягивается: прижата влево)
    private val versionPanel = verticalStack(gap = 4).apply {
        add(JBLabel("Версия:"))
        add(versionCombo)
        add(JPanel(BorderLayout()).apply {
            isOpaque = false
            add(openCodeButton, BorderLayout.WEST)
        })
    }

    // Карточки замечаний
    private val cardsList = verticalStack(gap = 10).apply {
        border = JBUI.Borders.empty(4, SIDE_PADDING, 12, SIDE_PADDING)
    }

    private val scrollPane = JBScrollPane(WidthLimitedPanel(cardsList, JBUI.scale(MAX_WIDTH))).apply {
        border = JBUI.Borders.empty()
    }

    private val component: JComponent = JPanel(BorderLayout()).apply {
        val top = verticalStack(gap = 6).apply {
            border = JBUI.Borders.empty(8, SIDE_PADDING, 8, SIDE_PADDING)
            add(statusLabel)
            add(versionPanel)
        }
        add(top, BorderLayout.NORTH)
        add(scrollPane, BorderLayout.CENTER)
    }

    // Номер последнего запроса: ответы на устаревшие запросы игнорируем (как в PracticeTab)
    private var requestId = 0

    // getter без поля: вычисляется при каждом обращении (как свойство только с get в C#)
    private val selectedVersion: SubmissionVersion?
        get() = versions.getOrNull(versionCombo.selectedIndex)

    init {
        // Как в остальных вкладках: перезагружаем при каждом показе вкладки
        component.addHierarchyListener { e ->
            val showingChanged = (e.changeFlags and HierarchyEvent.SHOWING_CHANGED.toLong()) != 0L
            if (showingChanged && component.isShowing) {
                UlearnEvents.tabShown("review")
                reload()
            }
        }
        setVersions(emptyList())

        // После ответа на замечание (здесь или во всплывающем окне) просмотрщик загружает ревью заново
        // и отдаёт их сюда. ++requestId: ответ уже идущей обычной загрузки станет устаревшим и не перетрёт свежий
        codeViewer.onReviewsLoaded = { response ->
            ++requestId
            handle(response)
        }
    }

    private fun reload() {
        val id = ++requestId
        showStatus("Загрузка…")

        UlearnPracticeService.getInstance(project).loadReviews { response ->
            if (id != requestId) return@loadReviews
            handle(response)
        }
    }

    private fun handle(response: ReviewsResponse) {
        // Файл решения, рядом с которым открывать код посылки (null - не нашли, тогда открываем как раньше)
        if (response.isSuccess) codeViewer.solutionFilePath = response.solutionFilePath
        when {
            !response.isSuccess -> {
                setVersions(emptyList())
                showStatus("Не удалось загрузить ревью: ${response.message}")
            }
            // Непустое сообщение при успехе: в solution нет .ulearn
            response.message.isNotEmpty() -> {
                setVersions(emptyList())
                showStatus(response.message)
            }
            response.submissions.isEmpty() -> {
                setVersions(emptyList())
                showStatus("Вы ещё не отправляли решение этой практики")
            }
            else -> {
                setVersions(response.submissions.toList())
                showStatus("")
            }
        }
    }

    private fun showStatus(text: String) {
        statusLabel.text = text
        statusLabel.isVisible = text.isNotEmpty()
    }

    /** Заполняет список версий, по возможности сохраняя выбор пользователя. */
    private fun setVersions(newVersions: List<SubmissionVersion>) {
        val previousId = selectedVersion?.id
        versions = newVersions

        fillingCombo = true
        try {
            versionCombo.removeAllItems()
            newVersions.forEach { versionCombo.addItem(it.title) }

            // Та же версия, что была выбрана; иначе самая новая с замечаниями; иначе самая новая
            val index = newVersions.indexOfFirst { it.id == previousId }.takeIf { it >= 0 }
                ?: newVersions.indexOfFirst { it.reviews.isNotEmpty() }.takeIf { it >= 0 }
                ?: 0
            if (newVersions.isNotEmpty()) versionCombo.selectedIndex = index
        } finally {
            fillingCombo = false
        }

        versionPanel.isVisible = newVersions.isNotEmpty()
        // Та же версия, что и была (например, после ответа): прокрутку не сбрасываем
        val sameVersion = previousId != null && selectedVersion?.id == previousId
        showCards(selectedVersion, resetScroll = !sameVersion)
        // Открытая вкладка с кодом этой версии подхватит новые ответы в окнах замечаний
        selectedVersion?.let { codeViewer.refresh(it) }
    }

    private fun onVersionSelected() {
        val version = selectedVersion ?: return
        showCards(version)
        // Вкладка с кодом одна: если она открыта, показываем в ней выбранную версию
        if (codeViewer.isOpen) codeViewer.show(version)
    }

    private fun showCards(version: SubmissionVersion?, resetScroll: Boolean = true) {
        val position = scrollPane.verticalScrollBar.value
        cardsList.removeAll()
        // Настройку читаем при каждой перерисовке: изменение подхватится при следующем показе вкладки
        val showCode = service<UlearnSettings>().state.showReviewCode
        if (version != null) {
            if (version.reviews.isEmpty()) {
                cardsList.add(JBLabel("К этой версии замечаний нет").apply {
                    foreground = UIUtil.getContextHelpForeground()
                })
            }
            for (review in version.reviews) {
                cardsList.add(ReviewCard(
                    review,
                    onShowInCode = { codeViewer.show(version, review) },
                    showCode = showCode,
                    onReply = { text, onDone -> codeViewer.reply(review.id, text, onDone) },
                ))
            }
        }
        cardsList.revalidate()
        cardsList.repaint()
        // Через очередь событий: тексты в новых карточках сами просят прокрутить к себе (см. keepScroll)
        keepScroll(scrollPane, if (resetScroll) 0 else position)
    }

    private companion object {
        const val SIDE_PADDING = 16
        const val MAX_WIDTH = 720
    }
}
