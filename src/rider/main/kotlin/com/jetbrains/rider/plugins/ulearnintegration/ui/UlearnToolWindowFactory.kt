package com.jetbrains.rider.plugins.ulearnintegration.ui

import com.intellij.openapi.project.Project
import com.intellij.openapi.wm.ToolWindow
import com.intellij.openapi.wm.ToolWindowFactory
import com.intellij.openapi.wm.impl.content.ToolWindowContentUi
import com.intellij.ui.content.ContentFactory
import com.jetbrains.rider.plugins.ulearnintegration.ui.*
import com.jetbrains.rider.plugins.ulearnintegration.ui.comments.CommentsTab
import com.jetbrains.rider.plugins.ulearnintegration.ui.course.CoursesTab
import com.jetbrains.rider.plugins.ulearnintegration.ui.practice.PracticeTab
import com.jetbrains.rider.plugins.ulearnintegration.ui.review.ReviewTab
import com.jetbrains.rider.plugins.ulearnintegration.ui.settings.UlearnOpenSettingsAction
import com.jetbrains.rider.plugins.ulearnintegration.ui.submit.SubmitTab

class UlearnToolWindowFactory : ToolWindowFactory {
    override fun createToolWindowContent(project: Project, toolWindow: ToolWindow) {
        toolWindow.setTitleActions(listOf(UlearnOpenSettingsAction()))
        toolWindow.component.putClientProperty(ToolWindowContentUi.HIDE_ID_LABEL, "true")
//        (toolWindow as? ToolWindowEx)?.stretchWidth(350)

        val tabs: List<UlearnTab> = listOf(
            PracticeTab(project),
            SubmitTab(project),
            CommentsTab(project),
            ReviewTab(project, toolWindow.disposable),
            CoursesTab(project, toolWindow.disposable)
        )
        val contentFactory = ContentFactory.getInstance()
        for (tab in tabs) {
            val content = contentFactory.createContent(tab.createComponent(), tab.title, false)
            toolWindow.contentManager.addContent(content)
        }
    }
}