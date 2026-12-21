package com.example.sendlocalfile

import android.content.Context
import org.json.JSONArray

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
            cur.add(0, url) // mới nhất lên đầu
            if (cur.size > 10) cur.removeAt(cur.size - 1)
            save(context, cur)
        }
    }

    fun remove(context: Context, url: String) {
        val cur = load(context).toMutableList()
        cur.remove(url)
        save(context, cur)
    }
}