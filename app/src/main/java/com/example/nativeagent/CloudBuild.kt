package com.example.nativeagent

import android.content.ContentValues
import android.content.Context
import android.os.Environment
import android.provider.MediaStore
import org.json.JSONArray
import org.json.JSONObject
import java.io.ByteArrayOutputStream
import java.net.HttpURLConnection
import java.net.URL
import java.util.zip.ZipInputStream

object CloudBuild {

    private const val WF_PATH = ".github/workflows/android.yml"

    private val WORKFLOW = """
name: android
on:
  workflow_dispatch:
jobs:
  build:
    runs-on: ubuntu-latest
    steps:
      - uses: actions/checkout@v4
      - uses: actions/setup-java@v4
        with:
          distribution: temurin
          java-version: '17'
      - uses: gradle/actions/setup-gradle@v4
        with:
          gradle-version: '8.7'
      - name: Build
        run: gradle assembleDebug --no-daemon
      - uses: actions/upload-artifact@v4
        with:
          name: app-debug
          path: app/build/outputs/apk/debug/*.apk
""".trimIndent()

    private fun req(method: String, url: String, token: String, body: String? = null): Pair<Int, String> {
        val c = (URL(url).openConnection() as HttpURLConnection)
        c.requestMethod = method
        c.connectTimeout = 20000
        c.readTimeout = 60000
        c.setRequestProperty("Authorization", "Bearer " + token)
        c.setRequestProperty("Accept", "application/vnd.github+json")
        c.setRequestProperty("X-GitHub-Api-Version", "2022-11-28")
        c.setRequestProperty("User-Agent", "NativeAgent")
        if (body != null) {
            c.doOutput = true
            c.setRequestProperty("Content-Type", "application/json")
            c.outputStream.use { it.write(body.toByteArray(Charsets.UTF_8)) }
        }
        val code = c.responseCode
        val s = (if (code in 200..299) c.inputStream else c.errorStream)?.bufferedReader(Charsets.UTF_8)?.readText() ?: ""
        c.disconnect()
        return code to s
    }

    private fun putFile(token: String, repo: String, branch: String, path: String, content: String): Boolean {
        val url = "https://api.github.com/repos/$repo/contents/$path"
        var sha: String? = null
        val g = req("GET", url, token)
        if (g.first == 200) sha = JSONObject(g.second).optString("sha", "").ifEmpty { null }
        val b64 = android.util.Base64.encodeToString(content.toByteArray(Charsets.UTF_8), android.util.Base64.NO_WRAP)
        val body = JSONObject().put("message", "upload " + path).put("content", b64).put("branch", branch)
        if (sha != null) body.put("sha", sha)
        val p = req("PUT", url, token, body.toString())
        return p.first in 200..299
    }

    private fun downloadBytes(url: String, token: String): ByteArray? {
        var current = url
        var auth = true
        for (hop in 0 until 5) {
            val c = (URL(current).openConnection() as HttpURLConnection)
            c.instanceFollowRedirects = false
            c.connectTimeout = 20000
            c.readTimeout = 120000
            if (auth) c.setRequestProperty("Authorization", "Bearer " + token)
            c.setRequestProperty("Accept", "application/vnd.github+json")
            c.setRequestProperty("User-Agent", "NativeAgent")
            val code = c.responseCode
            if (code == 302 || code == 301 || code == 307) {
                val loc = c.getHeaderField("Location") ?: return null
                c.disconnect()
                current = loc
                auth = false
                continue
            }
            if (code !in 200..299) { c.disconnect(); return null }
            val bytes = c.inputStream.use { it.readBytes() }
            c.disconnect()
            return bytes
        }
        return null
    }

    private fun saveApkToDownloads(ctx: Context, apk: ByteArray, name: String): String {
        return try {
            if (android.os.Build.VERSION.SDK_INT >= 29) {
                val v = ContentValues().apply {
                    put(MediaStore.MediaColumns.DISPLAY_NAME, name)
                    put(MediaStore.MediaColumns.MIME_TYPE, "application/vnd.android.package-archive")
                    put(MediaStore.MediaColumns.RELATIVE_PATH, Environment.DIRECTORY_DOWNLOADS)
                }
                val uri = ctx.contentResolver.insert(MediaStore.Downloads.EXTERNAL_CONTENT_URI, v) ?: return "تعذّر إنشاء الملف"
                ctx.contentResolver.openOutputStream(uri)?.use { it.write(apk) }
                Prefs.setLastFileUri(ctx, uri.toString())
                "Download/$name"
            } else {
                val dir = Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_DOWNLOADS)
                val f = java.io.File(dir, name)
                f.writeBytes(apk)
                f.absolutePath
            }
        } catch (e: Exception) { "" }
    }


    // Fix common mistakes in model-generated Gradle/Android projects before uploading
    private fun sanitizeFiles(src: JSONArray): JSONArray {
        val out = JSONArray()
        var failOnProjectRepos = false
        for (i in 0 until src.length()) {
            val f = src.optJSONObject(i) ?: continue
            val path = f.optString("path").trim().trimStart('/')
            val c = f.optString("content")
            if (path.endsWith("settings.gradle") && c.contains("FAIL_ON_PROJECT_REPOS")) failOnProjectRepos = true
            out.put(JSONObject().put("path", path).put("content", c))
        }
        for (i in 0 until out.length()) {
            val f = out.optJSONObject(i) ?: continue
            val path = f.optString("path")
            var c = f.optString("content")
            var ch = false
            if (path.endsWith(".xml")) {
                val r = Regex("android:id=\"(?!@)([^\"]+)\"")
                if (r.containsMatchIn(c)) { c = r.replace(c, "android:id=\"@+id/\$1\""); ch = true }
            }
            if (path.endsWith(".java")) {
                val r1 = Regex("\\b(public|private|protected|static|final|abstract)\\s*/\\s*[a-zA-Z]+\\s+")
                if (r1.containsMatchIn(c)) { c = r1.replace(c, "$1 "); ch = true }
            }
            if (path.endsWith("AndroidManifest.xml")) {
                for (attr in listOf("icon", "roundIcon", "dataExtractionRules", "fullBackupContent", "backupAgent", "banner")) {
                    val ra = Regex("\\sandroid:" + attr + "=\"[^\"]*\"")
                    if (ra.containsMatchIn(c)) { c = ra.replace(c, ""); ch = true }
                }
            }
            if (path.endsWith("build.gradle")) {
                val tc = c.indexOf("task clean")
                if (tc >= 0) {
                    var d2 = 0
                    var e2 = -1
                    for (j in tc until c.length) {
                        val chr = c[j]
                        if (chr == '{') d2++
                        else if (chr == '}') { d2--; if (d2 == 0) { e2 = j; break } }
                    }
                    if (e2 > 0) { c = (c.substring(0, tc) + c.substring(e2 + 1)).trim() + "\n"; ch = true }
                }
            }
            if (path == "build.gradle" && failOnProjectRepos) {
                val idx = c.indexOf("allprojects")
                if (idx >= 0) {
                    var depth = 0
                    var end = -1
                    for (j in idx until c.length) {
                        val chr = c[j]
                        if (chr == '{') depth++
                        else if (chr == '}') { depth--; if (depth == 0) { end = j; break } }
                    }
                    if (end > 0) { c = (c.substring(0, idx) + c.substring(end + 1)).trim() + "\n"; ch = true }
                }
            }
            if (path == "gradle.properties" && c.contains("android.useAndroidX=false")) { c = c.replace("android.useAndroidX=false", "android.useAndroidX=true"); ch = true }
            if (path.endsWith("settings.gradle") && c.contains("dependencyManagement") && !c.contains("dependencyResolutionManagement")) {
                c = c.replace("dependencyManagement", "dependencyResolutionManagement"); ch = true
            }
            if (ch) f.put("content", c)
        }
        return out
    }

    private fun buildOnce(ctx: Context, filesJson: String, maxWaitSec: Int = 600): String {
        val token = Prefs.getGhToken(ctx)
        if (token.isNullOrEmpty()) return "لم يُضبط توكن GitHub. أضفه من الإعدادات (توكن fine-grained بصلاحيات Contents و Actions و Workflows)."
        val repo = Prefs.getGhRepo(ctx)
        if (repo.isNullOrEmpty() || !repo.contains("/")) return "لم يُضبط المستودع. أضف owner/repo في الإعدادات."

        var files: JSONArray
        try {
            files = if (filesJson.isBlank()) Prefs.getProjectFiles(ctx) else JSONArray(filesJson)
        } catch (e: Exception) { return "صيغة files غير صالحة: مصفوفة من {\"path\":..,\"content\":..}" }
        if (files.length() == 0) return "لا توجد ملفات للرفع. احفظ ملفات المشروع أولًا بأداة save_file ثم أعد الطلب."
        files = sanitizeFiles(files)

        // branch
        var branch = "main"
        val r = req("GET", "https://api.github.com/repos/$repo", token)
        if (r.first == 200) branch = JSONObject(r.second).optString("default_branch", "main")
        else if (r.first == 404) return "المستودع $repo غير موجود أو التوكن لا يملك صلاحيته (HTTP 404)."
        else if (r.first == 401) return "توكن GitHub غير صالح (HTTP 401)."

        // upload workflow first
        if (!putFile(token, repo, branch, WF_PATH, WORKFLOW)) return "فشل رفع ملف الـ workflow (تحقق من صلاحية Contents/Workflows)."

        var uploaded = 0
        val failed = ArrayList<String>()
        for (i in 0 until files.length()) {
            val f = files.optJSONObject(i) ?: continue
            val path = f.optString("path").trim().trimStart('/')
            val content = f.optString("content")
            if (path.isEmpty()) continue
            if (putFile(token, repo, branch, path, content)) uploaded++ else failed.add(path)
        }
        if (uploaded == 0) return "فشل رفع كل الملفات (${failed.joinToString(", ")})."

        // remember the latest run id before dispatching (to detect the new run)
        var prevRunId: Long = -1
        try {
            val before = req("GET", "https://api.github.com/repos/$repo/actions/runs?per_page=1", token)
            if (before.first == 200) {
                val arr0 = JSONObject(before.second).optJSONArray("workflow_runs") ?: JSONArray()
                if (arr0.length() > 0) prevRunId = arr0.getJSONObject(0).optLong("id")
            }
        } catch (e: Exception) { }

        // dispatch workflow
        val disp = req(
            "POST",
            "https://api.github.com/repos/$repo/actions/workflows/android.yml/dispatches",
            token,
            JSONObject().put("ref", branch).toString()
        )
        if (disp.first !in 200..299) return "فشل تشغيل البناء السحابي (HTTP ${disp.first}): ${disp.second.take(200)}"

        // wait for run
        var runId: Long = -1
        val t0 = System.currentTimeMillis()
        while (System.currentTimeMillis() - t0 < 90000L && runId < 0) {
            Thread.sleep(3000)
            val runs = req("GET", "https://api.github.com/repos/$repo/actions/runs?per_page=3", token)
            if (runs.first == 200) {
                val arr = JSONObject(runs.second).optJSONArray("workflow_runs") ?: JSONArray()
                for (k in 0 until arr.length()) {
                    val o = arr.getJSONObject(k)
                    val id = o.optLong("id")
                    if (id != prevRunId) { runId = id; break }
                }
            }
        }
        if (runId < 0) return "تم الرفع (${uploaded} ملفًا) وتشغيل البناء، لكن لم أجد التشغيل بعد. افتح GitHub ← Actions للمتابعة."

        // poll
        var status = ""
        var conclusion = ""
        while (System.currentTimeMillis() - t0 < maxWaitSec * 1000L) {
            val rr = req("GET", "https://api.github.com/repos/$repo/actions/runs/$runId", token)
            if (rr.first == 200) {
                val o = JSONObject(rr.second)
                status = o.optString("status")
                conclusion = o.optString("conclusion")
                if (status == "completed") break
            }
            Thread.sleep(8000)
        }
        if (status != "completed") return "البناء ما زال يعمل (${uploaded} ملفًا رُفعت). انتظر دقيقة ثم قل «نزّل الـ APK» أو افتح GitHub ← Actions."
        if (conclusion != "success") return "فشل البناء السحابي (conclusion=$conclusion). راجع GitHub ← Actions ← آخر تشغيل لرؤية السجل."

        // artifacts
        val arts = req("GET", "https://api.github.com/repos/$repo/actions/runs/$runId/artifacts", token)
        if (arts.first !in 200..299) return "البناء نجح لكن تعذّر جلب قائمة المخرجات (HTTP ${arts.first})."
        val arr = JSONObject(arts.second).optJSONArray("artifacts") ?: JSONArray()
        var artId: Long = -1
        for (i in 0 until arr.length()) {
            val a = arr.getJSONObject(i)
            if (a.optString("name").contains("app")) { artId = a.optLong("id"); break }
        }
        if (artId < 0 && arr.length() > 0) artId = arr.getJSONObject(0).optLong("id")
        if (artId < 0) return "البناء نجح لكن لا توجد مخرجات."

        val zip = downloadBytes("https://api.github.com/repos/$repo/actions/artifacts/$artId/zip", token)
            ?: return "فشل تنزيل ملف الـ APK."
        var apk: ByteArray? = null
        var apkName = "app-debug.apk"
        ZipInputStream(zip.inputStream()).use { z ->
            while (true) {
                val e = z.nextEntry ?: break
                if (e.name.endsWith(".apk")) {
                    apkName = e.name.substringAfterLast('/')
                    apk = z.readBytes()
                    break
                }
            }
        }
        val bytes = apk ?: return "لم أجد ملف APK داخل مخرجات البناء."
        val path = saveApkToDownloads(ctx, bytes, apkName)
        Prefs.clearProjectFiles(ctx)
        return "✅ نجح البناء السحابي! حُفظ التطبيق في $path (${bytes.size / 1024} كيلوبايت). افتح مدير الملفات ← التنزيلات للتثبيت. (رفعت $uploaded ملفًا، وشغّلت run #$runId)"
    }


    // ======================= GitLab CI =======================

    private val GITLAB_CI = """
stages:
  - build

build_apk:
  stage: build
  image: ghcr.io/cirruslabs/android-sdk:34
  script:
    - chmod +x gradlew || true
    - ./gradlew assembleDebug --no-daemon
  artifacts:
    paths:
      - app/build/outputs/apk/debug/*.apk
    expire_in: 1 week
""".trimIndent() + "\n"

    private fun glReq(method: String, url: String, token: String, body: String? = null): Pair<Int, String> {
        val c = (URL(url).openConnection() as HttpURLConnection)
        c.requestMethod = method
        c.connectTimeout = 20000
        c.readTimeout = 60000
        c.setRequestProperty("PRIVATE-TOKEN", token)
        c.setRequestProperty("User-Agent", "NativeAgent")
        if (body != null) {
            c.doOutput = true
            c.setRequestProperty("Content-Type", "application/json")
            c.outputStream.use { it.write(body.toByteArray(Charsets.UTF_8)) }
        }
        val code = c.responseCode
        val t = (if (code in 200..299) c.inputStream else c.errorStream)?.bufferedReader(Charsets.UTF_8)?.readText() ?: ""
        c.disconnect()
        return code to t
    }

    private fun glFileExists(token: String, pid: String, branch: String, path: String): Boolean {
        val enc = java.net.URLEncoder.encode(path, "UTF-8")
        val r = glReq("GET", "https://gitlab.com/api/v4/projects/$pid/repository/files/$enc?ref=$branch", token)
        return r.first == 200
    }

    private fun glCommitFile(token: String, pid: String, branch: String, path: String, content: String): Boolean {
        val action = if (glFileExists(token, pid, branch, path)) "update" else "create"
        val body = JSONObject().apply {
            put("branch", branch)
            put("commit_message", action + " " + path)
            put("actions", JSONArray().put(JSONObject()
                .put("action", action)
                .put("file_path", path)
                .put("content", content)))
        }
        val r = glReq("POST", "https://gitlab.com/api/v4/projects/$pid/repository/commits", token, body.toString())
        return r.first in 200..299
    }

    private fun downloadNoAuth(url: String): ByteArray? {
        return try {
            val c = (URL(url).openConnection() as HttpURLConnection)
            c.instanceFollowRedirects = true
            c.connectTimeout = 20000
            c.readTimeout = 120000
            c.setRequestProperty("User-Agent", "NativeAgent")
            if (c.responseCode !in 200..299) { c.disconnect(); return null }
            val b = c.inputStream.use { it.readBytes() }
            c.disconnect()
            b
        } catch (e: Exception) { null }
    }

    fun gitlabBuild(ctx: Context, filesJson: String, maxWaitSec: Int = 900): String {
        val token = Prefs.getGlToken(ctx)
        if (token.isNullOrEmpty()) return "لم يُضبط توكن GitLab. أضفه من الإعدادات (صلاحية api أو write_repository + ci)."
        var project = Prefs.getGlProject(ctx).trim()
        var files: JSONArray
        try {
            files = if (filesJson.isBlank()) Prefs.getProjectFiles(ctx) else JSONArray(filesJson)
        } catch (e: Exception) { return "صيغة files غير صالحة" }
        if (files.length() == 0) return "لا توجد ملفات للرفع. احفظ ملفات المشروع أولًا بأداة save_file ثم أعد الطلب."
        files = sanitizeFiles(files)

        var pid = ""
        var branch = "main"
        if (project.isNotEmpty()) {
            val enc = java.net.URLEncoder.encode(project, "UTF-8")
            val g = glReq("GET", "https://gitlab.com/api/v4/projects/$enc", token)
            if (g.first == 200) {
                val o = JSONObject(g.second)
                pid = o.optString("id")
                branch = o.optString("default_branch", "main").ifEmpty { "main" }
            } else if (g.first == 404) {
                val nm = java.net.URLEncoder.encode(project.substringAfterLast('/'), "UTF-8")
                val c = glReq("POST", "https://gitlab.com/api/v4/projects?name=$nm&visibility=private", token)
                if (c.first in 200..299) {
                    val o = JSONObject(c.second)
                    pid = o.optString("id")
                    branch = o.optString("default_branch", "main").ifEmpty { "main" }
                } else return "فشل إنشاء مشروع GitLab (HTTP ${c.first}): ${c.second.take(200)}"
            } else return "خطأ GitLab (HTTP ${g.first}): ${g.second.take(200)}"
        } else {
            val c = glReq("POST", "https://gitlab.com/api/v4/projects?name=native-agent-build&visibility=private", token)
            if (c.first !in 200..299) return "فشل إنشاء مشروع GitLab (HTTP ${c.first}): ${c.second.take(200)}"
            val o = JSONObject(c.second)
            pid = o.optString("id")
            branch = o.optString("default_branch", "main").ifEmpty { "main" }
            Prefs.setGlProject(ctx, o.optString("path_with_namespace"))
        }

        // .gitlab-ci.yml first
        if (!glCommitFile(token, pid, branch, ".gitlab-ci.yml", GITLAB_CI)) return "فشل رفع .gitlab-ci.yml (تحقق من صلاحية write_repository)."
        var uploaded = 0
        for (i in 0 until files.length()) {
            val f = files.optJSONObject(i) ?: continue
            val path = f.optString("path").trim().trimStart('/')
            val content = f.optString("content")
            if (path.isEmpty()) continue
            if (glCommitFile(token, pid, branch, path, content)) uploaded++
        }
        if (uploaded == 0) return "فشل رفع الملفات إلى GitLab."

        val pp = glReq("POST", "https://gitlab.com/api/v4/projects/$pid/pipeline", token, JSONObject().put("ref", branch).toString())
        if (pp.first !in 200..299) return "فشل تشغيل pipeline (HTTP ${pp.first}): ${pp.second.take(200)}"
        val pipelineId = JSONObject(pp.second).optString("id")

        val t0 = System.currentTimeMillis()
        var status = ""
        while (System.currentTimeMillis() - t0 < maxWaitSec * 1000L) {
            val r = glReq("GET", "https://gitlab.com/api/v4/projects/$pid/pipelines/$pipelineId", token)
            if (r.first == 200) {
                status = JSONObject(r.second).optString("status")
                if (status == "success" || status == "failed" || status == "canceled") break
            }
            Thread.sleep(8000)
        }
        if (status != "success") return if (status.isEmpty()) "Pipeline ما زال يعمل — افتح GitLab ← CI/CD للمتابعة." else "فشل البناء على GitLab (status=$status). راجع CI/CD ← آخر pipeline."

        val jobs = glReq("GET", "https://gitlab.com/api/v4/projects/$pid/pipelines/$pipelineId/jobs", token)
        if (jobs.first !in 200..299) return "البناء نجح لكن تعذّر جلب المهام."
        val jarr = JSONArray(jobs.second)
        var jobId = ""
        for (i in 0 until jarr.length()) {
            val j = jarr.getJSONObject(i)
            if (j.optString("status") == "success") { jobId = j.optString("id"); break }
        }
        if (jobId.isEmpty()) return "البناء نجح لكن لا توجد مهمة ناجحة بمخرجات."

        var apk: ByteArray? = null
        var apkName = "app-debug.apk"
        for (hop in 0 until 3) {
            val dl = glReq("GET", "https://gitlab.com/api/v4/projects/$pid/jobs/$jobId/artifacts", token)
            var bytes: ByteArray? = null
            if (dl.first in 200..299 && dl.second.length > 200) bytes = dl.second.toByteArray(Charsets.ISO_8859_1)
            if (bytes == null) break
            try {
                ZipInputStream(bytes.inputStream()).use { z ->
                    while (true) {
                        val e = z.nextEntry ?: break
                        if (e.name.endsWith(".apk")) { apkName = e.name.substringAfterLast('/'); apk = z.readBytes(); break }
                    }
                }
            } catch (e: Exception) { }
            break
        }
        val out = apk ?: return "لم أجد APK في مخرجات GitLab."
        val path = saveApkToDownloads(ctx, out, apkName)
        Prefs.clearProjectFiles(ctx)
        return "✅ نجح البناء على GitLab! حُفظ التطبيق في $path (${out.size / 1024} كيلوبايت). اضغط «⬇️ تثبيت» للتثبيت. (رفعت $uploaded ملفًا، pipeline #$pipelineId)"
    }


    private fun httpGetText(url: String): String? {
        return try {
            val c = (URL(url).openConnection() as HttpURLConnection)
            c.connectTimeout = 15000; c.readTimeout = 20000
            c.setRequestProperty("User-Agent", "NativeAgent")
            c.setRequestProperty("Accept", "application/vnd.github+json")
            val code = c.responseCode
            val body = (if (code in 200..299) c.inputStream else c.errorStream)?.bufferedReader()?.readText()
            c.disconnect()
            if (code in 200..299) body else null
        } catch (e: Exception) { null }
    }

    // When the gate times out (Cloudflare 524) the build may still finish; find its APK in public releases.
    private fun recoverFromReleases(ctx: Context, sinceMs: Long): String? {
        val repo = Prefs.getGhRepo(ctx).trim()
        if (!repo.contains("/")) return null
        val fmt = java.text.SimpleDateFormat("yyyy-MM-dd'T'HH:mm:ss'Z'", java.util.Locale.US)
        fmt.timeZone = java.util.TimeZone.getTimeZone("UTC")
        val deadline = System.currentTimeMillis() + 40000
        while (System.currentTimeMillis() < deadline) {
            try { Thread.sleep(5000) } catch (ie: Exception) { }
            val txt = httpGetText("https://api.github.com/repos/" + repo + "/releases?per_page=8") ?: continue
            try {
                val arr = JSONArray(txt)
                for (i in 0 until arr.length()) {
                    val r = arr.optJSONObject(i) ?: continue
                    val ms = try { fmt.parse(r.optString("created_at"))?.time ?: 0L } catch (e: Exception) { 0L }
                    if (ms + 60000 < sinceMs) continue
                    val assets = r.optJSONArray("assets") ?: continue
                    for (j in 0 until assets.length()) {
                        val a = assets.optJSONObject(j) ?: continue
                        if (!a.optString("name").endsWith(".apk")) continue
                        val u = a.optString("browser_download_url")
                        if (u.isEmpty()) continue
                        val bytes = downloadNoAuth(u) ?: continue
                        val path = saveApkToDownloads(ctx, bytes, "app-custom.apk")
                        Prefs.clearProjectFiles(ctx)
                        return "✅ بنى الـ CI المخصص التطبيق! حُفظ في " + path + " (" + bytes.size / 1024 + " كيلوبايت). اضغط «⬇️ تثبيت»."
                    }
                }
            } catch (e: Exception) { }
        }
        return null
    }

    // Root fallback for the GitHub path: if generated files fail to build, retry once with the built-in template.
    fun build(ctx: Context, filesJson: String, maxWaitSec: Int = 600): String {
        val first = buildOnce(ctx, filesJson, maxWaitSec)
        if (first.startsWith("✅")) return first
        val failed = first.contains("فشل البناء") || first.contains("البناء نجح لكن") ||
            first.contains("لم أجد ملف APK") || first.contains("فشل تنزيل")
        if (!failed) return first
        Debug.log(ctx, "GH", "generated project failed to build → retry with built-in template")
        Prefs.clearProjectFiles(ctx)
        val tpl = Templates.webhookNotes()
        for (i in 0 until tpl.length()) {
            val f = tpl.optJSONObject(i) ?: continue
            Prefs.addProjectFile(ctx, f.optString("path"), f.optString("content"))
        }
        val second = buildOnce(ctx, "", maxWaitSec)
        return if (second.startsWith("✅")) second + "\n(استُخدم القالب المدمج بعد فشل بناء ملفات النموذج)"
        else second
    }

    // ======================= Generic CI webhook =======================
    private fun customBuildOnce(ctx: Context, filesJson: String, maxWaitSec: Int = 300): String {
        val url = Prefs.getCiUrl(ctx)
        if (url.isEmpty()) return "لم يُضبط رابط CI المخصص (Webhook). أضفه من الإعدادات — أي منصة تقبل JSON وترجع رابط APK."
        var files: JSONArray
        try { files = if (filesJson.isBlank()) Prefs.getProjectFiles(ctx) else JSONArray(filesJson) } catch (e: Exception) { return "صيغة files غير صالحة" }
        if (files.length() == 0) return "لا توجد ملفات — احفظها أولًا بـ save_file."
        files = sanitizeFiles(files)
        val tok = Prefs.getCiToken(ctx) ?: ""
        return try {
            val startMs = System.currentTimeMillis()
            val body = JSONObject().put("platform", "android").put("build", "assembleDebug").put("files", files).toString()
            val c = (URL(url).openConnection() as HttpURLConnection)
            c.requestMethod = "POST"; c.connectTimeout = 20000; c.readTimeout = maxWaitSec * 1000
            c.doOutput = true; c.setRequestProperty("Content-Type", "application/json")
            c.setRequestProperty("User-Agent", "NativeAgent")
            if (tok.isNotEmpty()) c.setRequestProperty("Authorization", "Bearer " + tok)
            c.outputStream.use { it.write(body.toByteArray(Charsets.UTF_8)) }
            val code = c.responseCode
            val txt = (if (code in 200..299) c.inputStream else c.errorStream)?.bufferedReader()?.readText() ?: ""
            c.disconnect()
            if (code == 524 || code == 504 || code == 502) {
                val rec = recoverFromReleases(ctx, startMs)
                if (rec != null) return rec
                return "انتهت مهلة البوابة (HTTP $code) والبناء قد يكون نجح. اضبط owner/repo في الإعدادات (GitHub) لأجده تلقائيًا، أو انتظر دقيقة ثم أعد المحاولة."
            }
            if (code !in 200..299) return "رفض الـ CI المخصص الطلب (HTTP $code): ${txt.take(200)}"
            var apkUrl = ""
            try {
                val o = JSONObject(txt)
                apkUrl = o.optString("apk_url").ifEmpty { o.optString("artifact_url").ifEmpty { o.optString("url") } }
            } catch (e: Exception) { }
            if (apkUrl.isEmpty()) {
                val r = Regex("https?://[^\"\\s]+\\.apk").find(txt)
                if (r != null) apkUrl = r.value
            }
            if (apkUrl.isEmpty()) return "استلم الـ CI المخصص البناء لكن الرد لم يحتوِ رابط APK (apk_url)."
            val bytes = downloadNoAuth(apkUrl) ?: return "فشل تنزيل APK من: $apkUrl"
            val path = saveApkToDownloads(ctx, bytes, "app-custom.apk")
            Prefs.clearProjectFiles(ctx)
            "✅ بنى الـ CI المخصص التطبيق! حُفظ في $path (${bytes.size / 1024} كيلوبايت). اضغط «⬇️ تثبيت»."
        } catch (e: Exception) { "فشل الاتصال بالـ CI المخصص: ${e.message}" }
    }

    // Root fallback: if the model-generated project fails to build, retry once with the built-in verified template.
    fun customBuild(ctx: Context, filesJson: String, maxWaitSec: Int = 300): String {
        val first = customBuildOnce(ctx, filesJson, maxWaitSec)
        if (first.startsWith("✅")) return first
        val buildFailed = first.contains("Build failed") || first.contains("HTTP 500") ||
            first.contains("لم يحتوِ رابط APK") || first.contains("فشل تنزيل") ||
            first.contains("HTTP 400") || first.contains("HTTP 422") || first.contains("HTTP 409") ||
            first.contains("انتهت مهلة البوابة") || first.contains("فشل الاتصال بالـ CI")
        if (!buildFailed) return first
        Debug.log(ctx, "CI", "generated project failed to build → retry with built-in template")
        Prefs.clearProjectFiles(ctx)
        val tpl = Templates.webhookNotes()
        for (i in 0 until tpl.length()) {
            val f = tpl.optJSONObject(i) ?: continue
            Prefs.addProjectFile(ctx, f.optString("path"), f.optString("content"))
        }
        val second = customBuildOnce(ctx, "", maxWaitSec)
        return if (second.startsWith("✅")) second + "\n(استُخدم القالب المدمج بعد فشل بناء ملفات النموذج)"
        else second
    }
}
