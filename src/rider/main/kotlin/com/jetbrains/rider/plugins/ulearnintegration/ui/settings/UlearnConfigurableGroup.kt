package com.jetbrains.rider.plugins.ulearnintegration.ui.settings

import com.intellij.ide.DataManager
import com.intellij.openapi.components.service
import com.intellij.openapi.fileChooser.FileChooserDescriptorFactory
import com.intellij.openapi.options.Configurable
import com.intellij.openapi.options.ex.Settings
import com.intellij.openapi.ui.TextFieldWithBrowseButton
import com.intellij.ui.dsl.builder.AlignX
import com.intellij.ui.dsl.builder.MAX_LINE_LENGTH_WORD_WRAP
import com.intellij.ui.dsl.builder.panel
import com.jetbrains.rider.plugins.ulearnintegration.UlearnBundle
import com.jetbrains.rider.plugins.ulearnintegration.application.UlearnSettings
import java.awt.Component
import java.nio.file.Path
import javax.swing.JComponent

class UlearnConfigurableGroup : Configurable {

    private val settings = service<UlearnSettings>()

    private val cloneDirField = TextFieldWithBrowseButton().apply {
        @Suppress("DialogTitleCapitalization") addBrowseFolderListener(
            null, FileChooserDescriptorFactory.createSingleFolderDescriptor().withTitle("Папка для проектов")
        )
    }

    override fun getDisplayName(): String = "Ulearn"

    override fun createComponent(): JComponent = panel {
        row { text(DESCRIPTION, MAX_LINE_LENGTH_WORD_WRAP) }
        group("Скачивание проектов") {
            row("Папка для проектов:") {
                cell(cloneDirField)
                    .align(AlignX.FILL)
                    .comment("Сюда по умолчанию скачиваются проекты из диалога Get from Version Control.")
            }
        }
        // Ссылки на вложенные страницы, как на странице Editor у самой IDE.
        indent {
            for ((id, title) in subPages()) {
                row { link(title) { openPage(id, it.source as Component) } }
            }
        }
    }

    /** Id и названия из plugin.xml, в том же порядке, что и в дереве настроек. */
    private fun subPages() = listOf(
        "ulearn.account" to "Аккаунт",
        "ulearn.settings" to "Курсы",
        "ulearn.review" to "Ревью",
        "ulearn.telemetry" to UlearnBundle.message("configurable.telemetry"),
    )

    private fun openPage(id: String, source: Component) {
        val dialog = Settings.KEY.getData(DataManager.getInstance().getDataContext(source)) ?: return
        dialog.find(id)?.let { dialog.select(it) }
    }

    override fun isModified(): Boolean = enteredPath() != settings.cloneDirPath

    override fun apply() {
        settings.cloneDirPath = enteredPath()
        cloneDirField.text = settings.cloneDirPath.toString()
        settings.notifyChanged()
    }

    override fun reset() {
        cloneDirField.text = settings.cloneDirPath.toString()
    }

    private fun enteredPath(): Path =
        cloneDirField.text.trim().takeIf { it.isNotEmpty() }
            ?.let { runCatching { Path.of(it) }.getOrNull() }
            ?: UlearnSettings.DEFAULT_CLONE_DIR

    private companion object {
        const val DESCRIPTION =
            "Плагин связывает Rider с учебной платформой ulearn.me: скачивает проекты практик, " +
                "показывает текст задания и подсказки, отправляет решение на проверку " +
                "и показывает ревью преподавателя.<br><br>" +
                "На вложенных страницах можно войти в аккаунт, выбрать курсы для списка практик, " +
                "настроить показ ревью и отправку статистики использования."
    }
}
