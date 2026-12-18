package com.jetbrains.rider.plugins.ulearnintegration.ui.settings

import com.intellij.openapi.options.Configurable
import javax.swing.JComponent

class UlearnConfigurableGroup : Configurable {
    override fun getDisplayName(): String = "Ulearn"
    override fun createComponent(): JComponent? = null
    override fun isModified(): Boolean = false
    override fun apply() {}
    override fun reset() {}
}