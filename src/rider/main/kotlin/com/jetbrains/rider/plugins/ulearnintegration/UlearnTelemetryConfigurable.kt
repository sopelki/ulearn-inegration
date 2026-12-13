package com.jetbrains.rider.plugins.ulearnintegration

import com.intellij.openapi.components.service
import com.intellij.openapi.options.Configurable
import com.intellij.ui.components.JBCheckBox
import com.intellij.ui.components.JBLabel
import com.intellij.ui.dsl.builder.AlignX
import com.intellij.ui.dsl.builder.panel
import javax.swing.JComponent

class UlearnTelemetryConfigurable : Configurable {

    private val settings = service<UlearnSettings>()
    private val checkBox = JBCheckBox("Отправлять обезличенную статистику использования")

    override fun getDisplayName() = "Статистика"

    override fun createComponent(): JComponent {
        reset()
        val description = JBLabel(DESCRIPTION).apply { isAllowAutoWrapping = true }
        return panel {
            row { cell(checkBox) }
            row { cell(description).align(AlignX.FILL) }
        }
    }

    override fun isModified() = checkBox.isSelected != (settings.consent == TelemetryConsent.GRANTED)

    override fun apply() {
        val value = if (checkBox.isSelected) TelemetryConsent.GRANTED else TelemetryConsent.DENIED
        service<UlearnTelemetry>().setConsent(value)
    }

    override fun reset() {
        checkBox.isSelected = settings.consent == TelemetryConsent.GRANTED
    }

    private companion object {
        val DESCRIPTION = """
            <html>
            <b>Что отправляется:</b> названия действий (открыл вкладку, скачал проект, привязал практику),
            идентификаторы курса и практики, успешность и время операций, версия плагина и IDE,
            тип ОС и случайный идентификатор установки.<br><br>
            <b>Что не отправляется:</b> код решений, пароли и токены, логин, имя, почта, пути к файлам,
            тексты ошибок.<br><br>
            Без вашего согласия ничего не отправляется. Согласие можно отозвать в любой момент.
            </html>
        """.trimIndent()
    }
}