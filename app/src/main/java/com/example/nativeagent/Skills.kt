package com.example.nativeagent

object Skills {

    data class Skill(val name: String, val title: String, val body: String)

    private val skills: List<Skill> = listOf(
        Skill(
            "deep_research",
            "بحث معمّق",
            """خطوات البحث المعمّق:
1. فكّك السؤال إلى 3-5 محاور فرعية.
2. نفّذ web_search لكل محور (وسّع العبارة، استخدم site أو مدة زمنية عند الحاجة).
3. افتح أهم 2-3 نتائج بـ fetch_url أو browse_page واستخرج الأرقام والاقتباسات.
4. قارن المصادر واذكر الاختلافات إن وجدت.
5. اكتب جوابًا منظمًا بعناوين وقوائم، واختم بمصادر مرقّمة بروابطها."""
        ),
        Skill(
            "executive_summary",
            "ملخص تنفيذي",
            """خطوات الملخص التنفيذي:
1. ابدأ بجملة الغرض والقرار المطلوب.
2. خمس نقاط خلاصة مرقّمة (مشكلة، حل، ضمان، دليل، أثر).
3. جدول مخاطر مختصر (خطر | أثر | تخفيف).
4. قرارات مطلوبة مع توصية واضحة لكل قرار.
5. خاتمة بتوصية نهائية من سطرين. لا تتجاوز صفحتين."""
        ),
        Skill(
            "ppt_outline",
            "مخطط عرض تقديمي",
            """خطوات بناء عرض تقديمي:
1. حدد الجمهور والهدف وعدد الشرائح.
2. اكتب لكل شريحة: عنوان + 3-5 نقاط قصيرة + نوع العنصر (جدول/مخطط/صورة).
3. ابدأ بغلاف وأجندة، واختم بخلاصة وقرار.
4. أخرج المخطط كجدول Markdown: رقم | العنوان | المحتوى | العنصر المرئي."""
        ),
        Skill(
            "code_review",
            "مراجعة كود",
            """خطوات مراجعة الكود:
1. اقرأ الكود وحدد لغته وهدفه.
2. افحص: الأخطاء المنطقية، الأمان (حقن/تسريب أسرار)، الأداء، الوضوح.
3. اكتب الملاحظات مرقّمة: الخطورة (عالية/متوسطة/منخفضة) + السطر + السبب + الإصلاح المقترح.
4. قدّم النسخة المصحّحة كاملة في بلوك كود."""
        ),
        Skill(
            "android_app",
            "بناء تطبيق أندرويد",
            """أنت لا تستطيع تصريف APK على الهاتف؛ مهمتك توليد مشروع أندرويد صحيح يُبنى سحابيًا (Gradle 9 + AGP 8.5.2).
التزم بهذه القواعد حرفيًا — أي انحراف يفشل البناء:
1. Java فقط. لا تُنشئ أي ملف .kt ولا تستخدم kotlin-gradle-plugin ولا id 'org.jetbrains.kotlin.android'.
2. build.gradle (الجذر) يحتوي فقط:
   buildscript { repositories { google(); mavenCentral() } dependencies { classpath 'com.android.tools.build:gradle:8.5.2' } }
   allprojects { repositories { google(); mavenCentral() } }
3. settings.gradle:
   pluginManagement { repositories { google(); mavenCentral(); gradlePluginPortal() } }
   dependencyResolutionManagement { repositories { google(); mavenCentral() } }
   rootProject.name = "اسم_التطبيق"  ثم  include ':app'
   (لا تكتب dependencyManagement — بل dependencyResolutionManagement).
4. gradle.properties: سطران فقط: android.useAndroidX=true و org.gradle.jvmargs=-Xmx2048m
5. app/build.gradle:
   plugins { id 'com.android.application' }
   android { namespace 'com.example.اسم'; compileSdk 34; defaultConfig { applicationId "com.example.اسم"; minSdk 24; targetSdk 34; versionCode 1; versionName "1.0" }; compileOptions { sourceCompatibility JavaVersion.VERSION_17; targetCompatibility JavaVersion.VERSION_17 } }
   dependencies { implementation 'androidx.appcompat:appcompat:1.6.1'; implementation 'com.google.android.material:material:1.11.0' }
6. AndroidManifest.xml: بلا attribute package (مرفوض في AGP 8)، بلا android:icon/roundIcon (لا @mipmap)، theme="@style/Theme.AppCompat.Light.DarkActionBar"، activity واحدة android:name=".MainActivity" android:exported="true" مع MAIN/LAUNCHER.
7. الواجهة في res/layout/activity_main.xml بعناصر قياسية فقط (LinearLayout، EditText، Button، TextView، ListView، ScrollView...). لا تستخدم viewBinding.
8. الكود في app/src/main/java/com/example/اسم/MainActivity.java (extends AppCompatActivity) باستخدام findViewById و android.R.layout.simple_list_item_1 للأدابتر.
9. احفظ كل ملف بـ save_file بمساره الصحيح (مثل app/src/main/java/com/example/myapp/MainActivity.java). لا تحفظ gradlew ولا ملفات بناء.
10. بعد الحفظ: اعرض شجرة الملفات باختصار، ثم استدعِ github_build_apk أو custom_ci_build (إن اختار المستخدم webhook) لبناء الـAPK. لا تدّع أنك بنيت الـAPK بنفسك."""
        ),
        Skill(
            "image_prompt",
            "وصف صورة",
            """خطوات كتابة وصف صورة احترافي:
1. الموضوع الرئيسي والتفاصيل.
2. الأسلوب الفني والإضاءة والزاوية.
3. الألوان والمزاج.
4. النسبة والأبعاد المقترحة.
أخرج الوصف بالإنجليزية في سطر واحد جاهز للنسخ، ثم شرح عربي موجز."""
        )
    )

    fun index(): String = skills.joinToString("\n") { "- " + it.name + ": " + it.title }

    fun get(name: String): Skill? = skills.firstOrNull { it.name.equals(name.trim(), true) }
}
