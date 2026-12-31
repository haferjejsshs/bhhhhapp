package com.example.webhooknotes;

import android.os.Bundle;
import android.view.View;
import android.widget.Button;
import android.widget.EditText;
import android.widget.TextView;

import androidx.appcompat.app.AppCompatActivity;

import org.json.JSONException;
import org.json.JSONObject;

import java.io.OutputStream;
import java.net.HttpURLConnection;
import java.net.URL;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

public class MainActivity extends AppCompatActivity {

    private EditText etWebhookUrl, etNote;
    private Button btnSend;
    private TextView tvStatus;
    private ExecutorService executorService;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_main);

        etWebhookUrl = findViewById(R.id.etWebhookUrl);
        etNote = findViewById(R.id.etNote);
        btnSend = findViewById(R.id.btnSend);
        tvStatus = findViewById(R.id.tvStatus);
        executorService = Executors.newSingleThreadExecutor();

        btnSend.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                String webhookUrl = etWebhookUrl.getText().toString().trim();
                String noteText = etNote.getText().toString().trim();

                if (webhookUrl.isEmpty()) {
                    tvStatus.setText("الرجاء إدخال رابط الـ Webhook");
                    return;
                }

                if (noteText.isEmpty()) {
                    tvStatus.setText("الرجاء كتابة الملاحظة");
                    return;
                }

                sendNoteToWebhook(webhookUrl, noteText);
            }
        });
    }

    private void sendNoteToWebhook(final String urlString, final String note) {
        tvStatus.setText("جاري الإرسال...");
        btnSend.setEnabled(false);

        executorService.execute(new Runnable() {
            @Override
            public void run() {
                HttpURLConnection connection = null;
                try {
                    URL url = new URL(urlString);
                    connection = (HttpURLConnection) url.openConnection();
                    connection.setRequestMethod("POST");
                    connection.setRequestProperty(
                            "Content-Type",
                            "application/json; charset=UTF-8"
                    );
                    connection.setDoOutput(true);
                    connection.setConnectTimeout(10000);
                    connection.setReadTimeout(10000);

                    JSONObject jsonParam = new JSONObject();
                    jsonParam.put("note", note);
                    jsonParam.put("timestamp", System.currentTimeMillis());

                    OutputStream os = connection.getOutputStream();
                    os.write(jsonParam.toString().getBytes("UTF-8"));
                    os.flush();
                    os.close();

                    final int responseCode = connection.getResponseCode();

                    runOnUiThread(new Runnable() {
                        @Override
                        public/run void run() {
                            btnSend.setEnabled(true);
                            if (responseCode >= 200 && responseCode < 300) {
                                tvStatus.setText("تم إرسال الملاحظة بنجاح! (Code: " + responseCode + ")");
                                etNote.setText("");
                            } else {
                                tvStatus.setText("فشل الإرسال، كود الرد: " + responseCode);
                            }
                        }
                    });

                } catch (final Exception e) {
                    runOnUiThread(new Runnable() {
                        @Override
                        public void run() {
                            btnSend.setEnabled(true);
                            tvStatus.setText("خطأ في الاتصال: " + e.getMessage());
                        }
                    });
                } finally {
                    if (connection != null) {
                        connection.disconnect();
                    }
                }
            }
        });
    }

    @Override
    protected void onDestroy() {
        super.onDestroy();
        if (executorService != null) {
            executorService.shutdown();
        }
    }
}
