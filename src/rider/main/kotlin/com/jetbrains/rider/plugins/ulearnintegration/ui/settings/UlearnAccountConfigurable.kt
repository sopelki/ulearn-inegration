package com.jetbrains.rider.plugins.ulearnintegration.ui.settings

import com.intellij.openapi.Disposable
import com.intellij.openapi.options.Configurable
import com.intellij.openapi.project.Project
import com.intellij.openapi.util.Disposer
import com.jetbrains.rider.plugins.ulearnintegration.ui.user.AccountPanel
import javax.swing.JComponent
import javax.swing.JPanel

class UlearnAccountConfigurable(private val project: Project) : Configurable {

    private var disposable: Disposable? = null

    override fun getDisplayName() = "Аккаунт"

    override fun createComponent(): JComponent {
        if (project.isDefault) {
            return JPanel()
        }
        val panelDisposable = Disposer.newDisposable("UlearnAccountConfigurable")
        disposable = panelDisposable
        return AccountPanel(project, panelDisposable).component
    }

    override fun isModified() = false
    override fun apply() {}

    override fun disposeUIResources() {
        disposable?.let { Disposer.dispose(it) }
        disposable = null
    }
}