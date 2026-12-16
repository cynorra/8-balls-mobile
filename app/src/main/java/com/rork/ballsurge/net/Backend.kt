package com.rork.ballsurge.net

import android.content.Context
import android.util.Log
import com.rork.ballsurge.Config
import io.ktor.client.HttpClient
import io.ktor.client.call.body
import io.ktor.client.engine.okhttp.OkHttp
import io.ktor.client.plugins.contentnegotiation.ContentNegotiation
import io.ktor.client.request.get
import io.ktor.client.request.post
import io.ktor.client.request.setBody
import io.ktor.http.ContentType
import io.ktor.http.contentType
import io.ktor.http.isSuccess
import io.ktor.serialization.kotlinx.json.json
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import java.util.concurrent.CopyOnWriteArrayList
import java.util.concurrent.TimeUnit

@Serializable
data class ServerConfig(
    val maintenance: Boolean = false,
    val minVersion: String = "1.5.0",
    val announcements: List<String> = emptyList(),
)

@Serializable
private data class AnalyticsEvent(
    val name: String,
    val timestampMs: Long,
    val props: Map<String, String> = emptyMap(),
)

object Backend {
    private const val TAG = "SurgeBackend"

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    private val jsonConfig = Json {
        ignoreUnknownKeys = true
        encodeDefaults = true
        isLenient = true
    }

    private val client: HttpClient by lazy {
        HttpClient(OkHttp) {
            engine {
                config {
                    connectTimeout(6, TimeUnit.SECONDS)
                    readTimeout(8, TimeUnit.SECONDS)
                    writeTimeout(8, TimeUnit.SECONDS)
                }
            }
            install(ContentNegotiation) {
                json(jsonConfig)
            }
        }
    }

    private val _config = MutableStateFlow<ServerConfig?>(null)
    val config: StateFlow<ServerConfig?> = _config.asStateFlow()

    private val _online = MutableStateFlow(false)
    val online: StateFlow<Boolean> = _online.asStateFlow()

    private val pendingEvents = CopyOnWriteArrayList<AnalyticsEvent>()
    private var initialized = false

    fun init(context: Context) {
        if (initialized) return
        initialized = true
        val appCtx = context.applicationContext
        launch {
            fetchConfig()
        }
        Log.d(TAG, "Backend initialized for ${appCtx.packageName}")
    }

    fun launch(block: suspend CoroutineScope.() -> Unit) {
        scope.launch {
            runCatching { block() }.onFailure { err ->
                Log.w(TAG, "Background task failed: ${err.message}")
            }
        }
    }

    fun logEvent(name: String, props: Map<String, String> = emptyMap()) {
        pendingEvents.add(
            AnalyticsEvent(
                name = name,
                timestampMs = System.currentTimeMillis(),
                props = props,
            )
        )
    }

    suspend fun fetchConfig(): ServerConfig? {
        val baseUrl = Config.EXPO_PUBLIC_RORK_API_BASE_URL.trimEnd('/')
        return runCatching {
            val response = client.get("$baseUrl/api/config")
            if (response.status.isSuccess()) {
                val cfg = response.body<ServerConfig>()
                _config.value = cfg
                _online.value = true
                cfg
            } else {
                _online.value = false
                _config.value ?: ServerConfig().also { _config.value = it }
            }
        }.getOrElse {
            _online.value = false
            _config.value ?: ServerConfig().also { _config.value = it }
        }
    }

    suspend fun flushAnalytics() {
        if (pendingEvents.isEmpty()) return
        val batch = pendingEvents.toList()
        val baseUrl = Config.EXPO_PUBLIC_RORK_API_BASE_URL.trimEnd('/')
        runCatching {
            val response = client.post("$baseUrl/api/analytics") {
                contentType(ContentType.Application.Json)
                setBody(batch)
            }
            if (response.status.isSuccess()) {
                pendingEvents.removeAll(batch.toSet())
                _online.value = true
            }
        }.onFailure {
            _online.value = false
        }
    }
}
