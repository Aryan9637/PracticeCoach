package com.aryan.practicecoach

import android.content.Intent
import android.os.Bundle
import android.view.Gravity
import android.view.View
import android.widget.LinearLayout
import android.widget.TextView
import androidx.appcompat.app.AppCompatActivity
import com.google.android.material.button.MaterialButton
import com.google.android.material.card.MaterialCardView
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.Query
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Locale


class MainActivity : AppCompatActivity() {

    private lateinit var auth: FirebaseAuth
    private lateinit var db: FirebaseFirestore

    private lateinit var tvGreeting: TextView
    private lateinit var tvStreak: TextView

    private lateinit var btnStartMetronome: MaterialButton
    private lateinit var btnPatternBuilder: MaterialButton
    private lateinit var btnAudioPlayer: MaterialButton
    private lateinit var btnLogbook: MaterialButton
    private lateinit var btnLogout: MaterialButton

    private lateinit var recentPatternsContainer: LinearLayout
    private lateinit var tvRecentPatternsEmpty: TextView


    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_main)

        auth = FirebaseAuth.getInstance()
        db = FirebaseFirestore.getInstance()

        setupBottomNav(NavTab.HOME)

        tvGreeting = findViewById(R.id.tvGreeting)
        tvStreak = findViewById(R.id.tvStreak)

        btnStartMetronome = findViewById(R.id.btnStartMetronome)
        btnPatternBuilder = findViewById(R.id.btnPatternBuilder)
        btnAudioPlayer = findViewById(R.id.btnAudioPlayer)
        btnLogbook = findViewById(R.id.btnLogbook)
        btnLogout = findViewById(R.id.btnLogout)

        recentPatternsContainer = findViewById(R.id.recentPatternsContainer)
        tvRecentPatternsEmpty = findViewById(R.id.tvRecentPatternsEmpty)


        val currentUser = auth.currentUser

        val displayName =
            currentUser?.email?.substringBefore("@")
                ?: "Musician"

        tvGreeting.text = "Hi, $displayName"


        // Load real practice streak from Firestore
        loadPracticeStreak()


        btnStartMetronome.setOnClickListener {

            startActivity(
                Intent(
                    this,
                    MetronomeActivity::class.java
                )
            )
        }


        btnPatternBuilder.setOnClickListener {

            startActivity(
                Intent(
                    this,
                    PatternBuilderActivity::class.java
                )
            )
        }


        btnAudioPlayer.setOnClickListener {

            startActivity(
                Intent(
                    this,
                    AudioPlayerActivity::class.java
                )
            )
        }


        btnLogbook.setOnClickListener {

            startActivity(
                Intent(
                    this,
                    LogbookActivity::class.java
                )
            )
        }


        loadRecentPatterns()


        btnLogout.setOnClickListener {

            auth.signOut()

            val intent =
                Intent(
                    this,
                    LoginActivity::class.java
                )

            intent.flags =
                Intent.FLAG_ACTIVITY_NEW_TASK or
                        Intent.FLAG_ACTIVITY_CLEAR_TASK

            startActivity(intent)
            finish()
        }
    }



    // =============================================================
    // CALCULATE REAL PRACTICE STREAK
    // =============================================================

    private fun loadPracticeStreak() {

        val uid = auth.currentUser?.uid ?: return


        db.collection("practice_logs")
            .whereEqualTo("userId", uid)
            .get()
            .addOnSuccessListener { result ->


                val practiceDates =
                    mutableSetOf<String>()


                for (doc in result) {

                    val date =
                        doc.getString("date")

                    if (date != null) {

                        practiceDates.add(date)
                    }
                }


                val streak =
                    calculateStreak(practiceDates)


                tvStreak.text =
                    "$streak Days"
            }
            .addOnFailureListener {

                // fallback if Firestore fails
                tvStreak.text =
                    "0 Days"
            }
    }



    private fun calculateStreak(
        dates: Set<String>
    ): Int {


        val formatter =
            SimpleDateFormat(
                "yyyy-MM-dd",
                Locale.US
            )


        val calendar =
            Calendar.getInstance()


        var streak = 0


        while (true) {


            val currentDate =
                formatter.format(calendar.time)


            if (dates.contains(currentDate)) {


                streak++


                calendar.add(
                    Calendar.DAY_OF_YEAR,
                    -1
                )


            } else {

                break
            }
        }


        return streak
    }



    // =============================================================
    // RECENT PATTERNS
    // =============================================================

    private fun loadRecentPatterns() {


        val uid =
            auth.currentUser?.uid ?: return


        db.collection("patterns")
            .whereEqualTo("userId", uid)
            .orderBy(
                "createdAt",
                Query.Direction.DESCENDING
            )
            .limit(2)
            .get()
            .addOnSuccessListener { result ->


                recentPatternsContainer.removeAllViews()


                if (result.isEmpty) {

                    tvRecentPatternsEmpty.visibility =
                        View.VISIBLE

                    return@addOnSuccessListener
                }


                tvRecentPatternsEmpty.visibility =
                    View.GONE



                for (doc in result) {


                    val title =
                        doc.getString("title")
                            ?: "Untitled"


                    val instrument =
                        doc.getString("instrument")
                            ?: ""



                    val card =
                        MaterialCardView(this)


                    card.radius = 32f

                    card.cardElevation = 2f

                    card.useCompatPadding = false


                    card.setCardBackgroundColor(
                        android.graphics.Color.WHITE
                    )



                    val cardParams =
                        LinearLayout.LayoutParams(
                            LinearLayout.LayoutParams.MATCH_PARENT,
                            LinearLayout.LayoutParams.WRAP_CONTENT
                        )


                    cardParams.bottomMargin = 20

                    card.layoutParams =
                        cardParams



                    val inner =
                        LinearLayout(this)


                    inner.orientation =
                        LinearLayout.VERTICAL


                    inner.setPadding(
                        40,
                        32,
                        40,
                        32
                    )


                    inner.gravity =
                        Gravity.START



                    val tvPatternTitle =
                        TextView(this)


                    tvPatternTitle.text =
                        title


                    tvPatternTitle.setTextColor(
                        android.graphics.Color.parseColor(
                            "#2E3A59"
                        )
                    )


                    tvPatternTitle.textSize =
                        16f


                    tvPatternTitle.setTypeface(
                        null,
                        android.graphics.Typeface.BOLD
                    )



                    val tvPatternSubtitle =
                        TextView(this)


                    tvPatternSubtitle.text =
                        instrument


                    tvPatternSubtitle.setTextColor(
                        android.graphics.Color.parseColor(
                            "#757575"
                        )
                    )


                    tvPatternSubtitle.textSize =
                        14f



                    inner.addView(tvPatternTitle)

                    inner.addView(tvPatternSubtitle)


                    card.addView(inner)



                    card.setOnClickListener {


                        val intent =
                            Intent(
                                this,
                                MetronomeActivity::class.java
                            )


                        intent.putExtra(
                            "patternTitle",
                            title
                        )


                        intent.putExtra(
                            "tempo",
                            (doc.getLong("tempoBpm")
                                ?: 120).toInt()
                        )


                        val steps =
                            (doc.get("steps") as? List<*>)
                                ?.joinToString(",")
                                ?: ""


                        intent.putExtra(
                            "steps",
                            steps
                        )


                        startActivity(intent)
                    }



                    recentPatternsContainer.addView(card)
                }
            }


            .addOnFailureListener {

                tvRecentPatternsEmpty.visibility =
                    View.VISIBLE
            }
    }
}