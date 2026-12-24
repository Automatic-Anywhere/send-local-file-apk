package com.example.sendlocalfile

import org.json.JSONObject

data class ChatMessage(
    val id: String = "",
    val sender: String,
    val text: String,
    val timestamp: Long,
    val isMine: Boolean = false,
    val fileUrl: String = "",
    val fileName: String = "",
    val fileSize: Long = 0L,
    val deleted: Boolean = false,
    val edited: Boolean = false
) {
    val isFile: Boolean get() = fileUrl.isNotEmpty()

    fun toJson(): String = JSONObject().apply {
        put("id", id)
        put("sender", sender)
        put("text", text)
        put("timestamp", timestamp)
        put("fileUrl", fileUrl)
        put("fileName", fileName)
        put("fileSize", fileSize)
        put("deleted", deleted)
        put("edited", edited)
    }.toString()

    companion object {
        fun fromJson(json: String): ChatMessage? = try {
            val o = JSONObject(json)
            ChatMessage(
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
        } catch (e: Exception) {
            null
        }
    }
}
