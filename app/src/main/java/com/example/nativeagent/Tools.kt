package com.example.nativeagent

import android.content.Context
import android.content.Intent
import org.json.JSONArray
import org.json.JSONObject
import java.io.BufferedReader
import java.io.OutputStreamWriter
import java.io.InputStreamReader
import java.net.HttpURLConnection
import java.net.URL
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

object Tools {

    fun declarations(): JSONArray {
        fun param(name: String, type: String, desc: String, required: Boolean): JSONObject =
            JSONObject().put("name", name).put("type", type).put("description", desc).put("required", required)

        fun decl(name: String, desc: String, params: JSONArray): JSONObject {
            val props = JSONObject()
            val req = JSONArray()
            for (i in 0 until params.length()) {
                val p = params.getJSONObject(i)
                val pname = p.getString("name")
                props.put(pname, JSONObject().put("type", p.getString("type").uppercase()).put("description", p.getString("description")))
                if (p.getBoolean("required")) req.put(pname)
            }
            val parameters = JSONObject().put("type", "OBJECT").put("properties", props)
            if (req.length() > 0) parameters.put("required", req)
            return JSONObject().put("name", name).put("description", desc).put("parameters", parameters)
        }

        val list = JSONArray()
        list.put(decl("calculator", "احسب أي تعبير رياضي بدقة. يدعم + - * / % ^ والأقواس.",
            JSONArray().put(param("expression", "string", "التعبير الرياضي مثل 12*(3+4)/7", true))))
        list.put(decl("get_current_time", "يعيد الوقت والتاريخ الحالي على الجهاز.", JSONArray()))
        list.put(decl("github_build_apk", "بناء APK سحابيًا عبر GitHub Actions: يرفع ملفات المشروع إلى مستودع GitHub المضبوط، يشغّل workflow، ينتظر النتيجة، وينزّل الـ APK إلى مجلد التنزيلات. إن لم تُمرّر files فسيستخدم كل الملفات المحفوظة سابقًا بـ save_file.",
            JSONArray().put(param("files", "string", "اختياري: JSON لمصفوفة {path,content} —اتركه فارغًا لاستخدام الملفات المحفوظة بـ save_file", false))
                .put(param("max_wait", "integer", "أقصى انتظار بالثواني (اختياري، الافتراضي 600)", false))))
        list.put(decl("save_file", "يحفظ ملفًا نصيًا (كود/مستند) في مجلد التنزيلات على الهاتف باسم ومسار نسبي محددين ويعيد مساره.",
            JSONArray()
                .put(param("filename", "string", "الاسم أو المسار النسبي مثل app/src/main/java/com/example/MainActivity.kt", true))
                .put(param("content", "string", "محتوى الملف الكامل", true))))
        list.put(decl("use_skill", "يحمّل مهارة متخصصة (تعليمات خطوة بخطوة) وينفّذها على الطلب. استدعِها أولًا عند الطلبات الكبيرة: بحث معمّق، ملخص تنفيذي، عرض تقديمي، مراجعة كود، وصف صورة.",
            JSONArray().put(param("name", "string", "اسم المهارة: " + Skills.index(), true))))
        list.put(decl("install_file", "يفتح شاشة تثبيت أندرويد لتثبيت آخر ملف APK محفوظ (ناتج البناء السحابي أو saved APK) مباشرة من المحادثة.", JSONArray()))
        list.put(decl("gitlab_build_apk", "بناء APK سحابيًا عبر GitLab CI (منصة بديلة عن GitHub): يرفع ملفات المشروع إلى مشروع GitLab، يشغّل pipeline، ينتظر النتيجة، وينزّل الـ APK إلى التنزيلات. إن لم تُمرّر files فسيستخدم الملفات المحفوظة بـ save_file.",
            JSONArray().put(param("files", "string", "اختياري: JSON لمصفوفة {path,content}", false))
                .put(param("max_wait", "integer", "أقصى انتظار بالثواني (اختياري، الافتراضي 900)", false))))
        list.put(decl("custom_ci_build", "بناء APK عبر خدمة CI مخصصة (Webhook) مضبوطة في الإعدادات — لأي منصة غير GitHub وGitLab (n8n، Pipedream، Drone، Sourcehut، أي مزوّد). يرسل ملفات المشروع ويعيد الرابط الناتج للتثبيت.",
            JSONArray().put(param("files", "string", "اختياري: JSON لمصفوفة {path,content} — فارغ = الملفات المحفوظة بـ save_file", false))))
        list.put(decl("share_file", "يفتح نافذة المشاركة في أندرويد لإرسال آخر ملف محفوظ (APK أو مستند) إلى واتساب/تيليغرام/Drive — أي «أرسله هنا».",
            JSONArray().put(param("mime", "string", "نوع الملف: apk (افتراضي) أو text", false))))
        list.put(decl("save_apk", "يحفظ نسخة من ملف هذا التطبيق نفسه (Native Agent) في مجلد التنزيلات ويعيد مساره وحجمه. لا يبني تطبيقات جديدة ولا ينشئ APK لأي تطبيق آخر.", JSONArray()))
        list.put(decl("fetch_url", "يقرأ محتوى صفحة ويب نصيًا من رابط HTTP أو HTTPS.",
            JSONArray().put(param("url", "string", "الرابط الكامل", true))))
        list.put(decl("save_note", "يحفظ ملاحظة نصية على الجهاز.",
            JSONArray().put(param("text", "string", "نص الملاحظة", true))))
        list.put(decl("list_notes", "يعرض كل الملاحظات المحفوظة.", JSONArray()))
        list.put(decl("delete_note", "يحذف ملاحظة برقمها (يبدأ من 1).",
            JSONArray().put(param("index", "integer", "رقم الملاحظة", true))))
        list.put(decl("web_search", "يبحث في الويب ويعيد نتائج مرقّمة مع الروابط والمقتطفات. يدعم حصر البحث بموقع، وتحديد المدة الزمنية (آخر ساعة أو أيام أو سنة)، ونطاق تاريخ محدد.",
            JSONArray()
                .put(param("query", "string", "عبارة البحث", true))
                .put(param("hours", "integer", "آخر كم ساعة: 1 مثلاً لأحدث ساعة (اختياري)", false))
                .put(param("days", "integer", "آخر كم يوم: 1 أو 7 أو 30 أو 365، و0 لأي وقت (اختياري)", false))
                .put(param("after", "string", "من تاريخ بعد YYYY-MM-DD (اختياري)", false))
                .put(param("before", "string", "إلى تاريخ قبل YYYY-MM-DD (اختياري)", false))
                .put(param("site", "string", "حصر البحث في موقع واحد مثل example.com (اختياري)", false))
                .put(param("max_results", "integer", "عدد النتائج 1 إلى 10 (اختياري، الافتراضي 6)", false))))
        list.put(decl("search_books", "يبحث في الكتب عبر Google Books و Archive.org ويعيد العنوان والمؤلف وتاريخ النشر والرابط.",
            JSONArray().put(param("query", "string", "عبارة البحث في الكتب", true))
                .put(param("max_results", "integer", "عدد النتائج 1 إلى 10 (اختياري)", false))))
        list.put(decl("book_details", "يعيد تفاصيل كتاب من Google Books: العنوان والمؤلف والناشر وعدد الصفحات والتصنيف والوصف ورابط المعاينة.",
            JSONArray().put(param("id", "string", "معرّف الكتاب volume id (من نتيجة search_books)", true))))
        list.put(decl("analyze_media", "يفهم ملف صوت أو فيديو من رابط: يفرّغ الكلام نصًا، يربط الأحداث، ويجيب عن سؤال المستخدم مع التركيز على ما يهمه.",
            JSONArray().put(param("url", "string", "رابط ملف صوت أو فيديو", true))
                .put(param("question", "string", "ما المطلوب التركيز عليه أو السؤال عنه (اختياري)", false))))
        list.put(decl("play_media", "يشغّل رابط صوت أو فيديو مباشر في مشغّل الوسائط داخل التطبيق.",
            JSONArray().put(param("url", "string", "رابط ملف صوتي أو فيديو (mp3, mp4, m3u8, webm ...)", true))))
        list.put(decl("read_document", "يقرأ مستندًا صفحةً صفحة من رابط: PDF أو DOCX أو PPTX أو XLSX أو TXT أو HTML أو كتاب Archive.org، ويعيد صفحة محددة.",
            JSONArray().put(param("url", "string", "رابط المستند أو صفحة الكتاب", true))
                .put(param("page", "integer", "رقم الصفحة (يبدأ من 1، الافتراضي 1)", false))))
        list.put(decl("run_code", "ينفّذ كودًا برمجيًا في سحابة التنفيذ ويعيد مخرجاته. يدعم python وjavascript وcpp وjava (في Java اسم الصنف Main).",
            JSONArray().put(param("language", "string", "اللغة: python أو javascript أو cpp أو java", true))
                .put(param("code", "string", "الكود الكامل", true))))
        list.put(decl("browse_page", "متصفح سحابي: يفتح صفحة ويب (حتى الثقيلة بالجافاسكربت) ويعيد محتواها نصًا نظيفًا مع العنوان.",
            JSONArray().put(param("url", "string", "رابط الصفحة", true))))
        list.put(decl("run_shell", "ينفّذ أمر شِل داخل مساحة التطبيق المحمية (لا يحتاج صلاحيات) ويعيد مخرجاته.",
            JSONArray().put(param("command", "string", "الأمر", true))))
        list.put(decl("run_termux", "يرسل أمرًا إلى تطبيق Termux على الهاتف إن كان مثبتًا ويسمح بالأوامر الخارجية؛ وإلا ينفّذه في شِل محلي.",
            JSONArray().put(param("command", "string", "الأمر", true))))
        list.put(decl("send_telegram", "يرسل رسالة نصية إلى محادثة تيليغرام المستخدم عبر البوت المضبوط في الإعدادات.",
            JSONArray().put(param("text", "string", "نص الرسالة", true))))
        list.put(decl("send_whatsapp", "يرسل رسالة نصية إلى واتساب المستخدم عبر CallMeBot المضبوط في الإعدادات.",
            JSONArray().put(param("text", "string", "نص الرسالة", true))))
        return list
    }

    fun execute(ctx: Context, name: String, args: JSONObject): String {
        val cached = Cache.get(ctx, name, args)
        if (cached != null) return "[من الذاكرة المؤقتة]\n$cached"
        val result = executeUncached(ctx, name, args)
        Cache.put(ctx, name, args, result)
        return result
    }

    fun saveTextFile(ctx: Context, filename: String, content: String): String {
        return try {
            val safe = filename.trim().trimStart('/').replace("..", "_")
            if (safe.isEmpty()) return "اسم الملف فارغ"
            val name = safe.substringAfterLast('/')
            val bytes = content.toByteArray(Charsets.UTF_8)
            if (android.os.Build.VERSION.SDK_INT >= 29) {
                val values = android.content.ContentValues().apply {
                    put(android.provider.MediaStore.MediaColumns.DISPLAY_NAME, name)
                    put(android.provider.MediaStore.MediaColumns.MIME_TYPE, "text/plain")
                    put(android.provider.MediaStore.MediaColumns.RELATIVE_PATH, android.os.Environment.DIRECTORY_DOWNLOADS + "/" + safe.substringBeforeLast('/', ""))
                }
                val uri = ctx.contentResolver.insert(android.provider.MediaStore.Downloads.EXTERNAL_CONTENT_URI, values)
                    ?: return "تعذّر إنشاء الملف"
                ctx.contentResolver.openOutputStream(uri)?.use { it.write(bytes) }
                Prefs.setLastFileUri(ctx, uri.toString())
                "تم حفظ الملف: Download/$safe (${bytes.size} بايت)"
            } else {
                val dir = java.io.File(android.os.Environment.getExternalStoragePublicDirectory(android.os.Environment.DIRECTORY_DOWNLOADS), safe.substringBeforeLast('/', ""))
                dir.mkdirs()
                val f = java.io.File(dir, name)
                f.writeBytes(bytes)
                "تم حفظ الملف: ${f.absolutePath} (${bytes.size} بايت)"
            }
        } catch (e: Exception) { "فشل حفظ الملف: ${e.message}" }
    }

    private fun installLast(ctx: Context): String {
        val uriStr = Prefs.getLastFileUri(ctx)
        if (uriStr.isEmpty()) return "لا يوجد ملف APK محفوظ للتثبيت — نفّذ بناءً سحابيًا أولًا (github_build_apk) أو save_apk."
        return try {
            val i = android.content.Intent(android.content.Intent.ACTION_VIEW).apply {
                setDataAndType(android.net.Uri.parse(uriStr), "application/vnd.android.package-archive")
                addFlags(android.content.Intent.FLAG_GRANT_READ_URI_PERMISSION or android.content.Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            ctx.startActivity(i)
            "فتحت شاشة التثبيت — اضغط «تثبيت». إن طلب السماح بتثبيت التطبيقات ففعّله."
        } catch (e: Exception) { "فشل فتح شاشة التثبيت: ${e.message}" }
    }

    private fun shareLast(ctx: Context, mime: String): String {
        val uriStr = Prefs.getLastFileUri(ctx)
        if (uriStr.isEmpty()) return "لا يوجد ملف محفوظ للمشاركة — احفظ ملفًا أولًا (مثل save_apk أو save_file)."
        return try {
            val type = if (mime == "text") "text/plain" else "application/vnd.android.package-archive"
            val send = android.content.Intent(android.content.Intent.ACTION_SEND).apply {
                this.type = type
                putExtra(android.content.Intent.EXTRA_STREAM, android.net.Uri.parse(uriStr))
                addFlags(android.content.Intent.FLAG_GRANT_READ_URI_PERMISSION)
            }
            val chooser = android.content.Intent.createChooser(send, "مشاركة الملف")
            chooser.addFlags(android.content.Intent.FLAG_ACTIVITY_NEW_TASK)
            ctx.startActivity(chooser)
            "فتحت نافذة المشاركة — اختر واتساب أو تيليغرام أو أي تطبيق لإرسال الملف إلى هنا."
        } catch (e: Exception) { "فشل فتح المشاركة: ${e.message}" }
    }

    private fun saveApk(ctx: Context): String {
        return try {
            val info = ctx.packageManager.getApplicationInfo(ctx.packageName, 0)
            val src = java.io.File(info.sourceDir)
            if (!src.exists()) return "ملف التطبيق غير موجود"
            val ver = try {
                ctx.packageManager.getPackageInfo(ctx.packageName, 0).versionName ?: "x"
            } catch (e: Exception) { "x" }
            val name = "native-agent-v" + ver + ".apk"
            val kb = src.length() / 1024
            if (android.os.Build.VERSION.SDK_INT >= 29) {
                val values = android.content.ContentValues().apply {
                    put(android.provider.MediaStore.MediaColumns.DISPLAY_NAME, name)
                    put(android.provider.MediaStore.MediaColumns.MIME_TYPE, "application/vnd.android.package-archive")
                    put(android.provider.MediaStore.MediaColumns.RELATIVE_PATH, android.os.Environment.DIRECTORY_DOWNLOADS)
                }
                val resolver = ctx.contentResolver
                val uri = resolver.insert(android.provider.MediaStore.Downloads.EXTERNAL_CONTENT_URI, values)
                    ?: return "تعذّر إنشاء الملف في مجلد التنزيلات"
                resolver.openOutputStream(uri)?.use { out -> src.inputStream().use { it.copyTo(out) } }
                Prefs.setLastFileUri(ctx, uri.toString())
                "تم حفظ ملف التطبيق: Download/$name ($kb كيلوبايت). قل «شاركه» لإرساله هنا عبر نافذة المشاركة."
            } else {
                val dir = android.os.Environment.getExternalStoragePublicDirectory(android.os.Environment.DIRECTORY_DOWNLOADS)
                val dst = java.io.File(dir, name)
                src.inputStream().use { inp -> dst.outputStream().use { inp.copyTo(it) } }
                "تم حفظ ملف التطبيق: ${dst.absolutePath} ($kb كيلوبايت)"
            }
        } catch (e: Exception) { "فشل حفظ APK: ${e.message}" }
    }

    private fun executeUncached(ctx: Context, name: String, args: JSONObject): String {
        return try {
            when (name) {
                "calculator" -> {
                    val expr = args.optString("expression", "")
                    val v = Calc.eval(expr)
                    "النتيجة: $v"
                }
                "get_current_time" -> {
                    val now = Date()
                    "الوقت: " + SimpleDateFormat("yyyy-MM-dd HH:mm", Locale.US).format(now) +
                        " | اليوم: " + SimpleDateFormat("EEEE", Locale("ar")).format(now)
                }
                "save_apk" -> saveApk(ctx)
                "share_file" -> shareLast(ctx, args.optString("mime", "apk"))
                "install_file" -> installLast(ctx)
                "save_file" -> {
                    val fn = args.optString("filename", "")
                    val ct = args.optString("content", "")
                    val r = saveTextFile(ctx, fn, ct)
                    if (fn.trim().isNotEmpty() && ct.isNotEmpty() && r.startsWith("تم حفظ")) Prefs.addProjectFile(ctx, fn.trim().trimStart('/'), ct)
                    r
                }
                "github_build_apk" -> if (Prefs.getGhToken(ctx).isNullOrEmpty() && Prefs.getCiUrl(ctx).isNotEmpty())
                    CloudBuild.customBuild(ctx, args.optString("files", ""), 300)
                else CloudBuild.build(ctx, args.optString("files", ""), if (args.optInt("max_wait", 600) > 0) args.optInt("max_wait", 600) else 600)
                "gitlab_build_apk" -> CloudBuild.gitlabBuild(ctx, args.optString("files", ""), if (args.optInt("max_wait", 900) > 0) args.optInt("max_wait", 900) else 900)
                "custom_ci_build" -> CloudBuild.customBuild(ctx, args.optString("files", ""), if (args.optInt("max_wait", 300) > 0) args.optInt("max_wait", 300) else 300)
                "use_skill" -> {
                    val nm = args.optString("name", "")
                    val sk = Skills.get(nm)
                    if (sk == null) "لا توجد مهارة باسم $nm. المتاح:\n" + Skills.index()
                    else "المهارة: " + sk.title + "\n" + sk.body
                }
                "fetch_url" -> fetch(args.optString("url", ""))
                "save_note" -> {
                    val text = args.optString("text", "").trim()
                    if (text.isEmpty()) "لم تُعطَ ملاحظة" else {
                        val arr = Prefs.getNotes(ctx)
                        arr.put(text)
                        Prefs.saveNotes(ctx, arr)
                        "تم حفظ الملاحظة رقم ${arr.length()}"
                    }
                }
                "list_notes" -> {
                    val arr = Prefs.getNotes(ctx)
                    if (arr.length() == 0) "لا توجد ملاحظات" else {
                        val sb = StringBuilder()
                        for (i in 0 until arr.length()) sb.append("${i + 1}. ${arr.getString(i)}\n")
                        sb.toString().trim()
                    }
                }
                "delete_note" -> {
                    val idx = args.optInt("index", -1) - 1
                    val arr = Prefs.getNotes(ctx)
                    if (idx < 0 || idx >= arr.length()) "رقم غير صحيح" else {
                        val out = JSONArray()
                        for (i in 0 until arr.length()) if (i != idx) out.put(arr.getString(i))
                        Prefs.saveNotes(ctx, out)
                        "تم حذف الملاحظة رقم ${idx + 1}"
                    }
                }
                "web_search" -> webSearch(
                    ctx,
                    args.optString("query", "").trim(),
                    args.optInt("days", 0),
                    args.optString("site", "").trim(),
                    args.optInt("max_results", 6).coerceIn(1, 10),
                    args.optInt("hours", 0),
                    args.optString("after", "").trim(),
                    args.optString("before", "").trim()
                )
                "search_books" -> searchBooks(args.optString("query", "").trim(), args.optInt("max_results", 5).coerceIn(1, 10))
                "book_details" -> bookDetails(args.optString("id", "").trim())
                "read_document" -> readDocument(args.optString("url", "").trim(), args.optInt("page", 1))
                "analyze_media" -> {
                    val u = args.optString("url", "").trim()
                    val q = args.optString("question", "").trim()
                    val key = Prefs.getKey(ctx)
                    if (key.isNullOrEmpty()) "مفتاح Gemini غير مضبوط في الإعدادات" else {
                        try {
                            Gemini.analyzeMedia(key, Prefs.getModel(ctx), u, q)
                        } catch (e: Exception) {
                            "تعذّر تحليل الوسائط: ${e.message}"
                        }
                    }
                }
                "play_media" -> {
                    val u = args.optString("url", "").trim()
                    if (!u.startsWith("http://") && !u.startsWith("https://")) "الرابط يجب أن يبدأ بـ http أو https" else {
                        val intent = Intent(ctx, PlayerActivity::class.java)
                            .putExtra("url", u)
                            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                        ctx.startActivity(intent)
                        "بدأ تشغيل الوسائط في مشغّل التطبيق"
                    }
                }
                "run_code" -> runCode(args.optString("language", "python"), args.optString("code", ""))
                "browse_page" -> browsePage(args.optString("url", "").trim())
                "run_shell" -> runShell(args.optString("command", "").trim())
                "run_termux" -> runTermux(ctx, args.optString("command", "").trim())
                "send_telegram" -> sendTelegram(ctx, args.optString("text", ""))
                "send_whatsapp" -> sendWhatsapp(ctx, args.optString("text", ""))
                else -> "أداة غير معروفة: $name"
            }
        } catch (e: Exception) {
            "خطأ في تنفيذ الأداة: ${e.message}"
        }
    }

    private fun stripTags(html: String): String =
        html.replace(Regex("(?s)<[^>]+>"), " ")
            .replace("&amp;", "&").replace("&quot;", "\"").replace("&#x27;", "'")
            .replace("&#39;", "'").replace("&lt;", "<").replace("&gt;", ">").replace("&nbsp;", " ")
            .replace(Regex("\\s+"), " ").trim()

    private fun webSearch(
        ctx: Context, query: String, days: Int, site: String, maxResults: Int,
        hours: Int = 0, after: String = "", before: String = ""
    ): String {
        if (query.isEmpty()) return "لم تُعطَ عبارة بحث"
        val q = if (site.isEmpty()) query else "$query site:$site"

        fun tbsValue(): String {
            if (after.isNotEmpty() || before.isNotEmpty()) {
                val min = if (after.isNotEmpty()) after.replace("-", "/").let { p ->
                    val a = p.split("/"); "${a[1].toInt()}/${a[2].toInt()}/${a[0]}"
                } else "1/1/1970"
                val max = if (before.isNotEmpty()) before.replace("-", "/").let { p ->
                    val a = p.split("/"); "${a[1].toInt()}/${a[2].toInt()}/${a[0]}"
                } else "12/31/2099"
                return "cdr:1,cd_min:$min,cd_max:$max"
            }
            return when {
                hours in 1..24 -> "qdr:h"
                days <= 1 && days > 0 -> "qdr:d"
                days in 2..7 -> "qdr:w"
                days in 8..31 -> "qdr:m"
                days in 32..366 -> "qdr:y"
                else -> ""
            }
        }

        val serper = Prefs.getSerper(ctx)
        if (!serper.isNullOrEmpty()) {
            try {
                val conn = (URL("https://google.serper.dev/search").openConnection() as HttpURLConnection).apply {
                    requestMethod = "POST"; connectTimeout = 15000; readTimeout = 25000; doOutput = true
                    setRequestProperty("Content-Type", "application/json")
                    setRequestProperty("X-API-KEY", serper)
                }
                val bodyReq = JSONObject().put("q", q).put("num", maxResults)
                val tbs = tbsValue()
                if (tbs.isNotEmpty()) bodyReq.put("tbs", tbs)
                OutputStreamWriter(conn.outputStream, Charsets.UTF_8).use { it.write(bodyReq.toString()) }
                val code = conn.responseCode
                val body = if (code in 200..299) conn.inputStream.bufferedReader(Charsets.UTF_8).readText()
                           else conn.errorStream?.bufferedReader(Charsets.UTF_8)?.readText() ?: ""
                conn.disconnect()
                if (code in 200..299) {
                    val arr = JSONObject(body).optJSONArray("organic") ?: JSONArray()
                    val sb = StringBuilder()
                    for (i in 0 until minOf(arr.length(), maxResults)) {
                        val o = arr.getJSONObject(i)
                        sb.append("[${i + 1}] ${o.optString("title")}\n${o.optString("link")}\n${o.optString("snippet")}\n")
                        o.optString("date").takeIf { it.isNotEmpty() }?.let { sb.append("التاريخ: $it\n") }
                        sb.append("\n")
                    }
                    if (sb.isNotEmpty()) return sb.toString().trim()
                }
            } catch (e: Exception) { /* fall through to DuckDuckGo */ }
        }
        return try {
            val conn = (URL("https://html.duckduckgo.com/html/").openConnection() as HttpURLConnection).apply {
                requestMethod = "POST"; connectTimeout = 15000; readTimeout = 25000; doOutput = true
                setRequestProperty("Content-Type", "application/x-www-form-urlencoded")
                setRequestProperty("User-Agent", "Mozilla/5.0 (X11; Linux x86_64) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/120 Safari/537.36")
            }
            val df = when {
                hours in 1..24 -> "d"
                days <= 1 && days > 0 -> "d"
                days in 2..7 -> "w"
                days in 8..31 -> "m"
                days in 32..366 -> "y"
                else -> ""
            }
            val form = "q=" + java.net.URLEncoder.encode(q, "UTF-8") + "&kl=wt-wt" +
                (if (df.isEmpty()) "" else "&df=$df")
            OutputStreamWriter(conn.outputStream, Charsets.UTF_8).use { it.write(form) }
            val html = if (conn.responseCode in 200..299) conn.inputStream.bufferedReader(Charsets.UTF_8).readText() else ""
            conn.disconnect()
            val titles = Regex("class=\"result__a\"[^>]*href=\"([^\"]+)\"[^>]*>(.*?)</a>").findAll(html).toList()
            val snippets = Regex("class=\"result__snippet\"[^>]*>(.*?)</a>").findAll(html).toList()
            if (titles.isEmpty()) {
                val bing = bingSearch(q, maxResults)
                return if (bing.isNotEmpty()) bing
                else "لا توجد نتائج (قد يكون محرك البحث المجاني محجوبًا مؤقتًا — جرّب مرة أخرى أو أضف مفتاح Serper في الإعدادات)"
            }
            val sb = StringBuilder()
            for (i in 0 until minOf(titles.size, maxResults)) {
                val rawHref = titles[i].groupValues[1]
                var link = rawHref
                val m = Regex("uddg=([^&]+)").find(rawHref)
                if (m != null) link = java.net.URLDecoder.decode(m.groupValues[1], "UTF-8")
                val title = stripTags(titles[i].groupValues[2])
                val snip = if (i < snippets.size) stripTags(snippets[i].groupValues[1]) else ""
                sb.append("[${i + 1}] $title\n$link\n$snip\n\n")
            }
            sb.toString().trim()
        } catch (e: Exception) {
            "تعذّر البحث: ${e.message}"
        }
    }

    private fun bingSearch(q: String, maxResults: Int): String {
        return try {
            val conn = (URL("https://www.bing.com/search?q=" + java.net.URLEncoder.encode(q, "UTF-8") + "&setlang=ar").openConnection() as HttpURLConnection).apply {
                requestMethod = "GET"; connectTimeout = 15000; readTimeout = 25000
                setRequestProperty("User-Agent", "Mozilla/5.0 (Windows NT 10.0; Win64; x64) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/120 Safari/537.36")
                setRequestProperty("Accept-Language", "ar,en;q=0.8")
            }
            if (conn.responseCode !in 200..299) { conn.disconnect(); return "" }
            val html = conn.inputStream.bufferedReader(Charsets.UTF_8).readText()
            conn.disconnect()
            val blocks = Regex("(?s)<li class=\"b_algo\".*?</li>").findAll(html).toList()
            if (blocks.isEmpty()) return ""
            val sb = StringBuilder()
            var n = 0
            for (b in blocks) {
                if (n >= maxResults) break
                val block = b.value
                val a = Regex("(?s)<h2[^>]*>\\s*<a[^>]*href=\"([^\"]+)\"[^>]*>(.*?)</a>").find(block) ?: continue
                var href = a.groupValues[1].replace("&amp;", "&")
                val u = Regex("u=a1([A-Za-z0-9_\\-]+)").find(href)
                if (u != null) {
                    val raw = u.groupValues[1]
                    val pad = raw + "=".repeat((4 - raw.length % 4) % 4)
                    try {
                        val dec = android.util.Base64.decode(pad, android.util.Base64.URL_SAFE or android.util.Base64.NO_WRAP)
                        href = String(dec, Charsets.UTF_8)
                    } catch (e: Exception) { }
                }
                val title = stripTags(a.groupValues[2])
                val snipMatch = Regex("(?s)<p[^>]*>(.*?)</p>").find(block)
                val snip = if (snipMatch != null) stripTags(snipMatch.groupValues[1]) else ""
                n++
                sb.append("[$n] $title\n$href\n$snip\n\n")
            }
            sb.toString().trim()
        } catch (e: Exception) { "" }
    }

    private fun searchBooks(query: String, maxResults: Int): String {
        if (query.isEmpty()) return "لم تُعطَ عبارة بحث"
        return try {
            val url = "https://www.googleapis.com/books/v1/volumes?q=" +
                java.net.URLEncoder.encode(query, "UTF-8") + "&maxResults=$maxResults"
            val conn = (URL(url).openConnection() as HttpURLConnection).apply {
                requestMethod = "GET"; connectTimeout = 15000; readTimeout = 25000
                setRequestProperty("User-Agent", "NativeAgent/1.0")
            }
            val code = conn.responseCode
            val body = if (code in 200..299) conn.inputStream.bufferedReader(Charsets.UTF_8).readText() else ""
            conn.disconnect()
            if (code !in 200..299) return "فشل بحث الكتب (HTTP $code)"
            val items = JSONObject(body).optJSONArray("items")
            if (items == null || items.length() == 0) {
                val arch = archiveSearch(query, maxResults)
                return arch.ifEmpty { "لا توجد كتب مطابقة" }
            }
            val sb = StringBuilder()
            for (i in 0 until items.length()) {
                val v = items.getJSONObject(i).optJSONObject("volumeInfo") ?: continue
                val authors = v.optJSONArray("authors")?.let { a ->
                    (0 until a.length()).joinToString("، ") { a.optString(it) }
                } ?: "مؤلف غير معروف"
                sb.append("[${i + 1}] ${v.optString("title")}\n")
                sb.append("المؤلف: $authors | النشر: ${v.optString("publishedDate", "غير معروف")}\n")
                sb.append("${v.optString("infoLink")}\n")
                v.optString("description").take(200).takeIf { it.isNotEmpty() }?.let { sb.append(it).append("\n") }
                sb.append("\n")
            }
            val arch = archiveSearch(query, 3)
            if (arch.isNotEmpty()) sb.append("— نتائج Archive.org —\n").append(arch)
            sb.toString().trim()
        } catch (e: Exception) {
            "تعذّر بحث الكتب: ${e.message}"
        }
    }

    private fun archiveSearch(query: String, rows: Int): String {
        return try {
            val q = java.net.URLEncoder.encode("($query) AND mediatype:texts", "UTF-8")
            val url = "https://archive.org/advancedsearch.php?q=$q" +
                "&fl[]=identifier&fl[]=title&fl[]=creator&fl[]=year&rows=$rows&page=1&output=json"
            val conn = (URL(url).openConnection() as HttpURLConnection).apply {
                requestMethod = "GET"; connectTimeout = 15000; readTimeout = 30000
                setRequestProperty("User-Agent", "NativeAgent/1.0")
            }
            if (conn.responseCode !in 200..299) { conn.disconnect(); return "" }
            val body = conn.inputStream.bufferedReader(Charsets.UTF_8).readText()
            conn.disconnect()
            val docs = JSONObject(body).optJSONObject("response")?.optJSONArray("docs") ?: return ""
            val sb = StringBuilder()
            for (i in 0 until minOf(docs.length(), rows)) {
                val d = docs.getJSONObject(i)
                val id = d.optString("identifier")
                sb.append("Archive.org: ${d.optString("title", "بلا عنوان")}\n")
                sb.append("المؤلف: ${d.optString("creator", "غير معروف")} | السنة: ${d.optString("year", "؟")}\n")
                sb.append("https://archive.org/details/$id\n\n")
            }
            sb.toString().trim()
        } catch (e: Exception) { "" }
    }

    private fun bookDetails(id: String): String {
        if (id.isEmpty()) return "لم يُعطَ معرّف كتاب"
        return try {
            val url = "https://www.googleapis.com/books/v1/volumes/" + java.net.URLEncoder.encode(id, "UTF-8")
            val conn = (URL(url).openConnection() as HttpURLConnection).apply {
                requestMethod = "GET"; connectTimeout = 15000; readTimeout = 25000
                setRequestProperty("User-Agent", "NativeAgent/1.0")
            }
            if (conn.responseCode !in 200..299) { conn.disconnect(); return "لم يُعثر على الكتاب (HTTP ${conn.responseCode})" }
            val body = conn.inputStream.bufferedReader(Charsets.UTF_8).readText()
            conn.disconnect()
            val v = JSONObject(body).optJSONObject("volumeInfo") ?: return "لا توجد بيانات"
            val authors = v.optJSONArray("authors")?.let { a ->
                (0 until a.length()).joinToString("، ") { a.optString(it) }
            } ?: "غير معروف"
            val cats = v.optJSONArray("categories")?.let { a ->
                (0 until a.length()).joinToString("، ") { a.optString(it) }
            } ?: ""
            "العنوان: ${v.optString("title")}\n" +
                "المؤلف: $authors\n" +
                "الناشر: ${v.optString("publisher", "غير معروف")}\n" +
                "تاريخ النشر: ${v.optString("publishedDate", "غير معروف")}\n" +
                "عدد الصفحات: ${v.optInt("pageCount", 0)}\n" +
                (if (cats.isNotEmpty()) "التصنيف: $cats\n" else "") +
                "الوصف: ${v.optString("description", "لا يوجد").take(1500)}\n" +
                "المعاينة: ${v.optString("previewLink")}"
        } catch (e: Exception) {
            "تعذّر جلب تفاصيل الكتاب: ${e.message}"
        }
    }

    private fun readDocument(url: String, page: Int): String {
        if (url.isEmpty()) return "لم يُعطَ رابط"
        return try {
            val pages = Docs.pages(url)
            if (pages.isEmpty()) return "المستند فارغ"
            val total = pages.size
            val p = page.coerceIn(1, total)
            "إجمالي الصفحات: $total — الصفحة $p\n\n" + pages[p - 1].take(4000)
        } catch (e: Exception) {
            "تعذّر قراءة المستند: ${e.message}"
        }
    }

    private fun runCode(language: String, code: String): String {
        if (code.isBlank()) return "لم يُعطَ كود"
        val compiler = when (language.lowercase()) {
            "python", "py", "python3" -> "cpython-3.12.16"
            "javascript", "js", "node" -> "nodejs-20.17.0"
            "cpp", "c++" -> "gcc-13.2.0"
            "java" -> "openjdk-jdk-21+35"
            else -> return "لغة غير مدعومة: $language (المدعوم: python, javascript, cpp, java)"
        }
        return try {
            val conn = (URL("https://wandbox.org/api/compile.json").openConnection() as HttpURLConnection).apply {
                requestMethod = "POST"; connectTimeout = 15000; readTimeout = 60000; doOutput = true
                setRequestProperty("Content-Type", "application/json")
            }
            OutputStreamWriter(conn.outputStream, Charsets.UTF_8).use {
                it.write(JSONObject().put("code", code).put("compiler", compiler).toString())
            }
            val status = conn.responseCode
            val body = if (status in 200..299) conn.inputStream.bufferedReader(Charsets.UTF_8).readText()
                       else conn.errorStream?.bufferedReader(Charsets.UTF_8)?.readText() ?: ""
            conn.disconnect()
            if (status !in 200..299) return "فشل التنفيذ (HTTP $status): ${body.take(300)}"
            val j = JSONObject(body)
            val out = j.optString("program_output")
            val err = j.optString("program_error").ifEmpty { j.optString("compiler_error") }
            val sb = StringBuilder()
            if (out.isNotEmpty()) sb.append("المخرجات:\n").append(out)
            if (err.isNotEmpty()) sb.append("\nالأخطاء:\n").append(err)
            sb.toString().trim().ifEmpty { "نُفّذ الكود دون مخرجات" }.take(5000)
        } catch (e: Exception) {
            "تعذّر تنفيذ الكود: ${e.message}"
        }
    }

    private fun postForm(urlStr: String, params: Map<String, String>): Pair<Int, String> {
        val conn = (URL(urlStr).openConnection() as HttpURLConnection).apply {
            requestMethod = "POST"; connectTimeout = 15000; readTimeout = 30000; doOutput = true
            setRequestProperty("Content-Type", "application/x-www-form-urlencoded")
            setRequestProperty("User-Agent", "NativeAgent/1.0")
        }
        val body = params.entries.joinToString("&") {
            java.net.URLEncoder.encode(it.key, "UTF-8") + "=" + java.net.URLEncoder.encode(it.value, "UTF-8")
        }
        OutputStreamWriter(conn.outputStream, Charsets.UTF_8).use { it.write(body) }
        val code = conn.responseCode
        val text = (if (code in 200..299) conn.inputStream else conn.errorStream)
            ?.bufferedReader(Charsets.UTF_8)?.readText() ?: ""
        conn.disconnect()
        return Pair(code, text)
    }

    private fun sendTelegram(ctx: Context, text: String): String {
        val token = Prefs.getTgToken(ctx)
        val chat = Prefs.getTgChat(ctx)
        if (token.isNullOrEmpty() || chat.isEmpty()) return "إعدادات تيليغرام ناقصة: أضف توكن البوت ومعرّف المحادثة في الإعدادات"
        if (text.isBlank()) return "نص الرسالة فارغ"
        return try {
            val (code, body) = postForm("https://api.telegram.org/bot$token/sendMessage",
                mapOf("chat_id" to chat, "text" to text))
            if (code in 200..299 && JSONObject(body).optBoolean("ok", false)) "تم إرسال رسالة تيليغرام"
            else "فشل إرسال تيليغرام ($code): ${body.take(200)}"
        } catch (e: Exception) {
            "تعذّر الاتصال بتيليغرام: ${e.message}"
        }
    }

    private fun sendWhatsapp(ctx: Context, text: String): String {
        val phone = Prefs.getWaPhone(ctx)
        val key = Prefs.getWaKey(ctx)
        if (phone.isEmpty() || key.isNullOrEmpty()) return "إعدادات واتساب ناقصة: أضف رقم الهاتف ومفتاح CallMeBot في الإعدادات"
        if (text.isBlank()) return "نص الرسالة فارغ"
        return try {
            val url = "https://api.callmebot.com/whatsapp.php?phone=" +
                java.net.URLEncoder.encode(phone, "UTF-8") +
                "&text=" + java.net.URLEncoder.encode(text, "UTF-8") +
                "&apikey=" + java.net.URLEncoder.encode(key, "UTF-8")
            val conn = (URL(url).openConnection() as HttpURLConnection).apply {
                requestMethod = "GET"; connectTimeout = 15000; readTimeout = 30000
                setRequestProperty("User-Agent", "NativeAgent/1.0")
            }
            val code = conn.responseCode
            val body = (if (code in 200..299) conn.inputStream else conn.errorStream)
                ?.bufferedReader(Charsets.UTF_8)?.readText() ?: ""
            conn.disconnect()
            if (code in 200..299) "تم إرسال رسالة واتساب (استجابة: ${stripTags(body).take(120)})"
            else "فشل إرسال واتساب ($code): ${body.take(200)}"
        } catch (e: Exception) {
            "تعذّر الاتصال بواتساب: ${e.message}"
        }
    }

    private fun browsePage(url: String): String {
        if (!url.startsWith("http://") && !url.startsWith("https://")) return "الرابط يجب أن يبدأ بـ http أو https"
        return try {
            val conn = (URL("https://r.jina.ai/" + url).openConnection() as HttpURLConnection).apply {
                requestMethod = "GET"; connectTimeout = 20000; readTimeout = 60000
                setRequestProperty("User-Agent", "NativeAgent/1.0")
                setRequestProperty("Accept", "text/plain")
            }
            val code = conn.responseCode
            val body = if (code in 200..299) conn.inputStream.bufferedReader(Charsets.UTF_8).readText()
                       else conn.errorStream?.bufferedReader(Charsets.UTF_8)?.readText() ?: ""
            conn.disconnect()
            if (code !in 200..299) "فشل المتصفح السحابي (HTTP $code): ${body.take(200)}"
            else body.take(6000)
        } catch (e: Exception) {
            "تعذّر فتح الصفحة بالمتصفح السحابي: ${e.message}"
        }
    }

    private fun runShell(cmd: String): String {
        if (cmd.isEmpty()) return "لم يُعطَ أمر"
        return try {
            val p = ProcessBuilder("/system/bin/sh", "-c", cmd)
                .redirectErrorStream(true)
                .start()
            val sb = StringBuilder()
            val reader = Thread {
                try {
                    p.inputStream.bufferedReader().use { r -> sb.append(r.readText()) }
                } catch (e: Exception) { }
            }
            reader.start()
            val deadline = System.currentTimeMillis() + 15000
            while (System.currentTimeMillis() < deadline) {
                val done = try { p.exitValue(); true } catch (e: IllegalThreadStateException) { false }
                if (done) break
                Thread.sleep(100)
            }
            try { p.exitValue() } catch (e: Exception) { p.destroy() }
            reader.join(2000)
            val out = sb.toString()
            ("المخرجات:\n" + out.take(4000)).ifBlank { "نُفّذ الأمر دون مخرجات" }
        } catch (e: Exception) {
            "تعذّر تنفيذ الأمر: ${e.message}"
        }
    }

    private fun runTermux(ctx: Context, cmd: String): String {
        if (cmd.isEmpty()) return "لم يُعطَ أمر"
        val installed = try {
            ctx.packageManager.getPackageInfo("com.termux", 0); true
        } catch (e: Exception) { false }
        if (!installed) return "Termux غير مثبت على الهاتف — سأنفّذ الأمر في الشِل المحلي:\n" + runShell(cmd)
        return try {
            val intent = android.content.Intent("com.termux.RUN_COMMAND").apply {
                setClassName("com.termux", "com.termux.app.RunCommandService")
                putExtra("com.termux.RUN_COMMAND_PATH", "/data/data/com.termux/files/usr/bin/bash")
                putExtra("com.termux.RUN_COMMAND_ARGUMENTS", arrayOf("-lc", cmd))
                putExtra("com.termux.RUN_COMMAND_WORKDIR", "/data/data/com.termux/files/home")
                putExtra("com.termux.RUN_COMMAND_BACKGROUND", true)
                putExtra("com.termux.RUN_COMMAND_SESSION_ACTION", "0")
            }
            ctx.startService(intent)
            "أُرسل الأمر إلى Termux (شغّله وتأكد من تفعيل allow-external-apps في إعدادات Termux)"
        } catch (e: Exception) {
            "تعذّر إرسال الأمر إلى Termux: ${e.message}"
        }
    }

    private fun fetch(urlStr: String): String {
        if (!urlStr.startsWith("http://") && !urlStr.startsWith("https://")) return "الرابط يجب أن يبدأ بـ http أو https"
        val conn = (URL(urlStr).openConnection() as HttpURLConnection).apply {
            requestMethod = "GET"
            connectTimeout = 15000
            readTimeout = 20000
            setRequestProperty("User-Agent", "Mozilla/5.0 (Android) NativeAgent/1.0")
            instanceFollowRedirects = true
        }
        return try {
            val code = conn.responseCode
            if (code !in 200..299) return "فشل الطلب: رمز $code"
            val sb = StringBuilder()
            BufferedReader(InputStreamReader(conn.inputStream, Charsets.UTF_8)).use { r ->
                var line: String? = r.readLine()
                while (line != null && sb.length < 20000) {
                    sb.append(line).append('\n')
                    line = r.readLine()
                }
            }
            val text = sb.toString()
                .replace(Regex("(?is)<script.*?</script>"), " ")
                .replace(Regex("(?is)<style.*?</style>"), " ")
                .replace(Regex("(?s)<[^>]+>"), " ")
                .replace(Regex("\\s+"), " ")
                .trim()
            text.take(6000)
        } finally {
            conn.disconnect()
        }
    }
}

object Calc {
    private val prec = mapOf('+' to 1, '-' to 1, '*' to 2, '/' to 2, '%' to 2, '^' to 3)

    fun eval(src: String): Double {
        val tokens = tokenize(src)
        return parseExpr(tokens)
    }

    private fun tokenize(s: String): List<String> {
        val out = ArrayList<String>()
        var i = 0
        while (i < s.length) {
            val c = s[i]
            if (c.isWhitespace()) { i++; continue }
            if (c.isDigit() || c == '.') {
                var j = i
                while (j < s.length && (s[j].isDigit() || s[j] == '.')) j++
                out.add(s.substring(i, j)); i = j; continue
            }
            if (c in "+-*/%^()") { out.add(c.toString()); i++; continue }
            throw IllegalArgumentException("رمز غير مسموح: $c")
        }
        return out
    }

    private var pos = 0

    private fun parseExpr(t: List<String>): Double {
        var left = parseTerm(t)
        while (pos < t.size && (t[pos] == "+" || t[pos] == "-")) {
            val op = t[pos]; pos++
            val right = parseTerm(t)
            left = if (op == "+") left + right else left - right
        }
        return left
    }

    private fun parseTerm(t: List<String>): Double {
        var left = parsePower(t)
        while (pos < t.size && (t[pos] == "*" || t[pos] == "/" || t[pos] == "%")) {
            val op = t[pos]; pos++
            val right = parsePower(t)
            left = when (op) {
                "*" -> left * right
                "/" -> left / right
                else -> left % right
            }
        }
        return left
    }

    private fun parsePower(t: List<String>): Double {
        val base = parseUnary(t)
        if (pos < t.size && t[pos] == "^") {
            pos++
            return Math.pow(base, parsePower(t))
        }
        return base
    }

    private fun parseUnary(t: List<String>): Double {
        if (pos < t.size && t[pos] == "-") { pos++; return -parseUnary(t) }
        if (pos < t.size && t[pos] == "+") { pos++; return parseUnary(t) }
        return parseAtom(t)
    }

    private fun parseAtom(t: List<String>): Double {
        if (pos >= t.size) throw IllegalArgumentException("تعبير ناقص")
        val tok = t[pos]
        if (tok == "(") {
            pos++
            val v = parseExpr(t)
            if (pos >= t.size || t[pos] != ")") throw IllegalArgumentException("قوس ناقص")
            pos++
            return v
        }
        pos++
        return tok.toDoubleOrNull() ?: throw IllegalArgumentException("رقم غير صالح: $tok")
    }
}
