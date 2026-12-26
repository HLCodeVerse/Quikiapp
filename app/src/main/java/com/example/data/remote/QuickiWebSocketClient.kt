package com.example.data.remote

import com.example.BuildConfig
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.Response
import okhttp3.WebSocket
import okhttp3.WebSocketListener
import org.json.JSONObject
import java.net.URLEncoder
import java.util.concurrent.atomic.AtomicBoolean
import java.util.concurrent.atomic.AtomicInteger
import java.util.concurrent.atomic.AtomicReference

class QuickiWebSocketClient(
    private val okHttpClient: OkHttpClient,
    baseRestUrl: String = BuildConfig.API_BASE_URL.trimEnd('/'),
    private val maxReconnectAttempts: Int = 5,
    private val initialBackoffMs: Long = 1_500L
) {
    private val wsBaseUrl: String = when {
        baseRestUrl.startsWith("https://") -> baseRestUrl.replaceFirst("https://", "wss://")
        baseRestUrl.startsWith("http://") -> baseRestUrl.replaceFirst("http://", "ws://")
        else -> baseRestUrl
    }

    fun observeChannel(token: String, channel: String): Flow<WsEvent> = callbackFlow {
        if (token.isBlank() || channel.isBlank()) {
            close()
            return@callbackFlow
        }
        val encodedToken = URLEncoder.encode(token, "UTF-8")
        val encodedChannel = URLEncoder.encode(channel, "UTF-8")
        val url = "$wsBaseUrl/v1/ws?token=$encodedToken&channel=$encodedChannel"
        val request = Request.Builder().url(url).build()

        val closedByCollector = AtomicBoolean(false)
        val attempts = AtomicInteger(0)
        val activeSocket = AtomicReference<WebSocket?>(null)

        fun connect() {
            if (closedByCollector.get() || !isActive) return
            val ws = runCatching {
                okHttpClient.newWebSocket(
                    request,
                    object : WebSocketListener() {
                        override fun onOpen(webSocket: WebSocket, response: Response) {
                            attempts.set(0)
                        }

                        override fun onMessage(webSocket: WebSocket, text: String) {
                            runCatching {
                                val json = JSONObject(text)
                                val type = json.optString("type", json.optString("event", "update"))
                                val payload = json.optJSONObject("payload")
                                    ?: json.optJSONObject("data")
                                    ?: json
                                trySend(WsEvent(channel = channel, type = type, payload = payload))
                            }
                        }

                        override fun onFailure(webSocket: WebSocket, t: Throwable, response: Response?) {
                            if (closedByCollector.get()) return
                            val code = response?.code ?: 0
                            // Do not retry unauthorized or forbidden channel errors.
                            if (code == 401 || code == 403) {
                                close()
                                return
                            }
                            val nextAttempt = attempts.incrementAndGet()
                            if (nextAttempt > maxReconnectAttempts) {
                                close()
                                return
                            }
                            val backoffMs = (initialBackoffMs shl (nextAttempt - 1).coerceAtMost(4))
                                .coerceAtMost(24_000L)
                            launch {
                                delay(backoffMs)
                                connect()
                            }
                        }

                        override fun onClosed(webSocket: WebSocket, code: Int, reason: String) {
                            if (closedByCollector.get() || code == 1000 || code == 4001 || code == 4003) {
                                close()
                                return
                            }
                            val nextAttempt = attempts.incrementAndGet()
                            if (nextAttempt > maxReconnectAttempts) {
                                close()
                                return
                            }
                            val backoffMs = (initialBackoffMs shl (nextAttempt - 1).coerceAtMost(4))
                                .coerceAtMost(24_000L)
                            launch {
                                delay(backoffMs)
                                connect()
                            }
                        }
                    }
                )
            }.getOrElse {
                close()
                null
            }
            activeSocket.set(ws)
        }

        connect()

        awaitClose {
            closedByCollector.set(true)
            runCatching { activeSocket.getAndSet(null)?.close(1000, "closed") }
        }
    }
}
