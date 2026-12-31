package com.example.webhooknotes;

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
                    edtNote.setError(
                        "الرجاء كتابة محتوى الملاحظة"
                    );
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
