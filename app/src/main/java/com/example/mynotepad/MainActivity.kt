package com.example.mynotepad

import android.content.Context
import android.content.SharedPreferences
import android.os.Bundle
import android.widget.ArrayAdapter
import android.widget.Button
import android.widget.EditText
import android.widget.ListView
import androidx.appcompat.app.AlertDialog
import androidx.appcompat.app.AppCompatActivity

class MainActivity : AppCompatActivity() {

    private lateinit var theNotes: MutableList<String>
    private lateinit adapter: ArrayAdapter<String>
    private lateinit sharedPreferences: SharedPreferences

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_main)

        val inputNote = findViewById<EditText>(R.id.inputNote)
        val btnAdd = findViewById<Button>(R.id.btnAdd)
        val listView = findViewById<ListView>(R.id.listView)

        sharedPreferences = getSharedPreferences("NotesPref", Context.MODE_PRIVATE)
        theNotes = loadNotes()

        adapter = ArrayAdapter(this, android.R.layout.simple_list_item_1, theNotes)
        listView.adapter = adapter

        btnAdd.setOnClickListener {
            val noteText = inputNote.text.toString().trim()
            if (noteText.isNotEmpty()) {
                theNotes.add(noteText)
                saveNotes()
                adapter.notifyDataSetChanged()
                inputNote.setText("")
            }
        }

        listView.setOnItemClickListener { _, _, position, _ ->
            val alertDialog = AlertDialog.Builder(this)
            alertDialog.setTitle("حذف الملاحظة")
            alertDialog.setMessage("هل تريد حذف هذه الملاحظة؟")
            alertDialog.setPositiveButton("نعم") { _, _ ->
                theNotes.removeAt(position)
                saveNotes()
                adapter.notifyDataSetChanged()
            }
            alertDialog.setNegativeButton("لا", null)
            alertDialog.show()
        }
    }

    private fun saveNotes() {
        val editor = sharedPreferences.edit()
        val set = HashSet(theNotes)
        editor.putStringSet("notes_list", set)
        editor.apply()
    }

    private fun loadNotes(): MutableList<String> {
        val set = sharedPreferences.getStringSet("notes_list", HashSet()) ?: HashSet()
        return set.toMutableList()
    }
}