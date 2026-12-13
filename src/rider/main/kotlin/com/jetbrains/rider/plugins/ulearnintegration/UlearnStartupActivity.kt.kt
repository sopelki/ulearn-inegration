package com.jetbrains.rider.plugins.ulearnintegration

import com.intellij.notification.Notification
import com.intellij.notification.NotificationGroupManager
import com.intellij.notification.NotificationType
import com.intellij.openapi.actionSystem.AnActionEvent
import com.intellij.openapi.components.service
import com.intellij.openapi.options.ShowSettingsUtil
import com.intellij.openapi.project.DumbAwareAction
import com.intellij.openapi.project.Project
import com.intellij.openapi.startup.ProjectActivity


class UlearnStartupActivity : ProjectActivity {
    override suspend fun execute(project: Project) {
        UlearnAuthService.getInstance(project).trackUserForTelemetry()
        if (service<UlearnTelemetry>().shouldAskConsent()) showConsentNotification(project)
    }
}

private fun showConsentNotification(project: Project) {
    val notification = NotificationGroupManager.getInstance()
        .getNotificationGroup("Ulearn Consent")
        .createNotification(
            "Ulearn: помочь улучшить плагин?",
            "Плагин может отправлять обезличенную статистику: какие функции используются и успешны ли запросы. " +
                    "Код решений, пароли, имя и почта не отправляются. Пока вы не разрешите, ничего не уходит.",
            NotificationType.INFORMATION
        )

    notification.addAction(ConsentAction("Разрешить", TelemetryConsent.GRANTED, notification))
    notification.addAction(ConsentAction("Не разрешать", TelemetryConsent.DENIED, notification))
    notification.addAction(OpenTelemetrySettingsAction(project))
    notification.notify(project)
}

private class ConsentAction(
    text: String,
    private val value: TelemetryConsent,
    private val notification: Notification
) : DumbAwareAction(text) {
    override fun actionPerformed(e: AnActionEvent) {
        service<UlearnTelemetry>().setConsent(value)
        notification.expire()
    }
}

private class OpenTelemetrySettingsAction(private val project: Project) : DumbAwareAction("Подробнее…") {
    override fun actionPerformed(e: AnActionEvent) {
        ShowSettingsUtil.getInstance().showSettingsDialog(project, UlearnTelemetryConfigurable::class.java)
    }
}