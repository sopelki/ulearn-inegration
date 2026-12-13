package com.jetbrains.rider.plugins.ulearnintegration

import com.intellij.openapi.Disposable
import com.intellij.openapi.application.ApplicationManager
import com.intellij.openapi.components.Service
import com.intellij.openapi.components.service
import com.intellij.openapi.fileEditor.FileDocumentManager
import com.intellij.openapi.project.Project
import com.jetbrains.rd.ide.model.*
import com.jetbrains.rd.util.lifetime.LifetimeDefinition
import com.jetbrains.rider.projectView.solution

@Service(Service.Level.PROJECT)
class UlearnPracticeService(private val project: Project) : Disposable {

    private val lifetimeDef = LifetimeDefinition()

    fun loadPractice(refresh: Boolean, onResult: (PracticeResponse) -> Unit) {
        val model = project.solution.ulearnModel
        val lifetime = lifetimeDef.lifetime
        val started = System.nanoTime()

        model.getPractice.start(lifetime, PracticeRequest(refresh)).result.advise(lifetime) { rdResult ->
            var rdFailed = false
            val response = try {
                rdResult.unwrap()
            } catch (e: Throwable) {
                rdFailed = true
                PracticeResponse(false, e.message ?: "Неизвестная ошибка", null)
            }
            UlearnEvents.rpcCall("get_practice", started, response.isSuccess, rdFailed)

            ApplicationManager.getApplication().invokeLater {
                onResult(response)
            }
        }
    }

    fun submitSolution(
        courseId: String,
        slideId: String,
        solutionFilePath: String?,
        onResult: (SubmitResponse) -> Unit
    ) {
        ApplicationManager.getApplication().invokeAndWait {
            FileDocumentManager.getInstance().saveAllDocuments()
        }

        val model = project.solution.ulearnModel
        val lifetime = lifetimeDef.lifetime
        val started = System.nanoTime()

        model.submitSolution.start(
            lifetime,
            SubmitRequest(courseId, slideId, solutionFilePath)
        ).result.advise(lifetime) { rdResult ->
            var rdFailed = false
            val response = try {
                rdResult.unwrap()
            } catch (e: Throwable) {
                rdFailed = true
                SubmitResponse(false, e.message ?: "Неизвестная ошибка", null)
            }
            UlearnEvents.rpcCall("submit_solution", started, response.isSuccess, rdFailed, courseId, slideId)

            ApplicationManager.getApplication().invokeLater {
                onResult(response)
            }
        }
    }

    fun loadComments(offset: Int, count: Int, onResult: (SlideCommentsResponse) -> Unit) {
        val model = project.solution.ulearnModel
        val lifetime = lifetimeDef.lifetime
        val started = System.nanoTime()

        model.getComments.start(lifetime, SlideCommentsRequest(offset, count)).result.advise(lifetime) { rdResult ->
            var rdFailed = false
            val response = try {
                rdResult.unwrap()
            } catch (e: Throwable) {
                rdFailed = true
                SlideCommentsResponse(false, e.message ?: "Неизвестная ошибка", emptyArray(), 0)
            }
            UlearnEvents.rpcCall("get_comments", started, response.isSuccess, rdFailed)

            ApplicationManager.getApplication().invokeLater {
                onResult(response)
            }
        }
    }

    fun loadReviews(onResult: (ReviewsResponse) -> Unit) {
        val model = project.solution.ulearnModel
        val lifetime = lifetimeDef.lifetime

        model.getReviews.start(lifetime, Unit).result.advise(lifetime) { rdResult ->
            val response = try {
                rdResult.unwrap()
            } catch (e: Throwable) {
                ReviewsResponse(false, e.message ?: "Неизвестная ошибка", emptyArray(), null)
            }

            ApplicationManager.getApplication().invokeLater {
                onResult(response)
            }
        }
    }


    fun replyToReview(reviewId: Int, text: String, onResult: (ReviewReplyResponse) -> Unit) {
        val model = project.solution.ulearnModel
        val lifetime = lifetimeDef.lifetime

        model.replyToReview.start(lifetime, ReviewReplyRequest(reviewId, text)).result.advise(lifetime) { rdResult ->
            val response = try {
                rdResult.unwrap()
            } catch (e: Throwable) {
                ReviewReplyResponse(false, e.message ?: "Неизвестная ошибка")
            }

            ApplicationManager.getApplication().invokeLater {
                onResult(response)
            }
        }
    }

    fun replyToComment(parentCommentId: Int, text: String, onResult: (CommentReplyResponse) -> Unit) {
        val model = project.solution.ulearnModel
        val lifetime = lifetimeDef.lifetime

        model.replyToComment.start(lifetime, CommentReplyRequest(parentCommentId, text)).result.advise(lifetime) { rdResult ->
            val response = try {
                rdResult.unwrap()
            } catch (e: Throwable) {
                CommentReplyResponse(false, e.message ?: "Неизвестная ошибка")
            }

            ApplicationManager.getApplication().invokeLater {
                onResult(response)
            }
        }
    }

    override fun dispose() {
        lifetimeDef.terminate()
    }

    companion object {
        fun getInstance(project: Project): UlearnPracticeService = project.service()
    }
}
