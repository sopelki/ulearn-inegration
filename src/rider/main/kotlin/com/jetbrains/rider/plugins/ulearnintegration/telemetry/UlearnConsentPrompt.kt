package com.jetbrains.rider.plugins.ulearnintegration.telemetry

import com.intellij.notification.Notification
import com.intellij.notification.NotificationGroupManager
import com.intellij.notification.NotificationType
import com.intellij.openapi.actionSystem.AnActionEvent
import com.intellij.openapi.components.service
import com.intellij.openapi.options.ShowSettingsUtil
import com.intellij.openapi.project.DumbAwareAction
import com.intellij.openapi.project.Project
import com.jetbrains.rider.plugins.ulearnintegration.UlearnBundle
import com.jetbrains.rider.plugins.ulearnintegration.settings.TelemetryConsent
import com.jetbrains.rider.plugins.ulearnintegration.settings.UlearnSettings
import com.jetbrains.rider.plugins.ulearnintegration.settings.UlearnTelemetryConfigurable

object UlearnConsentPrompt {
    private val shown = mutableListOf<Notification>()

    @Synchronized
    fun askIfNeeded(project: Project) {
        if (service<UlearnSettings>().consent != TelemetryConsent.UNKNOWN) return

        shown.removeAll { it.isExpired }
        
        val notification = NotificationGroupManager.getInstance()
            .getNotificationGroup("Ulearn Consent")
            .createNotification(
                UlearnBundle.message("consent.title"),
                UlearnBundle.message("consent.content"),
                NotificationType.INFORMATION
            )

        notification.addAction(ConsentAction(UlearnBundle.message("consent.allow"), TelemetryConsent.GRANTED))
        notification.addAction(ConsentAction(UlearnBundle.message("consent.deny"), TelemetryConsent.DENIED))
        notification.addAction(OpenTelemetrySettingsAction(project))

        shown += notification
        notification.notify(project.takeIf { !it.isDefault })
    }
    
    @Synchronized
    fun closeAll() {
        shown.forEach { it.expire() }
        shown.clear()
    }
}

private class ConsentAction(
    text: String,
    private val value: TelemetryConsent
) : DumbAwareAction(text) {
    override fun actionPerformed(e: AnActionEvent) {
        service<UlearnTelemetry>().setConsent(value)
        UlearnConsentPrompt.closeAll()
    }
}

private class OpenTelemetrySettingsAction(private val project: Project) :
    DumbAwareAction(UlearnBundle.message("consent.details")) {
    override fun actionPerformed(e: AnActionEvent) {
        ShowSettingsUtil.getInstance().showSettingsDialog(project, UlearnTelemetryConfigurable::class.java)
    }
}