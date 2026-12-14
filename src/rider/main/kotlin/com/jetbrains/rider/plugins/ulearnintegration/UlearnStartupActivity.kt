package com.jetbrains.rider.plugins.ulearnintegration

import com.intellij.openapi.project.Project
import com.intellij.openapi.startup.ProjectActivity

class UlearnStartupActivity : ProjectActivity {
    override suspend fun execute(project: Project) {
        UlearnAuthService.getInstance(project).trackUserForTelemetry()
        UlearnConsentPrompt.askIfNeeded(project)
    }
}