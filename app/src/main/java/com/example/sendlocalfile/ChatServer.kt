package com.example.sendlocalfile

import android.content.Context
import android.graphics.Bitmap
import com.google.zxing.BarcodeFormat
import com.google.zxing.EncodeHintType
import com.google.zxing.qrcode.QRCodeWriter
import io.ktor.http.ContentType
import io.ktor.http.HttpHeaders
import io.ktor.http.HttpStatusCode
import io.ktor.http.content.PartData
import io.ktor.http.content.forEachPart
import io.ktor.http.content.streamProvider
import io.ktor.server.application.ApplicationCall
import io.ktor.server.application.call
import io.ktor.server.application.install
import io.ktor.server.cio.CIO
import io.ktor.server.engine.ApplicationEngine
import io.ktor.server.engine.embeddedServer
import io.ktor.server.request.receiveMultipart
import io.ktor.server.response.respondBytes
import io.ktor.server.response.respondFile
import io.ktor.server.response.respondText
import io.ktor.server.routing.get
import io.ktor.server.routing.post
import io.ktor.server.routing.routing
import io.ktor.server.websocket.WebSockets
import io.ktor.server.websocket.webSocket
import io.ktor.websocket.DefaultWebSocketSession
import io.ktor.websocket.Frame
import io.ktor.websocket.readText
import kotlinx.coroutines.channels.ClosedReceiveChannelException
import org.json.JSONObject
import java.io.ByteArrayOutputStream
import java.io.File
import java.net.URLEncoder

class ChatServer(
    private val appContext: Context,
    private val port: Int,
    private val onMessage: (ChatMessage) -> Unit
) {
    private var engine: ApplicationEngine? = null
    private val clients = mutableSetOf<DefaultWebSocketSession>()
    private val history = mutableListOf<ChatMessage>()
    private val files = mutableMapOf<String, Pair<File, String>>()

    fun start() {
        val server = embeddedServer(CIO, port = port, host = "0.0.0.0") {
            install(WebSockets) {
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
                get("/qr") {
                    val text = call.request.queryParameters["text"] ?: ""
                    val bytes = generateQrBytes(text)
                    if (bytes != null) {
                        call.respondBytes(bytes, ContentType.Image.PNG)
                    } else {
                        call.respondText("QR error", status = HttpStatusCode.InternalServerError)
                    }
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
        }
        server.start(wait = false)
        engine = server
    }

    fun stop() {
        try {
            engine?.stop(500, 2000)
        } catch (e: Exception) {
            e.printStackTrace()
        }
        engine = null
    }

    private fun generateQrBytes(text: String, size: Int = 512): ByteArray? {
        if (text.isEmpty()) return null
        return try {
            val hints = mapOf(
                EncodeHintType.MARGIN to 1,
                EncodeHintType.CHARACTER_SET to "UTF-8"
            )
            val bitMatrix = QRCodeWriter().encode(
                text,
                BarcodeFormat.QR_CODE,
                size,
                size,
                hints
            )
            val bitmap = Bitmap.createBitmap(size, size, Bitmap.Config.ARGB_8888)
            for (x in 0 until size) {
                for (y in 0 until size) {
                    bitmap.setPixel(x, y, if (bitMatrix[x, y]) android.graphics.Color.BLACK else android.graphics.Color.WHITE)
                }
            }
            val out = ByteArrayOutputStream()
            bitmap.compress(Bitmap.CompressFormat.PNG, 100, out)
            out.toByteArray()
        } catch (e: Exception) {
            e.printStackTrace()
            null
        }
    }

    private suspend fun handleWebSocket(session: DefaultWebSocketSession) {
        clients.add(session)
        println("[WS] Client connected - total ${clients.size}")
        try {
            history.takeLast(100).forEach { msg ->
                session.send(Frame.Text(messageToJson(msg)))
            }
            for (frame in session.incoming) {
                if (frame is Frame.Text) {
                    val data = JSONObject(frame.readText())
                    val action = data.optString("action", "send")

                    when (action) {
                        "edit" -> {
                            val id = data.optString("id", "")
                            val newText = data.optString("text", "")
                            val idx = history.indexOfFirst { it.id == id }
                            if (idx >= 0) {
                                val updated = history[idx].copy(text = newText, edited = true)
                                history[idx] = updated
                                onMessage(updated)
                                broadcastSuspend(updated)
                            }
                        }
                        "delete" -> {
                            val id = data.optString("id", "")
                            val idx = history.indexOfFirst { it.id == id }
                            if (idx >= 0) {
                                val updated = history[idx].copy(
                                    deleted = true,
                                    text = "",
                                    fileUrl = "",
                                    fileName = "",
                                    fileSize = 0
                                )
                                history[idx] = updated
                                onMessage(updated)
                                broadcastSuspend(updated)
                            }
                        }
                        else -> {
                            val msg = ChatMessage(
                                id = data.optString("id", java.util.UUID.randomUUID().toString()),
                                sender = data.optString("sender", "unknown"),
                                text = data.optString("text", ""),
                                timestamp = data.optLong("timestamp", System.currentTimeMillis()),
                                fileUrl = data.optString("fileUrl", ""),
                                fileName = data.optString("fileName", ""),
                                fileSize = data.optLong("fileSize", 0L)
                            )
                            history.add(msg)
                            if (history.size > 200) history.removeAt(0)
                            onMessage(msg)
                            broadcastSuspend(msg)
                        }
                    }
                }
            }
        } catch (e: ClosedReceiveChannelException) {
        } catch (e: Exception) {
            e.printStackTrace()
        } finally {
            clients.remove(session)
            println("[WS] Client disconnected - total ${clients.size}")
        }
    }

    private fun messageToJson(msg: ChatMessage): String {
        return JSONObject().apply {
            put("id", msg.id)
            put("sender", msg.sender)
            put("text", msg.text)
            put("timestamp", msg.timestamp)
            put("fileUrl", msg.fileUrl)
            put("fileName", msg.fileName)
            put("fileSize", msg.fileSize)
            put("deleted", msg.deleted)
            put("edited", msg.edited)
        }.toString()
    }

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

    private suspend fun handleUpload(call: ApplicationCall) {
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
                println("[UPLOAD] ${name ?: f.name} (${f.length()} bytes) id=$id")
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
        val id = call.parameters["id"]
        if (id == null) {
            call.respondText("Missing id", status = HttpStatusCode.BadRequest)
            return
        }

        val entry = files[id]
        if (entry == null) {
            println("[DOWNLOAD] Not found: $id")
            call.respondText("Not found", status = HttpStatusCode.NotFound)
            return
        }

        val (file, displayName) = entry
        if (!file.exists()) {
            println("[DOWNLOAD] File missing: ${file.absolutePath}")
            call.respondText("File missing", status = HttpStatusCode.NotFound)
            return
        }

        val safeName = displayName
            .replace("\"", "")
            .replace("\n", "")
            .replace("\r", "")

        try {
            call.response.headers.append(
                HttpHeaders.ContentDisposition,
                "attachment; filename=\"$safeName\"; filename*=UTF-8''${URLEncoder.encode(safeName, "UTF-8")}"
            )
            call.response.headers.append("X-Content-Type-Options", "nosniff")
            call.response.headers.append("Cache-Control", "no-cache")
            call.respondFile(file)
            println("[DOWNLOAD] Served $displayName (${file.length()} bytes) id=$id")
        } catch (e: Exception) {
            e.printStackTrace()
            call.respondText("Error: ${e.message}", status = HttpStatusCode.InternalServerError)
        }
    }
}
