package com.example.nativeagent

import org.json.JSONArray
import org.json.JSONObject

// Built-in, build-verified project template used when the model fails to emit project files.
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
    repositoriesMode.set(RepositoriesMode.FAIL_ON_PROJECT_REPOS)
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
        add(a, "gradle.properties", "android.useAndroidX=true\norg.gradle.jvmargs=-Xmx2048m\n")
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
dependencies {
    implementation 'androidx.appcompat:appcompat:1.6.1'
    implementation 'com.google.android.material:material:1.11.0'
    implementation 'com.squareup.okhttp3:okhttp:4.12.0'
}
""")
        add(a, "app/src/main/AndroidManifest.xml", """<?xml version="1.0" encoding="utf-8"?>
<manifest xmlns:android="http://schemas.android.com/apk/res/android">
    <uses-permission android:name="android.permission.INTERNET" />
    <application
        android:allowBackup="true"
        android:label="Webhook Notes"
        android:theme="@style/Theme.AppCompat.Light.DarkActionBar">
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
        android:text="https://webhook.site/"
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
        android:text="إرسال عبر الـ Webhook"
        android:backgroundTint="@android:color/holo_blue_dark"
        android:textColor="@android:color/white" />

    <TextView
        android:id="@+id/idTxtStatus"
        android:layout_width="match_parent"
        android:layout_height="wrap_content"
        android:layout_marginTop="16dp"
        android:text="الحالة: جاهز"
        android:textSize="14sp"
        android:textColor="@android:color/darker_gray" />

</LinearLayout>
""")
        add(a, "app/src/main/java/com/example/webhooknotes/MainActivity.java", """package com.example.webhooknotes;

import android.os.Bundle;
import android.view.View;
import android.widget.Button;
import android.widget.EditText;
import android.widget.TextView;
import androidx.appcompat.app.AppCompatActivity;

import java.io.IOException;
import okhttp3.Call;
import okhttp3.Callback;
import okhttp3.MediaType;
import okhttp3.OkHttpClient;
import okhttp3.Request;
import okhttp3.RequestBody;
import okhttp3.Response;

public class MainActivity extends AppCompatActivity {

    private EditText edtWebhookUrl, edtNote;
    private Button btnSend;
    private TextView txtStatus;
    private OkHttpClient client;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_main);

        edtWebhookUrl = findViewById(R.id.idEdtWebhookUrl);
        edtNote = findViewById(R.id.idEdtNote);
        btnSend = findViewById(R.id.idBtnSend);
        txtStatus = findViewById(R.id.idTxtStatus);

        client = new OkHttpClient();

        btnSend.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                String url = edtWebhookUrl.getText().toString().trim();
                String note = edtNote.getText().toString().trim();

                if (url.isEmpty()) {
                    edtWebhookUrl.setError("الرجاء إدخال رابط الـ Webhook");
                    return;
                }

                if (note.isEmpty()) {
                    edtNote.setError("الرجاء كتابة محتوى الملاحظة");
                    return;
                }

                sendNoteToWebhook(url, note);
            }
        });
    }

    private void sendNoteToWebhook(String url, String note) {
        txtStatus.setText("جاري الإرسال...");
        btnSend.setEnabled(false);

        MediaType JSON = MediaType.get("application/json; charset=utf-8");
        String jsonBody = "{\"note\": \"" + note.replace("\"", "\\\"") + "\"}";
        RequestBody body = RequestBody.create(jsonBody, JSON);

        Request request = new Request.Builder()
                .url(url)
                .post(body)
                .build();

        client.newCall(request).enqueue(new Callback() {
            @Override
            public void onFailure(Call call, IOException e) {
                runOnUiThread(new Runnable() {
                    @Override
                    public void run() {
                        txtStatus.setText("فشل الإرسال: " + e.getMessage());
                        btnSend.setEnabled(true);
                    }
                });
            }

            @Override
            public void onResponse(Call call, Response response) throws IOException {
                final String resString = response.body().string();
                runOnUiThread(new Runnable() {
                    @Override
                    public void run() {
                        if (response.isSuccessful()) {
                            txtStatus.setText("تم الإرسال بنجاح!");
                            edtNote.setText("");
                        } else {
                            txtStatus.setText("خطأ من الخادم: " + response.code());
                        }
                        btnSend.setEnabled(true);
                    }
                });
            }
        });
    }
}
""")
        return a
    }
}
