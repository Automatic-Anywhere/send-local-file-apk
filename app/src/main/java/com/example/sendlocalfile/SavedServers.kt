package com.example.sendlocalfile

import android.content.Context
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.io.BufferedReader
import java.io.InputStreamReader
import java.net.HttpURLConnection
import java.net.URL

sealed class SavedServerData {
    data class Full(val name: String, val url: String)
}

object SavedServers {
    private const val PREF = "saved_servers"
    private const val KEY = "list"

    /** Load danh sách server (name + url) */
    fun load(context: Context): List<ServerEntry> {
        val prefs = context.getSharedPreferences(PREF, Context.MODE_PRIVATE)
        val raw = prefs.getString(KEY, "[]") ?: "[]"
        return try {
            val arr = JSONArray(raw)
            val result = mutableListOf<ServerEntry>()
            for (i in 0 until arr.length()) {
                val item = arr.get(i)
                if (item is JSONObject) {
                    // Format mới: {name, url}
                    val name = item.optString("name", "")
                    val url = item.optString("url", "")
                    if (url.isNotEmpty()) {
                        result.add(ServerEntry(name.ifEmpty { url }, url))
                    }
                } else if (item is String) {
                    // Format cũ: chỉ có URL string → chuyển thành name=url
                    if (item.isNotEmpty()) {
                        result.add(ServerEntry(item, item))
                    }
                }
            }
            result
        } catch (e: Exception) {
            emptyList()
        }
    }

    fun save(context: Context, list: List<ServerEntry>) {
        val prefs = context.getSharedPreferences(PREF, Context.MODE_PRIVATE)
        val arr = JSONArray()
        list.forEach { e ->
            arr.put(JSONObject().apply {
                put("name", e.name)
                put("url", e.url)
            })
        }
        prefs.edit().putString(KEY, arr.toString()).apply()
    }

    fun add(context: Context, url: String, name: String? = null) {
        val cur = load(context).toMutableList()
        val finalName = (name ?: "").trim().ifEmpty { url }
        val existing = cur.indexOfFirst { it.url == url }
        if (existing >= 0) {
            // Đã có → update tên
            cur[existing] = ServerEntry(finalName, url)
        } else {
            cur.add(0, ServerEntry(finalName, url))
            if (cur.size > 10) cur.removeAt(cur.size - 1)
        }
        save(context, cur)
    }

    fun remove(context: Context, url: String) {
        val cur = load(context).toMutableList()
        cur.removeAll { it.url == url }
        save(context, cur)
    }

    fun rename(context: Context, url: String, newName: String) {
        val cur = load(context).toMutableList()
        val idx = cur.indexOfFirst { it.url == url }
        if (idx >= 0) {
            cur[idx] = cur[idx].copy(name = newName.trim().ifEmpty { url })
            save(context, cur)
        }
    }

    suspend fun checkOnline(url: String): Boolean {
        return withContext(Dispatchers.IO) {
            val base = url.trim().trimEnd('/')
            println("[checkOnline] Testing $base")
            if (probe("$base/api/info")) {
                println("[checkOnline] $base -> ONLINE (/api/info)")
                return@withContext true
            }
            if (probe("$base/")) {
                println("[checkOnline] $base -> ONLINE (/)")
                return@withContext true
            }
            println("[checkOnline] $base -> OFFLINE")
            false
        }
    }

    private fun probe(urlStr: String): Boolean {
        return try {
            val conn = URL(urlStr).openConnection() as HttpURLConnection
            conn.requestMethod = "GET"
            conn.connectTimeout = 3000
            conn.readTimeout = 3000
            conn.instanceFollowRedirects = true
            conn.connect()
            val code = conn.responseCode
            try {
                if (code in 200..299) {
                    BufferedReader(InputStreamReader(conn.inputStream)).use { r -> r.read() }
                } else {
                    try {
                        conn.errorStream?.let { s ->
                            BufferedReader(InputStreamReader(s)).use { r -> r.read() }
                        }
                    } catch (_: Exception) {}
                }
            } catch (_: Exception) {}
            conn.disconnect()
            code in 200..299
        } catch (e: Exception) {
            println("    probe $urlStr -> FAIL: ${e.javaClass.simpleName}: ${e.message}")
            false
        }
    }
}

data class ServerEntry(val name: String, val url: String)
