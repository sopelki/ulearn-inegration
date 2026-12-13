package com.jetbrains.rider.plugins.ulearnintegration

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
        
        // Показывать ли фрагмент кода в карточках вкладки «Ревью». По умолчанию нет: код и так подсвечен в редакторе
        var showReviewCode: Boolean = false

        // Открывать код посылки рядом с файлом решения (окно делится на две половины). Нет: на всё окно, как раньше
        var reviewSideBySide: Boolean = true

        // В какой половине окна код посылки; файл решения встаёт во вторую
        var reviewPosition: ReviewPosition = ReviewPosition.RIGHT
                
        var installId: String = ""
        var telemetryConsent: String = TelemetryConsent.UNKNOWN.name
    }
    
     /**
     * Где открывать код посылки при показе рядом с решением.
     * enum class - как enum в C#, но у значений могут быть свои поля (здесь подпись для выпадающего списка).
     */
    enum class ReviewPosition(private val title: String) {
        RIGHT("Справа"),
        LEFT("Слева"),
        TOP("Сверху"),
        BOTTOM("Снизу");

        // ComboBox показывает toString() значения, поэтому возвращаем русскую подпись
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