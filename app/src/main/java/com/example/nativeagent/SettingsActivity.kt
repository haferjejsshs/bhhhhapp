package com.example.nativeagent

import android.os.Bundle
import android.text.InputType
import android.view.ViewGroup
import android.widget.Button
import android.widget.CheckBox
import android.widget.EditText
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity

class SettingsActivity : AppCompatActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setTitle("الإعدادات")
        val pad = (resources.displayMetrics.density * 20).toInt()
        val root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(pad, pad, pad, pad)
        }

        root.addView(TextView(this).apply {
            text = "مفتاح Gemini API"
            textSize = 18f
        })
        root.addView(TextView(this).apply {
            text = "أنشئه من Google AI Studio ثم الصقه هنا. يُخزَّن مشفّرًا على جهازك ولا يُرسل إلا إلى Google."
            textSize = 13f
        })

        val keyInput = EditText(this).apply {
            hint = "AIza..."
            inputType = InputType.TYPE_CLASS_TEXT or InputType.TYPE_TEXT_VARIATION_PASSWORD
            setText(Prefs.getKey(this@SettingsActivity) ?: "")
        }
        root.addView(keyInput, LinearLayout.LayoutParams(
            ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT))

        root.addView(TextView(this).apply {
            text = "النموذج"
            textSize = 18f
            setPadding(0, pad, 0, 0)
        })
        val modelInput = EditText(this).apply {
            hint = Prefs.DEFAULT_MODEL
            inputType = InputType.TYPE_CLASS_TEXT
            setText(Prefs.getModel(this@SettingsActivity))
        }
        root.addView(modelInput, LinearLayout.LayoutParams(
            ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT))
        root.addView(TextView(this).apply {
            text = "أمثلة: gemini-2.5-flash (الافتراضي)، gemini-2.5-pro، gemini-2.0-flash"
            textSize = 12f
        })

        fun section(title: String, hint: String) {
            root.addView(TextView(this).apply { text = title; textSize = 18f; setPadding(0, pad, 0, 0) })
            root.addView(TextView(this).apply { text = hint; textSize = 12f })
        }
        fun field(hint: String, value: String, secret: Boolean): EditText {
            val e = EditText(this).apply {
                this.hint = hint
                inputType = InputType.TYPE_CLASS_TEXT or
                    (if (secret) InputType.TYPE_TEXT_VARIATION_PASSWORD else 0)
                setText(value)
            }
            root.addView(e, LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT))
            return e
        }

        section("بحث الويب — مفتاح Serper (اختياري)",
            "بدونه يستخدم التطبيق DuckDuckGo المجاني. إن كان لديك مفتاح serper.dev الصقه هنا لنتائج Google.")
        val serperInput = field("Serper API key (اختياري)", Prefs.getSerper(this) ?: "", true)

        section("تيليغرام — بوت للإرسال",
            "أنشئ بوتًا من BotFather وخذ التوكن، وأرسل للبوت أي رسالة ثم اكتب chat id (رقمك من @userinfobot).")
        val tgTokenInput = field("توكن البوت", Prefs.getTgToken(this) ?: "", true)
        val tgChatInput = field("chat id", Prefs.getTgChat(this), false)

        section("واتساب — عبر CallMeBot",
            "أرسل من واتسابك: «I allow callmebot to send me messages» إلى +34 644 51 95 23 لتحصل على apikey، ثم أدخله هنا مع رقمك بصيغة دولية مثل 9665xxxxxxx.")
        val waPhoneInput = field("رقم واتساب", Prefs.getWaPhone(this), false)
        val waKeyInput = field("CallMeBot apikey", Prefs.getWaKey(this) ?: "", true)

        section("بناء APK سحابيًا — GitHub Actions",
            "أنشئ مستودعًا على GitHub، ثم توكنًا fine-grained بصلاحيات Contents و Actions و Workflows على هذا المستودع. اكتب اسم المستودع owner/repo.")
        val ghTokenInput = field("GitHub token (ghp_…)", Prefs.getGhToken(this) ?: "", true)
        val ghRepoInput = field("owner/repo", Prefs.getGhRepo(this), false)

        section("بناء APK سحابيًا — GitLab CI",
            "توكن GitLab بصلاحية api (أو write_repository + ci). اترك المستودع فارغًا لإنشاء مشروع native-agent-build تلقائيًا، أو اكتب المسار username/project.")
        val glTokenInput = field("GitLab token (glpat-…)", Prefs.getGlToken(this) ?: "", true)
        val glProjectInput = field("username/project (اختياري)", Prefs.getGlProject(this), false)

        section("CI مخصص — أي منصة أخرى (Webhook)",
            "رابط يستقبل JSON فيه files[] ويرجع JSON فيه apk_url (مثل n8n أو Pipedream أو Drone). المنصات المدمجة: GitHub Actions + GitLab CI + هذا الموصّل = أي منصة.")
        val ciUrlInput = field("https://…/webhook", Prefs.getCiUrl(this), false)
        val ciTokenInput = field("Authorization token (اختياري)", Prefs.getCiToken(this) ?: "", true)

        section("مزوّد ثانٍ — Groq (اختياري)",
            "مفتاح من console.groq.com/keys (يبدأ بـ gsk_). يعمل عبر api.groq.com/openai/v1. ضع المفتاح وعلّم الخيار أدناه ليصبح Groq مزوّد المحادثة بدل Gemini.")
        val groqKeyInput = field("Groq API key (gsk_…)", Prefs.getGroqKey(this) ?: "", true)
        val groqModelInput = field("نموذج Groq (مثل llama-3.3-70b-versatile)", Prefs.getGroqModel(this), false)
        val groqBox = CheckBox(this).apply {
            text = "استخدام Groq كمزوّد للمحادثة (بدل Gemini)"
            textSize = 13f
            isChecked = Prefs.getProvider(this@SettingsActivity) == "groq"
        }
        root.addView(groqBox)

        val debugBox = CheckBox(this).apply {
            text = "وضع التصحيح — يسجّل طلبات Gemini والأدوات في ملف (لا يسجّل المفاتيح)"
            textSize = 13f
            isChecked = Prefs.isDebug(this@SettingsActivity)
            setPadding(0, pad, 0, 0)
        }
        root.addView(debugBox)

        root.addView(Button(this).apply {
            text = "حفظ"
            setOnClickListener {
                val key = keyInput.text.toString().trim()
                val model = modelInput.text.toString().trim().ifEmpty { Prefs.DEFAULT_MODEL }
                if (key.isEmpty()) {
                    Prefs.clearKey(this@SettingsActivity)
                } else {
                    Prefs.setKey(this@SettingsActivity, key)
                }
                Prefs.setModel(this@SettingsActivity, model)
                Prefs.setSerper(this@SettingsActivity, serperInput.text.toString())
                Prefs.setTgToken(this@SettingsActivity, tgTokenInput.text.toString())
                Prefs.setTgChat(this@SettingsActivity, tgChatInput.text.toString())
                Prefs.setWaPhone(this@SettingsActivity, waPhoneInput.text.toString())
                Prefs.setWaKey(this@SettingsActivity, waKeyInput.text.toString())
                Prefs.setDebug(this@SettingsActivity, debugBox.isChecked)
                Prefs.setGhToken(this@SettingsActivity, ghTokenInput.text.toString())
                Prefs.setGhRepo(this@SettingsActivity, ghRepoInput.text.toString())
                Prefs.setGlToken(this@SettingsActivity, glTokenInput.text.toString())
                Prefs.setGlProject(this@SettingsActivity, glProjectInput.text.toString())
                Prefs.setCiUrl(this@SettingsActivity, ciUrlInput.text.toString())
                Prefs.setCiToken(this@SettingsActivity, ciTokenInput.text.toString())
                Prefs.setGroqKey(this@SettingsActivity, groqKeyInput.text.toString().trim())
                Prefs.setGroqModel(this@SettingsActivity, groqModelInput.text.toString().trim().ifEmpty { Prefs.DEFAULT_GROQ_MODEL })
                Prefs.setProvider(this@SettingsActivity, if (groqBox.isChecked) "groq" else "gemini")
                Toast.makeText(this@SettingsActivity, "تم الحفظ", Toast.LENGTH_SHORT).show()
                finish()
            }
        }, LinearLayout.LayoutParams(
            ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT).apply { topMargin = pad / 2 })

        setContentView(ScrollView(this).apply { addView(root) })
    }
}
