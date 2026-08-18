package com.aryan.practicecoach

import android.os.Bundle
import android.widget.TextView
import androidx.appcompat.app.AppCompatActivity

class PatternDetailsActivity : AppCompatActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_pattern_details)

        val title = intent.getStringExtra("title") ?: ""
        val instrument = intent.getStringExtra("instrument") ?: ""
        val technique = intent.getStringExtra("technique") ?: ""
        val tempo = intent.getLongExtra("tempo", 0)
        val steps = intent.getStringExtra("steps") ?: ""

        findViewById<TextView>(R.id.tvTitle).text = title
        findViewById<TextView>(R.id.tvInstrument).text = "Instrument: $instrument"
        findViewById<TextView>(R.id.tvTechnique).text = "Technique: $technique"
        findViewById<TextView>(R.id.tvTempo).text = "Tempo: $tempo BPM"
        findViewById<TextView>(R.id.tvSteps).text = "Steps: $steps"
    }
}