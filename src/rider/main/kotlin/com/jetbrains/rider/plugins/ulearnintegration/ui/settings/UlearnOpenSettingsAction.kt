package com.jetbrains.rider.plugins.ulearnintegration.ui.settings

import com.intellij.icons.AllIcons
import com.intellij.openapi.actionSystem.ActionUpdateThread
import com.intellij.openapi.actionSystem.AnActionEvent
import com.intellij.openapi.options.ShowSettingsUtil
import com.intellij.openapi.project.DumbAwareAction

class UlearnOpenSettingsAction : DumbAwareAction("Настройки Ulearn", null, AllIcons.General.Settings) {

    override fun actionPerformed(e: AnActionEvent) {
        val project = e.project ?: return
        ShowSettingsUtil.getInstance().showSettingsDialog(project, UlearnConfigurableGroup::class.java)
    }

    override fun getActionUpdateThread() = ActionUpdateThread.BGT
}