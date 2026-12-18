package com.jetbrains.rider.plugins.ulearnintegration.application

import com.intellij.openapi.components.PersistentStateComponent
import com.intellij.openapi.components.Service
import com.intellij.openapi.components.State
import com.intellij.openapi.components.Storage
import java.util.UUID

enum class TelemetryConsent { UNKNOWN, GRANTED, DENIED }
@Service(Service.Level.APP)
@State(name = "UlearnSettings", storages = [Storage("ulearn-settings.xml")])
class UlearnSettings : PersistentStateComponent<UlearnSettings.State> {

    class State {
        var enabledCourseIds: MutableList<String> = mutableListOf("BasicProgramming", "BasicProgramming2", "cs2")
        
        var showReviewCode: Boolean = false

        var reviewSideBySide: Boolean = true

        var reviewPosition: ReviewPosition = ReviewPosition.RIGHT
                
        var installId: String = ""
        var telemetryConsent: String = TelemetryConsent.UNKNOWN.name
    }
    
    enum class ReviewPosition(private val title: String) {
        RIGHT("Справа"),
        LEFT("Слева"),
        TOP("Сверху"),
        BOTTOM("Снизу");

        override fun toString() = title
    }
    
    private var myState = State()

    override fun getState(): State = myState
    override fun loadState(state: State) {
        myState = state
    }

    var consent: TelemetryConsent
        get() = runCatching { TelemetryConsent.valueOf(myState.telemetryConsent) }
            .getOrDefault(TelemetryConsent.UNKNOWN)
        set(value) {
            myState.telemetryConsent = value.name
        }

    @Synchronized
    fun getOrCreateInstallId(): String {
        if (myState.installId.isEmpty()) myState.installId = UUID.randomUUID().toString()
        return myState.installId
    }
}