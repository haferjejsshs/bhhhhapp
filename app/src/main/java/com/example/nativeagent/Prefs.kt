package com.example.nativeagent

import android.content.Context
import org.json.JSONArray

object Prefs {
    private const val F = "native_agent_prefs"
    private const val K_KEY = "gemini_key"
    private const val K_MODEL = "gemini_model"
    private const val K_HISTORY = "history"
    private const val K_NOTES = "notes"
    private const val K_SERPER = "serper_key"
    private const val K_TG_TOKEN = "tg_token"
    private const val K_TG_CHAT = "tg_chat"
    private const val K_WA_PHONE = "wa_phone"
    private const val K_WA_KEY = "wa_key"
    private const val K_GH_TOKEN = "gh_token"
    private const val K_GH_REPO = "gh_repo"
    private const val K_LAST_FILE = "last_file_uri"
    private const val K_PROJECT_FILES = "project_files"
    private const val K_GL_TOKEN = "gl_token"
    private const val K_GL_PROJECT = "gl_project"
    private const val K_CI_URL = "ci_url"
    private const val K_CI_TOKEN = "ci_token"
    const val DEFAULT_MODEL = "gemini-3.5-flash-lite"
    const val OLD_DEFAULT_MODEL = "gemini-3.5-flash-lite"
    private const val K_DEBUG = "debug_mode"

    private fun sp(c: Context) = c.getSharedPreferences(F, Context.MODE_PRIVATE)

    fun getKey(c: Context): String? {
        val enc = sp(c).getString(K_KEY, null) ?: return null
        return Secret.decrypt(enc)
    }

    fun setKey(c: Context, key: String) {
        val enc = Secret.encrypt(key) ?: return
        sp(c).edit().putString(K_KEY, enc).apply()
    }

    fun clearKey(c: Context) = sp(c).edit().remove(K_KEY).apply()

    private const val K_GROQ_KEY = "groq_key"
    private const val K_GROQ_MODEL = "groq_model"
    private const val K_PROVIDER = "provider"
    const val DEFAULT_GROQ_MODEL = "llama-3.3-70b-versatile"

    fun getGroqKey(c: Context): String? = getSecret(c, K_GROQ_KEY)
    fun setGroqKey(c: Context, k: String) = setSecret(c, K_GROQ_KEY, k)
    fun getGroqModel(c: Context): String = sp(c).getString(K_GROQ_MODEL, null) ?: DEFAULT_GROQ_MODEL
    fun setGroqModel(c: Context, m: String) = sp(c).edit().putString(K_GROQ_MODEL, m).apply()
    fun getProvider(c: Context): String = sp(c).getString(K_PROVIDER, "gemini") ?: "gemini"
    fun setProvider(c: Context, p: String) = sp(c).edit().putString(K_PROVIDER, p).apply()
    fun activeKey(c: Context): String? = if (getProvider(c) == "groq") getGroqKey(c) else getKey(c)
    fun activeModel(c: Context): String = if (getProvider(c) == "groq") getGroqModel(c) else getModel(c)

    fun isDebug(c: Context): Boolean = sp(c).getBoolean(K_DEBUG, false)
    fun setDebug(c: Context, v: Boolean) = sp(c).edit().putBoolean(K_DEBUG, v).apply()

    fun getModel(c: Context): String = sp(c).getString(K_MODEL, null) ?: DEFAULT_MODEL
    fun setModel(c: Context, m: String) = sp(c).edit().putString(K_MODEL, m).apply()

    fun getHistory(c: Context): JSONArray {
        val s = sp(c).getString(K_HISTORY, null) ?: return JSONArray()
        return try { JSONArray(s) } catch (e: Exception) { JSONArray() }
    }

    fun saveHistory(c: Context, arr: JSONArray) {
        sp(c).edit().putString(K_HISTORY, arr.toString()).apply()
    }

    fun clearHistory(c: Context) = sp(c).edit().remove(K_HISTORY).apply()

    private fun getSecret(c: Context, k: String): String? {
        val enc = sp(c).getString(k, null) ?: return null
        return Secret.decrypt(enc)
    }

    private fun setSecret(c: Context, k: String, v: String) {
        if (v.isEmpty()) sp(c).edit().remove(k).apply()
        else Secret.encrypt(v)?.let { sp(c).edit().putString(k, it).apply() }
    }

    fun getSerper(c: Context): String? = getSecret(c, K_SERPER)
    fun setSerper(c: Context, v: String) = setSecret(c, K_SERPER, v.trim())

    fun getTgToken(c: Context): String? = getSecret(c, K_TG_TOKEN)
    fun setTgToken(c: Context, v: String) = setSecret(c, K_TG_TOKEN, v.trim())

    fun getTgChat(c: Context): String = sp(c).getString(K_TG_CHAT, "") ?: ""
    fun setTgChat(c: Context, v: String) = sp(c).edit().putString(K_TG_CHAT, v.trim()).apply()

    fun getWaPhone(c: Context): String = sp(c).getString(K_WA_PHONE, "") ?: ""
    fun setWaPhone(c: Context, v: String) = sp(c).edit().putString(K_WA_PHONE, v.trim()).apply()

    fun getWaKey(c: Context): String? = getSecret(c, K_WA_KEY)
    fun setWaKey(c: Context, v: String) = setSecret(c, K_WA_KEY, v.trim())

    fun getGhToken(c: Context): String? = getSecret(c, K_GH_TOKEN)
    fun setGhToken(c: Context, v: String) = setSecret(c, K_GH_TOKEN, v.trim())

    fun getGhRepo(c: Context): String = sp(c).getString(K_GH_REPO, "") ?: ""
    fun setGhRepo(c: Context, v: String) = sp(c).edit().putString(K_GH_REPO, v.trim()).apply()

    fun getLastFileUri(c: Context): String = sp(c).getString(K_LAST_FILE, "") ?: ""
    fun setLastFileUri(c: Context, v: String) = sp(c).edit().putString(K_LAST_FILE, v).apply()

    fun getCiUrl(c: Context): String = sp(c).getString(K_CI_URL, "") ?: ""
    fun setCiUrl(c: Context, v: String) = sp(c).edit().putString(K_CI_URL, v.trim()).apply()
    fun getCiToken(c: Context): String? = getSecret(c, K_CI_TOKEN)
    fun setCiToken(c: Context, v: String) = setSecret(c, K_CI_TOKEN, v.trim())

    fun getGlToken(c: Context): String? = getSecret(c, K_GL_TOKEN)
    fun setGlToken(c: Context, v: String) = setSecret(c, K_GL_TOKEN, v.trim())
    fun getGlProject(c: Context): String = sp(c).getString(K_GL_PROJECT, "") ?: ""
    fun setGlProject(c: Context, v: String) = sp(c).edit().putString(K_GL_PROJECT, v.trim()).apply()

    fun getProjectFiles(c: Context): JSONArray {
        val s = sp(c).getString(K_PROJECT_FILES, null) ?: return JSONArray()
        return try { JSONArray(s) } catch (e: Exception) { JSONArray() }
    }

    fun addProjectFile(c: Context, path: String, content: String) {
        val arr = getProjectFiles(c)
        // replace same path if exists
        for (i in 0 until arr.length()) {
            val o = arr.optJSONObject(i) ?: continue
            if (o.optString("path") == path) { arr.remove(i); break }
        }
        arr.put(org.json.JSONObject().put("path", path).put("content", content))
        sp(c).edit().putString(K_PROJECT_FILES, arr.toString()).apply()
    }

    fun clearProjectFiles(c: Context) = sp(c).edit().remove(K_PROJECT_FILES).apply()

    fun getNotes(c: Context): JSONArray {
        val s = sp(c).getString(K_NOTES, null) ?: return JSONArray()
        return try { JSONArray(s) } catch (e: Exception) { JSONArray() }
    }

    fun saveNotes(c: Context, arr: JSONArray) {
        sp(c).edit().putString(K_NOTES, arr.toString()).apply()
    }
}
