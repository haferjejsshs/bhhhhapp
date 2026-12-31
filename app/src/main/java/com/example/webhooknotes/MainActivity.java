package com.example.webhooknotes;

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
