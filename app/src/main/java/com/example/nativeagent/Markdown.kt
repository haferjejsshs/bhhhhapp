package com.example.nativeagent

import android.text.Html
import android.text.TextUtils
import android.text.method.LinkMovementMethod
import android.widget.TextView

object Markdown {

    fun render(text: String): CharSequence = Html.fromHtml(toHtml(text), Html.FROM_HTML_MODE_LEGACY)

    fun apply(view: TextView, raw: String) {
        view.text = render(raw)
        view.movementMethod = LinkMovementMethod.getInstance()
    }

    private fun toHtml(md: String): String {
        var s = TextUtils.htmlEncode(md)

        // fenced code blocks
        s = Regex("```[\\w+]*\\n?([\\s\\S]*?)```").replace(s) { m ->
            val code = m.groupValues[1].replace("\n", "<br>")
            "<br><tt>$code</tt><br>"
        }
        // inline code
        s = Regex("`([^`\\n]+)`").replace(s) { "<tt>" + it.groupValues[1] + "</tt>" }
        // bold
        s = Regex("\\*\\*(.+?)\\*\\*").replace(s) { "<b>" + it.groupValues[1] + "</b>" }
        // italic
        s = Regex("(?<!\\*)\\*(?!\\s|\\*)(.+?)(?<!\\s|\\*)\\*(?!\\*)").replace(s) { "<i>" + it.groupValues[1] + "</i>" }
        // headings
        s = Regex("(?m)^#{1,6}\\s*(.+)$").replace(s) { "<b>" + it.groupValues[1] + "</b>" }
        // links [text](url)
        s = Regex("\\[([^\\]]+)\\]\\((https?://[^)\\s]+)\\)").replace(s) {
            "<a href=\\\"" + it.groupValues[2] + "\\\">" + it.groupValues[1] + "</a>"
        }
        // bare urls
        s = Regex("(?<!\\\">)(https?://[^\\s<]+)").replace(s) { "<a href=\\\"" + it.groupValues[1] + "\\\">" + it.groupValues[1] + "</a>" }
        // bullets
        s = Regex("(?m)^\\s*[-*]\\s+").replace(s, "• ")
        // line breaks
        s = s.replace("\n", "<br>")
        return s
    }
}
