package com.jetbrains.rider.plugins.ulearnintegration.services

import com.intellij.openapi.application.ApplicationManager
import com.intellij.openapi.application.ModalityState
import com.intellij.openapi.components.Service
import com.intellij.openapi.components.service
import com.jetbrains.rider.plugins.ulearnintegration.domain.Course
import com.jetbrains.rider.plugins.ulearnintegration.domain.CourseCatalog
import com.jetbrains.rider.plugins.ulearnintegration.infrastructure.UlearnHttpCatalog
import com.jetbrains.rider.plugins.ulearnintegration.settings.UlearnSettings

@Service(Service.Level.APP)
class UlearnCatalogService {

    val catalog: CourseCatalog = UlearnHttpCatalog()

    fun <T> loadAsync(work: () -> T, onDone: (Result<T>) -> Unit) {
        val app = ApplicationManager.getApplication()
        app.executeOnPooledThread {
            val result = runCatching(work)
            app.invokeLater({ onDone(result) }, ModalityState.any())
        }
    }

    fun visibleCourses(): List<Course> {
        val enabled = service<UlearnSettings>().state.enabledCourseIds
        return catalog.courses().filter { it.id in enabled }
    }
}