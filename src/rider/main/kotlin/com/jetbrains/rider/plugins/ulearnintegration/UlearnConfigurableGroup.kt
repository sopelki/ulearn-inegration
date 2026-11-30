package com.jetbrains.rider.plugins.ulearnintegration

import com.intellij.openapi.options.Configurable
import javax.swing.JComponent

/** Узел «Ulearn» в дереве настроек: только группирует дочерние страницы, своей формы не имеет. */
class UlearnConfigurableGroup : Configurable {
    override fun getDisplayName(): String = "Ulearn"
    override fun createComponent(): JComponent? = null
    override fun isModified(): Boolean = false
    override fun apply() {}
    override fun reset() {}
}