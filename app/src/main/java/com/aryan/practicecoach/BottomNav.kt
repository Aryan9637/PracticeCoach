package com.aryan.practicecoach

import android.content.Intent
import android.widget.ImageView
import android.widget.TextView
import androidx.appcompat.app.AppCompatActivity
import androidx.core.content.ContextCompat

/**
 * The 5 destinations shown in the bottom navigation bar,
 * matching the wireframe: Home | Patterns | Audio | Progress | Profile
 */
enum class NavTab {
    HOME, PATTERNS, AUDIO, PROGRESS, PROFILE
}

/**
 * Call this from onCreate() of any activity that includes bottom_nav_bar.xml
 * to wire up navigation and highlight the currently active tab.
 */
fun AppCompatActivity.setupBottomNav(current: NavTab) {

    val activeColor = ContextCompat.getColor(this, R.color.pc_green)
    val inactiveColor = ContextCompat.getColor(this, R.color.pc_gray)

    fun style(iconId: Int, labelId: Int, tab: NavTab) {
        val icon = findViewById<ImageView>(iconId)
        val label = findViewById<TextView>(labelId)
        val color = if (tab == current) activeColor else inactiveColor
        icon?.setColorFilter(color)
        label?.setTextColor(color)
    }

    style(R.id.navHomeIcon, R.id.navHomeLabel, NavTab.HOME)
    style(R.id.navPatternsIcon, R.id.navPatternsLabel, NavTab.PATTERNS)
    style(R.id.navAudioIcon, R.id.navAudioLabel, NavTab.AUDIO)
    style(R.id.navProgressIcon, R.id.navProgressLabel, NavTab.PROGRESS)
    style(R.id.navProfileIcon, R.id.navProfileLabel, NavTab.PROFILE)

    findViewById<android.view.View>(R.id.navHome)?.setOnClickListener {
        if (current != NavTab.HOME) {
            startActivity(Intent(this, MainActivity::class.java))
            finish()
        }
    }

    findViewById<android.view.View>(R.id.navPatterns)?.setOnClickListener {
        if (current != NavTab.PATTERNS) {
            startActivity(Intent(this, MyPatternsActivity::class.java))
            finish()
        }
    }

    findViewById<android.view.View>(R.id.navAudio)?.setOnClickListener {
        if (current != NavTab.AUDIO) {
            startActivity(Intent(this, AudioPlayerActivity::class.java))
            finish()
        }
    }

    findViewById<android.view.View>(R.id.navProgress)?.setOnClickListener {
        if (current != NavTab.PROGRESS) {
            startActivity(Intent(this, LogbookActivity::class.java))
            finish()
        }
    }

    findViewById<android.view.View>(R.id.navProfile)?.setOnClickListener {
        if (current != NavTab.PROFILE) {
            startActivity(Intent(this, ProfileActivity::class.java))
            finish()
        }
    }
}