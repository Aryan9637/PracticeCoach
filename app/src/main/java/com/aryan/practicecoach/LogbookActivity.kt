package com.aryan.practicecoach

import android.os.Bundle
import android.view.View
import android.widget.ArrayAdapter
import android.widget.CalendarView
import android.widget.ListView
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FirebaseFirestore
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale

class LogbookActivity : AppCompatActivity() {

    private lateinit var auth: FirebaseAuth
    private lateinit var db: FirebaseFirestore

    private lateinit var calendarLogbook: CalendarView
    private lateinit var tvLogbookDate: TextView
    private lateinit var tvLogbookEmpty: TextView
    private lateinit var listViewLogbook: ListView

    // Same "yyyy-MM-dd" format used when writing log entries in
    // MetronomeActivity, so lookups line up exactly
    private val dateFormatter =
        SimpleDateFormat("yyyy-MM-dd", Locale.US)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_logbook)

        auth = FirebaseAuth.getInstance()
        db = FirebaseFirestore.getInstance()

        calendarLogbook = findViewById(R.id.calendarLogbook)
        tvLogbookDate = findViewById(R.id.tvLogbookDate)
        tvLogbookEmpty = findViewById(R.id.tvLogbookEmpty)
        listViewLogbook = findViewById(R.id.listViewLogbook)

        setupBottomNav(NavTab.PROGRESS)

        // ---------------------------------------------------------
        // Default to today
        // ---------------------------------------------------------
        val todayString = dateFormatter.format(Date())
        loadLogForDate(todayString)

        // ---------------------------------------------------------
        // Reload whenever the user picks a different day
        // ---------------------------------------------------------
        calendarLogbook.setOnDateChangeListener { _, year, month, dayOfMonth ->

            val selected = Calendar.getInstance()

            selected.set(
                year,
                month,
                dayOfMonth,
                0,
                0,
                0
            )

            val selectedDateString =
                dateFormatter.format(selected.time)

            loadLogForDate(selectedDateString)
        }
    }

    // =============================================================
    // LOAD AND TALLY ONE DAY'S PRACTICE LOG
    // =============================================================

    private fun loadLogForDate(dateString: String) {

        tvLogbookDate.text = "Log for: $dateString"

        val uid = auth.currentUser?.uid

        if (uid == null) {
            Toast.makeText(
                this,
                "You must be logged in",
                Toast.LENGTH_SHORT
            ).show()
            return
        }

        db.collection("practice_logs")
            .whereEqualTo("userId", uid)
            .whereEqualTo("date", dateString)
            .get()
            .addOnSuccessListener { result ->

                // Pattern title -> number of times exercised that day
                val patternCounts =
                    LinkedHashMap<String, Int>()

                // Number of Tempo Ramp sessions that reached target that day
                var tempoRampReachedCount = 0

                for (doc in result) {

                    val type = doc.getString("type") ?: continue

                    if (type == "pattern") {

                        val title =
                            doc.getString("patternTitle") ?: "Untitled Pattern"

                        patternCounts[title] =
                            (patternCounts[title] ?: 0) + 1

                    } else if (type == "tempo_ramp") {

                        tempoRampReachedCount++
                    }
                }

                // -------------------------------------------------
                // Build the display rows
                // -------------------------------------------------
                val rows = mutableListOf<String>()

                for ((title, count) in patternCounts) {

                    val timesLabel =
                        if (count == 1) "time" else "times"

                    rows.add("$title — exercised $count $timesLabel")
                }

                rows.add(
                    "Tempo Ramp — target reached $tempoRampReachedCount " +
                            if (tempoRampReachedCount == 1) "time" else "times"
                )

                val hasPracticeData =
                    patternCounts.isNotEmpty() || tempoRampReachedCount > 0

                if (!hasPracticeData) {

                    tvLogbookEmpty.visibility = View.VISIBLE
                    listViewLogbook.adapter = null

                } else {

                    tvLogbookEmpty.visibility = View.GONE

                    val adapter = ArrayAdapter(
                        this,
                        android.R.layout.simple_list_item_1,
                        rows
                    )

                    listViewLogbook.adapter = adapter
                }
            }
            .addOnFailureListener { e ->

                Toast.makeText(
                    this,
                    "Failed to load log: ${e.message}",
                    Toast.LENGTH_LONG
                ).show()
            }
    }
}