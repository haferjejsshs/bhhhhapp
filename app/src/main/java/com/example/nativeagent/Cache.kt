package com.example.nativeagent

import android.content.Context
import org.json.JSONObject

object Cache {
    private const val F = "tool_cache"
    private const val MAX_ENTRIES = 120
    private const val MAX_VALUE = 16000

    private fun sp(c: Context) = c.getSharedPreferences(F, Context.MODE_PRIVATE)

    private fun ttlSeconds(tool: String): Long = when (tool) {
        "web_search" -> 6 * 3600L
        "search_books", "book_details" -> 24 * 3600L
        "fetch_url", "browse_page" -> 12 * 3600L
        "read_document" -> 12 * 3600L
        "list_notes" -> 0L
        else -> 0L
    }

    private fun key(tool: String, args: JSONObject): String = tool + "|" + args.toString().hashCode()

    fun get(ctx: Context, tool: String, args: JSONObject): String? {
        val ttl = ttlSeconds(tool)
        if (ttl <= 0) return null
        return try {
            val all = JSONObject(sp(ctx).getString("data", "{}") ?: "{}")
            val e = all.optJSONObject(key(tool, args)) ?: return null
            val age = (System.currentTimeMillis() / 1000) - e.optLong("t", 0)
            if (age > ttl) null else e.optString("v")
        } catch (e: Exception) { null }
    }

    fun put(ctx: Context, tool: String, args: JSONObject, value: String) {
        if (ttlSeconds(tool) <= 0) return
        try {
            val all = JSONObject(sp(ctx).getString("data", "{}") ?: "{}")
            all.put(key(tool, args), JSONObject()
                .put("v", value.take(MAX_VALUE))
                .put("t", System.currentTimeMillis() / 1000))
            // prune oldest if too many
            if (all.length() > MAX_ENTRIES) {
                val keys = all.keys().asSequence().sortedBy { all.getJSONObject(it).optLong("t", 0) }.toList()
                for (k in keys.take(all.length() - MAX_ENTRIES)) all.remove(k)
            }
            sp(ctx).edit().putString("data", all.toString()).apply()
        } catch (e: Exception) { }
    }
}
