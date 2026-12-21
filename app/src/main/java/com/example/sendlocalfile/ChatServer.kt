package com.example.sendlocalfile

import android.content.Context
import io.ktor.http.ContentType
import io.ktor.http.HttpHeaders
import io.ktor.http.HttpStatusCode
import io.ktor.http.content.PartData
import io.ktor.http.content.forEachPart
import io.ktor.server.application.install
import io.ktor.server.cio.CIO
import io.ktor.server.engine.EmbeddedServer
import io.ktor.server.engine.embeddedServer
import io.ktor.server.request.receiveMultipart
import io.ktor.server.response.respondFile
import io.ktor.server.response.respondText
import io.ktor.server.routing.get
import io.ktor.server.routing.post
import io.ktor.server.routing.routing
import io.ktor.server.websocket.WebSockets
import io.ktor.server.websocket.webSocket
import io.ktor.websocket.CloseReason
import io.ktor.websocket.DefaultWebSocketSession
import io.ktor.websocket.Frame
import io.ktor.websocket.close
import io.ktor.websocket.readText
import kotlinx.coroutines.channels.ClosedReceiveChannelException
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
    private val files = mutableMapOf<String, Pair<File, String>>()

    fun start() {
        engine = embeddedServer(CIO, port = port, host = "0.0.0.0") {
            install(WebSockets) {
                pingPeriod = Duration.ofSeconds(15)
                timeout = Duration.ofSeconds(15)
                maxFrameSize = Long.MAX_VALUE
                masking = false
            }
            routing {
                get("/") {
                    call.respondText(WEB_UI_HTML, ContentType.Text.Html)
                }
                get("/api/info") {
                    val json = JSONObject().apply {
                        put("port", port)
                        put("clients", clients.size)
                    }.toString()
                    call.respondText(json, ContentType.Application.Json)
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
            }
        }.start(wait = false)
    }

    fun stop() {
        try {
            engine?.stop(500, 2000)
        } catch (e: Exception) {
            e.printStackTrace()
        }
        engine = null
    }

    private suspend fun handleWebSocket(session: DefaultWebSocketSession) {
        clients.add(session)
        try {
            // Gửi lịch sử cho client mới (50 tin gần nhất)
            history.takeLast(50).forEach { msg ->
                session.send(Frame.Text(messageToJson(msg)))
            }
            // Vòng lặp nhận tin
            for (frame in session.incoming) {
                if (frame is Frame.Text) {
                    val msg = ChatMessage.fromJson(frame.readText()) ?: continue
                    history.add(msg)
                    if (history.size > 200) history.removeAt(0)
                    onMessage(msg)
                    broadcastSuspend(msg)
                }
            }
        } catch (e: ClosedReceiveChannelException) {
            // client đóng bình thường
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

    /** Gọi từ ngoài (UI) → phải gọi trong scope.launch {} */
    suspend fun broadcastSuspend(msg: ChatMessage) {
        val payload = messageToJson(msg)
        val dead = mutableListOf<DefaultWebSocketSession>()
        clients.toList().forEach { ws ->
            try {
                ws.send(Frame.Text(payload))
            } catch (e: Exception) {
                dead.add(ws)
            }
        }
        clients.removeAll(dead.toSet())
    }

    private suspend fun handleUpload(call: io.ktor.server.application.ApplicationCall) {
        try {
            val multipart = call.receiveMultipart()
            var name: String? = null
            var savedFile: File? = null
            var fileId: String? = null

            multipart.forEachPart { part ->
                when (part) {
                    is PartData.FormItem -> {
                        if (part.name == "name") {
                            name = part.value
                        }
                        part.dispose()
                    }
                    is PartData.FileItem -> {
                        val original = part.originalFileName ?: "file_${System.currentTimeMillis()}"
                        val display = name ?: original
                        val id = "f_${System.currentTimeMillis()}"
                        val dest = File(appContext.cacheDir, "upload_${id}_${display.replace("/", "_")}")
                        part.streamProvider().use { input ->
                            dest.outputStream().buffered().use { output ->
                                input.copyTo(output)
                            }
                        }
                        fileId = id
                        savedFile = dest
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

    private suspend fun handleDownload(call: io.ktor.server.application.ApplicationCall) {
        val id = call.parameters["id"]
        if (id == null) {
            call.respondText("Missing id", status = HttpStatusCode.BadRequest)
            return
        }
        val entry = files[id]
        if (entry == null) {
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
