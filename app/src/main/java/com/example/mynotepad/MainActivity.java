package com.example.mynotepad;

import android.content.Context;
import android.content.SharedPreferences;
import android.os.Bundle;
import android.widget.ArrayAdapter;
import android.widget.Button;
import android.widget.EditText;
import android.widget.ListView;
import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.Set;

public class MainActivity extends AppCompatActivity {
    private ArrayList<String> theNotes;
    private ArrayAdapter<String> adapter;
    private SharedPreferences sharedPreferences;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_main);
        final EditText inputNote = findViewById(R.id.inputNote);
        Button btnAdd = findViewById(R.id.btnAdd);
        ListView listView = findViewById(R.id.listView);
        sharedPreferences = getSharedPreferences("NotesPref", Context.MODE_PRIVATE);
        theNotes = loadNotes();
        adapter = new ArrayAdapter<>(this, android.R.layout.simple_list_item_1, theNotes);
        listView.setAdapter(adapter);
        btnAdd.setOnClickListener(v -> {
            String noteText = inputNote.getText().toString().trim();
            if (!noteText.isEmpty()) {
                theNotes.add(noteText);
                saveNotes();
                adapter.notifyDataSetChanged();
                inputNote.setText("");
            }
        });
        listView.setOnItemClickListener((parent, view, position, id) ->
            new AlertDialog.Builder(this)
                .setTitle("حذف الملاحظة")
                .setMessage("هل تريد حذف هذه الملاحظة؟")
                .setPositiveButton("نعم", (d, w) -> {
                    theNotes.remove(position);
                    saveNotes();
                    adapter.notifyDataSetChanged();
                })
                .setNegativeButton("لا", null)
                .show());
    }

    private void saveNotes() {
        Set<String> set = new HashSet<>(theNotes);
        sharedPreferences.edit().putStringSet("notes_list", set).apply();
    }

    private ArrayList<String> loadNotes() {
        Set<String> set = sharedPreferences.getStringSet("notes_list", new HashSet<>());
        if (set == null) set = new HashSet<>();
        return new ArrayList<>(set);
    }
}
