package com.example.nativeagent

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.content.res.Configuration
import android.graphics.Color
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.os.Bundle
import android.speech.tts.TextToSpeech
import android.text.InputType
import android.util.TypedValue
import android.view.Gravity
import android.view.View
import android.view.ViewGroup
import android.widget.Button
import android.widget.EditText
import android.widget.HorizontalScrollView
import android.widget.LinearLayout
import android.widget.PopupMenu
import android.widget.ScrollView
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AlertDialog
import androidx.appcompat.app.AppCompatActivity
import org.json.JSONArray
import org.json.JSONObject
import java.util.Locale

class MainActivity : AppCompatActivity() {

    private lateinit var messages: LinearLayout
    private lateinit var scroll: ScrollView
    private lateinit var input: EditText
    private lateinit var send: TextView
    private lateinit var titleView: TextView
    private lateinit var subTitleView: TextView
    private lateinit var session: Sessions.Session
    private var history: JSONArray = JSONArray()
    private var typingBubble: View? = null
    private var tts: TextToSpeech? = null

    private val busy: Boolean get() = Sessions.running.contains(session.id)

    private val isDark: Boolean
        get() = (resources.configuration.uiMode and Configuration.UI_MODE_NIGHT_MASK) ==
            Configuration.UI_MODE_NIGHT_YES

    private fun c(light: Int, dark: Int): Int = if (isDark) dark else light

    private val PRIMARY = Color.parseColor("#6C4DFF")
    private val PRIMARY2 = Color.parseColor("#9B6BFF")

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        window.statusBarColor = Color.parseColor("#5B3EDB")

        val root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            background = GradientDrawable(
                GradientDrawable.Orientation.TOP_BOTTOM,
                if (isDark) intArrayOf(Color.parseColor("#0E0E14"), Color.parseColor("#14141F"))
                else intArrayOf(Color.parseColor("#FBFAFF"), Color.parseColor("#EEEAFE"))
            )
        }

        // ---------- header ----------
        val header = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            setPadding(dp(16), dp(16), dp(6), dp(18))
            val br = dp(24).toFloat()
            background = GradientDrawable(
                GradientDrawable.Orientation.TL_BR, intArrayOf(PRIMARY, PRIMARY2)
            ).apply { cornerRadii = floatArrayOf(0f, 0f, 0f, 0f, br, br, br, br) }
        }
        val logo = TextView(this).apply {
            text = "✦"
            textSize = 20f
            setTextColor(Color.WHITE)
            setPadding(dp(10), dp(6), dp(10), dp(6))
            background = GradientDrawable().apply {
                shape = GradientDrawable.OVAL
                setColor(Color.parseColor("#33FFFFFF"))
            }
        }
        header.addView(logo)
        val titles = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(10), 0, 0, 0)
        }
        titleView = TextView(this).apply {
            text = "وكيل"
            textSize = 19f
            setTypeface(null, Typeface.BOLD)
            setTextColor(Color.WHITE)
        }
        subTitleView = TextView(this).apply {
            text = "Gemini ▾"
            textSize = 11f
            setTextColor(Color.parseColor("#FFFFFFFF"))
            setPadding(dp(9), dp(3), dp(9), dp(3))
            background = GradientDrawable().apply {
                cornerRadius = dp(12).toFloat()
                setColor(Color.parseColor("#33FFFFFF"))
            }
            setOnClickListener { showModelPicker() }
        }
        titles.addView(titleView)
        titles.addView(subTitleView)
        header.addView(titles, LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f))

        val menuBtn = TextView(this).apply {
            text = "⋮"
            textSize = 24f
            setTextColor(Color.WHITE)
            setPadding(dp(14), dp(4), dp(14), dp(8))
            setOnClickListener { showMenu(it) }
        }
        header.addView(menuBtn)
        root.addView(header)

        // ---------- messages ----------
        scroll = ScrollView(this).apply { isFillViewport = true }
        messages = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(12), dp(10), dp(12), dp(12))
        }
        scroll.addView(messages, ViewGroup.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT))
        root.addView(scroll, LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, 0, 1f))

        // ---------- input bar ----------
        val bar = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.BOTTOM
            setPadding(dp(10), dp(6), dp(10), dp(12))
        }
        input = EditText(this).apply {
            hint = "اكتب رسالتك…"
            setHintTextColor(c(Color.parseColor("#9A97B5"), Color.parseColor("#6F6D80")))
            setTextColor(c(Color.parseColor("#1B1B22"), Color.parseColor("#ECECF2")))
            textSize = 15f
            inputType = InputType.TYPE_CLASS_TEXT or InputType.TYPE_TEXT_FLAG_MULTI_LINE or InputType.TYPE_TEXT_FLAG_CAP_SENTENCES
            minLines = 1
            maxLines = 5
            background = GradientDrawable().apply {
                cornerRadius = dp(24).toFloat()
                setColor(c(Color.WHITE, Color.parseColor("#1C1C26")))
                setStroke(dp(1), c(Color.parseColor("#E2DCF9"), Color.parseColor("#2E2E3D")))
            }
            setPadding(dp(16), dp(10), dp(16), dp(10))
        }
        bar.addView(input, LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f)
            .apply { marginEnd = dp(8) })

        send = TextView(this).apply {
            text = "➤"
            textSize = 20f
            gravity = Gravity.CENTER
            setTextColor(Color.WHITE)
            background = GradientDrawable(GradientDrawable.Orientation.TL_BR, intArrayOf(PRIMARY, PRIMARY2)).apply {
                shape = GradientDrawable.OVAL
            }
            setOnClickListener { onSend() }
        }
        bar.addView(send, LinearLayout.LayoutParams(dp(46), dp(46)))
        root.addView(bar)

        setContentView(root)

        tts = TextToSpeech(this) { status ->
            if (status == TextToSpeech.SUCCESS) tts?.language = Locale("ar")
        }

        val savedModel = Prefs.getModel(this)
        if (savedModel == Prefs.OLD_DEFAULT_MODEL || savedModel == "gemini-2.5-flash" || savedModel == "gemini-2.5-flash-lite") {
            Prefs.setModel(this, Prefs.DEFAULT_MODEL)
        }
        session = Sessions.ensure(this)
        history = session.history
        refreshHeader()
        renderHistory()
        updateSendButton()

        if (Prefs.getKey(this).isNullOrEmpty()) {
            startActivity(Intent(this, SettingsActivity::class.java))
        }
    }

    override fun onResume() {
        super.onResume()
        refreshHeader()
    }

    private fun refreshHeader() {
        val t = session.title
        titleView.text = if (t.length > 22) t.take(22) + "…" else t
        val mark = if (Sessions.running.contains(session.id)) " • ⏳" else ""
        subTitleView.text = Prefs.getModel(this) + " ▾" + mark
    }

    private fun showMenu(anchor: View) {
        val pop = PopupMenu(this, anchor)
        pop.menu.add(0, 1, 0, "محادثة جديدة")
        pop.menu.add(0, 2, 1, "المحادثات")
        pop.menu.add(0, 3, 2, "الإعدادات")
        pop.menu.add(0, 4, 3, "تشغيل رابط صوت/فيديو")
        pop.menu.add(0, 5, 4, "اختبار الأدوات")
        pop.menu.add(0, 6, 5, "🐞 سجل التصحيح")
        pop.menu.add(0, 7, 6, "🔁 تبديل النموذج")
        pop.menu.add(0, 8, 7, "📤 تصدير المحادثة")
        pop.setOnMenuItemClickListener { item ->
            when (item.itemId) {
                1 -> {
                    session = Sessions.create(this)
                    history = session.history
                    refreshHeader(); renderHistory(); updateSendButton()
                }
                2 -> showSessionsDialog()
                3 -> startActivity(Intent(this, SettingsActivity::class.java))
                4 -> showMediaDialog()
                5 -> runSelfTest()
                6 -> showDebugDialog()
                7 -> showModelPicker()
                8 -> exportChat()
            }
            true
        }
        pop.show()
    }

    private fun stepsJson(trace: List<Gemini.Step>): String {
        val a = JSONArray()
        for (st in trace) a.put(st.toJson())
        return a.toString()
    }

    private fun countToolSteps(json: String): Int {
        return try {
            val a = JSONArray(json)
            var n = 0
            for (i in 0 until a.length()) if (a.optJSONObject(i)?.optString("kind") == "tool") n++
            n
        } catch (e: Exception) { 0 }
    }

    private fun buildStepsView(json: String): View {
        val box = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(12), dp(10), dp(12), dp(10))
            background = GradientDrawable().apply {
                cornerRadius = dp(14).toFloat()
                setColor(c(Color.parseColor("#F4F1FF"), Color.parseColor("#191926")))
                setStroke(dp(1), c(Color.parseColor("#E2DAFF"), Color.parseColor("#2C2A45")))
            }
            visibility = View.GONE
        }
        val arr = try { JSONArray(json) } catch (e: Exception) { null }
        if (arr == null || arr.length() == 0) {
            box.addView(TextView(this).apply {
                text = "∅ لم تُستدعَ أدوات — رد مباشر من النموذج"
                textSize = 12f
                setTextColor(c(Color.parseColor("#8B88A8"), Color.parseColor("#A9A7BC")))
            })
            return box
        }
        // title bar of the timeline
        box.addView(TextView(this).apply {
            text = "🧭 مسار التنفيذ"
            textSize = 12.5f
            setTypeface(null, Typeface.BOLD)
            setTextColor(c(Color.parseColor("#3A2E7A"), Color.parseColor("#C7BCFF")))
            setPadding(0, 0, 0, dp(4))
        })

        var n = 0
        var lastWasTool = false
        for (i in 0 until arr.length()) {
            val o = arr.optJSONObject(i) ?: continue
            val st = Gemini.Step.fromJson(o)
            if (st.kind == "thought") {
                val tv = TextView(this).apply {
                    text = "💭 " + st.text
                    textSize = 11.5f
                    setTypeface(null, Typeface.ITALIC)
                    setTextColor(c(Color.parseColor("#6E6A8C"), Color.parseColor("#9D9BB5")))
                    setPadding(dp(34), dp(2), 0, dp(2))
                }
                box.addView(tv)
                continue
            }
            n++
            if (lastWasTool) {
                box.addView(TextView(this).apply {
                    text = "↓"
                    textSize = 12f
                    setTextColor(c(Color.parseColor("#C9BEFF"), Color.parseColor("#4A4470")))
                    setPadding(dp(6), 0, 0, 0)
                })
            }
            lastWasTool = true

            val row = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL }

            // accent bar
            val bar = View(this).apply {
                background = GradientDrawable(GradientDrawable.Orientation.TOP_BOTTOM, intArrayOf(PRIMARY, PRIMARY2)).apply {
                    cornerRadius = dp(2).toFloat()
                }
            }
            row.addView(bar, LinearLayout.LayoutParams(dp(3), ViewGroup.LayoutParams.MATCH_PARENT).apply { marginEnd = dp(8) })

            // numbered badge
            val badge = TextView(this).apply {
                text = n.toString()
                textSize = 11f
                setTypeface(null, Typeface.BOLD)
                setTextColor(Color.WHITE)
                gravity = Gravity.CENTER
                background = GradientDrawable(GradientDrawable.Orientation.TL_BR, intArrayOf(PRIMARY, PRIMARY2)).apply {
                    shape = GradientDrawable.OVAL
                }
            }
            row.addView(badge, LinearLayout.LayoutParams(dp(22), dp(22)).apply { marginEnd = dp(8); gravity = Gravity.TOP })

            val col = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL }
            col.addView(TextView(this).apply {
                text = toolIcon(st.name) + "  " + st.name + "   ·   " + (if (st.cached) "⚡ ذاكرة مؤقتة" else st.ms.toString() + " ms")
                textSize = 12.5f
                setTypeface(Typeface.MONOSPACE, Typeface.BOLD)
                setTextColor(c(Color.parseColor("#3A2E7A"), Color.parseColor("#C7BCFF")))
            })
            val details = LinearLayout(this).apply {
                orientation = LinearLayout.VERTICAL
                visibility = View.GONE
            }
            if (st.args.isNotEmpty() && st.args != "{}") {
                details.addView(TextView(this).apply {
                    text = prettyArgs(st.args)
                    textSize = 10.5f
                    typeface = Typeface.MONOSPACE
                    setTextColor(c(Color.parseColor("#7B7796"), Color.parseColor("#8F8DA8")))
                    setPadding(0, dp(2), 0, dp(2))
                })
            }
            if (st.result.isNotEmpty()) {
                details.addView(TextView(this).apply {
                    text = "↳ " + st.result
                    textSize = 11.5f
                    setTextColor(c(Color.parseColor("#4A4763"), Color.parseColor("#B9B7CC")))
                    setPadding(0, dp(2), 0, 0)
                })
            }
            col.addView(details)
            val hint = TextView(this).apply {
                text = "اضغط للتفاصيل ▾"
                textSize = 10f
                setTextColor(c(Color.parseColor("#9A97B5"), Color.parseColor("#7E7C96")))
                setPadding(0, dp(2), 0, 0)
            }
            col.addView(hint)
            row.setOnClickListener {
                val open = details.visibility == View.GONE
                details.visibility = if (open) View.VISIBLE else View.GONE
                hint.text = if (open) "طيّ التفاصيل ▴" else "اضغط للتفاصيل ▾"
            }
            row.addView(col, LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f))
            box.addView(row, LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT
            ).apply { topMargin = dp(3); bottomMargin = dp(3) })
        }
        return box
    }

    private fun showDebugDialog() {
        val log = Debug.read(this)
        val msg = if (!Prefs.isDebug(this)) {
            "وضع التصحيح متوقف.\nفعّله من: القائمة ⋮ ← الإعدادات ← «وضع التصحيح»، ثم أعد الطلب.\n\nآخر سجل محفوظ:\n" + log.takeLast(6000).ifEmpty { "(لا يوجد)" }
        } else log.takeLast(8000).ifEmpty { "(السجل فارغ — أرسل طلبًا ثم أعد الفتح)" }
        val tv = TextView(this).apply {
            text = msg
            textSize = 10.5f
            typeface = Typeface.MONOSPACE
            setTextIsSelectable(true)
            setPadding(dp(14), dp(10), dp(14), dp(10))
        }
        val sv = ScrollView(this).apply { addView(tv) }
        val dlg = AlertDialog.Builder(this)
            .setTitle("🐞 سجل التصحيح")
            .setView(sv)
            .setPositiveButton("إغلاق", null)
            .setNeutralButton("نسخ", null)
            .setNegativeButton("مسح", null)
            .show()
        dlg.getButton(AlertDialog.BUTTON_NEUTRAL)?.setOnClickListener {
            val cm = getSystemService(CLIPBOARD_SERVICE) as ClipboardManager
            cm.setPrimaryClip(ClipData.newPlainText("debug log", tv.text))
            Toast.makeText(this, "تم نسخ السجل", Toast.LENGTH_SHORT).show()
        }
        dlg.getButton(AlertDialog.BUTTON_NEGATIVE)?.setOnClickListener {
            Debug.clear(this)
            tv.text = "(تم مسح السجل)"
        }
    }

    private fun installLastFile() {
        val uriStr = Prefs.getLastFileUri(this)
        if (uriStr.isEmpty()) { Toast.makeText(this, "لا يوجد APK محفوظ — نفّذ بناءً أولًا", Toast.LENGTH_SHORT).show(); return }
        try {
            val i = Intent(Intent.ACTION_VIEW).apply {
                setDataAndType(android.net.Uri.parse(uriStr), "application/vnd.android.package-archive")
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            }
            startActivity(i)
        } catch (e: Exception) {
            Toast.makeText(this, "فشل فتح شاشة التثبيت: ${e.message}", Toast.LENGTH_SHORT).show()
        }
    }

    private fun shareLastFile() {
        val uriStr = Prefs.getLastFileUri(this)
        if (uriStr.isEmpty()) { Toast.makeText(this, "لا يوجد ملف محفوظ — اطلب حفظ APK أولًا", Toast.LENGTH_SHORT).show(); return }
        try {
            val send = Intent(Intent.ACTION_SEND).apply {
                type = "application/vnd.android.package-archive"
                putExtra(Intent.EXTRA_STREAM, android.net.Uri.parse(uriStr))
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            }
            startActivity(Intent.createChooser(send, "مشاركة الملف"))
        } catch (e: Exception) { Toast.makeText(this, "فشل فتح المشاركة: ${e.message}", Toast.LENGTH_SHORT).show() }
    }

    private fun exportChat() {
        val sb = StringBuilder()
        sb.append("# ").append(session.title).append("\n\n")
        for (i in 0 until history.length()) {
            val c = history.optJSONObject(i) ?: continue
            val role = c.optString("role")
            val parts = c.optJSONArray("parts") ?: continue
            val t = StringBuilder()
            for (j in 0 until parts.length()) {
                val x = parts.getJSONObject(j).optString("text")
                if (x.isNotEmpty() && x != "null") t.append(x)
            }
            val body = if (role == "model") Gemini.stripCalls(t.toString()) else t.toString()
            if (body.isBlank()) continue
            sb.append(if (role == "user") "## أنت\n\n" else "## الوكيل\n\n").append(body.trim()).append("\n\n")
        }
        if (sb.length < 30) { Toast.makeText(this, "المحادثة فارغة", Toast.LENGTH_SHORT).show(); return }
        val name = "chat-" + android.text.format.DateFormat.format("yyyyMMdd-HHmm", System.currentTimeMillis()) + ".md"
        val content = sb.toString()
        Thread {
            val res = Tools.saveTextFile(applicationContext, name, content)
            runOnUiThread { Toast.makeText(this, res, Toast.LENGTH_LONG).show() }
        }.start()
    }

    private fun showModelPicker() {
        if (Prefs.getProvider(this) == "groq") {
            val curG = Prefs.getGroqModel(this)
            val gm = ArrayList<String>()
            for (m in Gemini.GROQ_MODELS) if (!gm.contains(m)) gm.add(m)
            if (!gm.contains(curG)) gm.add(0, curG)
            val gl = gm.map { (if (it == curG) "• " else "  ") + it }.toTypedArray() + arrayOf("✏️ إدخال يدوي…")
            AlertDialog.Builder(this)
                .setTitle("نموذج Groq")
                .setItems(gl) { _, which ->
                    if (which < gm.size) {
                        Prefs.setGroqModel(this, gm[which])
                        refreshHeader()
                    } else {
                        val edit = EditText(this).apply {
                            hint = Prefs.DEFAULT_GROQ_MODEL
                            setText(curG)
                            inputType = InputType.TYPE_CLASS_TEXT
                        }
                        AlertDialog.Builder(this)
                            .setTitle("اسم نموذج Groq")
                            .setView(edit)
                            .setPositiveButton("حفظ") { _, _ ->
                                val v = edit.text.toString().trim()
                                if (v.isNotEmpty()) { Prefs.setGroqModel(this, v); refreshHeader() }
                            }
                            .setNegativeButton("إلغاء", null)
                            .show()
                    }
                }
                .setPositiveButton("إغلاق", null)
                .show()
            return
        }
        val cur = Prefs.getModel(this)
        val models = ArrayList<String>()
        for (m in Gemini.MODEL_CHAIN) if (!models.contains(m)) models.add(m)
        if (!models.contains(cur)) models.add(0, cur)
        val labels = models.map { (if (it == cur) "• " else "  ") + it }.toTypedArray() +
            arrayOf("🔄 اختيار تلقائي من حسابك", "✏️ إدخال يدوي…")
        AlertDialog.Builder(this)
            .setTitle("اختر النموذج")
            .setItems(labels) { _, which ->
                if (which < models.size) {
                    Prefs.setModel(this, models[which])
                    refreshHeader()
                    Toast.makeText(this, "النموذج: " + models[which], Toast.LENGTH_SHORT).show()
                } else if (which == models.size) {
                    val key = Prefs.getKey(this)
                    if (key.isNullOrEmpty()) { Toast.makeText(this, "أدخل مفتاح Gemini أولًا", Toast.LENGTH_SHORT).show(); return@setItems }
                    Toast.makeText(this, "أختار أفضل نموذج متاح…", Toast.LENGTH_SHORT).show()
                    Thread {
                        val m = Gemini.resolveModel(key)
                        runOnUiThread {
                            if (m != null) {
                                Prefs.setModel(this, m)
                                refreshHeader()
                                Toast.makeText(this, "تم الاختيار: $m", Toast.LENGTH_SHORT).show()
                            } else Toast.makeText(this, "تعذّر جلب قائمة النماذج", Toast.LENGTH_SHORT).show()
                        }
                    }.start()
                } else {
                    val edit = EditText(this).apply {
                        hint = "gemini-3.5-flash-lite"
                        setText(cur)
                        inputType = InputType.TYPE_CLASS_TEXT
                    }
                    AlertDialog.Builder(this)
                        .setTitle("اسم النموذج")
                        .setView(edit)
                        .setPositiveButton("حفظ") { _, _ ->
                            val v = edit.text.toString().trim()
                            if (v.isNotEmpty()) {
                                Prefs.setModel(this, v)
                                refreshHeader()
                            }
                        }
                        .setNegativeButton("إلغاء", null)
                        .show()
                }
            }
            .setPositiveButton("إغلاق", null)
            .show()
    }

    private fun runSelfTest() {
        val dlg = AlertDialog.Builder(this)
            .setTitle("اختبار الأدوات")
            .setMessage("جارٍ تنفيذ الاختبارات…")
            .setCancelable(false)
            .show()
        Thread {
            val report = SelfTest.run(applicationContext)
            runOnUiThread {
                dlg.setMessage(report)
                dlg.getButton(AlertDialog.BUTTON_POSITIVE)?.visibility = View.VISIBLE
            }
        }.start()
        dlg.setButton(AlertDialog.BUTTON_POSITIVE, "إغلاق") { d, _ -> d.dismiss() }
    }

    private fun showMediaDialog() {
        val edit = EditText(this).apply {
            hint = "https://… رابط mp3 أو mp4 أو m3u8"
            inputType = InputType.TYPE_CLASS_TEXT or InputType.TYPE_TEXT_VARIATION_URI
        }
        AlertDialog.Builder(this)
            .setTitle("تشغيل وسائط")
            .setView(edit)
            .setPositiveButton("تشغيل") { _, _ ->
                val u = edit.text.toString().trim()
                if (u.startsWith("http")) startActivity(Intent(this, PlayerActivity::class.java).putExtra("url", u))
                else Toast.makeText(this, "الرابط يجب أن يبدأ بـ http", Toast.LENGTH_SHORT).show()
            }
            .setNegativeButton("إلغاء", null)
            .show()
    }

    private fun showSessionsDialog() {
        val list = Sessions.all(this)
        val labels = list.map { s ->
            val mark = if (Sessions.running.contains(s.id)) "⏳ " else ""
            val cur = if (s.id == session.id) "• " else ""
            "$cur$mark${s.title} (${s.history.length() / 2} رسائل)"
        }.toTypedArray()
        AlertDialog.Builder(this)
            .setTitle("المحادثات")
            .setItems(labels) { _, which ->
                val s = list[which]
                session = s
                history = s.history
                Sessions.setCurrent(this, s.id)
                refreshHeader(); renderHistory(); updateSendButton()
            }
            .setNeutralButton("حذف الحالية") { _, _ ->
                if (!busy) {
                    Sessions.delete(this, session.id)
                    session = Sessions.ensure(this)
                    history = session.history
                    refreshHeader(); renderHistory(); updateSendButton()
                } else Toast.makeText(this, "لا يمكن حذف محادثة قيد التنفيذ", Toast.LENGTH_SHORT).show()
            }
            .setPositiveButton("إغلاق", null)
            .show()
    }

    private fun updateSendButton() {
        send.isEnabled = !busy
        send.alpha = if (busy) 0.45f else 1f
        send.text = if (busy) "…" else "➤"
    }

    private fun renderHistory() {
        messages.removeAllViews()
        typingBubble = null
        var modelIdx = 0
        for (i in 0 until history.length()) {
            val c = history.optJSONObject(i) ?: continue
            val role = c.optString("role")
            val parts = c.optJSONArray("parts") ?: continue
            val text = StringBuilder()
            for (j in 0 until parts.length()) {
                val t = parts.getJSONObject(j).optString("text")
                if (t.isNotEmpty() && t != "null") text.append(t)
            }
            if (text.isEmpty()) continue
            if (role == "user") addBubble(text.toString(), true)
            else if (role == "model") {
                val st = session.steps.optString(modelIdx, "")
                addBubble(Gemini.stripCalls(text.toString()), false, st)
                modelIdx++
            }
        }
        if (history.length() == 0) showWelcome()
        scroll.post { scroll.fullScroll(View.FOCUS_DOWN) }
    }

    private fun showWelcome() {
        val box = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(8), dp(24), dp(8), dp(8))
        }
        box.addView(TextView(this).apply {
            text = "مرحبًا 👋"
            textSize = 24f
            setTypeface(null, Typeface.BOLD)
            setTextColor(c(Color.parseColor("#1B1B22"), Color.parseColor("#F2F2F7")))
        })
        box.addView(TextView(this).apply {
            text = "أنا وكيلك داخل الهاتف: بحث وفلترة، كتب ومستندات صفحة بصفحة، تنفيذ كود، فهم صوت وفيديو، ومراسلة — كل ذلك بأدوات حقيقية."
            textSize = 14f
            setPadding(0, dp(6), 0, dp(16))
            setTextColor(c(Color.parseColor("#6A6786"), Color.parseColor("#A9A7BC")))
        })
        val suggestions = listOf(
            "ابحث عن أخبار الذكاء الاصطناعي هذا الأسبوع مع 3 مصادر وروابطها",
            "لخّص لي صفحة https://example.com",
            "اكتب لي كود بايثون يحسب الأعداد الأولية"
        )
        val row = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL }
        for (sug in suggestions) {
            val c = chip(sug)
            c.layoutParams.width = dp(230)
            row.addView(c)
        }
        val hs = HorizontalScrollView(this).apply {
            isHorizontalScrollBarEnabled = false
            addView(row)
        }
        box.addView(hs)
        messages.addView(box)
    }

    private fun chip(text: String): TextView {
        val v = TextView(this).apply {
            this.text = text
            textSize = 13.5f
            setTextColor(c(PRIMARY, Color.parseColor("#B7A4FF")))
            setPadding(dp(14), dp(10), dp(14), dp(10))
            background = GradientDrawable().apply {
                cornerRadius = dp(16).toFloat()
                setColor(c(Color.WHITE, Color.parseColor("#1C1C26")))
                setStroke(dp(1), c(Color.parseColor("#DCD4FF"), Color.parseColor("#3A3560")))
            }
            setOnClickListener {
                if (busy) return@setOnClickListener
                input.setText(this.text)
                onSend()
            }
        }
        val lp = LinearLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT)
        lp.topMargin = dp(8)
        v.layoutParams = lp
        return v
    }

    private fun addBubble(text: String, user: Boolean, steps: String = ""): TextView {
        var ret: TextView = TextView(this)
        if (user) {
            val tv = TextView(this).apply {
                textSize = 15f
                setTextColor(Color.WHITE)
                setPadding(dp(14), dp(10), dp(14), dp(10))
                val r = dp(18).toFloat()
                val small = dp(6).toFloat()
                background = GradientDrawable(GradientDrawable.Orientation.TL_BR, intArrayOf(PRIMARY, PRIMARY2)).apply {
                    cornerRadii = floatArrayOf(r, r, r, r, small, small, r, r)
                }
                maxWidth = (resources.displayMetrics.widthPixels * 0.82f).toInt()
                Markdown.apply(this, text)
            }
            ret = tv
            val row = LinearLayout(this).apply {
                orientation = LinearLayout.HORIZONTAL
                gravity = Gravity.END
                setPadding(0, dp(4), 0, dp(4))
            }
            row.addView(tv)
            messages.addView(row)
        } else {
            val row = LinearLayout(this).apply {
                orientation = LinearLayout.HORIZONTAL
                gravity = Gravity.TOP
                setPadding(0, dp(4), 0, dp(4))
            }
            val avatar = TextView(this).apply {
                this.text = "AI"
                textSize = 10f
                setTypeface(null, Typeface.BOLD)
                setTextColor(Color.WHITE)
                gravity = Gravity.CENTER
                background = GradientDrawable(GradientDrawable.Orientation.TL_BR, intArrayOf(PRIMARY, PRIMARY2)).apply {
                    shape = GradientDrawable.OVAL
                }
            }
            val avLp = LinearLayout.LayoutParams(dp(30), dp(30)).apply { marginEnd = dp(8) }
            row.addView(avatar, avLp)

            val col = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL }
            val bubble = LinearLayout(this).apply {
                orientation = LinearLayout.VERTICAL
                setPadding(dp(2), dp(2), dp(2), dp(2))
            }
            addMessageContent(bubble, text)
            col.addView(bubble)
            val actions = LinearLayout(this).apply {
                orientation = LinearLayout.HORIZONTAL
                setPadding(dp(2), dp(6), 0, 0)
            }
            actions.addView(actionPill("🔊 استماع") {
                val t = tts
                if (t == null) Toast.makeText(this@MainActivity, "النطق غير متاح", Toast.LENGTH_SHORT).show()
                else t.speak(text, TextToSpeech.QUEUE_FLUSH, null, "msg")
            })
            actions.addView(actionPill("📋 نسخ") {
                val cm = getSystemService(CLIPBOARD_SERVICE) as ClipboardManager
                cm.setPrimaryClip(ClipData.newPlainText("رد الوكيل", text))
                Toast.makeText(this@MainActivity, "تم النسخ", Toast.LENGTH_SHORT).show()
            })
            if (steps.contains("save_apk") || steps.contains("save_file")) {
                actions.addView(actionPill("📤 مشاركة الملف") { shareLastFile() })
            }
            if (steps.contains("github_build_apk") || steps.contains("gitlab_build_apk") || steps.contains("custom_ci_build") || steps.contains("save_apk") || steps.contains("install_file")) {
                actions.addView(actionPill("⬇️ تثبيت") { installLastFile() })
            }
            if (steps.isNotBlank()) {
                val stepsBox = buildStepsView(steps)
                val count = countToolSteps(steps)
                val toggle = actionPill("🧭 خطوات التنفيذ ($count)") {
                    stepsBox.visibility = if (stepsBox.visibility == View.GONE) View.VISIBLE else View.GONE
                }
                actions.addView(toggle)
                col.addView(actions)
                col.addView(stepsBox, LinearLayout.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT
                ).apply { topMargin = dp(4) })
            } else {
                col.addView(actions)
            }
            row.addView(col)
            messages.addView(row)
        }
        scroll.post { scroll.fullScroll(View.FOCUS_DOWN) }
        return ret
    }

    private fun addTextPart(container: LinearLayout, part: String, color: Int) {
        val t = part.trim('\n')
        if (t.isEmpty()) return
        val tv = TextView(this).apply {
            textSize = 15f
            setTextColor(color)
            setPadding(dp(2), dp(4), dp(2), dp(4))
            Markdown.apply(this, t)
        }
        val lines = t.lines().size
        if (t.length > 450 || lines > 8) {
            tv.maxLines = 8
            tv.ellipsize = android.text.TextUtils.TruncateAt.END
            val toggle = TextView(this).apply {
                text = "▾ عرض النص كاملاً ($lines سطر · ${t.length} حرف)"
                textSize = 11.5f
                setTextColor(c(Color.parseColor("#7A6BA8"), Color.parseColor("#A99BF0")))
                setPadding(dp(2), dp(2), dp(2), dp(6))
                setOnClickListener {
                    if (tv.maxLines == 8) {
                        tv.maxLines = Integer.MAX_VALUE
                        tv.ellipsize = null
                        text = "▴ طيّ النص"
                    } else {
                        tv.maxLines = 8
                        tv.ellipsize = android.text.TextUtils.TruncateAt.END
                        text = "▾ عرض النص كاملاً ($lines سطر · ${t.length} حرف)"
                    }
                }
            }
            container.addView(tv)
            container.addView(toggle)
        } else {
            container.addView(tv)
        }
    }

    private fun addMessageContent(container: LinearLayout, text: String) {
        val tColor = c(Color.parseColor("#1B1B22"), Color.parseColor("#ECECF2"))
        var i = 0
        val len = text.length
        while (i < len) {
            val start = text.indexOf("```", i)
            if (start < 0) {
                addTextPart(container, text.substring(i), tColor)
                break
            }
            if (start > i) addTextPart(container, text.substring(i, start), tColor)
            val nl = text.indexOf('\n', start + 3)
            if (nl < 0) {
                addTextPart(container, text.substring(start), tColor)
                break
            }
            val firstLine = text.substring(start + 3, nl).trim()
            val lang: String
            val codeStart: Int
            if (firstLine.length <= 15 && !firstLine.contains(" ")) {
                lang = firstLine
                codeStart = nl + 1
            } else {
                lang = ""
                codeStart = start + 3
            }
            val end = text.indexOf("```", codeStart)
            if (end < 0) {
                addTextPart(container, text.substring(start), tColor)
                break
            }
            addCodeCard(container, lang, text.substring(codeStart, end).trimEnd())
            i = end + 3
        }
    }

    private fun addCodeCard(container: LinearLayout, lang: String, code: String) {
        val lines = code.lines().size
        val card = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            background = GradientDrawable().apply {
                cornerRadius = dp(10).toFloat()
                setColor(Color.parseColor("#17171F"))
            }
            setPadding(dp(10), dp(8), dp(10), dp(8))
        }
        val head = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
        }
        head.addView(TextView(this).apply {
            text = (if (lang.isEmpty()) "كود" else "كود $lang") + " • $lines سطر"
            textSize = 11f
            setTextColor(Color.parseColor("#9C9AB8"))
        }, LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f))
        head.addView(TextView(this).apply {
            text = "📋 نسخ"
            textSize = 11f
            setTextColor(Color.parseColor("#B7A4FF"))
            setPadding(dp(8), dp(2), dp(8), dp(2))
            setOnClickListener {
                val cm = getSystemService(CLIPBOARD_SERVICE) as ClipboardManager
                cm.setPrimaryClip(ClipData.newPlainText("code", code))
                Toast.makeText(this@MainActivity, "تم نسخ الكود", Toast.LENGTH_SHORT).show()
            }
        })
        val body = TextView(this).apply {
            text = code
            textSize = 12f
            typeface = Typeface.MONOSPACE
            setTextColor(Color.parseColor("#E8E6F2"))
            setTextIsSelectable(true)
            maxLines = 6
            ellipsize = android.text.TextUtils.TruncateAt.END
            setPadding(0, dp(4), 0, dp(2))
        }
        val toggle = TextView(this).apply {
            text = "▾ عرض الكود كامل ($lines سطر)"
            textSize = 11.5f
            setTextColor(Color.parseColor("#B7A4FF"))
            setPadding(0, dp(4), 0, 0)
            setOnClickListener {
                if (body.maxLines == 6) {
                    body.maxLines = Integer.MAX_VALUE
                    body.ellipsize = null
                    text = "▴ طيّ الكود"
                } else {
                    body.maxLines = 6
                    body.ellipsize = android.text.TextUtils.TruncateAt.END
                    text = "▾ عرض الكود كامل ($lines سطر)"
                }
            }
        }
        card.addView(head)
        card.addView(body)
        card.addView(toggle)
        container.addView(card, LinearLayout.LayoutParams(
            ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT
        ).apply { topMargin = dp(4); bottomMargin = dp(4) })
    }

    private fun toolIcon(name: String): String = when (name) {
        "web_search" -> "🔍"
        "fetch_url", "browse_page" -> "🌐"
        "search_books", "book_details" -> "📚"
        "read_document" -> "📄"
        "calculator" -> "🧮"
        "get_current_time" -> "🕐"
        "save_note", "list_notes", "delete_note" -> "📝"
        "run_code" -> "💻"
        "run_shell", "run_termux" -> "🖥️"
        "send_telegram", "send_whatsapp" -> "📨"
        "analyze_media" -> "🎬"
        "play_media" -> "▶️"
        else -> "⚙"
    }

    private fun prettyArgs(json: String): String {
        if (json.isBlank() || json == "{}") return ""
        return try {
            val o = JSONObject(json)
            val sb = StringBuilder()
            val it = o.keys()
            while (it.hasNext()) {
                val k = it.next()
                val raw: Any? = o.opt(k)
                var v = if (raw == null) "" else raw.toString()
                if (v.length > 90) v = v.take(90) + "…"
                sb.append(k).append(": ").append(v).append("\n")
            }
            sb.toString().trim()
        } catch (e: Exception) { json.take(120) }
    }

    private fun actionPill(label: String, onClick: () -> Unit): TextView {
        return TextView(this).apply {
            text = label
            textSize = 11.5f
            setTextColor(c(Color.parseColor("#7A6BA8"), Color.parseColor("#A99BF0")))
            setPadding(dp(10), dp(5), dp(10), dp(5))
            background = GradientDrawable().apply {
                cornerRadius = dp(12).toFloat()
                setColor(c(Color.parseColor("#EFEAFF"), Color.parseColor("#22223A")))
            }
            setOnClickListener { onClick() }
            layoutParams = LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT
            ).apply { marginEnd = dp(6) }
        }
    }

    private fun onSend() {
        if (busy) return
        val text = input.text.toString().trim()
        if (text.isEmpty()) return
        val key = Prefs.activeKey(this)
        if (key.isNullOrEmpty()) {
            startActivity(Intent(this, SettingsActivity::class.java))
            return
        }

        val mySession = session
        val myHistory = history
        val model = Prefs.activeModel(this)
        val appCtx = applicationContext

        input.setText("")
        addBubble(text, true)
        Sessions.running.add(mySession.id)
        updateSendButton()
        refreshHeader()

        val progress = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(38), dp(2), dp(8), dp(10))
        }
        val head = TextView(this).apply {
            this.text = "🧠 يفكّر…"
            textSize = 13f
            setTextColor(c(Color.parseColor("#8B88A8"), Color.parseColor("#A9A7BC")))
        }
        val liveSteps = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL }
        progress.addView(head)
        progress.addView(liveSteps)
        messages.addView(progress)
        scroll.post { scroll.fullScroll(View.FOCUS_DOWN) }
        typingBubble = progress

        var liveStepNo = 0
        val startedAt = System.currentTimeMillis()
        val handler = android.os.Handler(android.os.Looper.getMainLooper())
        val ticker = object : Runnable {
            override fun run() {
                if (typingBubble === progress) {
                    val sec = ((System.currentTimeMillis() - startedAt) / 1000).toInt()
                    head.text = head.text.toString().substringBefore("  ⏱") + "  ⏱ " + sec + " ث"
                    handler.postDelayed(this, 500)
                }
            }
        }
        handler.postDelayed(ticker, 500)

        Thread {
            var answer: String? = null
            var error: String? = null
            val trace = ArrayList<Gemini.Step>()
            val thoughts = StringBuilder()
            try {
                answer = Gemini.run(appCtx, key, model, myHistory, text, { toolName ->
                    runOnUiThread { if (session.id == mySession.id) head.text = "⚙ يستخدم: $toolName …" }
                }, trace, thoughts) { st ->
                    runOnUiThread {
                        if (session.id == mySession.id) {
                            if (st.kind == "thought") {
                                liveSteps.addView(TextView(this).apply {
                                    this.text = "💭 " + st.text.replace("\n", " ").take(180)
                                    textSize = 11f
                                    setTypeface(null, Typeface.ITALIC)
                                    setTextColor(c(Color.parseColor("#6E6A8C"), Color.parseColor("#9D9BB5")))
                                    setPadding(0, dp(2), 0, 0)
                                })
                            } else {
                                liveStepNo++
                                head.text = "⚙ " + st.name + " … (خطوة " + liveStepNo + ")"
                                val card = LinearLayout(this).apply {
                                    orientation = LinearLayout.VERTICAL
                                    setPadding(dp(8), dp(5), dp(8), dp(5))
                                    background = GradientDrawable().apply {
                                        cornerRadius = dp(10).toFloat()
                                        setColor(c(Color.parseColor("#F4F1FF"), Color.parseColor("#191926")))
                                        setStroke(dp(1), c(Color.parseColor("#E2DAFF"), Color.parseColor("#2C2A45")))
                                    }
                                }
                                card.addView(TextView(this).apply {
                                    this.text = toolIcon(st.name) + "  " + liveStepNo + ". " + st.name + "   ·   " +
                                        (if (st.cached) "⚡ ذاكرة مؤقتة" else st.ms.toString() + " ms")
                                    textSize = 12f
                                    setTypeface(Typeface.MONOSPACE, Typeface.BOLD)
                                    setTextColor(c(Color.parseColor("#3A2E7A"), Color.parseColor("#C7BCFF")))
                                })
                                val pa = prettyArgs(st.args)
                                if (pa.isNotEmpty()) {
                                    card.addView(TextView(this).apply {
                                        this.text = pa
                                        textSize = 10.5f
                                        typeface = Typeface.MONOSPACE
                                        setTextColor(c(Color.parseColor("#6E6A8C"), Color.parseColor("#8F8DA8")))
                                        maxLines = 3
                                        ellipsize = android.text.TextUtils.TruncateAt.END
                                        setPadding(dp(4), dp(2), 0, 0)
                                    })
                                }
                                if (st.result.isNotEmpty()) {
                                    card.addView(TextView(this).apply {
                                        this.text = "↳ " + st.result
                                        textSize = 10.5f
                                        setTextColor(c(Color.parseColor("#4A4763"), Color.parseColor("#B9B7CC")))
                                        maxLines = 2
                                        ellipsize = android.text.TextUtils.TruncateAt.END
                                    })
                                }
                                liveSteps.addView(card, LinearLayout.LayoutParams(
                                    ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT
                                ).apply { topMargin = dp(3) })
                            }
                            scroll.post { scroll.fullScroll(View.FOCUS_DOWN) }
                        }
                    }
                }
            } catch (e: Gemini.AgentError) {
                error = e.message
            } catch (e: java.net.UnknownHostException) {
                error = "لا يوجد اتصال بالإنترنت — تعذّر الوصول إلى خادم Google. تحقق من بيانات الجوال أو Wi-Fi أو VPN ثم أعد المحاولة."
            } catch (e: java.net.SocketTimeoutException) {
                error = "انتهت مهلة الاتصال — الشبكة بطيئة أو محجوبة. أعد المحاولة."
            } catch (e: java.io.IOException) {
                error = "انقطع الاتصال أثناء الطلب (${e.javaClass.simpleName}). تحقق من الشبكة ثم أعد المحاولة."
            } catch (e: Exception) {
                error = "خطأ غير متوقع: ${e.javaClass.simpleName}: ${e.message ?: ""}"
            }

            if (error != null) {
                val trimmed = dropLastTurn(myHistory)
                while (myHistory.length() > 0) myHistory.remove(myHistory.length() - 1)
                for (i in 0 until trimmed.length()) myHistory.put(trimmed.get(i))
            }
            if (error == null) {
                var modelCount = 0
                for (i in 0 until myHistory.length()) {
                    val c = myHistory.optJSONObject(i) ?: continue
                    if (c.optString("role") == "model") modelCount++
                }
                val idx = modelCount - 1
                if (idx >= 0) {
                    while (mySession.steps.length() < idx) mySession.steps.put("")
                    val stepText = stepsJson(trace)
                    if (mySession.steps.length() == idx) mySession.steps.put(stepText)
                    else mySession.steps.put(idx, stepText)
                }
            }
            mySession.title = Sessions.titleFrom(myHistory)
            Sessions.save(appCtx, mySession)
            Sessions.running.remove(mySession.id)

            runOnUiThread {
                handler.removeCallbacks(ticker)
                if (session.id == mySession.id) {
                    typingBubble?.let { messages.removeView(it) }
                    typingBubble = null
                    if (error != null) {
                        val tv = TextView(this).apply {
                            this.text = "⚠ $error"
                            textSize = 14f
                            setTextColor(Color.parseColor("#D9342B"))
                            setPadding(dp(38), dp(2), dp(8), dp(10))
                        }
                        messages.addView(tv)
                    } else if (answer != null) {
                        addBubble(answer, false, stepsJson(trace))
                    }
                    updateSendButton()
                    refreshHeader()
                    scroll.post { scroll.fullScroll(View.FOCUS_DOWN) }
                }
            }
        }.start()
    }

    private fun dropLastTurn(arr: JSONArray): JSONArray {
        var lastUser = -1
        for (i in 0 until arr.length()) {
            val c = arr.getJSONObject(i)
            if (c.optString("role") == "user") {
                val parts = c.optJSONArray("parts") ?: continue
                if (parts.length() > 0 && parts.getJSONObject(0).has("text")) lastUser = i
            }
        }
        val out = JSONArray()
        for (i in 0 until arr.length()) if (i < lastUser) out.put(arr.get(i))
        return out
    }

    override fun onDestroy() {
        tts?.shutdown()
        tts = null
        super.onDestroy()
    }

    private fun dp(v: Int): Int = (resources.displayMetrics.density * v).toInt()
}
