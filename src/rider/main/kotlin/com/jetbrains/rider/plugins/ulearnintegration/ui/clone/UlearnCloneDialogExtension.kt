package com.jetbrains.rider.plugins.ulearnintegration.ui.clone

import com.intellij.openapi.application.ModalityState
import com.intellij.openapi.project.Project
import com.intellij.openapi.util.IconLoader
import com.intellij.openapi.vcs.ui.cloneDialog.VcsCloneDialogExtension
import com.intellij.openapi.vcs.ui.cloneDialog.VcsCloneDialogExtensionComponent
import javax.swing.Icon

class UlearnCloneDialogExtension : VcsCloneDialogExtension {

    override fun getName(): String = "Ulearn"

    override fun getIcon(): Icon = IconLoader.getIcon("/icons/ulearn_real.svg", UlearnCloneDialogExtension::class.java)

    override fun getTooltip(): String? = null

    override fun createMainComponent(
        project: Project, modalityState: ModalityState
    ): VcsCloneDialogExtensionComponent = UlearnCloneComponent()
}
