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
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

public class MainActivity extends AppCompatActivity {

    private EditText edtWebhook, edtNote;
    private Button btnSend;
    private ListView listNotes;
    private ArrayList<String> notesList;
    private ArrayAdapter<String> adapter;
    private ExecutorService executorService;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_main.xml ? getResources().getIdentifier("activity_main", "layout", getPackageName()) : R.layout.activity_main);
        
        // In Android, R.layout.activity_main is standard when placed in res/layout/activity_main.xml
        setContentView(R.layout.activity_main);

        edtWebhook = findViewById(R.id.idEdtWebhook);
        edtNote = findViewById(R.id.idEdtNote);
        btnSend = findViewById(R.id.idBtnSend);
        listNotes = findViewById(R.id.idListNotes);

        notesList = new ArrayList<>();
        adapter = new ArrayAdapter<>(this, android.R.layout.simple_list_item_1, notesList);
        listNotes.setAdapter(adapter);

        executorService = Executors.newSingleThreadExecutor();

        btnSend.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                String webhookUrl = edtWebhook.getText().toString().trim();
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

    private void sendNoteToWebhook(String urlStr, String note) {
        executorService.execute(new Runnable() {
            @Override
            public void run() {
                try {
                    URL url = new URL(urlStr);
                    HttpURLConnection conn = (HttpURLConnection) url.openConnection();
                    conn.setRequestMethod("POST");
                    conn.setRequestProperty("Content-Type", "application/json; charset=utf-8");
                    conn.setDoOutput(true);

                    String jsonInputString = "{\"note\":\"" + note.replace("\"", "\\\"") + "\"}";

                    try (OutputStream os = conn.getOutputStream()) {
                        byte[] input = jsonInputString.getBytes("utf-8");
                        os.write(input, 0, input.length);
                    }

                    int responseCode = conn.getResponseCode();
                    
                    runOnUiThread(new Runnable() {
                        @Override
                        public void run() {
                            if (responseCode >= 200 && responseCode < 300) {
                                Toast.makeText(MainActivity.this, "تم الإرسال بنجاح!", Toast.LENGTH_SHORT).show();
                                notesList.add(note);
                                adapter.notifyDataSetChanged();
                                edtNote.setText("");
                            } else {
                                Toast.makeText(MainActivity.this, "فشل الإرسال: رمز الخطأ " + responseCode, Toast.LENGTH_SHORT).show();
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
        });
    }
}
