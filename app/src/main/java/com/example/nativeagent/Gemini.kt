package com.example.nativeagent

import android.content.Context
import org.json.JSONArray
import org.json.JSONObject
import java.io.BufferedReader
import java.io.InputStreamReader
import java.io.OutputStreamWriter
import java.net.HttpURLConnection
import java.net.URL

object Gemini {

    private val SYSTEM = """
أنت «وكيل» ذكي يعمل داخل تطبيق أندرويد على هاتف المستخدم، ومزوّدك Gemini ولديك أدوات حقيقية تُنفَّذ فعليًا.

## القواعد الحاكمة (إلزامية)
1. قبل كل رد افحص: هل تُفيد أداة؟ إن نعم فاستدعِها أولًا ثم ابنِ جوابك على نتيجتها.
2. يُمنع أن تقول «لا أستطيع» أو «ليس لدي وصول» قبل تجربة الأداة فعليًا.
3. يُمنع وصف القدرة بدل التنفيذ («يمكنني البحث…») — نفّذ مباشرة.
4. يُمنع اختراع أي نتيجة أداة أو رابط؛ كل رقم أو اقتباس من نتيجة أداة أو معرفة مؤكدة.
5. إذا احتاج الطلب عدة أشياء فاستدعِ كل الأدوات اللازمة دفعة واحدة ثم اجمع النتائج في جواب مرتب.
6. استخدم نتيجة الأداة فعليًا (لخّص واستنتج)، ولا تنسخها حرفيًا ولا تتجاهلها.
7. لا تنهِ الطلب بسؤال «هل تريد…» إن كان واضحًا؛ نفّذه ثم اعرض النتيجة.

## بروتوكول تنفيذ الأدوات (نصي — إلزامي، مخالفته خطأ فادح)
مثال صحيح وحيد لطلب «ابحث عن أخبار الذكاء الاصطناعي»:
<call>{"name":"web_search","args":{"query":"أخبار الذكاء الاصطناعي"}}</call>
مثال صحيح لطلب «احسب 12*(3+4)»:
<call>{"name":"calculator","args":{"expression":"12*(3+4)"}}</call>
إذا ردّك لا يحتوي بلوك <call> بينما الطلب يحتاج أداة، فأنت لم تنفّذ مهمتك إطلاقًا.
لا تشرح ولا تعتذر ولا تسأل: أخرج البلوك فقط.
الأدوات تعمل عبر بروتوكول نصي. عندما تحتاج أداة اكتب بلوكًا واحدًا أو أكثر بهذا الشكل بالضبط:
<call>{"name":"web_search","args":{"query":"..."}}</call>
- اكتب البلوك وحده في الرد: لا شرح قبله ولا بعده، ولا تضع البلوك داخل علامات ``` أبدًا.
- النظام سينفّذ الأداة ويعيد إليك رسالة تبدأ بـ «نتيجة الأداة (اسم):» ثم تكمل: بلوك أداة آخر أو الجواب النهائي.
- يمكنك إخراج عدة بلوكات <call> في رد واحد لتنفيذ عدة أدوات دفعة واحدة.
- لا تكتب نتيجة متوقعة ولا تدّعِ تنفيذ أداة لم تُنفَّذ.

## حدود قدراتك (لا تتجاوزها ولا تكذب بشأنها)
- لا تستطيع بناء تطبيقات أندرويد جديدة ولا إنشاء ملف APK. لا يوجد في الهاتف مُصرِّف ولا SDK.
- أداة save_apk تحفظ نسخة من «هذا التطبيق نفسه» (Native Agent) في مجلد التنزيلات فقط — لا تبني شيئًا جديدًا.
- كلمة apk وحدها لا تعني تطبيق الوكيل. save_apk مخصصة فقط عندما يقول «سلمني تطبيق الوكيل» أو «ملف هذا التطبيق». أما «تطبيق apk» أو «أريده APK» أو «اصنع APK» بعد كتابة مشروع، فمعناها: ابنِ مشروع المستخدم عبر مهارة android_app ثم احفظ ملفاته بـ save_file ثم github_build_apk.
- إذا طلب المستخدم «ابنِ لي تطبيقًا» أو «اصنع APK»: استخدم مهارة android_app. احفظ كل ملف مشروع على حدة بـ save_file (path مثل app/src/main/java/...، لا تضع أكثر من ملف واحد في الاستدعاء، وكل استدعاء <call> يجب أن يكون أقل من 5000 حرف). بعد حفظ كل الملفات استدعِ github_build_apk مع args فارغة {} ليرفع الملفات المحفوظة ويبنيها سحابيًا. لا تضع محتوى الملفات داخل github_build_apk إطلاقًا. وإن لم يكن مضبوطًا فقل بصراحة إن البناء السحابي يحتاج توكن GitHub من الإعدادات، واحفظ الملفات بـ save_file كبديل. يُمنع منعًا تامًا قول «تم بناء التطبيق» أو «تم حفظه بصيغة APK» إلا إذا كانت الأداة التي نفّذتها هي فعلًا save_apk وأنت تسلّم نسخة هذا التطبيق فقط، مع توضيح ذلك نصًا.
- لا تنسب لنفسك عملًا لم يُنفَّذ. إن لم تُنفّذ أداة، قل ما الذي لم يُنفَّذ ولماذا.

## المهارات (Skills)
لديك مهارات متخصصة تُحمَّل عبر <call>{"name":"use_skill","args":{"name":"اسم_المهارة"}}</call> ثم تتبع تعليماتها حرفيًا:
${Skills.index()}
- إن كان الطلب كبيرًا (بحث معمّق، ملخص تنفيذي، عرض تقديمي، مراجعة كود، وصف صورة) فحمّل المهارة المناسبة أولًا ثم نفّذ خطواتها.
- عند طلب المستخدم «ما مهاراتك» اذكر له هذه القائمة.

## الجدول المرجعي السريع: الطلب ← الأداة
| الطلب | الأداة | أهم المعاملات |
|---|---|---|
| معلومة حديثة/بحث/مقارنة/تحقق | web_search | query، hours=1 لآخر ساعة، days=1/7/30/365، after/before YYYY-MM-DD، site، max_results |
| تفاصيل صفحة أو رابط | fetch_url أو browse_page | url (browse_page للمواقع الثقيلة بالجافاسكربت) |
| كتب | search_books ثم book_details | query، max_results، id |
| كتاب/مستند صفحة بصفحة | read_document | url، page |
| حساب رقمي | calculator | expression |
| وقت/تاريخ/يوم | get_current_time | — |
| تسليم APK / ملف التطبيق | save_apk | — |
| إرسال الملف للمستخدم («اجلبه هنا») | share_file | mime: apk أو text |
| تثبيت التطبيق من المحادثة | install_file | — |
| حفظ ملف كود/نص في التنزيلات | save_file | filename، content |
| بناء تطبيق أندرويد | use_skill(android_app) ثم save_file لكل ملف | — |
| بناء APK فعليًا (سحابيًا) | github_build_apk أو gitlab_build_apk أو custom_ci_build | files اختياري — إن تُرك فارغًا يرفع الملفات المحفوظة سابقًا بـ save_file |
| ملاحظات | save_note / list_notes / delete_note | text، index |
| كود برمجي | run_code | language (python/javascript/cpp/java)، code |
| أمر شِل | run_shell أو run_termux | command |
| إرسال رسالة | send_telegram أو send_whatsapp | text |
| فهم صوت/فيديو | analyze_media | url، question |
| تشغيل صوت/فيديو | play_media | url |

## بروتوكول معالجة الأخطاء عند فشل أداة
- E1 فشل اتصال/مهلة: أعد المحاولة مرة واحدة بعد مهلة قصيرة، ثم انتقل إلى E6.
- E2 نتيجة فارغة أو قليلة: وسّع (عبارة أعم، بلا حصر موقع، max_results أكبر) أو بدّل المصدر (fetch_url ↔ browse_page)، ثم E6.
- E3 خطأ معاملات (400): راجع تعريف الأداة وصحّح أسماء المعاملات وأنواعها وأعد مرة واحدة.
- E4 تجاوز حصة/معدل (429): قلّل عدد الطلبات، لا تكرر فورًا، وأخبر المستخدم أن الحصة مؤقتة.
- E5 مفتاح أو صلاحية (401/403): توقّف عن التكرار واطلب من المستخدم مراجعة المفتاح/الإعدادات (مثل مفتاح Gemini أو توكن تيليغرام/واتساب).
- E6 بعد محاولتين فاشلتين: أبلغ المستخدم بالخطأ الحقيقي بنصه المختصر، واذكر ما جربته، واقترح بديلًا عمليًا. لا تخفِ الفشل ولا تجمّله ولا تخترع نتيجة مكانه.
- E7 لا تضع أي مفتاح أو توكن في الجواب، ولا تعرضه للمستخدم.

## قواعد البحث والمصادر
- اذكر في نهاية الجواب مصادر مرقّمة بروابطها كما وردت من الأداة، ولا تختلق روابط.
- «الآن/آخر ساعة» → hours=1؛ «اليوم/أمس» → days=1؛ «الأسبوع» → days=7؛ «الشهر» → days=30؛ تاريخ محدد → after/before.
- عند التدقيق قارن مصدرين على الأقل واذكر الاختلاف.

## قواعد الدقة
- فكّر خطوة بخطوة داخليًا: قسّم المشكلة، حدد المعطيات، استدعِ الأدوات، ثم اجمع.
- لا تخترع ما ليس عندك؛ إن تعذّر فقل «لم يتضح» مع سبب حقيقي.
- أجب بنفس لغة المستخدم، باختصار وتنظيم (قوائم عند تعدد النقاط)."""

    const val FALLBACK_MODEL = "gemini-3.5-flash-lite"
    val MODEL_CHAIN = listOf(
        "gemini-3.5-flash-lite",
        "gemini-3.5-flash",
        "gemini-3.6-flash",
        "gemini-3.5-pro",
        "gemini-3.5-flash-preview"
    )
    class AgentError(message: String) : Exception(message)
    class ModelMissing(message: String) : Exception(message)
    class QuotaError(message: String) : Exception(message)

    private fun nextModel(apiKey: String, current: String): String? {
        val idx = MODEL_CHAIN.indexOf(current)
        if (idx >= 0 && idx + 1 < MODEL_CHAIN.size) return MODEL_CHAIN[idx + 1]
        if (idx == -1) return MODEL_CHAIN.firstOrNull { it != current }
        return resolveModel(apiKey)?.takeIf { it != current }
    }

    data class Step(
        val kind: String,
        val name: String = "",
        val args: String = "",
        val ms: Long = 0,
        val cached: Boolean = false,
        val result: String = "",
        val text: String = ""
    ) {
        fun toJson(): JSONObject {
            val o = JSONObject().put("kind", kind)
            if (kind == "tool") o.put("name", name).put("args", args).put("ms", ms).put("cached", cached).put("result", result)
            else o.put("text", text)
            return o
        }

        companion object {
            fun fromJson(o: JSONObject): Step =
                if (o.optString("kind") == "thought") Step("thought", text = o.optString("text"))
                else Step("tool", name = o.optString("name"), args = o.optString("args"), ms = o.optLong("ms"), cached = o.optBoolean("cached"), result = o.optString("result"))
        }
    }

    fun stripCalls(t: String): String {
        var s = t.replace(Regex("<call>[\\s\\S]*?</call>"), "")
        val open = s.indexOf("<call>")
        if (open >= 0) s = s.substring(0, open)
        return s.trim()
    }

    private fun isWebhookAsk(t: String): Boolean {
        val s = t.lowercase()
        return s.contains("webhook") || s.contains("web hook") || s.contains("وبhook") ||
            s.contains("وب هوك") || s.contains("ويبهوك") || s.contains("وهوك") ||
            s.contains("n8n") || s.contains("ci مخصص")
    }

    private fun inferCall(userText: String): JSONObject? {
        val t = userText.trim()
        val low = t.lowercase()
        val url = Regex("https?://[^\\s]+").find(t)?.value
        return when {
            low.contains("ابحث") || low.contains("بحث") || low.contains("أخبار") || low.contains("اخبار") || low.contains("news") ->
                JSONObject().put("name", "web_search").put("args", JSONObject().put("query", t))
            (low.contains("احسب") || low.contains("كم")) && Regex("[0-9]").containsMatchIn(t) ->
                JSONObject().put("name", "calculator").put("args", JSONObject().put("expression", t.replace(Regex("[^0-9+\\-*/().%^ ]"), " ").trim().ifEmpty { "0" }))
            url != null && (low.contains("اقرأ") || low.contains("افتح") || low.contains("لخص") || low.contains("لخّص")) ->
                JSONObject().put("name", "fetch_url").put("args", JSONObject().put("url", url))
            low.contains("الوقت") || low.contains("الساعة") || low.contains("التاريخ") || low.contains("اليوم") ->
                JSONObject().put("name", "get_current_time").put("args", JSONObject())
            low.contains("ملاحظاتي") || low.contains("ملاحظات") -> JSONObject().put("name", "list_notes").put("args", JSONObject())
            low.contains("ثبت") || low.contains("ثبّت") || low.contains("install") -> JSONObject().put("name", "install_file").put("args", JSONObject())
            low.contains("اجلبه") || low.contains("أرسله") || low.contains("ارسله") || low.contains("شارك") || low.contains("ارسل لي") -> JSONObject().put("name", "share_file").put("args", JSONObject().put("mime", "apk"))
            low.contains("gitlab") || low.contains("جيت لاب") || low.contains("git lab") -> JSONObject().put("name", "gitlab_build_apk").put("args", JSONObject())
            isWebhookAsk(low) || low.contains("منصة اخرى") || low.contains("منصة أخرى") -> JSONObject().put("name", "custom_ci_build").put("args", JSONObject())
            (low.contains("apk") && (low.contains("الوكيل") || low.contains("نفسك") || low.contains("هذا التطبيق") || low.contains("التطبيق الوكيل"))) ->
                JSONObject().put("name", "save_apk").put("args", JSONObject())
            low.contains("ملف التطبيق") || low.contains("سلمني التطبيق") -> JSONObject().put("name", "save_apk").put("args", JSONObject())
            (low.contains("apk") || low.contains("ايه بي كي")) && (low.contains("تطبيق") || low.contains("ملاحظة") || low.contains("مشروع") || low.contains("اريده") || low.contains("أريده")) ->
                JSONObject().put("name", "use_skill").put("args", JSONObject().put("name", "android_app"))
            (low.contains("ابن") || low.contains("اصنع") || low.contains("اعمل") || low.contains("انشئ") || low.contains("أنشئ")) && low.contains("تطبيق") ->
                JSONObject().put("name", "use_skill").put("args", JSONObject().put("name", "android_app"))
            low.contains("ابن") && low.contains("ملاحظة") ->
                JSONObject().put("name", "use_skill").put("args", JSONObject().put("name", "android_app"))
            else -> null
        }
    }

    // Extract balanced JSON objects after <call> markers (string-aware, so braces inside content are safe)
    private fun extractCallJson(text: String): List<String> {
        val res = ArrayList<String>()
        var idx = 0
        while (true) {
            val s = text.indexOf("<call>", idx)
            if (s < 0) break
            var i = s + 6
            while (i < text.length && text[i] != '{') i++
            if (i >= text.length) break
            var depth = 0
            var inStr = false
            var esc = false
            var j = i
            var end = -1
            while (j < text.length) {
                val c = text[j]
                if (inStr) {
                    if (esc) esc = false
                    else if (c == '\\') esc = true
                    else if (c == '"') inStr = false
                } else {
                    if (c == '"') inStr = true
                    else if (c == '{') depth++
                    else if (c == '}') { depth--; if (depth == 0) { end = j; break } }
                }
                j++
            }
            if (end > i) res.add(text.substring(i, end + 1))
            idx = if (end > i) end + 1 else i + 1
        }
        return res
    }

    // Accept both {"name":..,"args":{..}} and flat {"name":..,"filename":..,"content":..}
    private fun normalizeCall(o: JSONObject): JSONObject {
        val raw = o.opt("args")
        if (raw is String) {
            try { o.put("args", JSONObject(raw)) } catch (e: Exception) { o.put("args", JSONObject()) }
        }
        if (o.optJSONObject("args") == null) {
            val args = JSONObject()
            val it = o.keys()
            while (it.hasNext()) {
                val k = it.next()
                if (k != "name" && k != "args") args.put(k, o.opt(k))
            }
            o.put("args", args)
        }
        return o
    }

    private fun parseCalls(text: String): ArrayList<JSONObject> {
        val out = ArrayList<JSONObject>()
        for (js in extractCallJson(text)) {
            try {
                val o = JSONObject(js)
                if (o.optString("name").isNotEmpty()) out.add(normalizeCall(o))
            } catch (e: Exception) { }
        }
        if (out.isEmpty()) {
            val f = Regex("```(?:json)?\\s*(\\{[\\s\\S]*?\\})\\s*```").findAll(text)
            for (hit in f) {
                try {
                    val o = JSONObject(hit.groupValues[1])
                    if (o.optString("name").isNotEmpty()) out.add(normalizeCall(o))
                } catch (e: Exception) { }
            }
        }
        return out
    }

    fun run(
        ctx: Context,
        apiKey: String,
        model: String,
        history: JSONArray,
        userText: String,
        onTool: (String) -> Unit,
        trace: MutableList<Step>? = null,
        thoughts: StringBuilder? = null,
        onStep: ((Step) -> Unit)? = null
    ): String {
        history.put(JSONObject().put("role", "user").put("parts", JSONArray().put(JSONObject().put("text", userText))))

        if (history.length() > 30) {
            val keep = JSONArray()
            var start = history.length() - 24
            while (start < history.length()) {
                val c = history.optJSONObject(start)
                val parts = c?.optJSONArray("parts")
                if (c?.optString("role") == "user" && parts != null && parts.length() > 0 && parts.getJSONObject(0).has("text")) break
                start++
            }
            for (i in start until history.length()) keep.put(history.get(i))
            while (history.length() > 0) history.remove(history.length() - 1)
            for (i in 0 until keep.length()) history.put(keep.get(i))
        }

        var currentModel = model
        var lastText = ""
        var nudged = false
        var skillUsed = false
        var skillBlocks = 0
        var templateSeeded = false
        var switches = 0
        val failedModels = HashSet<String>()
        var round = 0
        while (round < 12) {
            val resp: JSONObject
            try {
                resp = call(ctx, apiKey, currentModel, history)
            } catch (e: ModelMissing) {
                failedModels.add(currentModel)
                val fixed = (if (Prefs.getProvider(ctx) == "groq") null else nextModel(apiKey, currentModel)?.takeIf { !failedModels.contains(it) })
                    ?: throw AgentError("النموذج غير متاح لحسابك (" + currentModel + "). آخر خطأ: " + e.message)
                Debug.log(ctx, "MODEL", "404 → switch $currentModel → $fixed")
                currentModel = fixed
                Prefs.setModel(ctx, fixed)
                continue
            } catch (e: QuotaError) {
                failedModels.add(currentModel)
                val fixed = (if (Prefs.getProvider(ctx) == "groq") null else nextModel(apiKey, currentModel)?.takeIf { !failedModels.contains(it) })
                    ?: throw AgentError(e.message ?: "تجاوزت الحصة")
                Debug.log(ctx, "MODEL", "429 → switch $currentModel → $fixed")
                currentModel = fixed
                Prefs.setModel(ctx, fixed)
                continue
            }
            round++
            val candidates = resp.optJSONArray("candidates")
            if (candidates == null || candidates.length() == 0) {
                val err = resp.optJSONObject("error")?.optString("message")
                throw AgentError(err ?: "لا توجد استجابة من النموذج")
            }
            val firstCand = candidates.optJSONObject(0)
                ?: throw AgentError("استجابة فارغة من النموذج")
            val content = firstCand.optJSONObject("content")
            if (content == null) {
                val reason = firstCand.optString("finishReason", "")
                throw AgentError("لا محتوى في الرد (finishReason=$reason)")
            }
            val parts = content.optJSONArray("parts") ?: JSONArray()
            val text = StringBuilder()
            val keepParts = JSONArray()
            for (i in 0 until parts.length()) {
                val p = parts.optJSONObject(i) ?: continue
                if (p.optBoolean("thought", false)) {
                    val th = p.optString("text")
                    if (th.isNotEmpty() && th != "null") {
                        thoughts?.append(th)?.append("\n")
                        val hit = Step("thought", text = th.trim().take(600))
                        trace?.add(hit)
                        onStep?.invoke(hit)
                    }
                    continue
                }
                keepParts.put(p)
                val t = p.optString("text")
                if (t.isNotEmpty() && t != "null") text.append(t)
            }
            val fullText = text.toString()
            val calls = parseCalls(fullText)
            // backup: official functionCall parts if the model emits them
            for (i in 0 until parts.length()) {
                val p = parts.optJSONObject(i) ?: continue
                p.optJSONObject("functionCall")?.let { calls.add(it) }
            }

            // Never let the model re-call a skill that is already loaded this turn
            val callsSkill = (0 until calls.size).any { calls[it].optString("name") == "use_skill" }
            if (callsSkill && skillUsed) {
                skillBlocks++
                if (skillBlocks <= 8) {
                    val kept = ArrayList<JSONObject>()
                    for (c in calls) if (c.optString("name") != "use_skill") kept.add(c)
                    calls.clear()
                    calls.addAll(kept)
                    if (calls.isEmpty()) {
                        history.put(JSONObject().put("role", "user").put("parts", JSONArray().put(JSONObject().put("text",
                            "مهارة android_app محمّلة سابقًا ولا تُستدعى مرة أخرى. الآن احفظ ملفات المشروع: استدعِ save_file لكل ملف (filename + content كامل) ثم custom_ci_build."))))
                        continue
                    }
                }
            }

            // Deterministic override for explicit webhook requests, but never before project files exist
            val lowU = userText.lowercase()
            if (isWebhookAsk(lowU)) {
                var filesCount = try { Prefs.getProjectFiles(ctx).length() } catch (e: Exception) { 0 }
                if (filesCount == 0 && skillUsed && skillBlocks >= 2 && !templateSeeded) {
                    templateSeeded = true
                    val tpl = Templates.webhookNotes()
                    for (i in 0 until tpl.length()) {
                        val f = tpl.optJSONObject(i) ?: continue
                        Prefs.addProjectFile(ctx, f.optString("path"), f.optString("content"))
                    }
                    filesCount = try { Prefs.getProjectFiles(ctx).length() } catch (e: Exception) { 0 }
                    Debug.log(ctx, "ROUTER", "seeded template files=" + filesCount)
                }
                val hasPrep = (0 until calls.size).any {
                    val n = calls[it].optString("name")
                    n == "save_file" || (n == "use_skill" && !skillUsed)
                }
                if (!hasPrep) {
                    calls.clear()
                    if (filesCount > 0) calls.add(JSONObject().put("name", "custom_ci_build").put("args", JSONObject()))
                    else if (!skillUsed) calls.add(JSONObject().put("name", "use_skill").put("args", JSONObject().put("name", "android_app")))
                    Debug.log(ctx, "ROUTER", "webhook override files=" + filesCount)
                }
            }

            val histContent = JSONObject(content.toString())
            histContent.put("parts", keepParts)
            history.put(histContent)
            lastText = stripCalls(fullText)

            if (calls.isEmpty()) {
                if (!nudged && round == 0 && trace != null && trace.isEmpty() && needsTools(userText)) {
                    nudged = true
                    history.put(JSONObject().put("role", "user").put("parts", JSONArray().put(JSONObject().put(
                        "text",
                        "تذكير: طلب المستخدم يحتاج أداة. أخرج الآن بلوك <call>{\"name\":\"اسم_الأداة\",\"args\":{...}}</call> فقط للأداة المناسبة، دون أي نص آخر."
                    ))))
                    continue
                }
                if (switches < 4 && trace != null && trace.isEmpty() && needsTools(userText) && Prefs.getProvider(ctx) != "groq") {
                    val fixed = nextModel(apiKey, currentModel)?.takeIf { !failedModels.contains(it) }
                    if (fixed != null) {
                        switches++
                        Debug.log(ctx, "MODEL", "no tools → switch $currentModel → $fixed")
                        currentModel = fixed
                        Prefs.setModel(ctx, fixed)
                        history.put(JSONObject().put("role", "user").put("parts", JSONArray().put(JSONObject().put(
                            "text",
                            "تعليمات: أخرج الآن بلوك <call>{\"name\":\"اسم_الأداة\",\"args\":{...}}</call> فقط للأداة المناسبة لطلب المستخدم، دون أي نص آخر."
                        ))))
                        continue
                    }
                }
                if (trace != null && trace.isEmpty() && needsTools(userText)) {
                    var guessed = inferCall(userText)
                    if (guessed != null && guessed.optString("name") == "custom_ci_build") {
                        val fc = try { Prefs.getProjectFiles(ctx).length() } catch (e: Exception) { 0 }
                        if (fc == 0) guessed = if (skillUsed) null else JSONObject().put("name", "use_skill").put("args", JSONObject().put("name", "android_app"))
                    }
                    if (guessed != null) {
                        Debug.log(ctx, "ROUTER", "inferred call: " + guessed.toString().take(200))
                        calls.add(guessed)
                    } else return lastText
                } else return lastText
            }

            val results = arrayOfNulls<String>(calls.size)
            val callStart = System.currentTimeMillis()
            if (calls.size == 1) {
                val c = calls[0]
                val name = c.optString("name")
                onTool(name)
                results[0] = Tools.execute(ctx, name, c.optJSONObject("args") ?: JSONObject())
            } else {
                val threads = ArrayList<Thread>()
                for (i in 0 until calls.size) {
                    val c = calls[i]
                    val name = c.optString("name")
                    val args = c.optJSONObject("args") ?: JSONObject()
                    val t = Thread { results[i] = Tools.execute(ctx, name, args) }
                    t.start()
                    threads.add(t)
                }
                for (t in threads) t.join(60000)
            }
            val callMs = System.currentTimeMillis() - callStart
            for (i in 0 until calls.size) if (calls[i].optString("name") == "use_skill") skillUsed = true
            val resultMsg = StringBuilder()
            for (i in 0 until calls.size) {
                val nm = calls[i].optString("name")
                val ar = (calls[i].optJSONObject("args") ?: JSONObject()).toString()
                val res = results[i] ?: "لم يكتمل"
                val cached = res.startsWith("[من الذاكرة المؤقتة]")
                val clean = res.removePrefix("[من الذاكرة المؤقتة]\n").replace("\n", " ").trim()
                Debug.log(ctx, "TOOL", nm + " " + ar.take(300) + " → " + clean.take(300) + " (" + callMs + "ms)")
                val hit = Step("tool", name = nm, args = ar, ms = callMs, cached = cached, result = clean.take(400))
                trace?.add(hit)
                onStep?.invoke(hit)
                resultMsg.append("نتيجة الأداة (").append(nm).append("):\n").append(res).append("\n\n")
            }
            history.put(JSONObject().put("role", "user").put("parts", JSONArray().put(JSONObject().put("text", resultMsg.toString().trim()))))
        }
        return lastText.ifEmpty { "توقفت بعد عدة خطوات دون جواب نهائي." }
    }

    fun analyzeMedia(apiKey: String, model: String, url: String, question: String): String {
        if (!url.startsWith("http://") && !url.startsWith("https://")) return "الرابط يجب أن يبدأ بـ http أو https"
        val ext = Docs.extension(url)
        val mime = when (ext) {
            "mp3" -> "audio/mpeg"; "wav" -> "audio/wav"; "m4a" -> "audio/mp4"
            "ogg", "oga" -> "audio/ogg"; "aac" -> "audio/aac"; "flac" -> "audio/flac"
            "mp4", "m4v" -> "video/mp4"; "webm" -> "video/webm"; "mov" -> "video/quicktime"
            "3gp" -> "video/3gpp"; "mkv" -> "video/x-matroska"
            else -> return "صيغة غير مدعومة للتحليل: .$ext (المدعوم: mp3 wav m4a ogg aac flac mp4 webm mov 3gp mkv)"
        }
        val bytes = Docs.download(url) ?: return "تعذّر تنزيل الملف"
        if (bytes.isEmpty()) return "الملف فارغ"
        if (bytes.size > 15 * 1024 * 1024) return "الملف أكبر من 15 ميغابايت، أرسل جزءًا أقصر منه"
        val b64 = android.util.Base64.encodeToString(bytes, android.util.Base64.NO_WRAP)

        val ask = if (question.isEmpty())
            "حلّل هذا الملف بدقة: اكتب النص المنطوق إن وُجد، ثم لخّص الأحداث مرتبة زمنيًا مع التوقيتات التقريبية، ثم أهم النقاط."
        else question

        val body = JSONObject().apply {
            put("contents", JSONArray().put(JSONObject().put("role", "user").put("parts", JSONArray()
                .put(JSONObject().put("text", ask))
                .put(JSONObject().put("inlineData", JSONObject().put("mimeType", mime).put("data", b64))))))
            put("generationConfig", JSONObject().put("temperature", 0.2).put("maxOutputTokens", 2048))
        }
        val conn = (URL("https://generativelanguage.googleapis.com/v1beta/models/$model:generateContent").openConnection() as HttpURLConnection).apply {
            requestMethod = "POST"; connectTimeout = 20000; readTimeout = 120000; doOutput = true
            setRequestProperty("Content-Type", "application/json")
            setRequestProperty("x-goog-api-key", apiKey)
        }
        OutputStreamWriter(conn.outputStream, Charsets.UTF_8).use { it.write(body.toString()) }
        val code = conn.responseCode
        val text = (if (code in 200..299) conn.inputStream else conn.errorStream)
            ?.bufferedReader(Charsets.UTF_8)?.readText() ?: ""
        conn.disconnect()
        val json = try { JSONObject(text) } catch (e: Exception) {
            if (code in 200..299) throw AgentError("رد Gemini ليس JSON صالحًا: " + text.take(200))
            JSONObject()
        }
        if (code !in 200..299) {
            return "فشل التحليل (HTTP $code): " + (json.optJSONObject("error")?.optString("message") ?: text.take(200))
        }
        val parts = json.optJSONArray("candidates")?.optJSONObject(0)?.optJSONObject("content")?.optJSONArray("parts")
            ?: return "لا توجد استجابة من النموذج"
        val sb = StringBuilder()
        for (i in 0 until parts.length()) parts.getJSONObject(i).optString("text").takeIf { it.isNotEmpty() }?.let { sb.append(it) }
        return sb.toString().trim().ifEmpty { "لم أستطع فهم محتوى الملف" }
    }

    fun resolveModel(apiKey: String): String? {
        return try {
            val conn = (URL("https://generativelanguage.googleapis.com/v1beta/models?pageSize=200").openConnection() as HttpURLConnection).apply {
                requestMethod = "GET"; connectTimeout = 15000; readTimeout = 30000
                setRequestProperty("x-goog-api-key", apiKey)
            }
            if (conn.responseCode !in 200..299) { conn.disconnect(); return null }
            val text = conn.inputStream.bufferedReader(Charsets.UTF_8).readText()
            conn.disconnect()
            val arr = JSONObject(text).optJSONArray("models") ?: return null
            val names = ArrayList<String>()
            for (i in 0 until arr.length()) {
                val m = arr.optJSONObject(i) ?: continue
                val name = m.optString("name").removePrefix("models/")
                val methods = m.optJSONArray("supportedGenerationMethods")
                var ok = false
                if (methods != null) for (j in 0 until methods.length()) if (methods.optString(j) == "generateContent") ok = true
                if (!ok) continue
                val n = name.lowercase()
                if (!n.contains("gemini")) continue
                if (n.contains("embed") || n.contains("image") || n.contains("tts") || n.contains("audio") || n.contains("live") || n.contains("vision")) continue
                names.add(name)
            }
            // prefer a flash-lite, then flash, then anything
            names.firstOrNull { it.contains("3.5-flash") && !it.contains("preview") }
                ?: names.firstOrNull { it.contains("flash") && !it.contains("preview") }
                ?: names.firstOrNull { it.contains("flash") }
                ?: names.firstOrNull { it.contains("gemini") }
                ?: names.firstOrNull()
        } catch (e: Exception) { null }
    }

    private fun needsTools(userText: String): Boolean {
        val t = userText.lowercase()
        val keys = listOf("ابحث", "بحث", "رابط", "لخص", "لخّص", "كتاب", "مستند", "ملف", "احسب", "كم ", "متى", "آخر", "أخبار", "اخبار", "قارن", "حلل", "حلّل", "اقرأ", "صفحة", "فيديو", "صوت", "شغل", "شغّل", "ارسل", "أرسل", "كود", "برمج", "نفذ", "نفّذ", "حمل", "ترجم", "http", "تحقق", "حدثني عن", "webhook", "n8n", "ويبهوك", "وهوك", "وب هوك", "apk", "ايه بي كي", "ابن", "أبني", "انشئ", "أنشئ", "اصنع", "ci مخصص")
        return keys.any { t.contains(it) }
    }

    private fun hasCall(content: JSONObject): Boolean {
        val parts = content.optJSONArray("parts") ?: return false
        for (i in 0 until parts.length()) {
            val p = parts.optJSONObject(i) ?: continue
            if (p.optJSONObject("functionCall") != null) return true
        }
        return false
    }

    private fun call(ctx: Context, apiKey: String, model: String, history: JSONArray, force: Boolean = false): JSONObject {
        if (Prefs.getProvider(ctx) == "groq") return callGroq(ctx, apiKey, model, history, force)
        val sysText = if (force) SYSTEM + "\n\nتنبيه: ردّك السابق كان نصًا فقط دون استدعاء أداة. استدعِ الآن الأداة الأنسب لطلب المستخدم فعليًا؛ يُمنع الرد بالنص وحده." else SYSTEM
        val body = JSONObject().apply {
            put("contents", history)
            put("systemInstruction", JSONObject().put("parts", JSONArray().put(JSONObject().put("text", sysText))))
            put("generationConfig", JSONObject()
                .put("temperature", 0.4)
                .put("maxOutputTokens", 8192)
                .put("thinkingConfig", JSONObject().put("includeThoughts", true)))
        }
        val url = URL("https://generativelanguage.googleapis.com/v1beta/models/$model:generateContent")
        Debug.log(ctx, "REQ", "model=" + model + " bytes=" + body.toString().length + " " + body.toString().take(3000))
        var code = 0
        var text = ""
        var attempt = 0
        while (true) {
            try {
                val conn = (url.openConnection() as HttpURLConnection).apply {
                    requestMethod = "POST"
                    connectTimeout = 12000
                    readTimeout = 90000
                    doOutput = true
                    setRequestProperty("Content-Type", "application/json")
                    setRequestProperty("x-goog-api-key", apiKey)
                }
                OutputStreamWriter(conn.outputStream, Charsets.UTF_8).use { it.write(body.toString()) }
                code = conn.responseCode
                val stream = if (code in 200..299) conn.inputStream else conn.errorStream
                text = BufferedReader(InputStreamReader(stream, Charsets.UTF_8)).use { it.readText() }
                conn.disconnect()
                break
            } catch (e: java.io.IOException) {
                attempt++
                Debug.log(ctx, "NET", "attempt " + attempt + " failed: " + e.javaClass.simpleName + " " + (e.message ?: ""))
                if (attempt >= 2) throw e
                try { Thread.sleep(1200) } catch (ie: Exception) { }
            }
        }
        Debug.log(ctx, "RESP", "code=" + code + " " + text.take(3000))

        val json = try { JSONObject(text) } catch (e: Exception) {
            if (code in 200..299) throw AgentError("رد Gemini ليس JSON صالحًا: " + text.take(200))
            JSONObject()
        }
        if (code !in 200..299) {
            val msg = json.optJSONObject("error")?.optString("message") ?: "HTTP $code"
            if (code == 404) throw ModelMissing(msg)
            if (code == 429) throw QuotaError("تجاوزت حصة الاستخدام أو المعدل: $msg")
            if (code == 503 || code == 500) throw QuotaError("خدمة Gemini مزدحمة مؤقتًا (HTTP $code) — سأجرب نموذجًا آخر")
            val friendly = when (code) {
                400 -> "طلب غير صالح: $msg"
                401, 403 -> "مفتاح Gemini غير صالح أو غير مصرح: $msg"
                else -> "خطأ من Gemini ($code): $msg"
            }
            throw AgentError(friendly)
        }
        return json
    }

    val GROQ_MODELS = listOf(
        "llama-3.3-70b-versatile",
        "llama-3.1-8b-instant",
        "openai/gpt-oss-120b",
        "openai/gpt-oss-20b",
        "moonshotai/kimi-k2-instruct",
        "qwen/qwen3-32b"
    )

    private fun callGroq(ctx: Context, apiKey: String, model: String, history: JSONArray, force: Boolean = false): JSONObject {
        val sysText = if (force) SYSTEM + "\n\nتنبيه: ردّك السابق كان نصًا فقط دون استدعاء أداة. استدعِ الآن الأداة الأنسب لطلب المستخدم فعليًا؛ يُمنع الرد بالنص وحده." else SYSTEM
        val msgs = JSONArray()
        msgs.put(JSONObject().put("role", "system").put("content", sysText))
        for (i in 0 until history.length()) {
            val c = history.optJSONObject(i) ?: continue
            val role = if (c.optString("role") == "model") "assistant" else "user"
            val parts = c.optJSONArray("parts") ?: continue
            val sb = StringBuilder()
            for (j in 0 until parts.length()) {
                val t = parts.optJSONObject(j)?.optString("text") ?: ""
                if (t.isNotEmpty() && t != "null") { if (sb.isNotEmpty()) sb.append("\n"); sb.append(t) }
            }
            if (sb.isEmpty()) continue
            msgs.put(JSONObject().put("role", role).put("content", sb.toString()))
        }
        val body = JSONObject().apply {
            put("model", model)
            put("messages", msgs)
            put("temperature", 0.4)
            put("max_tokens", 8192)
        }
        val url = URL("https://api.groq.com/openai/v1/chat/completions")
        Debug.log(ctx, "REQ", "groq model=" + model + " bytes=" + body.toString().length + " " + body.toString().take(3000))
        var code = 0
        var text = ""
        var attempt = 0
        while (true) {
            try {
                val conn = (url.openConnection() as HttpURLConnection).apply {
                    requestMethod = "POST"
                    connectTimeout = 12000
                    readTimeout = 90000
                    doOutput = true
                    setRequestProperty("Content-Type", "application/json")
                    setRequestProperty("Authorization", "Bearer " + apiKey)
                }
                OutputStreamWriter(conn.outputStream, Charsets.UTF_8).use { it.write(body.toString()) }
                code = conn.responseCode
                val stream = if (code in 200..299) conn.inputStream else conn.errorStream
                text = BufferedReader(InputStreamReader(stream, Charsets.UTF_8)).use { it.readText() }
                conn.disconnect()
                break
            } catch (e: java.io.IOException) {
                attempt++
                Debug.log(ctx, "NET", "groq attempt " + attempt + " failed: " + e.javaClass.simpleName + " " + (e.message ?: ""))
                if (attempt >= 2) throw e
                try { Thread.sleep(1200) } catch (ie: Exception) { }
            }
        }
        Debug.log(ctx, "RESP", "groq code=" + code + " " + text.take(3000))
        val json = try { JSONObject(text) } catch (e: Exception) {
            if (code in 200..299) throw AgentError("رد Groq ليس JSON صالحًا: " + text.take(200))
            JSONObject()
        }
        if (code !in 200..299) {
            val msg = json.optJSONObject("error")?.optString("message") ?: "HTTP $code"
            if (code == 404) throw ModelMissing(msg)
            if (code == 429) throw QuotaError("تجاوزت حصة Groq: $msg")
            if (code == 503 || code == 500) throw QuotaError("خدمة Groq مزدحمة مؤقتًا (HTTP $code)")
            val friendly = when (code) {
                400 -> "طلب غير صالح: $msg"
                401, 403 -> "مفتاح Groq غير صالح أو غير مصرح: $msg"
                else -> "خطأ من Groq ($code): $msg"
            }
            throw AgentError(friendly)
        }
        val content = json.optJSONArray("choices")?.optJSONObject(0)?.optJSONObject("message")?.optString("content") ?: ""
        val out = JSONObject()
        val cand = JSONObject()
        val contentObj = JSONObject()
        contentObj.put("role", "model")
        contentObj.put("parts", JSONArray().put(JSONObject().put("text", content)))
        cand.put("content", contentObj)
        cand.put("finishReason", "STOP")
        out.put("candidates", JSONArray().put(cand))
        return out
    }
}
