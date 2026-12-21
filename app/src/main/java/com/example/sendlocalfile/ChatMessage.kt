package com.example.sendlocalfile

import org.json.JSONObject

data class ChatMessage(
    val sender: String,
    val text: String,
    val timestamp: Long,
    val isMine: Boolean = false,
    val fileUrl: String = "",       // rỗng nếu là text
    val fileName: String = "",
    val fileSize: Long = 0L
) {
    val isFile: Boolean get() = fileUrl.isNotEmpty()

    fun toJson(): String = JSONObject().apply {
        put("sender", sender)
        put("text", text)
        put("timestamp", timestamp)
        put("fileUrl", fileUrl)
        put("fileName", fileName)
        put("fileSize", fileSize)
    }.toString()

    companion object {
        fun fromJson(json: String): ChatMessage? = try {
            val o = JSONObject(json)
            ChatMessage(
                sender = o.optString("sender", "unknown"),
                text = o.optString("text", ""),
                timestamp = o.optLong("timestamp", System.currentTimeMillis()),
                fileUrl = o.optString("fileUrl", ""),
                fileName = o.optString("fileName", ""),
                fileSize = o.optLong("fileSize", 0L)
            )
        } catch (e: Exception) {
            null
        }
    }
}
