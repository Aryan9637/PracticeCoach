package com.aryan.practicecoach

import android.content.Intent
import android.os.Bundle
import android.widget.Button
import android.widget.EditText
import android.widget.ProgressBar
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import com.google.firebase.Timestamp
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FirebaseFirestore

class PatternBuilderActivity : AppCompatActivity() {

    private lateinit var auth: FirebaseAuth
    private lateinit var db: FirebaseFirestore

    private lateinit var etPatternName: EditText
    private lateinit var etInstrument: EditText
    private lateinit var etTechniqueTag: EditText
    private lateinit var etTempo: EditText
    private lateinit var etSteps: EditText
    private lateinit var btnSavePattern: Button
    private lateinit var btnViewPatterns: Button
    private lateinit var progressBar: ProgressBar

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_pattern_builder)

        auth = FirebaseAuth.getInstance()
        db = FirebaseFirestore.getInstance()

        etPatternName = findViewById(R.id.etPatternName)
        etInstrument = findViewById(R.id.etInstrument)
        etTechniqueTag = findViewById(R.id.etTechniqueTag)
        etTempo = findViewById(R.id.etTempo)
        etSteps = findViewById(R.id.etSteps)
        btnSavePattern = findViewById(R.id.btnSavePattern)
        btnViewPatterns = findViewById(R.id.btnViewPatterns)
        progressBar = findViewById(R.id.progressBar)

        setupBottomNav(NavTab.PATTERNS)

        btnSavePattern.setOnClickListener {
            savePattern()
        }

        btnViewPatterns.setOnClickListener {
            startActivity(Intent(this, MyPatternsActivity::class.java))
        }
    }

    private fun savePattern() {
        val name = etPatternName.text.toString().trim()
        val instrument = etInstrument.text.toString().trim()
        val technique = etTechniqueTag.text.toString().trim()
        val tempoText = etTempo.text.toString().trim()
        val stepsText = etSteps.text.toString().trim()

        if (name.isEmpty() || instrument.isEmpty() || tempoText.isEmpty() || stepsText.isEmpty()) {
            Toast.makeText(this, "Please fill in name, instrument, tempo, and steps", Toast.LENGTH_SHORT).show()
            return
        }

        val tempo = tempoText.toIntOrNull()
        if (tempo == null) {
            Toast.makeText(this, "Tempo must be a number", Toast.LENGTH_SHORT).show()
            return
        }

        val stepsList = stepsText.split(",").map { it.trim() }.filter { it.isNotEmpty() }
        val userId = auth.currentUser?.uid
        if (userId == null) {
            Toast.makeText(this, "You must be logged in to save a pattern", Toast.LENGTH_SHORT).show()
            return
        }

        progressBar.visibility = android.view.View.VISIBLE
        btnSavePattern.isEnabled = false

        val pattern = hashMapOf(
            "userId" to userId,
            "title" to name,
            "instrument" to instrument,
            "techniqueTag" to technique,
            "tempoBpm" to tempo,
            "steps" to stepsList,
            "createdAt" to Timestamp.now()
        )

        db.collection("patterns")
            .add(pattern)
            .addOnSuccessListener {
                progressBar.visibility = android.view.View.GONE
                btnSavePattern.isEnabled = true
                Toast.makeText(this, "Pattern saved", Toast.LENGTH_SHORT).show()
                etPatternName.text.clear()
                etInstrument.text.clear()
                etTechniqueTag.text.clear()
                etTempo.text.clear()
                etSteps.text.clear()
            }
            .addOnFailureListener { e ->
                progressBar.visibility = android.view.View.GONE
                btnSavePattern.isEnabled = true
                Toast.makeText(this, "Save failed: ${e.message}", Toast.LENGTH_LONG).show()
            }
    }
}