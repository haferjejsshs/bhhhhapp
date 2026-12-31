package com.example.nativeagent

import android.content.Context
import org.json.JSONArray
import org.json.JSONObject
import java.util.UUID

object Sessions {
    class Session(val id: String, var title: String, val history: JSONArray, val steps: JSONArray = JSONArray())

    private const val F = "sessions_prefs"
    private fun sp(c: Context) = c.getSharedPreferences(F, Context.MODE_PRIVATE)

    val running = java.util.Collections.synchronizedSet(HashSet<String>())

    fun all(ctx: Context): MutableList<Session> {
        val raw = sp(ctx).getString("list", null) ?: return mutableListOf()
        val out = mutableListOf<Session>()
        try {
            val arr = JSONArray(raw)
            for (i in 0 until arr.length()) {
                val o = arr.getJSONObject(i)
                out.add(Session(o.getString("id"), o.optString("title", "محادثة"), o.optJSONArray("history") ?: JSONArray(), o.optJSONArray("steps") ?: JSONArray()))
            }
        } catch (e: Exception) { }
        return out
    }

    fun saveAll(ctx: Context, list: List<Session>) {
        val arr = JSONArray()
        for (s in list) {
            arr.put(JSONObject().put("id", s.id).put("title", s.title).put("history", s.history).put("steps", s.steps))
        }
        sp(ctx).edit().putString("list", arr.toString()).apply()
    }

    fun currentId(ctx: Context): String? = sp(ctx).getString("current", null)
    fun setCurrent(ctx: Context, id: String) = sp(ctx).edit().putString("current", id).apply()

    fun create(ctx: Context): Session {
        val s = Session(UUID.randomUUID().toString().take(8), "محادثة جديدة", JSONArray())
        val list = all(ctx)
        list.add(0, s)
        saveAll(ctx, list)
        setCurrent(ctx, s.id)
        return s
    }

    fun ensure(ctx: Context): Session {
        val list = all(ctx)
        if (list.isEmpty()) {
            // migrate old single history if present
            val old = Prefs.getHistory(ctx)
            val s = Session(UUID.randomUUID().toString().take(8), titleFrom(old), old)
            list.add(s)
            saveAll(ctx, list)
            setCurrent(ctx, s.id)
            return s
        }
        val cur = currentId(ctx)
        return list.firstOrNull { it.id == cur } ?: list[0].also { setCurrent(ctx, it.id) }
    }

    fun save(ctx: Context, session: Session) {
        val list = all(ctx)
        val idx = list.indexOfFirst { it.id == session.id }
        if (idx >= 0) list[idx] = session else list.add(0, session)
        saveAll(ctx, list)
    }

    fun delete(ctx: Context, id: String) {
        val list = all(ctx)
        list.removeAll { it.id == id }
        saveAll(ctx, list)
    }

    fun titleFrom(history: JSONArray): String {
        for (i in 0 until history.length()) {
            val c = history.optJSONObject(i) ?: continue
            if (c.optString("role") == "user") {
                val parts = c.optJSONArray("parts") ?: continue
                if (parts.length() > 0 && parts.getJSONObject(0).has("text")) {
                    val t = parts.getJSONObject(0).optString("text").trim()
                    if (t.isNotEmpty()) return t.take(28)
                }
            }
        }
        return "محادثة جديدة"
    }
}
