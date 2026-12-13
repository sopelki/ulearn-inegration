package com.jetbrains.rider.plugins.ulearnintegration.domain

interface CourseCatalog {
    fun courses(): List<Course>
    fun units(courseId: String): List<CourseUnit>

    fun projectUrl(exercise: Exercise): String?
}