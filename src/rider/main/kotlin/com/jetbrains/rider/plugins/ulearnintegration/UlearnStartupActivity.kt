package com.jetbrains.rider.plugins.ulearnintegration

import com.intellij.openapi.project.Project
import com.intellij.openapi.startup.ProjectActivity
import com.jetbrains.rider.plugins.ulearnintegration.services.UlearnAuthService
import com.jetbrains.rider.plugins.ulearnintegration.telemetry.UlearnConsentPrompt

class UlearnStartupActivity : ProjectActivity {
    override suspend fun execute(project: Project) {
        UlearnAuthService.getInstance(project).trackUserForTelemetry()
        UlearnConsentPrompt.askIfNeeded(project)
    }
}