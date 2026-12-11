package com.jetbrains.rider.plugins.ulearnintegration

import com.intellij.openapi.components.service
import com.intellij.openapi.options.Configurable
import com.intellij.ui.components.JBCheckBox
import com.intellij.util.ui.JBUI
import java.awt.BorderLayout
import javax.swing.JComponent
import javax.swing.JPanel

/** Страница настроек «Ulearn → Ревью». */
class UlearnReviewConfigurable : Configurable {

    // service<T>(): получить сервис уровня приложения (как внедрение зависимости в C#)
    private val settings = service<UlearnSettings>()

    private val showCodeCheckBox = JBCheckBox("Показывать фрагмент кода в карточках замечаний")

    override fun getDisplayName() = "Ревью"

    override fun createComponent(): JComponent = JPanel(BorderLayout()).apply {
        border = JBUI.Borders.empty(4, 0)
        add(showCodeCheckBox, BorderLayout.NORTH)
    }

    // Платформа вызывает reset() при открытии страницы и по кнопке Reset: показываем сохранённое значение
    override fun reset() {
        showCodeCheckBox.isSelected = settings.state.showReviewCode
    }

    override fun isModified() = showCodeCheckBox.isSelected != settings.state.showReviewCode

    override fun apply() {
        settings.state.showReviewCode = showCodeCheckBox.isSelected
    }
}
