package com.jetbrains.rider.plugins.ulearnintegration.ui.course

import com.intellij.icons.AllIcons
import com.intellij.ide.HelpTooltip
import com.intellij.openapi.Disposable
import com.intellij.openapi.components.service
import com.intellij.openapi.project.Project
import com.intellij.openapi.util.text.HtmlChunk
import com.intellij.openapi.vcs.CheckoutProvider
import com.intellij.openapi.vcs.VcsKey
import com.intellij.ui.JBColor
import com.intellij.ui.components.JBLabel
import com.intellij.util.ui.JBFont
import com.intellij.util.ui.JBUI
import com.intellij.util.ui.cloneDialog.VcsCloneDialog
import com.jetbrains.rider.plugins.ulearnintegration.application.UlearnCatalogService
import com.jetbrains.rider.plugins.ulearnintegration.application.UlearnEvents
import com.jetbrains.rider.plugins.ulearnintegration.application.UlearnSettings
import com.jetbrains.rider.plugins.ulearnintegration.domain.Exercise
import com.jetbrains.rider.plugins.ulearnintegration.domain.ProjectBinding
import com.jetbrains.rider.plugins.ulearnintegration.infrastructure.UlearnProjectFile
import com.jetbrains.rider.plugins.ulearnintegration.ui.UlearnTab
import com.jetbrains.rider.plugins.ulearnintegration.ui.clone.UlearnCloneComponent
import com.jetbrains.rider.plugins.ulearnintegration.ui.clone.UlearnCloneDialogExtension
import java.awt.BorderLayout
import java.awt.GridLayout
import java.awt.event.HierarchyEvent
import java.io.File
import java.nio.file.Path
import javax.swing.JButton
import javax.swing.JComponent
import javax.swing.JPanel
import javax.swing.SwingConstants

class CoursesTab(private val project: Project, private val parent: Disposable) : UlearnTab {
    override val title = "Практики"

    private val catalogService = service<UlearnCatalogService>()
    private val settings = service<UlearnSettings>()
    private val picker = ExercisePicker()

    private var binding: ProjectBinding? = null

    private val hintLabel =
        JBLabel("Ручная привязка проекта", AllIcons.General.Information, SwingConstants.LEFT).apply {
            foreground = JBColor.GRAY
            border = JBUI.Borders.empty(10, 4, 6, 4)
            iconTextGap = JBUI.scale(6)
        }

    private val selectedTitleLabel = JBLabel("").apply { font = JBFont.label().asBold() }
    private val selectedInfoLabel = JBLabel("").apply { foreground = JBColor.GRAY }
    private val selectButton = JButton("Выбрать").apply { isEnabled = false }
    private val cloneButton = JButton("Скачать проект…")

    private val buttonsPanel = JPanel(GridLayout(1, 2, JBUI.scale(8), 0)).apply {
        add(selectButton)
        add(cloneButton)
    }

    private val detailsPanel = JPanel(BorderLayout(0, JBUI.scale(4))).apply {
        border = JBUI.Borders.emptyTop(4)
        add(selectedTitleLabel, BorderLayout.NORTH)
        add(selectedInfoLabel, BorderLayout.CENTER)
        add(buttonsPanel, BorderLayout.SOUTH)
    }

    override fun createComponent(): JComponent {
        HelpTooltip().setDescription(
            HtmlChunk.raw(
                """
                    <span style="font-family: 'Inter'; font-size: 10px;">
                        Выберите практику, которой соответствует открытый сейчас проект.
                        <br>Выбор запишется в файл <b>${UlearnProjectFile.FILE_NAME}</b> в его корне.
                        <br><p style="font-size: 9px;">Чтобы скачать проект задания, нажмите <i>Скачать проект…</i></p>
                    </span>
                    """.trimIndent()
            )
        ).installOn(hintLabel)


        picker.isBound = { e -> binding?.let { it.courseId == e.courseId && it.slideId == e.id } == true }
        picker.onSelectionChanged = { updateSelection(it) }
        selectButton.addActionListener { picker.selectedExercise?.let { bindProject(it) } }
        cloneButton.addActionListener { openCloneDialog() }
        updateSelection(null)

        val basePath = project.basePath
        catalogService.loadAsync({ basePath?.let { UlearnProjectFile.read(Path.of(it)) } }) { result ->
            binding = result.getOrNull()
            picker.preferredCourseId = binding?.courseId
            picker.reload()
        }

        // Список курсов перезагружается, только если в настройках поменялся набор курсов.
        var shownCourseIds = settings.state.enabledCourseIds.toList()
        settings.onChanged(parent) {
            val courseIds = settings.state.enabledCourseIds.toList()
            if (courseIds != shownCourseIds) {
                shownCourseIds = courseIds
                picker.reload()
            }
        }

        val root = JPanel(BorderLayout(0, JBUI.scale(6))).apply {
            border = JBUI.Borders.empty(2, 8)
            add(hintLabel, BorderLayout.NORTH)
            add(picker.component, BorderLayout.CENTER)
            add(detailsPanel, BorderLayout.SOUTH)
        }

        root.addHierarchyListener { e ->
            val showingChanged = (e.changeFlags and HierarchyEvent.SHOWING_CHANGED.toLong()) != 0L
            if (showingChanged && root.isShowing) {
                UlearnEvents.tabShown("courses")
                refreshBinding()
            }
        }

        return root
    }

    private fun refreshBinding() {
        val basePath = project.basePath ?: return
        catalogService.loadAsync({ UlearnProjectFile.read(Path.of(basePath)) }) { result ->
            binding = result.getOrNull()
            picker.repaintTree()
            if (binding == null) {
                picker.setStatus("")
            }
            updateSelection(picker.selectedExercise)
        }
    }

    private fun updateSelection(exercise: Exercise?) {
        if (exercise == null) {
            selectedTitleLabel.text = "Практика не выбрана"
            selectedInfoLabel.text = "Выберите практику в списке"
            selectButton.isEnabled = false
            return
        }

        val isBound = picker.isBound(exercise)
        val unitTitle = picker.selectedUnit?.title ?: ""
        selectedTitleLabel.text = exercise.title
        selectedInfoLabel.text =
            "$unitTitle · ${exercise.maxScore} баллов" + if (isBound) " · привязан к проекту" else ""
        selectButton.isEnabled = true
    }

    private fun openCloneDialog() {
        UlearnCloneComponent.pendingExercise = picker.selectedExercise
        val dialog = VcsCloneDialog.Builder(project).forExtension(UlearnCloneDialogExtension::class.java)
        val ok = dialog.showAndGet()
        UlearnCloneComponent.pendingExercise = null
        if (ok) dialog.doClone(NO_OP_CHECKOUT_LISTENER)
    }

    private fun bindProject(exercise: Exercise) {
        val basePath = project.basePath
        if (basePath == null) {
            picker.setStatus("Не удалось определить папку проекта")
            return
        }

        val wasBound = picker.isBound(exercise)
        selectButton.isEnabled = false
        catalogService.loadAsync({ UlearnProjectFile.write(Path.of(basePath), exercise) }) { result ->
            result.onSuccess {
                binding = ProjectBinding(exercise.courseId, exercise.id)
                picker.repaintTree()
                picker.setStatus("Проект привязан к ${exercise.title}")
                if (!wasBound)
                    UlearnEvents.practiceBound(exercise.courseId, exercise.id)
            }.onFailure {
                picker.setStatus("Не удалось записать ${UlearnProjectFile.FILE_NAME}: ${it.message}")
            }
            updateSelection(picker.selectedExercise)
        }
    }

    private companion object {
        /** Наш компонент сам открывает скачанный проект, поэтому слушатель ничего не делает. */
        val NO_OP_CHECKOUT_LISTENER = object : CheckoutProvider.Listener {
            override fun directoryCheckedOut(directory: File, vcs: VcsKey) {}
            override fun checkoutCompleted() {}
        }
    }
}