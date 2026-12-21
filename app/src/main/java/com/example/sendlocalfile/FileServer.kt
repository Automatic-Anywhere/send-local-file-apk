package com.example.sendlocalfile

import android.content.Context
import android.net.Uri
import android.provider.OpenableColumns
import fi.iki.elonen.NanoHTTPD
import java.io.File
import java.io.FileInputStream

class FileServer(
    port: Int,
    private val files: List<SharedFile>
) : NanoHTTPD(port) {

    data class SharedFile(val name: String, val file: File, val size: Long)

    override fun serve(session: IHTTPSession): Response {
        val uri = session.uri ?: "/"

        return when {
            uri == "/" -> serveIndex()
            uri.startsWith("/file/") -> serveFile(uri.removePrefix("/file/"))
            else -> newFixedLengthResponse(
                Response.Status.NOT_FOUND, MIME_PLAINTEXT, "Not found"
            )
        }
    }

    private fun serveIndex(): Response {
        val html = buildString {
            append("<html><head><meta charset='utf-8'>")
            append("<meta name='viewport' content='width=device-width,initial-scale=1'>")
            append("<title>Send Local File</title>")
            append("<style>body{font-family:sans-serif;padding:20px;max-width:600px;margin:auto}")
            append("a{display:block;padding:12px;margin:8px 0;background:#f0f0f0;")
            append("border-radius:8px;text-decoration:none;color:#333}")
            append("a:hover{background:#e0e0e0}small{color:#666}</style></head><body>")
            append("<h2>📁 Files</h2>")
            if (files.isEmpty()) {
                append("<p>No files shared.</p>")
            } else {
                files.forEachIndexed { i, f ->
                    val sizeKb = f.size / 1024
                    append("<a href='/file/$i'>${f.name} ")
                    append("<small>(${sizeKb} KB)</small></a>")
                }
            }
            append("</body></html>")
        }
        return newFixedLengthResponse(
            Response.Status.OK, "text/html; charset=utf-8", html
        )
    }

    private fun serveFile(idStr: String): Response {
        val idx = idStr.toIntOrNull() ?: return newFixedLengthResponse(
            Response.Status.BAD_REQUEST, MIME_PLAINTEXT, "Bad id"
        )
        val shared = files.getOrNull(idx) ?: return newFixedLengthResponse(
            Response.Status.NOT_FOUND, MIME_PLAINTEXT, "File not found"
        )

        val response = newChunkedResponse(
            Response.Status.OK,
            "application/octet-stream",
            FileInputStream(shared.file)
        )
        response.addHeader("Content-Disposition", "attachment; filename=\"${shared.name}\"")
        response.addHeader("Content-Length", shared.size.toString())
        return response
    }

    companion object {
        /** Copy nội dung Uri ra file tạm, trả về SharedFile */
        fun copyToCache(context: Context, uri: Uri): SharedFile? {
            return try {
                val name = queryName(context, uri) ?: "file_${System.currentTimeMillis()}"
                val outFile = File(context.cacheDir, "share_${System.currentTimeMillis()}_${name.replace("/", "_")}")
                context.contentResolver.openInputStream(uri)?.use { input ->
                    outFile.outputStream().use { output -> input.copyTo(output) }
                }
                SharedFile(name, outFile, outFile.length())
            } catch (e: Exception) {
                e.printStackTrace()
                null
            }
        }

        private fun queryName(context: Context, uri: Uri): String? {
            var name: String? = null
            context.contentResolver.query(uri, null, null, null, null)?.use { cursor ->
                val idx = cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME)
                if (idx >= 0 && cursor.moveToFirst()) name = cursor.getString(idx)
            }
            return name
        }
    }
}