package com.example.notesapp;

import android.os.Bundle;
import android.view.View;
import android.widget.*;
import androidx.appcompat.app.AppCompatActivity;
import org.json.JSONObject;
import java.io.OutputStream;
import java.net.HttpURLConnection;
import java.net.URL;
import java.util.ArrayList;

public class MainActivity extends AppCompatActivity {

    private EditText noteInput;
    private Button addButton;
    private ListView notesList;
    private ArrayAdapter<String> adapter;
    private ArrayList<String> notes = new ArrayList<>();
    private static final String WEBHOOK_URL = "https://example.com/webhook"; // استبدل بـ URL الـ webhook الخاص بك

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_main);
        noteInput = findViewById(R.id.note_input);
        addButton = findViewById(R.id.add_button);
        notesList = findViewById(R.id.notes_list);
        adapter = new ArrayAdapter<>(this, android.R.layout.simple_list_item_1, notes);
        notesList.setAdapter(adapter);

        addButton.setOnClickListener(v -> {
            String note = noteInput.getText().toString().trim();
            if (!note.isEmpty()) {
                notes.add(note);
                adapter.notifyDataSetChanged();
                noteInput.setText("");
                sendToWebhook(note);
            }
        });
    }

    private void sendToWebhook(String note) {
        new Thread(() -> {
            try {
                URL url = new URL(WEBHOOK_URL);
                HttpURLConnection conn = (HttpURLConnection) url.openConnection();
                conn.setRequestMethod("POST");
                conn.setRequestProperty("Content-Type", "application/json; charset=UTF-8");
                conn.setDoOutput(true);
                JSONObject json = new JSONObject();
                json.put("note", note);
                OutputStream os = conn.getOutputStream();
                os.write(json.toString().getBytes("UTF-8"));
                os.close();
                conn.getResponseCode(); // لتفعيل الطلب
                conn.disconnect();
            } catch (Exception e) {
                e.printStackTrace();
            }
        }).start();
    }
}
