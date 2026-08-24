package com.aryan.practicecoach

import android.content.Intent
import android.os.Bundle
import android.view.View
import android.widget.ArrayAdapter
import android.widget.ListView
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FirebaseFirestore

class MyPatternsActivity : AppCompatActivity() {

    private lateinit var auth: FirebaseAuth
    private lateinit var db: FirebaseFirestore
    private lateinit var listViewPatterns: ListView
    private lateinit var tvEmpty: TextView

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_my_patterns)

        auth = FirebaseAuth.getInstance()
        db = FirebaseFirestore.getInstance()

        listViewPatterns = findViewById(R.id.listViewPatterns)
        tvEmpty = findViewById(R.id.tvEmpty)

        setupBottomNav(NavTab.PATTERNS)

        loadPatterns()
    }

    private fun loadPatterns() {

        val userId = auth.currentUser?.uid

        if (userId == null) {
            Toast.makeText(this, "You must be logged in", Toast.LENGTH_SHORT).show()
            return
        }

        db.collection("patterns")
            .whereEqualTo("userId", userId)
            .get()
            .addOnSuccessListener { result ->

                val displayList = mutableListOf<String>()
                val patternDocs = mutableListOf<DocumentSnapshot>()

                for (doc in result) {

                    patternDocs.add(doc)

                    val title = doc.getString("title") ?: "Untitled"
                    val instrument = doc.getString("instrument") ?: ""
                    val tempo = doc.getLong("tempoBpm") ?: 120

                    displayList.add("$title\n$instrument • $tempo BPM")
                }

                if (displayList.isEmpty()) {
                    tvEmpty.visibility = View.VISIBLE
                } else {

                    tvEmpty.visibility = View.GONE

                    val adapter = ArrayAdapter(
                        this,
                        android.R.layout.simple_list_item_1,
                        displayList
                    )

                    listViewPatterns.adapter = adapter

                    listViewPatterns.setOnItemClickListener { _, _, position, _ ->

                        val doc = patternDocs[position]

                        val intent = Intent(this, MetronomeActivity::class.java)

                        intent.putExtra(
                            "patternTitle",
                            doc.getString("title")
                        )

                        intent.putExtra(
                            "tempo",
                            (doc.getLong("tempoBpm") ?: 120).toInt()
                        )

                        val steps = (doc.get("steps") as? List<*>)?.joinToString(",") ?: ""

                        intent.putExtra("steps", steps)

                        startActivity(intent)
                    }
                }
            }
            .addOnFailureListener { e ->
                Toast.makeText(
                    this,
                    "Failed to load patterns: ${e.message}",
                    Toast.LENGTH_LONG
                ).show()
            }
    }
}