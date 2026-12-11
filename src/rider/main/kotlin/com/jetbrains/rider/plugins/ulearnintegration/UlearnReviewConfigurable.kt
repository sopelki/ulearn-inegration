package com.jetbrains.rider.plugins.ulearnintegration

import com.intellij.openapi.components.service
import com.intellij.openapi.options.Configurable
import com.intellij.openapi.ui.ComboBox
import com.intellij.ui.components.JBCheckBox
import com.intellij.util.ui.FormBuilder
import com.intellij.util.ui.JBUI
import com.jetbrains.rider.plugins.ulearnintegration.UlearnSettings.ReviewPosition
import java.awt.BorderLayout
import javax.swing.JComponent
import javax.swing.JPanel

/** Страница настроек «Ulearn → Ревью». */
class UlearnReviewConfigurable : Configurable {

    // service<T>(): получить сервис уровня приложения (как внедрение зависимости в C#)
    private val settings = service<UlearnSettings>()

    private val showCodeCheckBox = JBCheckBox("Показывать фрагмент кода в карточках замечаний")
    private val sideBySideCheckBox = JBCheckBox("Открывать ревью рядом с файлом решения")

    // ReviewPosition.entries - все значения enum по порядку (как Enum.GetValues в C#)
    private val positionCombo = ComboBox(ReviewPosition.entries.toTypedArray())

    init {
        // Место имеет смысл, только когда показываем рядом: иначе список неактивен
        sideBySideCheckBox.addActionListener { positionCombo.isEnabled = sideBySideCheckBox.isSelected }
    }

    override fun getDisplayName() = "Ревью"

    override fun createComponent(): JComponent {
        val form = FormBuilder.createFormBuilder()
            .addComponent(showCodeCheckBox)
            .addComponent(sideBySideCheckBox)
            .addLabeledComponent("Где открывать ревью:", positionCombo)
            .panel
        // NORTH: форма прижата к верху страницы, а не растянута по всей высоте
        return JPanel(BorderLayout()).apply {
            border = JBUI.Borders.empty(4, 0)
            add(form, BorderLayout.NORTH)
        }
    }

    // Платформа вызывает reset() при открытии страницы и по кнопке Reset: показываем сохранённые значения
    override fun reset() {
        showCodeCheckBox.isSelected = settings.state.showReviewCode
        sideBySideCheckBox.isSelected = settings.state.reviewSideBySide
        positionCombo.selectedItem = settings.state.reviewPosition
        positionCombo.isEnabled = sideBySideCheckBox.isSelected
    }

    override fun isModified() =
        showCodeCheckBox.isSelected != settings.state.showReviewCode ||
            sideBySideCheckBox.isSelected != settings.state.reviewSideBySide ||
            selectedPosition() != settings.state.reviewPosition

    override fun apply() {
        settings.state.showReviewCode = showCodeCheckBox.isSelected
        settings.state.reviewSideBySide = sideBySideCheckBox.isSelected
        settings.state.reviewPosition = selectedPosition()
    }

    // selectedItem у ComboBox имеет тип Any?, поэтому приводим; as? вернёт null, если там не ReviewPosition
    private fun selectedPosition() = positionCombo.selectedItem as? ReviewPosition ?: ReviewPosition.RIGHT
}
