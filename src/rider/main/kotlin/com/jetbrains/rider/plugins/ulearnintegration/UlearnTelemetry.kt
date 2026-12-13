package com.jetbrains.rider.plugins.ulearnintegration

import com.google.gson.GsonBuilder
import com.google.gson.annotations.SerializedName
import com.intellij.ide.plugins.PluginManagerCore
import com.intellij.openapi.Disposable
import com.intellij.openapi.application.ApplicationInfo
import com.intellij.openapi.components.Service
import com.intellij.openapi.components.service
import com.intellij.openapi.extensions.PluginId
import com.intellij.openapi.util.SystemInfo
import com.jetbrains.rider.plugins.ulearnintegration.infrastructure.SendResult
import com.jetbrains.rider.plugins.ulearnintegration.infrastructure.TelemetryTransport
import java.io.IOException
import java.net.ConnectException
import java.net.UnknownHostException
import java.net.http.HttpTimeoutException
import java.time.Instant
import java.util.concurrent.ConcurrentLinkedQueue
import java.util.concurrent.Executors
import java.util.concurrent.TimeUnit
import java.util.concurrent.atomic.AtomicBoolean

data class TelemetryEvent(
    val ts: String,
    val event: String,
    val source: String,
    @SerializedName("install_id") val installId: String,
     @SerializedName("user_key") val userKey: String?,
    @SerializedName("plugin_version") val pluginVersion: String,
    @SerializedName("ide_version") val ideVersion: String,
    val os: String,
    @SerializedName("course_id") val courseId: String?,
    @SerializedName("slide_id") val slideId: String?,
    val ok: Boolean?,
    @SerializedName("duration_ms") val durationMs: Long?,
    @SerializedName("error_kind") val errorKind: String?,
    val extra: Map<String, Any?>?
)


@Service(Service.Level.APP)
class UlearnTelemetry : Disposable {

    private val settings by lazy { service<UlearnSettings>() }
    private val pluginVersion by lazy {
        PluginManagerCore.getPlugin(PluginId.getId(PLUGIN_ID))?.version ?: "unknown"
    }
    private val ideVersion by lazy { ApplicationInfo.getInstance().build.asString() }
    private val os = when {
        SystemInfo.isWindows -> "Windows"
        SystemInfo.isMac -> "macOS"
        else -> "Linux"
    }

    private val gson = GsonBuilder().serializeNulls().create()
    private val queue = ConcurrentLinkedQueue<TelemetryEvent>()
    private val flushLock = Any()
    private val askedThisLaunch = AtomicBoolean(false)
    
    @Volatile
    var userKey: String? = null

    private val scheduler = Executors.newSingleThreadScheduledExecutor { task ->
        Thread(task, "ulearn-telemetry").apply { isDaemon = true }
    }

    init {
        scheduler.scheduleWithFixedDelay({ flushSafely() }, FLUSH_SECONDS, FLUSH_SECONDS, TimeUnit.SECONDS)
    }

    val consent: TelemetryConsent get() = settings.consent


    fun setConsent(value: TelemetryConsent) {
        settings.consent = value
        if (value == TelemetryConsent.GRANTED) track("consent_granted") else queue.clear()
    }

    fun shouldAskConsent(): Boolean =
        settings.consent == TelemetryConsent.UNKNOWN && askedThisLaunch.compareAndSet(false, true)

    fun track(
        event: String,
        courseId: String? = null,
        slideId: String? = null,
        ok: Boolean? = null,
        durationMs: Long? = null,
        errorKind: String? = null,
        extra: Map<String, Any?>? = null
    ) {
        if (settings.consent != TelemetryConsent.GRANTED) return

        queue.add(
            TelemetryEvent(
                ts = Instant.now().toString(),
                event = event,
                source = "kotlin",
                installId = settings.getOrCreateInstallId(),
                userKey = userKey,
                pluginVersion = pluginVersion,
                ideVersion = ideVersion,
                os = os,
                courseId = courseId?.take(100),
                slideId = slideId?.take(100),
                ok = ok,
                durationMs = durationMs,
                errorKind = errorKind,
                extra = extra
            )
        )
        trimQueue()
    }

    private fun trimQueue() {
        while (queue.size > MAX_QUEUE) queue.poll()
    }

    private fun flushSafely() {
        try {
            flush(TIMEOUT_SECONDS)
        } catch (e: Throwable) {
        }
    }

    private fun flush(timeoutSeconds: Long) {
        synchronized(flushLock) {
            if (settings.consent != TelemetryConsent.GRANTED) {
                queue.clear()
                return
            }
            while (true) {
                val batch = ArrayList<TelemetryEvent>()
                while (batch.size < BATCH_SIZE) {
                    val next = queue.poll() ?: break
                    batch.add(next)
                }
                if (batch.isEmpty()) return

                when (TelemetryTransport.send(gson.toJson(batch), timeoutSeconds)) {
                    SendResult.OK, SendResult.REJECTED -> {}
                    SendResult.RETRY -> {
                        queue.addAll(batch)
                        trimQueue()
                        return
                    }
                }
            }
        }
    }

    override fun dispose() {
        scheduler.shutdownNow()
        try {
            flush(3)
        } catch (e: Throwable) {
        }
    }

    companion object {
        private const val PLUGIN_ID = "com.jetbrains.rider.plugins.ulearnintegration"
        private const val FLUSH_SECONDS = 30L
        private const val TIMEOUT_SECONDS = 10L
        private const val BATCH_SIZE = 50
        private const val MAX_QUEUE = 500

        fun errorKind(t: Throwable): String = when (t) {
            is HttpTimeoutException -> "timeout"
            is ConnectException, is UnknownHostException -> "no_network"
            is IOException -> "io"
            else -> "other"
        }
    }
}