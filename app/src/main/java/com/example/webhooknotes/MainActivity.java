package com.example.webhooknotes;

import android.os.Bundle;
import android.view.View;
import android.widget.Button;
import android.widget.EditText;
import android.widget.TextView;
import androidx.appcompat.app.AppCompatActivity;
import java.io.OutputStream;
import java.net.HttpURLConnection;
import java.net.URL;

public class MainActivity extends AppCompatActivity {

    private EditText etWebhookUrl, etNote;
    private Button btnSend;
    private TextView tvStatus;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_main);

        etWebhookUrl = findViewById(R.id.etWebhookUrl);
        etNote = findViewById(R.id.etNote);
        btnSend = findViewById(R.id.btnSend);
        tvStatus = findViewById(R.id.tvStatus);

        btnSend.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                String webhookUrl = etWebhookUrl.getText().toString().trim();
                String noteContent = etNote.getText().toString().trim();

                if (webhookUrl.isEmpty() || noteContent.isEmpty()) {
                    tvStatus.setText("الرجاء إدخال الرابط والملاحظة!");
                    return;
                }

                sendNoteToWebhook(webhookUrl, noteContent);
            }
        });
    }

    private void sendNoteToWebhook(final String urlString, final String note) {
        tvStatus.setText("جاري الإرسال...");
        new Thread(new Runnable() {
            @Override
            public void run() {
                HttpURLConnection connection = null;
                try {
                    URL url = new URL(urlString);
                    connection = (HttpURLConnection) url.openConnection();
                    connection.setRequestMethod("POST");
                    connection.setRequestProperty("Content-Type", "application/json; charset=UTF-8");
                    connection.setDoOutput(true);

                    String jsonInputString = "{\"note\": \"" + note.replace("\"", "\\\"") + "\"}";

                    OutputStream os = connection.getOutputStream();
                    byte[] input = jsonInputString.getBytes("utf-8");
                    os.write(input, 0, input.length);
                    os.close();

                    int responseCode = connection.getResponseCode();
                    final boolean success = (responseCode >= 200 && responseCode < 300);

                    runOnUiThread(new Runnable() {
                        @Override
                        public void run() {
                            if (success) {
                                tvStatus.setText("تم إرسال الملاحظة بنجاح!");
                                etNote.setText("");
                            } else {
                                tvStatus.setText("فشل الإرسال. رمز الاستجابة: " + responseCode);
                            }
                        }
                    });

                } catch (final Exception e) {
                    runOnUiThread(new Runnable() {
                        @Override
                        public void run() {
                            tvStatus.setText("خطأ: " + e.getMessage());
                        }
                    });
                } finally {
                    if (connection != null) {
                        connection.disconnect();
                    }
                }
            }
        }).start();
    }
}
