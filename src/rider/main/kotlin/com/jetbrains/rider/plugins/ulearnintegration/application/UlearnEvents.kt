package com.jetbrains.rider.plugins.ulearnintegration.application

import com.intellij.openapi.components.service
import java.security.MessageDigest
import java.util.concurrent.ConcurrentHashMap


object UlearnEvents {

    private const val TAB_THROTTLE_MS = 60_000L
    private val lastTabShown = ConcurrentHashMap<String, Long>()

    fun tabShown(tab: String) {
        val now = System.currentTimeMillis()
        val last = lastTabShown[tab]
        if (last != null && now - last < TAB_THROTTLE_MS) return
        lastTabShown[tab] = now

        safely { it.track(event = "tab_shown", extra = mapOf("tab" to tab)) }
    }

    fun practiceBound(courseId: String, slideId: String) {
        safely { it.track(event = "practice_bound", courseId = courseId, slideId = slideId) }
    }

    fun cloneFinished(courseId: String, slideId: String, startedNanos: Long, error: Throwable?) {
        val elapsedMs = (System.nanoTime() - startedNanos) / 1_000_000
        safely {
            it.track(
                event = "clone_finished",
                courseId = courseId,
                slideId = slideId,
                ok = error == null,
                durationMs = elapsedMs,
                errorKind = error?.let { e -> UlearnTelemetry.errorKind(e) }
            )
        }
    }
    
    fun rpcCall(
        method: String,
        startedNanos: Long,
        ok: Boolean,
        rdError: Boolean,
        courseId: String? = null,
        slideId: String? = null
    ) {
        val elapsedMs = (System.nanoTime() - startedNanos) / 1_000_000
        val errorKind = when {
            ok -> null
            rdError -> "rd_error"
            else -> "other"
        }
        safely {
            it.track(
                event = "rpc_call",
                courseId = courseId,
                slideId = slideId,
                ok = ok,
                durationMs = elapsedMs,
                errorKind = errorKind,
                extra = mapOf("method" to method)
            )
        }
    }

    fun submitResult(courseId: String, slideId: String) {
        safely {
            it.track(
                event = "submit_result",
                courseId = courseId,
                slideId = slideId,
                ok = true,
            )
        }
    }

    fun commentReplySent() {
        safely {
            it.track(event = "comment_reply_sent")
        }
    }

    fun commentSent() {
        safely {
            it.track(event = "comment_sent")
        }
    }

    fun hintOpened() {
        safely {
            it.track(event = "hint_opened")
        }
    }

    fun reviewReplySent() {
        safely {
            it.track(event = "review_reply_sent")
        }
    }

    private fun userKeyOf(userId: String): String {
        val bytes = MessageDigest.getInstance("SHA-256")
            .digest("ulearn-plugin-v1:$userId".toByteArray(Charsets.UTF_8))
        return bytes.joinToString("") { "%02x".format(it) }.take(16)
    }

    fun userChanged(userId: String?) {
        val key = userId?.let { userKeyOf(it) }
        safely { telemetry -> telemetry.userKey = key }
    }


    private fun safely(block: (UlearnTelemetry) -> Unit) {
        runCatching { block(service<UlearnTelemetry>()) }
    }
}