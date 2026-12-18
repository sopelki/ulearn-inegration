package com.jetbrains.rider.plugins.ulearnintegration.application

import com.intellij.openapi.Disposable
import com.intellij.openapi.application.ApplicationManager
import com.intellij.openapi.components.Service
import com.intellij.openapi.components.service
import com.intellij.openapi.diagnostic.Logger
import com.intellij.openapi.fileEditor.FileDocumentManager
import com.intellij.openapi.project.Project
import com.jetbrains.rd.framework.base.RdReactiveBase
import com.jetbrains.rd.ide.model.*
import com.jetbrains.rd.util.lifetime.LifetimeDefinition
import com.jetbrains.rd.util.lifetime.isAlive
import com.jetbrains.rider.projectView.solution

@Service(Service.Level.PROJECT)
class UlearnPracticeService(private val project: Project) : Disposable {

    private val log = Logger.getInstance(UlearnPracticeService::class.java)
    private val lifetimeDef = LifetimeDefinition()

    fun loadPractice(refresh: Boolean, onResult: (PracticeResponse) -> Unit) {
        log.info("getPractice: start, refresh=$refresh")
        val lifetime = lifetimeDef.lifetime
        if (project.isDisposed || !lifetime.isAlive) {
            return
        }

        val call = project.solution.ulearnModel.getPractice
        if ((call as? RdReactiveBase)?.isBound == false) {
            log.warn("getPractice: skipped because model is not bound yet")
            ApplicationManager.getApplication().invokeLater {
                if (!project.isDisposed && lifetime.isAlive) {
                    onResult(PracticeResponse(
                        false,
                        "Бэкенд ещё не готов, попробуйте обновить позже",
                        null,
                        null
                    ))
                }
            }
            return
        }

        val started = System.nanoTime()

        try {
            call.start(lifetime, PracticeRequest(refresh)).result.advise(lifetime) { rdResult ->
                val elapsedMs = (System.nanoTime() - started) / 1_000_000
                log.info("getPractice: result received after $elapsedMs ms")

                val response = try {
                    rdResult.unwrap()
                } catch (e: Throwable) {
                    log.warn("getPractice: RD fault", e)
                    val message = "Не удалось загрузить практику. Попробуйте ещё раз."
                    PracticeResponse(
                        false,
                        message,
                        null,
                        OperationError("unknown", message),
                    )
                }

                ApplicationManager.getApplication().invokeLater {
                    if (project.isDisposed || !lifetime.isAlive) {
                        return@invokeLater
                    }
                    try {
                        onResult(response)
                        log.info("getPractice: onResult done, isSuccess=${response.isSuccess}")
                    } catch (e: IllegalStateException) {
                        log.warn("getPractice: onResult interrupted: ${e.message}")
                    } catch (e: Throwable) {
                        log.warn("getPractice: onResult failed", e)
                    }
                }

                try {
                    UlearnEvents.rpcCall("get_practice", started, response.isSuccess, false)
                } catch (e: Throwable) {
                    log.warn("getPractice: rpcCall failed", e)
                }
            }
        } catch (e: IllegalStateException) {
            log.warn("getPractice: start failed: ${e.message}")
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
                val message = "Не удалось отправить решение. Попробуйте ещё раз."
                SubmitResponse(
                    false,
                    message,
                    null,
                    OperationError("unknown", message),
                )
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
                val message = "Не удалось загрузить комментарии. Попробуйте ещё раз."
                SlideCommentsResponse(
                    false,
                    message,
                    emptyArray(),
                    0,
                    OperationError("unknown", message),
                )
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
                val message = "Не удалось загрузить ревью. Попробуйте ещё раз."
                ReviewsResponse(
                    false,
                    message,
                    emptyArray(),
                    null,
                    OperationError("unknown", message),
                )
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
                val message = "Не удалось отправить ответ на ревью. Попробуйте ещё раз."
                ReviewReplyResponse(
                    false,
                    message,
                    OperationError("unknown", message),
                )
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
                val message = "Не удалось отправить ответ на комментарий. Попробуйте ещё раз."
                CommentReplyResponse(
                    false,
                    message,
                    OperationError("unknown", message),
                )
            }

            ApplicationManager.getApplication().invokeLater {
                onResult(response)
            }
        }
    }

    fun addComment(text: String, onResult: (AddCommentResponse) -> Unit) {
        val model = project.solution.ulearnModel
        val lifetime = lifetimeDef.lifetime

        model.addComment.start(lifetime, AddCommentRequest(text)).result.advise(lifetime) { rdResult ->
            val response = try {
                rdResult.unwrap()
            } catch (e: Throwable) {
                val message = "Не удалось добавить комментарий. Попробуйте ещё раз."
                AddCommentResponse(
                    false,
                    message,
                    OperationError("unknown", message),
                )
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