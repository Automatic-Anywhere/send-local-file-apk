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
    private val files = mutableMapOf<String, File>()
    private var httpServer: FileHttpServer? = null

    override fun onStart() {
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

/** HTTP server: trang chủ + upload + download */
class FileHttpServer(
    private val context: Context,
    port: Int,
    private val files: MutableMap<String, File>
) : NanoHTTPD(port) {

    override fun serve(session: IHTTPSession): Response {
        val uri = session.uri ?: "/"
        return when {
            uri == "/" && session.method == Method.GET -> serveIndex()
            uri == "/upload" && session.method == Method.POST -> handleUpload(session)
            uri.startsWith("/download/") -> handleDownload(uri.removePrefix("/download/"))
            else -> newFixedLengthResponse(
                Response.Status.NOT_FOUND,
                "text/html; charset=utf-8",
                "<html><body style='font-family:sans-serif;padding:20px'><h2>404 - Không tìm thấy</h2>"
            )
        }
    }

    private fun serveIndex(): Response {
        val fileList = files.entries.toList()
        val html = buildString {
            append("<!DOCTYPE html><html><head><meta charset='utf-8'>")
            append("<meta name='viewport' content='width=device-width,initial-scale=1'>")
            append("<title>Send Local File</title>")
            append("<style>body{font-family:sans-serif;padding:20px;max-width:600px;margin:auto;background:#f5f5f5}")
            append("h1{color:#1976d2;font-size:22px}")
            append(".file-card{background:white;padding:14px;border-radius:10px;margin:10px 0;")
            append("box-shadow:0 1px 4px rgba(0,0,0,.08);display:flex;justify-content:space-between;align-items:center}")
            append(".file-card a{text-decoration:none;color:#1976d2;font-weight:600}")
            append(".file-card .name{flex:1;word-break:break-all}")
            append(".file-card .size{color:#888;font-size:12px;margin-top:2px}")
            append(".empty{color:#888;text-align:center;padding:40px}")
            append("</style></head><body>")
            append("<h1>📁 Share File</h1>")
            if (fileList.isEmpty()) {
                append("<p class='empty'>Chưa có file nào được chia sẻ.</p>")
            } else {
                append("<p style='color:#666'>Nhấn vào file để tải về:</p>")
                fileList.forEach { (id, file) ->
                    val sizeKb = file.length() / 1024
                    val displayName = file.name.substringAfter("_", file.name)
                    append("<div class='file-card'>")
                    append("<div class='name'>")
                    append("<a href='/download/$id'>📎 $displayName</a>")
                    append("<div class='size'>$sizeKb KB</div>")
                    append("</div>")
                    append("<a href='/download/$id'>⬇️</a>")
                    append("</div>")
                }
            }
            append("</body></html>")
        }
        return newFixedLengthResponse(
            Response.Status.OK,
            "text/html; charset=utf-8",
            html
        )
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
        resp.addHeader("Content-Disposition", "attachment; filename=\"${f.name.substringAfter("_", f.name)}\"")
        resp.addHeader("Content-Length", f.length().toString())
        return resp
    }
}
