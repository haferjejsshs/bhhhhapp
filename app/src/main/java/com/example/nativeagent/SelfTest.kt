package com.example.nativeagent

import android.content.Context
import org.json.JSONObject

object SelfTest {

    fun run(ctx: Context): String {
        val sb = StringBuilder()
        val okPrefix = listOf("تعذّر", "فشل", "خطأ", "لم ", "لا ", "EX:")

        fun step(title: String, block: () -> String) {
            val t0 = System.currentTimeMillis()
            val r = try { block() } catch (e: Exception) { "EX: ${e.javaClass.simpleName} ${e.message ?: ""}" }
            val ms = System.currentTimeMillis() - t0
            val ok = r.isNotBlank() && okPrefix.none { r.startsWith(it) }
            sb.append(if (ok) "✅ " else "⚠️ ").append(title).append("  (").append(ms).append(" ms)\n")
            sb.append("   ").append(r.replace("\n", " ").take(140)).append("\n")
        }

        step("calculator 12*(3+4)/7") {
            Tools.execute(ctx, "calculator", JSONObject().put("expression", "12*(3+4)/7"))
        }
        step("get_current_time") {
            Tools.execute(ctx, "get_current_time", JSONObject())
        }
        step("save_note + list_notes") {
            Tools.execute(ctx, "save_note", JSONObject().put("text", "اختبار الأدوات"))
            Tools.execute(ctx, "list_notes", JSONObject())
        }
        step("web_search") {
            Tools.execute(ctx, "web_search", JSONObject().put("query", "n8n automation").put("max_results", 3))
        }
        step("search_books") {
            Tools.execute(ctx, "search_books", JSONObject().put("query", "python").put("max_results", 2))
        }
        step("run_code python print(6*7)") {
            Tools.execute(ctx, "run_code", JSONObject().put("language", "python").put("code", "print(6*7)"))
        }
        step("browse_page example.com") {
            Tools.execute(ctx, "browse_page", JSONObject().put("url", "https://example.com"))
        }
        return sb.toString().trim()
    }
}
