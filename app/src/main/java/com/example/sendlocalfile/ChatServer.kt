package com.example.sendlocalfile

import android.content.Context
import fi.iki.elonen.NanoHTTPD
import org.java_websocket.WebSocket
import org.java_websocket.handshake.ClientHandshake
import org.java_websocket.server.WebSocketServer
import org.json.JSONObject
import java.io.File
import java.io.FileInputStream
import java.net.InetSocketAddress

class ChatServer(
    private val appContext: Context,
    private val port: Int,
    private val onMessage: (ChatMessage) -> Unit
) : WebSocketServer(InetSocketAddress(port)) {

    private val clients = mutableSetOf<WebSocket>()
    private val history = mutableListOf<ChatMessage>()
    private val files = mutableMapOf<String, File>()  // fileId -> File
    private var httpServer: FileHttpServer? = null

    override fun onStart() {
        // Start HTTP server cho upload/download (port + 1)
        httpServer = FileHttpServer(appContext, port + 1, files).also { it.start() }
    }

    override fun onOpen(conn: WebSocket, handshake: ClientHandshake) {
        clients.add(conn)
        history.takeLast(50).forEach { msg ->
            conn.send(JSONObject().apply {
                put("type", "message")
                put("sender", msg.sender)
                put("text", msg.text)
                put("timestamp", msg.timestamp)
                put("fileUrl", msg.fileUrl)
                put("fileName", msg.fileName)
                put("fileSize", msg.fileSize)
            }.toString())
        }
    }

    override fun onClose(conn: WebSocket, code: Int, reason: String?, remote: Boolean) {
        clients.remove(conn)
    }

    override fun onMessage(conn: WebSocket, message: String) {
        val msg = ChatMessage.fromJson(message) ?: return
        history.add(msg)
        if (history.size > 200) history.removeAt(0)
        onMessage(msg)
        broadcast(msg)
    }

    override fun onError(conn: WebSocket?, ex: Exception?) {
        ex?.printStackTrace()
    }

    fun broadcast(msg: ChatMessage) {
        val payload = JSONObject().apply {
            put("type", "message")
            put("sender", msg.sender)
            put("text", msg.text)
            put("timestamp", msg.timestamp)
            put("fileUrl", msg.fileUrl)
            put("fileName", msg.fileName)
            put("fileSize", msg.fileSize)
        }.toString()
        clients.forEach { it.send(payload) }
    }

    fun registerFile(fileId: String, file: File) {
        files[fileId] = file
    }

    override fun stop() {
        super.stop()
        try { httpServer?.stop() } catch (e: Exception) {}
    }
}

/** HTTP server: POST /upload (nhận file), GET /download/{id} (trả file) */
class FileHttpServer(
    private val context: Context,
    port: Int,
    private val files: MutableMap<String, File>
) : NanoHTTPD(port) {

    override fun serve(session: IHTTPSession): Response {
        return when {
            session.uri == "/upload" && session.method == Method.POST -> handleUpload(session)
            session.uri?.startsWith("/download/") == true -> handleDownload(session.uri!!.removePrefix("/download/"))
            else -> newFixedLengthResponse(Response.Status.NOT_FOUND, MIME_PLAINTEXT, "Not found")
        }
    }

    private fun handleUpload(session: IHTTPSession): Response {
        return try {
            val filesMap = HashMap<String, String>()
            session.parseBody(filesMap)
            val tmpFilePath = filesMap["file"] ?: return newFixedLengthResponse(
                Response.Status.BAD_REQUEST, MIME_PLAINTEXT, "No file"
            )
            val tmpFile = File(tmpFilePath)
            val originalName = session.parameters["name"]?.firstOrNull() ?: "upload_${System.currentTimeMillis()}"
            val fileId = "f_${System.currentTimeMillis()}"
            val dest = File(context.cacheDir, "upload_${fileId}_${originalName.replace("/", "_")}")
            tmpFile.copyTo(dest, overwrite = true)
            files[fileId] = dest
            val url = "/download/$fileId"
            newFixedLengthResponse(Response.Status.OK, "text/plain", url)
        } catch (e: Exception) {
            e.printStackTrace()
            newFixedLengthResponse(Response.Status.INTERNAL_ERROR, MIME_PLAINTEXT, "Error: ${e.message}")
        }
    }

    private fun handleDownload(fileId: String): Response {
        val f = files[fileId] ?: return newFixedLengthResponse(
            Response.Status.NOT_FOUND, MIME_PLAINTEXT, "File not found"
        )
        val resp = newChunkedResponse(Response.Status.OK, "application/octet-stream", FileInputStream(f))
        resp.addHeader("Content-Disposition", "attachment; filename=\"${f.name}\"")
        resp.addHeader("Content-Length", f.length().toString())
        return resp
    }
}
