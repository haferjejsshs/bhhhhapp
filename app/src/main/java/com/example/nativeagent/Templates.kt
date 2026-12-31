package com.example.nativeagent

import org.json.JSONArray
import org.json.JSONObject

// Built-in, build-verified project template (zero dependencies -> fast build ~25-40s).
// Used when the model fails to emit compilable project files.
object Templates {

    private fun add(a: JSONArray, path: String, content: String) {
        a.put(JSONObject().put("path", path).put("content", content))
    }

    fun webhookNotes(): JSONArray {
        val a = JSONArray()
        add(a, "settings.gradle", """pluginManagement {
    repositories {
        google()
        mavenCentral()
        gradlePluginPortal()
    }
}
dependencyResolutionManagement {
    repositories {
        google()
        mavenCentral()
    }
}
rootProject.name = "WebhookNotes"
include ':app'
""")
        add(a, "build.gradle", """buildscript {
    repositories {
        google()
        mavenCentral()
    }
    dependencies {
        classpath 'com.android.tools.build:gradle:8.5.2'
    }
}
""")
        add(a, "gradle.properties", "android.useAndroidX=false\norg.gradle.jvmargs=-Xmx2048m\norg.gradle.parallel=true\n")
        add(a, "app/build.gradle", """plugins {
    id 'com.android.application'
}
android {
    namespace 'com.example.webhooknotes'
    compileSdk 34
    defaultConfig {
        applicationId "com.example.webhooknotes"
        minSdk 24
        targetSdk 34
        versionCode 1
        versionName "1.0"
    }
    compileOptions {
        sourceCompatibility JavaVersion.VERSION_17
        targetCompatibility JavaVersion.VERSION_17
    }
}
""")
        add(a, "app/src/main/AndroidManifest.xml", """<?xml version="1.0" encoding="utf-8"?>
<manifest xmlns:android="http://schemas.android.com/apk/res/android">
    <uses-permission android:name="android.permission.INTERNET" />
    <application
        android:allowBackup="true"
        android:label="Webhook Notes"
        android:theme="@android:style/Theme.Material.Light">
        <activity
            android:name=".MainActivity"
            android:exported="true">
            <intent-filter>
                <action android:name="android.intent.action.MAIN" />
                <category android:name="android.intent.category.LAUNCHER" />
            </intent-filter>
        </activity>
    </application>
</manifest>
""")
        add(a, "app/src/main/res/layout/activity_main.xml", """<?xml version="1.0" encoding="utf-8"?>
<LinearLayout xmlns:android="http://schemas.android.com/apk/res/android"
    android:layout_width="match_parent"
    android:layout_height="match_parent"
    android:orientation="vertical"
    android:padding="16dp">

    <EditText
        android:id="@+id/idEdtWebhookUrl"
        android:layout_width="match_parent"
        android:layout_height="wrap_content"
        android:hint="أدخل رابط الـ Webhook"
        android:inputType="textUri"
        android:textSize="14sp" />

    <EditText
        android:id="@+id/idEdtNote"
        android:layout_width="match_parent"
        android:layout_height="wrap_content"
        android:layout_marginTop="12dp"
        android:hint="اكتب الملاحظة هنا..."
        android:inputType="textMultiLine"
        android:minLines="3"
        android:textSize="16sp" />

    <Button
        android:id="@+id/idBtnSend"
        android:layout_width="match_parent"
        android:layout_height="wrap_content"
        android:layout_marginTop="12dp"
        android:text="إرسال عبر الـ Webhook" />

    <TextView
        android:id="@+id/idTxtStatus"
        android:layout_width="match_parent"
        android:layout_height="wrap_content"
        android:layout_marginTop="16dp"
        android:text="الحالة: جاهز"
        android:textSize="14sp" />

</LinearLayout>
""")
        add(a, "app/src/main/java/com/example/webhooknotes/MainActivity.java", """package com.example.webhooknotes;

import android.app.Activity;
import android.os.Bundle;
import android.view.View;
import android.widget.Button;
import android.widget.EditText;
import android.widget.TextView;

import java.io.OutputStream;
import java.net.HttpURLConnection;
import java.net.URL;
import java.nio.charset.StandardCharsets;

public class MainActivity extends Activity {

    private EditText edtWebhookUrl, edtNote;
    private Button btnSend;
    private TextView txtStatus;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_main);

        edtWebhookUrl = findViewById(R.id.idEdtWebhookUrl);
        edtNote = findViewById(R.id.idEdtNote);
        btnSend = findViewById(R.id.idBtnSend);
        txtStatus = findViewById(R.id.idTxtStatus);

        btnSend.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                String url = edtWebhookUrl.getText().toString().trim();
                String note = edtNote.getText().toString().trim();
                if (url.isEmpty()) { edtWebhookUrl.setError("ادخل رابط الـ Webhook"); return; }
                if (note.isEmpty()) { edtNote.setError("اكتب الملاحظة"); return; }
                send(url, note);
            }
        });
    }

    private void send(final String url, final String note) {
        txtStatus.setText("جاري الإرسال...");
        btnSend.setEnabled(false);
        new Thread(new Runnable() {
            @Override
            public void run() {
                HttpURLConnection conn = null;
                try {
                    conn = (HttpURLConnection) new URL(url).openConnection();
                    conn.setRequestMethod("POST");
                    conn.setConnectTimeout(15000);
                    conn.setReadTimeout(15000);
                    conn.setDoOutput(true);
                    conn.setRequestProperty("Content-Type", "application/json; charset=UTF-8");
                    String safe = note.replace("\\", "\\\\").replace("\"", "\\\"").replace("\n", " ");
                    String body = "{\"note\":\"" + safe + "\"}";
                    OutputStream os = conn.getOutputStream();
                    os.write(body.getBytes(StandardCharsets.UTF_8));
                    os.close();
                    final int code = conn.getResponseCode();
                    runOnUiThread(new Runnable() {
                        @Override
                        public void run() {
                            if (code >= 200 && code < 300) {
                                txtStatus.setText("تم الإرسال بنجاح!");
                                edtNote.setText("");
                            } else {
                                txtStatus.setText("خطأ من الخادم: " + code);
                            }
                            btnSend.setEnabled(true);
                        }
                    });
                } catch (final Exception e) {
                    runOnUiThread(new Runnable() {
                        @Override
                        public void run() {
                            txtStatus.setText("فشل الإرسال: " + e.getMessage());
                            btnSend.setEnabled(true);
                        }
                    });
                } finally {
                    if (conn != null) conn.disconnect();
                }
            }
        }).start();
    }
}
""")
        return a
    }
}
