package com.example.nativeagent

import java.io.ByteArrayOutputStream
import java.io.InputStream
import java.net.HttpURLConnection
import java.net.URL
import java.util.zip.ZipInputStream

object Docs {

    private const val MAX_BYTES = 12 * 1024 * 1024

    fun download(url: String): ByteArray? {
        val conn = (URL(url).openConnection() as HttpURLConnection).apply {
            requestMethod = "GET"
            connectTimeout = 20000
            readTimeout = 60000
            instanceFollowRedirects = true
            setRequestProperty("User-Agent", "Mozilla/5.0 (Linux; Android) NativeAgent/1.0")
        }
        if (conn.responseCode !in 200..299) { conn.disconnect(); return null }
        val out = ByteArrayOutputStream()
        conn.inputStream.use { input ->
            val buf = ByteArray(16384)
            while (true) {
                val n = input.read(buf)
                if (n <= 0) break
                out.write(buf, 0, n)
                if (out.size() > MAX_BYTES) break
            }
        }
        conn.disconnect()
        return out.toByteArray()
    }

    fun pages(url: String): List<String> {
        val real = archiveTextUrl(url) ?: url
        val ext = extension(real)
        if (ext == "pdf") {
            val viaJina = jinaText(real)
            if (viaJina != null && viaJina.isNotBlank()) return splitPages(viaJina)
        }
        val bytes = download(real) ?: return listOf("تعذّر تنزيل الملف من الرابط.")
        return when (ext) {
            "docx" -> docxPages(bytes)
            "pptx" -> pptxPages(bytes)
            "xlsx" -> xlsxPages(bytes)
            "pdf" -> pdfRawText(bytes)
            "html", "htm" -> listOf(stripHtml(String(bytes, Charsets.UTF_8)))
            else -> splitPages(String(bytes, Charsets.UTF_8))
        }
    }

    private fun archiveTextUrl(url: String): String? {
        val m = Regex("archive\\.org/details/([A-Za-z0-9._-]+)").find(url) ?: return null
        val id = m.groupValues[1]
        return "https://archive.org/download/$id/${id}_djvu.txt"
    }

    fun extension(url: String): String {
        val path = url.substringBefore('?').substringBefore('#').lowercase()
        val name = path.substringAfterLast('/')
        return if (name.contains('.')) name.substringAfterLast('.') else ""
    }

    private fun jinaText(url: String): String? = try {
        val conn = (URL("https://r.jina.ai/$url").openConnection() as HttpURLConnection).apply {
            requestMethod = "GET"; connectTimeout = 20000; readTimeout = 90000
            setRequestProperty("User-Agent", "NativeAgent/1.0")
            setRequestProperty("Accept", "text/plain")
        }
        val code = conn.responseCode
        val body = if (code in 200..299) conn.inputStream.bufferedReader(Charsets.UTF_8).readText() else null
        conn.disconnect()
        body
    } catch (e: Exception) { null }

    private fun splitPages(text: String): List<String> {
        val byForm = text.split('\u000C').map { it.trim() }.filter { it.isNotEmpty() }
        if (byForm.size > 1) return byForm
        val one = text.trim()
        if (one.length <= 4000) return listOf(one)
        val out = ArrayList<String>()
        var i = 0
        while (i < one.length) {
            out.add(one.substring(i, minOf(i + 3500, one.length)))
            i += 3500
        }
        return out
    }

    private fun decodeEntities(s: String): String = s
        .replace("&amp;", "&").replace("&lt;", "<").replace("&gt;", ">")
        .replace("&quot;", "\"").replace("&#39;", "'").replace("&apos;", "'")
        .replace("&nbsp;", " ")

    private fun stripHtml(html: String): String = decodeEntities(
        html.replace(Regex("(?is)<script.*?</script>"), " ")
            .replace(Regex("(?is)<style.*?</style>"), " ")
            .replace(Regex("(?s)<[^>]+>"), " ")
    ).replace(Regex("[ \\t]+"), " ").replace(Regex("\\n\\s*\\n+"), "\n\n").trim()

    private fun zipEntry(bytes: ByteArray, name: String): String? {
        ZipInputStream(bytes.inputStream()).use { zin ->
            while (true) {
                val e = zin.nextEntry ?: break
                if (e.name == name) {
                    return zin.readBytes().toString(Charsets.UTF_8)
                }
            }
        }
        return null
    }

    private fun docxPages(bytes: ByteArray): List<String> {
        val xml = zipEntry(bytes, "word/document.xml") ?: return listOf("ملف DOCX غير صالح")
        val marked = xml
            .replace(Regex("(?i)<w:br[^>]*w:type=\"page\"[^>]*/>"), "\u000C")
            .replace(Regex("(?i)<w:lastRenderedPageBreak[^>]*/>"), "\u000C")
            .replace(Regex("(?i)</w:p>"), "\n")
            .replace(Regex("(?i)<w:tab[^>]*/>"), "\t")
        val text = decodeEntities(marked.replace(Regex("(?s)<[^>]+>"), ""))
        return splitPages(text)
    }

    private fun pptxPages(bytes: ByteArray): List<String> {
        val slides = ArrayList<Pair<Int, String>>()
        ZipInputStream(bytes.inputStream()).use { zin ->
            while (true) {
                val e = zin.nextEntry ?: break
                val m = Regex("ppt/slides/slide(\\d+)\\.xml").matchEntire(e.name)
                if (m != null) {
                    slides.add(m.groupValues[1].toInt() to zin.readBytes().toString(Charsets.UTF_8))
                }
            }
        }
        if (slides.isEmpty()) return listOf("ملف PPTX غير صالح أو بلا شرائح")
        slides.sortBy { it.first }
        return slides.map { (_, xml) ->
            val parts = Regex("(?s)<a:t>(.*?)</a:t>").findAll(xml).map { decodeEntities(it.groupValues[1]) }.toList()
            parts.joinToString("\n").ifBlank { "(شريحة فارغة)" }
        }
    }

    private fun xlsxPages(bytes: ByteArray): List<String> {
        val shared = ArrayList<String>()
        val ss = zipEntry(bytes, "xl/sharedStrings.xml")
        if (ss != null) {
            Regex("(?s)<si>(.*?)</si>").findAll(ss).forEach { m ->
                val texts = Regex("(?s)<t[^>]*>(.*?)</t>").findAll(m.groupValues[1]).joinToString("") { it.groupValues[1] }
                shared.add(decodeEntities(texts))
            }
        }
        val sheets = ArrayList<Pair<Int, String>>()
        ZipInputStream(bytes.inputStream()).use { zin ->
            while (true) {
                val e = zin.nextEntry ?: break
                val m = Regex("xl/worksheets/sheet(\\d+)\\.xml").matchEntire(e.name)
                if (m != null) sheets.add(m.groupValues[1].toInt() to zin.readBytes().toString(Charsets.UTF_8))
            }
        }
        if (sheets.isEmpty()) return listOf("ملف XLSX غير صالح")
        sheets.sortBy { it.first }
        return sheets.mapIndexed { idx, (_, xml) ->
            val sb = StringBuilder("ورقة ${idx + 1}\n")
            Regex("(?s)<row[^>]*>(.*?)</row>").findAll(xml).forEach { row ->
                val cells = Regex("(?s)<c([^>]*)>(.*?)</c>").findAll(row.groupValues[1]).map { c ->
                    val attrs = c.groupValues[1]
                    val inner = c.groupValues[2]
                    val v = Regex("(?s)<v>(.*?)</v>").find(inner)?.groupValues?.get(1) ?: ""
                    val inline = Regex("(?s)<t[^>]*>(.*?)</t>").find(inner)?.groupValues?.get(1) ?: ""
                    when {
                        attrs.contains("t=\"s\"") -> shared.getOrNull(v.toIntOrNull() ?: -1) ?: v
                        inline.isNotEmpty() -> decodeEntities(inline)
                        else -> v
                    }
                }.toList()
                if (cells.any { it.isNotBlank() }) sb.append(cells.joinToString(" | ")).append("\n")
            }
            sb.toString().trim()
        }
    }

    private fun pdfRawText(bytes: ByteArray): List<String> {
        val s = String(bytes, Charsets.ISO_8859_1)
        val sb = StringBuilder()
        Regex("\\((?:\\\\.|[^()\\\\])*\\)").findAll(s).forEach { m ->
            val t = m.value.substring(1, m.value.length - 1)
                .replace("\\(", "(").replace("\\)", ")").replace("\\\\", "\\")
            if (t.isNotBlank()) sb.append(t).append(' ')
        }
        val text = sb.toString().trim()
        if (text.length < 20) return listOf("تعذّر استخراج نص PDF محليًا (قد يكون صورًا ممسوحة). جرّب أداة browse_page على الرابط.")
        return splitPages(text)
    }
}
