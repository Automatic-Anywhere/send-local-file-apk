package com.example.sendlocalfile

import org.java_websocket.client.WebSocketClient
import org.java_websocket.handshake.ServerHandshake
import org.json.JSONObject
import java.net.URI

class ChatClient(
    private val url: String,
    private val name: String,
    private val onMessage: (ChatMessage) -> Unit,
    private val onConnected: () -> Unit,
    private val onDisconnected: () -> Unit
) {

    private var wsClient: WebSocketClient? = null

    fun connect() {
        val wsUrl = url
            .replace("http://", "ws://")
            .replace("https://", "wss://")
            .trimEnd('/')
            .let { if (it.endsWith("/")) it else "$it/ws" }

        val client = object : WebSocketClient(URI.create(wsUrl)) {
            override fun onOpen(handshakedata: ServerHandshake?) {
                onConnected()
            }

            override fun onMessage(message: String?) {
                if (message == null) return
                try {
                    val o = JSONObject(message)
                    val type = o.optString("type", "message")
                    if (type == "message") {
                        val msg = ChatMessage(
                            sender = o.optString("sender", "unknown"),
                            text = o.optString("text", ""),
                            timestamp = o.optLong("timestamp", System.currentTimeMillis())
                        )
                        if (msg.sender != name) onMessage(msg)
                    }
                } catch (e: Exception) {
                    e.printStackTrace()
                }
            }

            override fun onClose(code: Int, reason: String?, remote: Boolean) {
                onDisconnected()
            }

            override fun onError(ex: Exception?) {
                ex?.printStackTrace()
                onDisconnected()
            }
        }
        wsClient = client
        client.connect()
    }

    fun send(msg: ChatMessage) {
        val payload = JSONObject().apply {
            put("type", "message")
            put("sender", msg.sender)
            put("text", msg.text)
            put("timestamp", msg.timestamp)
        }.toString()
        wsClient?.send(payload)
    }

    fun disconnect() {
        try {
            wsClient?.close()
        } catch (e: Exception) {
            e.printStackTrace()
        }
    }
}