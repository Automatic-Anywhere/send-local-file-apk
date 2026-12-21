package com.example.sendlocalfile

import android.content.Context
import io.ktor.http.*
import io.ktor.server.application.*
import io.ktor.server.cio.*
import io.ktor.server.engine.*
import io.ktor.server.request.*
import io.ktor.server.response.*
import io.ktor.server.routing.*
import io.ktor.server.websocket.*
import io.ktor.websocket.*
import io.ktor.utils.io.*
import io.ktor.server.http.content.*
import kotlinx.coroutines.channels.ClosedReceiveChannelException
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import org.json.JSONObject
import java.io.File
import java.time.Duration

class ChatServer(
    private val appContext: Context,
    private val port: Int,
    private val onMessage: (ChatMessage) -> Unit
) {
    private var engine: EmbeddedServer<*, *>? = null
    private val clients = mutableSetOf<DefaultWebSocketSession>()
    private val history = mutableListOf<ChatMessage>()
    private val files = mutableMapOf<String, Pair<File, String>>()  // fileId -> (file, displayName)

    fun start() {
        engine = embeddedServer(CIO, port = port, host = "0.0.0.0") {
            install(WebSockets) {
                pingPeriod = Duration.ofSeconds(15)
                timeout = Duration.ofSeconds(15)
            }
            routing {
                get("/") {
                    call.respondText(WEB_UI_HTML, ContentType.Text.Html)
                }
                webSocket("/ws") {
                    handleWebSocket(this)
                }
                post("/upload") {
                    handleUpload(call)
                }
                get("/download/{id}") {
                    handleDownload(call)
                }
                get("/api/info") {
                    call.respondText(
                        """{"port":$port,"clients":${clients.size}}""",
                        ContentType.Application.Json
                    )
                }
            }
        }.start(wait = false)
    }

    fun stop() {
        try { engine?.stop(500, 2000) } catch (e: Exception) {}
    }

    private suspend fun handleWebSocket(session: DefaultWebSocketSession) {
        clients.add(session)
        try {
            // Gửi history cho client mới
            history.takeLast(50).forEach { msg ->
                session.send(Frame.Text(messageToJson(msg)))
            }
            for (frame in session.incoming) {
                if (frame is Frame.Text) {
                    val msg = ChatMessage.fromJson(frame.readText()) ?: continue
                    history.add(msg)
                    if (history.size > 200) history.removeAt(0)
                    onMessage(msg)
                    broadcast(msg)
                }
            }
        } catch (e: ClosedReceiveChannelException) {
            // client đóng
        } catch (e: Exception) {
            e.printStackTrace()
        } finally {
            clients.remove(session)
        }
    }

    private fun messageToJson(msg: ChatMessage): String {
        return JSONObject().apply {
            put("type", "message")
            put("sender", msg.sender)
            put("text", msg.text)
            put("timestamp", msg.timestamp)
            put("fileUrl", msg.fileUrl)
            put("fileName", msg.fileName)
            put("fileSize", msg.fileSize)
        }.toString()
    }

    fun broadcast(msg: ChatMessage) {
        val payload = messageToJson(msg)
        val toRemove = mutableListOf<DefaultWebSocketSession>()
        clients.forEach { ws ->
            try {
                // gọi suspend - dùng launch không cần vì đang trong coroutine
                // đơn giản: dùng runBlocking? => không được
                // giải pháp: dùng coroutine scope — nhưng ở đây ta chỉ broadcast từ
                // onMessage (đã trong suspend context). Cần hàm suspend
            } catch (e: Exception) {
                toRemove.add(ws)
            }
        }
        clients.removeAll(toRemove.toSet())
    }

    private suspend fun handleUpload(call: ApplicationCall) {
        try {
            val multipart = call.receiveMultipart()
            var name: String? = null
            var savedFile: File? = null
            var fileId: String? = null
            multipart.forEachPart { part ->
                when (part) {
                    is io.ktor.http.content.PartData.FormItem -> {
                        if (part.name == "name") {
                            name = part.value
                        }
                        part.dispose()
                    }
                    is io.ktor.http.content.PartData.FileItem -> {
                        val original = part.originalFileName ?: "file_${System.currentTimeMillis()}"
                        val display = name ?: original
                        fileId = "f_${System.currentTimeMillis()}"
                        savedFile = File(appContext.cacheDir, "upload_${fileId}_${display.replace("/", "_")}")
                        part.streamProvider().use { input ->
                            savedFile!!.outputStream().buffered().use { output ->
                                input.copyTo(output)
                            }
                        }
                        part.dispose()
                    }
                    else -> part.dispose()
                }
            }
            val id = fileId
            val f = savedFile
            if (id != null && f != null) {
                files[id] = f to (name ?: f.name)
                call.respondText("/download/$id", ContentType.Text.Plain)
            } else {
                call.respondText("No file", status = HttpStatusCode.BadRequest)
            }
        } catch (e: Exception) {
            e.printStackTrace()
            call.respondText("Error: ${e.message}", status = HttpStatusCode.InternalServerError)
        }
    }

    private suspend fun handleDownload(call: ApplicationCall) {
        val id = call.parameters["id"] ?: run {
            call.respondText("Missing id", status = HttpStatusCode.BadRequest)
            return
        }
        val entry = files[id] ?: run {
            call.respondText("Not found", status = HttpStatusCode.NotFound)
            return
        }
        val (file, displayName) = entry
        if (!file.exists()) {
            call.respondText("File missing", status = HttpStatusCode.NotFound)
            return
        }
        call.response.headers.append(
            HttpHeaders.ContentDisposition,
            "attachment; filename=\"$displayName\""
        )
        call.respondFile(file)
    }
}
