package com.example.sendlocalfile

import android.content.Context
import org.json.JSONArray
import org.json.JSONObject
import java.io.BufferedReader
import java.io.InputStreamReader
import java.net.HttpURLConnection
import java.net.URL

object SavedServers {
    private const val PREF = "saved_servers"
    private const val KEY = "list"

    fun load(context: Context): List<String> {
        val prefs = context.getSharedPreferences(PREF, Context.MODE_PRIVATE)
        val raw = prefs.getString(KEY, "[]") ?: "[]"
        return try {
            val arr = JSONArray(raw)
            (0 until arr.length()).map { arr.getString(it) }
        } catch (e: Exception) {
            emptyList()
        }
    }

    fun save(context: Context, list: List<String>) {
        val prefs = context.getSharedPreferences(PREF, Context.MODE_PRIVATE)
        prefs.edit().putString(KEY, JSONArray(list).toString()).apply()
    }

    fun add(context: Context, url: String) {
        val cur = load(context).toMutableList()
        if (!cur.contains(url)) {
            cur.add(0, url)
            if (cur.size > 10) cur.removeAt(cur.size - 1)
            save(context, cur)
        }
    }

    fun remove(context: Context, url: String) {
        val cur = load(context).toMutableList()
        cur.remove(url)
        save(context, cur)
    }

    /**
     * Kiểm tra server có online không bằng cách GET /api/info với timeout ngắn.
     * Chạy trên background thread (gọi từ coroutine).
     */
    suspend fun checkOnline(url: String): Boolean {
        return try {
            val base = url.trimEnd('/')
            val conn = URL("$base/api/info").openConnection() as HttpURLConnection
            conn.requestMethod = "GET"
            conn.connectTimeout = 1500
            conn.readTimeout = 1500
            conn.connect()
            val code = conn.responseCode
            conn.disconnect()
            code in 200..299
        } catch (e: Exception) {
            false
        }
    }
}
