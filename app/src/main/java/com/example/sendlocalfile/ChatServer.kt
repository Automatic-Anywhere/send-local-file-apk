package com.example.sendlocalfile

import org.java_websocket.WebSocket
import org.java_websocket.handshake.ClientHandshake
import org.java_websocket.server.WebSocketServer
import java.net.InetSocketAddress

class ChatServer(
    port: Int,
    private val onMessage: (ChatMessage) -> Unit
) : WebSocketServer(InetSocketAddress(port)) {

    private val clients = mutableSetOf<WebSocket>()
    private val history = mutableListOf<ChatMessage>()

    override fun onOpen(conn: WebSocket, handshake: ClientHandshake) {
        clients.add(conn)
        // Gửi lịch sử chat gần nhất (50 tin) cho client mới
        history.takeLast(50).forEach { msg ->
            conn.send(
                org.json.JSONObject().apply {
                    put("type", "message")
                    put("sender", msg.sender)
                    put("text", msg.text)
                    put("timestamp", msg.timestamp)
                }.toString()
            )
        }
    }

    override fun onClose(conn: WebSocket, code: Int, reason: String?, remote: Boolean) {
        clients.remove(conn)
    }

    override fun onMessage(conn: WebSocket, message: String) {
        // Client gửi tin nhắn lên
        val msg = ChatMessage.fromJson(message) ?: return
        history.add(msg)
        if (history.size > 200) history.removeAt(0)

        // Notify UI local (server's own RecyclerView)
        onMessage(msg)

        // Broadcast tới các client khác
        broadcast(msg)
    }

    override fun onError(conn: WebSocket?, ex: Exception?) {
        ex?.printStackTrace()
    }

    override fun onStart() {
        // Ready
    }

    fun broadcast(msg: ChatMessage) {
        val payload = org.json.JSONObject().apply {
            put("type", "message")
            put("sender", msg.sender)
            put("text", msg.text)
            put("timestamp", msg.timestamp)
        }.toString()

        clients.forEach { it.send(payload) }
    }
}