package com.jetbrains.rider.plugins.ulearnintegration

import com.intellij.openapi.Disposable
import com.intellij.openapi.options.Configurable
import com.intellij.openapi.project.Project
import com.intellij.openapi.util.Disposer
import com.jetbrains.rider.plugins.ulearnintegration.ui.AccountPanel
import javax.swing.JComponent

class UlearnAccountConfigurable(private val project: Project) : Configurable {

    // Живёт, пока открыта страница: к нему привязана подписка на смену пользователя
    private var disposable: Disposable? = null

    override fun getDisplayName() = "Аккаунт"

    override fun createComponent(): JComponent {
        val d = Disposer.newDisposable("UlearnAccountConfigurable")
        disposable = d
        return AccountPanel(project, d).component
    }

    // Вход и выход происходят сразу по кнопкам, Apply не нужен
    override fun isModified() = false
    override fun apply() {}

    override fun disposeUIResources() {
        disposable?.let { Disposer.dispose(it) }
        disposable = null
    }
}