package com.jetbrains.rider.plugins.ulearnintegration

import com.intellij.openapi.project.Project
import com.intellij.openapi.startup.ProjectActivity
import com.intellij.openapi.wm.ToolWindow
import com.intellij.openapi.wm.ToolWindowFactory
import com.intellij.ui.content.ContentFactory
import com.jetbrains.rider.plugins.ulearnintegration.ui.CommentsTab
import com.jetbrains.rider.plugins.ulearnintegration.ui.CoursesTab
import com.jetbrains.rider.plugins.ulearnintegration.ui.PracticeTab
import com.jetbrains.rider.plugins.ulearnintegration.ui.ReviewTab
import com.jetbrains.rider.plugins.ulearnintegration.ui.SubmitTab
import com.jetbrains.rider.plugins.ulearnintegration.ui.UlearnTab

class UlearnToolWindowFactory : ToolWindowFactory {
    override fun createToolWindowContent(project: Project, toolWindow: ToolWindow) {
        toolWindow.setTitleActions(listOf(UlearnOpenSettingsAction()))

        val tabs: List<UlearnTab> = listOf(
            PracticeTab(project),
            SubmitTab(project),
            CommentsTab(project),
            ReviewTab(project),
            CoursesTab(project)
        )
        val contentFactory = ContentFactory.getInstance()
        for (tab in tabs) {
            val content = contentFactory.createContent(tab.createComponent(), tab.title, false)
            toolWindow.contentManager.addContent(content)
        }
    }
}