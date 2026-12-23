package com.example.sendlocalfile

import android.content.Context
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONArray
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
     * Kiểm tra server online.
     * Chạy trên Dispatchers.IO để tránh NetworkOnMainThreadException.
     */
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
                    BufferedReader(InputStreamReader(conn.inputStream)).use { r ->
                        r.read()
                    }
                } else {
                    try {
                        conn.errorStream?.let { s ->
                            BufferedReader(InputStreamReader(s)).use { r ->
                                r.read()
                            }
                        }
                    } catch (_: Exception) {}
                }
            } catch (_: Exception) {}

            conn.disconnect()
            println("    probe $urlStr -> HTTP $code")
            code in 200..299
        } catch (e: Exception) {
            println("    probe $urlStr -> FAIL: ${e.javaClass.simpleName}: ${e.message}")
            false
        }
    }
}
