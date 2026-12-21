package com.example.sendlocalfile

import org.json.JSONObject

data class ChatMessage(
    val sender: String,
    val text: String,
    val timestamp: Long,
    val isMine: Boolean = false
) {
    fun toJson(): String = JSONObject().apply {
        put("sender", sender)
        put("text", text)
        put("timestamp", timestamp)
    }.toString()

    companion object {
        fun fromJson(json: String): ChatMessage? = try {
            val o = JSONObject(json)
            ChatMessage(
                sender = o.optString("sender", "unknown"),
                text = o.optString("text", ""),
                timestamp = o.optLong("timestamp", System.currentTimeMillis())
            )
        } catch (e: Exception) {
            null
        }
    }
}