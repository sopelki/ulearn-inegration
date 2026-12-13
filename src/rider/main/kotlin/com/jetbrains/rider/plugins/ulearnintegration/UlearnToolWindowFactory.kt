package com.jetbrains.rider.plugins.ulearnintegration

import com.intellij.openapi.project.Project
import com.intellij.openapi.wm.ToolWindow
import com.intellij.openapi.wm.ToolWindowFactory
import com.intellij.openapi.wm.ex.ToolWindowEx
import com.intellij.openapi.wm.impl.content.ToolWindowContentUi
import com.intellij.ui.content.ContentFactory
import com.jetbrains.rider.plugins.ulearnintegration.ui.*

class UlearnToolWindowFactory : ToolWindowFactory {
    override fun createToolWindowContent(project: Project, toolWindow: ToolWindow) {
        toolWindow.setTitleActions(listOf(UlearnOpenSettingsAction()))
        toolWindow.component.putClientProperty(ToolWindowContentUi.HIDE_ID_LABEL, "true")
        (toolWindow as? ToolWindowEx)?.stretchWidth(100)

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