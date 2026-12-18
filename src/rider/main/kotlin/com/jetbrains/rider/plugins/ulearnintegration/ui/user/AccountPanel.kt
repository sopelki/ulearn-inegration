package com.jetbrains.rider.plugins.ulearnintegration.ui.user

import com.intellij.openapi.Disposable
import com.intellij.openapi.project.Project
import com.jetbrains.rider.plugins.ulearnintegration.application.UlearnAuthService
import java.awt.BorderLayout
import java.awt.CardLayout
import javax.swing.JComponent
import javax.swing.JPanel

class AccountPanel(project: Project, parent: Disposable) {

    val component: JComponent

    init {
        val loginPanel = LoginPanel(project)
        val profilePanel = ProfilePanel(project)

        val cards = CardLayout()
        val cardsPanel = JPanel(cards).apply {
            add(loginPanel.component, "login")
            add(profilePanel.component, "profile")
        }

        UlearnAuthService.getInstance(project).onUserChanged(parent) { user ->
            if (user == null) {
                loginPanel.reset()
                cards.show(cardsPanel, "login")
            } else {
                profilePanel.show(user)
                cards.show(cardsPanel, "profile")
            }
        }

        component = JPanel(BorderLayout()).apply { add(cardsPanel, BorderLayout.NORTH) }
    }
}