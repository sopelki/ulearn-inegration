package com.jetbrains.rider.plugins.ulearnintegration.application

import com.intellij.openapi.Disposable
import com.intellij.openapi.components.PersistentStateComponent
import com.intellij.openapi.components.Service
import com.intellij.openapi.components.State
import com.intellij.openapi.components.Storage
import com.intellij.openapi.util.Disposer
import java.nio.file.Path
import java.util.UUID
import java.util.concurrent.CopyOnWriteArrayList

enum class TelemetryConsent { UNKNOWN, GRANTED, DENIED }
@Service(Service.Level.APP)
@State(name = "UlearnSettings", storages = [Storage("ulearn-settings.xml")])
class UlearnSettings : PersistentStateComponent<UlearnSettings.State> {

    class State {
        var enabledCourseIds: MutableList<String> = mutableListOf("BasicProgramming", "BasicProgramming2", "cs2")
        
        var showReviewCode: Boolean = false

        var reviewSideBySide: Boolean = true

        var reviewPosition: ReviewPosition = ReviewPosition.RIGHT
                
        var cloneDir: String = ""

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

    private val changeListeners = CopyOnWriteArrayList<() -> Unit>()

    /** Подписка на «Применить» в настройках. Отписка происходит, когда освобождается [parent]. */
    fun onChanged(parent: Disposable, listener: () -> Unit) {
        changeListeners += listener
        Disposer.register(parent) { changeListeners -= listener }
    }

    /** Вызывается страницами настроек после записи новых значений (в UI-потоке). */
    fun notifyChanged() {
        changeListeners.forEach { it() }
    }

    override fun getState(): State = myState
    override fun loadState(state: State) {
        myState = state
    }

    var cloneDirPath: Path
        get() = myState.cloneDir.takeIf { it.isNotBlank() }
            ?.let { runCatching { Path.of(it) }.getOrNull() }
            ?: DEFAULT_CLONE_DIR
        set(value) {
            myState.cloneDir = if (value == DEFAULT_CLONE_DIR) "" else value.toString()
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

    companion object {
        val DEFAULT_CLONE_DIR: Path = Path.of(System.getProperty("user.home"), "UlearnProjects")
    }
}