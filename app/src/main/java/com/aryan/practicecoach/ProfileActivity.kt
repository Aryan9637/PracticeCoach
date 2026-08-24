package com.aryan.practicecoach

import android.content.Intent
import android.os.Bundle
import android.view.View
import android.widget.ImageView
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import com.google.android.material.card.MaterialCardView
import com.google.android.material.chip.Chip
import com.google.android.material.chip.ChipGroup
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FirebaseFirestore

class ProfileActivity : AppCompatActivity() {

    private lateinit var auth: FirebaseAuth
    private lateinit var db: FirebaseFirestore

    private lateinit var tvName: TextView
    private lateinit var tvEmail: TextView
    private lateinit var tvSubscription: TextView
    private lateinit var tvNoInstruments: TextView
    private lateinit var instrumentContainer: ChipGroup
    private lateinit var rowSettings: MaterialCardView
    private lateinit var rowLogout: MaterialCardView

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_profile)

        auth = FirebaseAuth.getInstance()
        db = FirebaseFirestore.getInstance()

        setupBottomNav(NavTab.PROFILE)

        tvName = findViewById(R.id.tvName)
        tvEmail = findViewById(R.id.tvEmail)
        tvSubscription = findViewById(R.id.tvSubscription)
        tvNoInstruments = findViewById(R.id.tvNoInstruments)
        instrumentContainer = findViewById(R.id.instrumentContainer)
        rowSettings = findViewById(R.id.rowSettings)
        rowLogout = findViewById(R.id.rowLogout)

        val currentUser = auth.currentUser

        // Fallback values in case the Firestore profile doc hasn't loaded yet
        tvEmail.text = currentUser?.email ?: ""
        tvName.text = currentUser?.email?.substringBefore("@") ?: "Musician"

        loadUserProfile()
        loadInstruments()

        rowSettings.setOnClickListener {
            Toast.makeText(this, "Settings coming soon", Toast.LENGTH_SHORT).show()
        }

        rowLogout.setOnClickListener {
            auth.signOut()

            val intent = Intent(this, LoginActivity::class.java)
            intent.flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK
            startActivity(intent)
            finish()
        }
    }

    // =============================================================
    // Load name / subscription from the "users" collection
    // (written by RegisterActivity at sign-up time)
    // =============================================================
    private fun loadUserProfile() {

        val uid = auth.currentUser?.uid ?: return

        db.collection("users").document(uid)
            .get()
            .addOnSuccessListener { doc ->

                val name = doc.getString("name")
                val email = doc.getString("email")
                val subscription = doc.getString("subscriptionType") ?: "free"

                if (!name.isNullOrBlank()) {
                    tvName.text = name
                }

                if (!email.isNullOrBlank()) {
                    tvEmail.text = email
                }

                tvSubscription.text =
                    subscription.replaceFirstChar { it.uppercase() }
            }
    }

    // =============================================================
    // Build the "My Instruments" chips from the distinct instruments
    // across the user's saved patterns
    // =============================================================
    private fun loadInstruments() {

        val uid = auth.currentUser?.uid ?: return

        db.collection("patterns")
            .whereEqualTo("userId", uid)
            .get()
            .addOnSuccessListener { result ->

                val instruments = LinkedHashSet<String>()

                for (doc in result) {
                    val instrument = doc.getString("instrument")?.trim()
                    if (!instrument.isNullOrEmpty()) {
                        instruments.add(instrument)
                    }
                }

                instrumentContainer.removeAllViews()

                if (instruments.isEmpty()) {
                    tvNoInstruments.visibility = View.VISIBLE
                } else {
                    tvNoInstruments.visibility = View.GONE

                    for (instrument in instruments) {
                        val chip = Chip(this)
                        chip.text = instrument
                        chip.isClickable = false
                        chip.isCheckable = false
                        instrumentContainer.addView(chip)
                    }
                }
            }
            .addOnFailureListener {
                tvNoInstruments.visibility = View.VISIBLE
            }
    }
}