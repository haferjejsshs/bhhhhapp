package com.example.nativeagent

import android.net.Uri
import android.os.Bundle
import android.view.Gravity
import android.view.ViewGroup
import android.widget.FrameLayout
import android.widget.MediaController
import android.widget.TextView
import android.widget.VideoView
import androidx.appcompat.app.AppCompatActivity

class PlayerActivity : AppCompatActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setTitle("مشغّل الوسائط")
        val url = intent.getStringExtra("url").orEmpty()
        if (url.isEmpty()) { finish(); return }

        val container = FrameLayout(this)
        val video = VideoView(this)
        container.addView(video, FrameLayout.LayoutParams(
            ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT))

        val status = TextView(this).apply {
            text = "جارٍ التحميل..."
            gravity = Gravity.CENTER
            textSize = 14f
            setPadding(24, 24, 24, 24)
        }
        container.addView(status, FrameLayout.LayoutParams(
            ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT, Gravity.CENTER))

        val controller = MediaController(this)
        controller.setAnchorView(video)
        video.setMediaController(controller)
        video.setVideoURI(Uri.parse(url))
        video.setOnPreparedListener {
            status.visibility = android.view.View.GONE
            video.start()
        }
        video.setOnErrorListener { _, what, extra ->
            status.text = "تعذّر تشغيل هذا الرابط (خطأ $what/$extra). بعض الصيغ لا يدعمها المشغّل المدمج."
            status.visibility = android.view.View.VISIBLE
            true
        }
        setContentView(container)
    }
}
