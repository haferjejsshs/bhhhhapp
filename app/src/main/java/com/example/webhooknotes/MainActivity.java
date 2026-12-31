package com.example.webhooknotes;

import android.os.Bundle;
import android.view.View;
import android.widget.ArrayAdapter;
import android.widget.Button;
import android.widget.EditText;
import android.widget.ListView;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;

import java.io.OutputStream;
import java.net.HttpURLConnection;
import java.net.URL;
import java.util.ArrayList;

public class MainActivity extends AppCompatActivity {

    private EditText edtWebhookUrl, edtNote;
    private Button btnSend;
    private ListView listNotes;
    private ArrayList<String> notesList;
    private ArrayAdapter<String> adapter;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_main.xml ? R.layout.activity_main : R.layout.activity_main);

        edtWebhookUrl = findViewById(R.id.idEdtWebhookUrl);
        edtNote = findViewById(R.id.idEdtNote);
        btnSend = findViewById(R.id.idBtnSend);
        listNotes = findViewById(R.id.idListNotes);

        notesList = new ArrayList<>();
        adapter = new ArrayAdapter<>(this, android.R.layout.simple_list_item_1, notesList);
        listNotes.setAdapter(adapter);

        btnSend.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                String webhookUrl = edtWebhookUrl.getText().toString().trim();
                String noteText = edtNote.getText().toString().trim();

                if (webhookUrl.isEmpty()) {
                    Toast.makeText(MainActivity.this, "الرجاء إدخال رابط الـ Webhook", Toast.LENGTH_SHORT).show();
                    return;
                }

                if (noteText.isEmpty()) {
                    Toast.makeText(MainActivity.this, "الرجاء كتابة ملاحظة", Toast.LENGTH_SHORT).show();
                    return;
                }

                sendNoteToWebhook(webhookUrl, noteText);
            }
        });
    }

    private void sendNoteToWebhook(final String urlStr, final String note) {
        new Thread(new Runnable() {
            @Override
            public void run() {
                try {
                    URL url = new URL(urlStr);
                    HttpURLConnection conn = (HttpURLConnection) url.openConnection();
                    conn.setRequestMethod("POST");
                    conn.setRequestProperty("Content-Type", "application/json; charset=UTF-8");
                    conn.setDoOutput(true);

                    String jsonInputString = "{\"note\": \"" + note.replace("\"", "\\\"") + "\"}";

                    try (OutputStream os = conn.getOutputStream()) {
                        byte[] input = jsonInputString.getBytes("utf-8");
                        os.write(input, 0, input.length);
                    }

                    final int responseCode = conn.getResponseCode();

                    runOnUiThread(new Runnable() {
                        @Override
                        public
                        void run() {
                            if (responseCode >= 200 && responseCode < 300) {
                                Toast.makeText(MainActivity.this, "تم إرسال الملاحظة بنجاح", Toast.LENGTH_SHORT).show();
                                notesList.add(note);
                                adapter.notifyDataSetChanged();
                                edtNote.setText("");
                            } else {
                                Toast.makeText(MainActivity.this, "فشل الإرسال: رمز الاستجابة " + responseCode, Toast.LENGTH_SHORT).show();
                            }
                        }
                    });

                } catch (Exception e) {
                    e.printStackTrace();
                    runOnUiThread(new Runnable() {
                        @Override
                        public void run() {
                            Toast.makeText(MainActivity.this, "خطأ في الاتصال: " + e.getMessage(), Toast.LENGTH_LONG).show();
                        }
                    });
                }
            }
        }).start();
    }
}
