package com.example.sendlocalfile

import okhttp3.*
import org.json.JSONObject
import java.util.UUID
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
                    val msg = ChatMessage(
                        id = o.optString("id", ""),
                        sender = o.optString("sender", "unknown"),
                        text = o.optString("text", ""),
                        timestamp = o.optLong("timestamp", System.currentTimeMillis()),
                        fileUrl = o.optString("fileUrl", ""),
                        fileName = o.optString("fileName", ""),
                        fileSize = o.optLong("fileSize", 0L),
                        deleted = o.optBoolean("deleted", false),
                        edited = o.optBoolean("edited", false)
                    )
                    onMessage(msg)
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
        val id = if (msg.id.isEmpty()) UUID.randomUUID().toString() else msg.id
        val payload = JSONObject().apply {
            put("action", "send")
            put("id", id)
            put("sender", msg.sender)
            put("text", msg.text)
            put("timestamp", msg.timestamp)
            put("fileUrl", msg.fileUrl)
            put("fileName", msg.fileName)
            put("fileSize", msg.fileSize)
        }.toString()
        ws?.send(payload)
    }

    fun editMessage(id: String, newText: String) {
        val payload = JSONObject().apply {
            put("action", "edit")
            put("id", id)
            put("text", newText)
        }.toString()
        ws?.send(payload)
    }

    fun deleteMessage(id: String) {
        val payload = JSONObject().apply {
            put("action", "delete")
            put("id", id)
        }.toString()
        ws?.send(payload)
    }

    fun disconnect() {
        try { ws?.close(1000, "bye") } catch (e: Exception) {}
    }
}
