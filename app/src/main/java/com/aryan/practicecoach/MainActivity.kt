package com.aryan.practicecoach

import android.content.Intent
import android.os.Bundle
import android.widget.Button
import android.widget.TextView
import androidx.appcompat.app.AppCompatActivity
import com.google.firebase.auth.FirebaseAuth

class MainActivity : AppCompatActivity() {

    private lateinit var auth: FirebaseAuth
    private lateinit var tvGreeting: TextView
    private lateinit var btnStartMetronome: Button
    private lateinit var btnPatternBuilder: Button
    private lateinit var btnLogout: Button

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_main)

        auth = FirebaseAuth.getInstance()

        tvGreeting = findViewById(R.id.tvGreeting)
        btnStartMetronome = findViewById(R.id.btnStartMetronome)
        btnPatternBuilder = findViewById(R.id.btnPatternBuilder)
        btnLogout = findViewById(R.id.btnLogout)

        val currentUser = auth.currentUser
        tvGreeting.text = "Welcome, ${currentUser?.email ?: "Musician"}"

        btnStartMetronome.setOnClickListener {
            startActivity(Intent(this, MetronomeActivity::class.java))
        }

        btnPatternBuilder.setOnClickListener {
            startActivity(Intent(this, PatternBuilderActivity::class.java))
        }

        btnLogout.setOnClickListener {
            auth.signOut()

            val intent = Intent(this, LoginActivity::class.java)
            intent.flags =
                Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK

            startActivity(intent)
            finish()
        }
    }
}