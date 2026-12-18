package com.jetbrains.rider.plugins.ulearnintegration.ui.settings

import com.intellij.openapi.components.service
import com.intellij.openapi.options.BoundConfigurable
import com.intellij.openapi.options.SearchableConfigurable
import com.intellij.ui.dsl.builder.MAX_LINE_LENGTH_WORD_WRAP
import com.intellij.ui.dsl.builder.bindSelected
import com.intellij.ui.dsl.builder.panel
import com.jetbrains.rider.plugins.ulearnintegration.UlearnBundle
import com.jetbrains.rider.plugins.ulearnintegration.application.TelemetryConsent
import com.jetbrains.rider.plugins.ulearnintegration.application.UlearnSettings
import com.jetbrains.rider.plugins.ulearnintegration.application.UlearnTelemetry

class UlearnTelemetryConfigurable :
    BoundConfigurable(UlearnBundle.message("configurable.telemetry")), SearchableConfigurable {

    private val settings = service<UlearnSettings>()
    private val telemetry = service<UlearnTelemetry>()

    override fun getId() = "ulearn.telemetry"

    override fun createPanel() = panel {
        group(UlearnBundle.message("telemetry.group.main")) {
            row {
                checkBox(UlearnBundle.message("telemetry.checkbox"))
                    .bindSelected(
                        { settings.consent == TelemetryConsent.GRANTED },
                        { granted ->
                            if (granted != (settings.consent == TelemetryConsent.GRANTED)) {
                                telemetry.setConsent(
                                    if (granted) TelemetryConsent.GRANTED else TelemetryConsent.DENIED
                                )
                            }
                        }
                    )
                    .comment(UlearnBundle.message("telemetry.checkbox.comment"))
            }
            if (settings.consent == TelemetryConsent.UNKNOWN) {
                row { comment(UlearnBundle.message("telemetry.undecided")) }
            }
        }
        group(UlearnBundle.message("telemetry.group.sent")) {
            row { text(UlearnBundle.message("telemetry.sent"), MAX_LINE_LENGTH_WORD_WRAP) }
        }
        group(UlearnBundle.message("telemetry.group.not.sent")) {
            row { text(UlearnBundle.message("telemetry.not.sent"), MAX_LINE_LENGTH_WORD_WRAP) }
        }
    }
}