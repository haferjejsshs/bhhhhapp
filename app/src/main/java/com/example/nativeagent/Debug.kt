package com.example.nativeagent

import android.content.Context
import java.io.File
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

object Debug {
    private const val FILE = "debug.log"

    fun log(ctx: Context, tag: String, msg: String) {
        if (!Prefs.isDebug(ctx)) return
        try {
            val f = File(ctx.applicationContext.filesDir, FILE)
            if (f.length() > 400000) f.delete()
            val ts = SimpleDateFormat("HH:mm:ss.SSS", Locale.US).format(Date())
            f.appendText(ts + " [" + tag + "] " + msg + "\n")
        } catch (e: Exception) { }
    }

    fun read(ctx: Context): String {
        return try {
            val f = File(ctx.applicationContext.filesDir, FILE)
            if (!f.exists()) "" else f.readText()
        } catch (e: Exception) { "" }
    }

    fun clear(ctx: Context) {
        try { File(ctx.applicationContext.filesDir, FILE).delete() } catch (e: Exception) { }
    }
}
