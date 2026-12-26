package com.example.data.remote

import com.example.BuildConfig
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.Response
import okhttp3.WebSocket
import okhttp3.WebSocketListener
import org.json.JSONObject
import java.net.URLEncoder

class QuickiWebSocketClient(
    private val okHttpClient: OkHttpClient,
    baseRestUrl: String = BuildConfig.API_BASE_URL.trimEnd('/')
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

        val ws = runCatching {
            okHttpClient.newWebSocket(
                request,
                object : WebSocketListener() {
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
                        // Gracefully end flow; caller falls back to REST polling/refresh.
                        close()
                    }

                    override fun onClosed(webSocket: WebSocket, code: Int, reason: String) {
                        close()
                    }
                }
            )
        }.getOrElse {
            close()
            null
        }

        awaitClose {
            runCatching { ws?.close(1000, "closed") }
        }
    }
}
