package com.aryan.practicecoach

import android.media.AudioManager
import android.media.ToneGenerator
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.view.View
import android.widget.*
import androidx.appcompat.app.AppCompatActivity
import com.google.firebase.Timestamp
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FirebaseFirestore
import kotlin.math.abs
import kotlin.math.ceil
import java.util.concurrent.Executors
import java.util.concurrent.ScheduledExecutorService
import java.util.concurrent.ScheduledFuture
import java.util.concurrent.TimeUnit
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

class MetronomeActivity : AppCompatActivity() {

    private lateinit var tvBpmValue: TextView
    private lateinit var tvBeatIndicator: TextView
    private lateinit var seekBarBpm: SeekBar
    private lateinit var btnStartStop: Button

    // Tempo Ramp views
    private lateinit var switchTempoRamp: Switch
    private lateinit var etInitialBpm: EditText
    private lateinit var etTargetBpm: EditText
    private lateinit var etRampMinutes: EditText
    private lateinit var spinnerStepSize: Spinner
    private lateinit var tvRampProgress: TextView

    // Normal metronome state
    private var bpm = 120
    private var isPlaying = false

    // Metronome scheduler
    private var scheduler: ScheduledExecutorService? = null
    private var scheduledTask: ScheduledFuture<*>? = null
    private var toneGenerator: ToneGenerator? = null

    // UI handler
    private val handler = Handler(Looper.getMainLooper())

    // Tempo Ramp state
    private var rampRunnable: Runnable? = null
    private var countdownRunnable: Runnable? = null

    private var targetBpm = 120
    private var stepSize = 1
    private var rampMinutes = 5

    private var intervalMs = 1000L
    private var nextChangeTime = 0L

    // Store original Start BPM for Firestore
    private var rampStartBpm = 120

    // Prevent duplicate Firestore saves
    private var rampSaved = false

    // Firebase
    private lateinit var db: FirebaseFirestore
    private lateinit var auth: FirebaseAuth

    // Practice Log — pattern loaded from MyPatternsActivity, if any
    private var loadedPatternTitle: String? = null

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_metronome)

        // Firebase
        auth = FirebaseAuth.getInstance()
        db = FirebaseFirestore.getInstance()

        setupBottomNav(NavTab.HOME)

        // Practice Log — read the pattern this session was launched for,
        // if the user came here from MyPatternsActivity
        loadedPatternTitle = intent.getStringExtra("patternTitle")

        // Main metronome views
        tvBpmValue = findViewById(R.id.tvBpmValue)
        tvBeatIndicator = findViewById(R.id.tvBeatIndicator)
        seekBarBpm = findViewById(R.id.seekBarBpm)
        btnStartStop = findViewById(R.id.btnStartStop)

        // Tempo Ramp views
        switchTempoRamp = findViewById(R.id.switchTempoRamp)
        etInitialBpm = findViewById(R.id.etInitialBpm)
        etTargetBpm = findViewById(R.id.etTargetBpm)
        etRampMinutes = findViewById(R.id.etRampMinutes)
        spinnerStepSize = findViewById(R.id.spinnerStepSize)
        tvRampProgress = findViewById(R.id.tvRampProgress)

        // ---------------------------------------------------------
        // BPM SeekBar
        // Minimum BPM = 40
        // Maximum BPM = 240
        //
        // SeekBar progress = 0 means 40 BPM
        // SeekBar progress = 200 means 240 BPM
        // ---------------------------------------------------------
        seekBarBpm.max = 200
        seekBarBpm.progress = bpm - 40

        tvBpmValue.text = "$bpm BPM"

        // ---------------------------------------------------------
        // Step Size Spinner: 1–10 BPM
        // ---------------------------------------------------------
        spinnerStepSize.adapter = ArrayAdapter(
            this,
            android.R.layout.simple_spinner_dropdown_item,
            (1..10).map { it.toString() }
        )

        // ---------------------------------------------------------
        // Tempo Ramp switch
        // ---------------------------------------------------------
        switchTempoRamp.setOnCheckedChangeListener { _, checked ->

            val visibility =
                if (checked) View.VISIBLE else View.GONE

            etInitialBpm.visibility = visibility
            etTargetBpm.visibility = visibility
            etRampMinutes.visibility = visibility
            spinnerStepSize.visibility = visibility
            tvRampProgress.visibility = visibility

            if (!checked) {
                tvRampProgress.text = ""
            }
        }

        // ---------------------------------------------------------
        // Manual BPM SeekBar
        // ---------------------------------------------------------
        seekBarBpm.setOnSeekBarChangeListener(
            object : SeekBar.OnSeekBarChangeListener {

                override fun onProgressChanged(
                    sb: SeekBar?,
                    progress: Int,
                    fromUser: Boolean
                ) {

                    // Manual BPM changes are allowed only
                    // when Tempo Ramp is disabled.
                    if (!switchTempoRamp.isChecked) {

                        bpm = progress + 40

                        tvBpmValue.text = "$bpm BPM"

                        if (isPlaying) {
                            restartClick()
                        }
                    }
                }

                override fun onStartTrackingTouch(
                    sb: SeekBar?
                ) {
                }

                override fun onStopTrackingTouch(
                    sb: SeekBar?
                ) {
                }
            }
        )

        // ---------------------------------------------------------
        // Start / Stop button
        // ---------------------------------------------------------
        btnStartStop.setOnClickListener {

            if (isPlaying) {
                stopMetronome()
            } else {
                startMetronome()
            }
        }
    }

    // =============================================================
    // START METRONOME
    // =============================================================

    private fun startMetronome() {

        // Reset Firestore save state for a new session
        rampSaved = false

        // ---------------------------------------------------------
        // Tempo Ramp validation and setup
        // ---------------------------------------------------------
        if (switchTempoRamp.isChecked) {

            val start = etInitialBpm.text
                .toString()
                .trim()
                .toIntOrNull()

            val target = etTargetBpm.text
                .toString()
                .trim()
                .toIntOrNull()

            val minutes = etRampMinutes.text
                .toString()
                .trim()
                .toIntOrNull()

            // Check that all fields contain values
            if (start == null ||
                target == null ||
                minutes == null
            ) {
                Toast.makeText(
                    this,
                    "Please fill all Tempo Ramp values",
                    Toast.LENGTH_SHORT
                ).show()

                return
            }

            // -----------------------------------------------------
            // BPM validation
            // -----------------------------------------------------
            if (start !in 40..240 ||
                target !in 40..240
            ) {

                Toast.makeText(
                    this,
                    "BPM must be between 40 and 240",
                    Toast.LENGTH_SHORT
                ).show()

                return
            }

            // -----------------------------------------------------
            // Duration validation
            // -----------------------------------------------------
            if (minutes <= 0) {

                Toast.makeText(
                    this,
                    "Duration must be greater than 0 minutes",
                    Toast.LENGTH_SHORT
                ).show()

                return
            }

            // -----------------------------------------------------
            // Store Tempo Ramp configuration
            // -----------------------------------------------------
            rampStartBpm = start
            bpm = start
            targetBpm = target
            rampMinutes = minutes

            stepSize =
                spinnerStepSize.selectedItem
                    .toString()
                    .toInt()

            // Update BPM SeekBar
            seekBarBpm.progress = bpm - 40
        }

        // ---------------------------------------------------------
        // Start playback
        // ---------------------------------------------------------
        isPlaying = true

        btnStartStop.text = "Stop"

        toneGenerator = ToneGenerator(
            AudioManager.STREAM_MUSIC,
            80
        )

        // Practice Log — record this Start press against the
        // loaded pattern (if this session was opened from
        // MyPatternsActivity). Every Start tap counts as one
        // exercise of that pattern.
        loadedPatternTitle?.let { title ->
            logPatternExercise(title)
        }

        // Start metronome clicks
        startClickScheduler()

        // Start Tempo Ramp if enabled
        if (switchTempoRamp.isChecked) {
            startTempoRamp()
        }
    }

    // =============================================================
    // METRONOME CLICK SCHEDULER
    // =============================================================

    private fun startClickScheduler() {

        // Cancel previous scheduler
        scheduledTask?.cancel(false)
        scheduler?.shutdownNow()

        scheduler =
            Executors.newSingleThreadScheduledExecutor()

        // BPM to milliseconds conversion
        //
        // 60,000 ms / BPM = milliseconds per beat
        //
        val clickInterval = 60000L / bpm

        scheduledTask =
            scheduler?.scheduleAtFixedRate(

                {
                    // Play metronome click
                    toneGenerator?.startTone(
                        ToneGenerator.TONE_PROP_BEEP,
                        50
                    )

                    runOnUiThread {

                        // Beat indicator animation
                        tvBeatIndicator.alpha = 1f

                        tvBeatIndicator
                            .animate()
                            .alpha(0.3f)
                            .setDuration(clickInterval / 2)

                        // Display current BPM
                        tvBpmValue.text = "$bpm BPM"
                    }

                },

                0,
                clickInterval,
                TimeUnit.MILLISECONDS
            )
    }

    // =============================================================
    // RESTART CLICK AFTER BPM CHANGE
    // =============================================================

    private fun restartClick() {

        if (isPlaying) {
            startClickScheduler()
        }
    }

    // =============================================================
    // TEMPO RAMP
    // =============================================================

    private fun startTempoRamp() {

        val difference =
            abs(targetBpm - bpm)

        // ---------------------------------------------------------
        // If Start BPM == Target BPM
        // ---------------------------------------------------------
        if (difference == 0) {

            tvRampProgress.text =
                "Target already reached: $targetBpm BPM"

            saveTempoRamp()

            return
        }

        // ---------------------------------------------------------
        // Calculate number of tempo changes
        //
        // Number of changes =
        // ceil(Difference / Step Size)
        // ---------------------------------------------------------
        val totalChanges =
            ceil(
                difference.toDouble() / stepSize
            ).toInt()

        // ---------------------------------------------------------
        // Calculate time between tempo changes
        //
        // Duration is stored in minutes.
        //
        // minutes × 60,000 = milliseconds
        // ---------------------------------------------------------
        intervalMs =
            (rampMinutes * 60000L) / totalChanges

        // Calculate next change time
        nextChangeTime =
            System.currentTimeMillis() + intervalMs

        // Start countdown
        startCountdown()

        // ---------------------------------------------------------
        // Tempo Ramp Runnable
        // ---------------------------------------------------------
        rampRunnable =
            object : Runnable {

                override fun run() {

                    // Stop if metronome has been stopped
                    if (!isPlaying) {
                        return
                    }

                    // -------------------------------------------------
                    // Check whether target has already been reached
                    // -------------------------------------------------
                    if (bpm == targetBpm) {

                        tvRampProgress.text =
                            "Target reached! $targetBpm BPM"

                        saveTempoRamp()

                        return
                    }

                    // -------------------------------------------------
                    // Increase BPM
                    // -------------------------------------------------
                    if (targetBpm > bpm) {

                        bpm =
                            minOf(
                                bpm + stepSize,
                                targetBpm
                            )

                    }
                    // -------------------------------------------------
                    // Decrease BPM
                    // -------------------------------------------------
                    else {

                        bpm =
                            maxOf(
                                bpm - stepSize,
                                targetBpm
                            )
                    }

                    // Update SeekBar to current BPM
                    seekBarBpm.progress = bpm - 40

                    // Restart metronome using new BPM
                    restartClick()

                    // Calculate next change time
                    nextChangeTime =
                        System.currentTimeMillis() + intervalMs

                    // -------------------------------------------------
                    // Continue ramp
                    // -------------------------------------------------
                    if (bpm != targetBpm) {

                        handler.postDelayed(
                            this,
                            intervalMs
                        )

                    }
                    // -------------------------------------------------
                    // Target reached
                    // -------------------------------------------------
                    else {

                        tvRampProgress.text =
                            "Target reached! $targetBpm BPM"

                        saveTempoRamp()
                    }
                }
            }

        // Schedule first tempo change
        handler.postDelayed(
            rampRunnable!!,
            intervalMs
        )
    }

    // =============================================================
    // COUNTDOWN
    // =============================================================

    private fun startCountdown() {

        countdownRunnable =
            object : Runnable {

                override fun run() {

                    if (!isPlaying) {
                        return
                    }

                    val remaining =
                        nextChangeTime -
                                System.currentTimeMillis()

                    if (remaining > 0) {

                        val seconds =
                            remaining / 1000

                        tvRampProgress.text =
                            "Current: $bpm BPM\n" +
                                    "Target: $targetBpm BPM\n" +
                                    "Next change in: ${seconds}s"

                        handler.postDelayed(
                            this,
                            1000
                        )
                    }
                }
            }

        handler.post(countdownRunnable!!)
    }

    // =============================================================
    // SAVE COMPLETED TEMPO RAMP
    // =============================================================

    private fun saveTempoRamp() {

        // Prevent duplicate saves
        if (rampSaved) {
            return
        }

        val uid =
            auth.currentUser?.uid

        // User must be authenticated
        if (uid == null) {

            Toast.makeText(
                this,
                "User is not logged in",
                Toast.LENGTH_SHORT
            ).show()

            return
        }

        rampSaved = true

        val ramp =
            hashMapOf(
                "userId" to uid,
                "startBpm" to rampStartBpm,
                "targetBpm" to targetBpm,
                "durationMinutes" to rampMinutes,
                "stepSize" to stepSize,
                "completed" to true,
                "createdAt" to Timestamp.now()
            )

        db.collection("tempo_ramps")
            .add(ramp)
            .addOnSuccessListener {

                Toast.makeText(
                    this,
                    "Tempo Ramp saved!",
                    Toast.LENGTH_SHORT
                ).show()

                // Practice Log — this ramp successfully met its target
                logTempoRampReached()
            }
            .addOnFailureListener {

                // Allow retry if Firestore fails
                rampSaved = false

                Toast.makeText(
                    this,
                    "Failed to save Tempo Ramp",
                    Toast.LENGTH_SHORT
                ).show()
            }
    }

    // =============================================================
    // PRACTICE LOG — SHARED HELPERS
    // =============================================================

    // Today's date as "yyyy-MM-dd", used as the log book's calendar key
    private fun currentDateString(): String {

        val formatter =
            SimpleDateFormat("yyyy-MM-dd", Locale.US)

        return formatter.format(Date())
    }

    // Records one exercise of a pattern (called every time Start is
    // pressed while that pattern is loaded)
    private fun logPatternExercise(patternTitle: String) {

        val uid =
            auth.currentUser?.uid ?: return

        val entry =
            hashMapOf(
                "userId" to uid,
                "type" to "pattern",
                "patternTitle" to patternTitle,
                "date" to currentDateString(),
                "createdAt" to Timestamp.now()
            )

        db.collection("practice_logs")
            .add(entry)
    }

    // Records one completed Tempo Ramp (target successfully reached)
    private fun logTempoRampReached() {

        val uid =
            auth.currentUser?.uid ?: return

        val entry =
            hashMapOf(
                "userId" to uid,
                "type" to "tempo_ramp",
                "patternTitle" to "",
                "date" to currentDateString(),
                "createdAt" to Timestamp.now()
            )

        db.collection("practice_logs")
            .add(entry)
    }

    // =============================================================
    // STOP METRONOME
    // =============================================================

    private fun stopMetronome() {

        isPlaying = false

        btnStartStop.text = "Start"

        // Cancel click scheduler
        scheduledTask?.cancel(false)
        scheduler?.shutdownNow()

        scheduledTask = null
        scheduler = null

        // Cancel Tempo Ramp and countdown
        rampRunnable?.let {
            handler.removeCallbacks(it)
        }

        countdownRunnable?.let {
            handler.removeCallbacks(it)
        }

        rampRunnable = null
        countdownRunnable = null

        // Release audio
        toneGenerator?.release()
        toneGenerator = null

        tvRampProgress.text = ""
    }

    // =============================================================
    // ACTIVITY DESTROY
    // =============================================================

    override fun onDestroy() {

        stopMetronome()

        super.onDestroy()
    }
}