package com.example.sendlocalfile

import okhttp3.*
import org.json.JSONObject
import java.util.concurrent.TimeUnit

class ChatClient(
    private val url: String,
    private val name: String,
    private val onMessage: (ChatMessage) -> Unit,
    private val onConnected: () -> Unit,
    private val onDisconnected: () -> Unit
) {
    private var ws: WebSocket? = null
    private val client = OkHttpClient.Builder()
        .pingInterval(15, TimeUnit.SECONDS)
        .build()

    fun connect() {
        val wsUrl = url.replace("http://", "ws://")
            .replace("https://", "wss://")
            .trimEnd('/') + "/ws"

        val req = Request.Builder().url(wsUrl).build()
        ws = client.newWebSocket(req, object : WebSocketListener() {
            override fun onOpen(webSocket: WebSocket, response: Response) {
                onConnected()
            }

            override fun onMessage(webSocket: WebSocket, text: String) {
                try {
                    val o = JSONObject(text)
                    val type = o.optString("type", "message")
                    if (type == "message") {
                        val msg = ChatMessage(
                            sender = o.optString("sender", "unknown"),
                            text = o.optString("text", ""),
                            timestamp = o.optLong("timestamp", System.currentTimeMillis()),
                            fileUrl = o.optString("fileUrl", ""),
                            fileName = o.optString("fileName", ""),
                            fileSize = o.optLong("fileSize", 0L)
                        )
                        // Add TẤT CẢ tin nhắn từ server (kể cả tin cũ của mình)
                        // → khi vào lại thấy đủ history
                        onMessage(msg)
                    }
                } catch (e: Exception) {
                    e.printStackTrace()
                }
            }

            override fun onClosing(webSocket: WebSocket, code: Int, reason: String) {
                webSocket.close(1000, null)
                onDisconnected()
            }

            override fun onFailure(webSocket: WebSocket, t: Throwable, response: Response?) {
                t.printStackTrace()
                onDisconnected()
            }
        })
    }

    fun send(msg: ChatMessage) {
        val payload = JSONObject().apply {
            put("type", "message")
            put("sender", msg.sender)
            put("text", msg.text)
            put("timestamp", msg.timestamp)
            put("fileUrl", msg.fileUrl)
            put("fileName", msg.fileName)
            put("fileSize", msg.fileSize)
        }.toString()
        ws?.send(payload)
    }

    fun disconnect() {
        try { ws?.close(1000, "bye") } catch (e: Exception) {}
    }
}
