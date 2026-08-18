package com.aryan.practicecoach

import android.media.AudioManager
import android.media.ToneGenerator
import android.os.Bundle
import android.widget.Button
import android.widget.SeekBar
import android.widget.TextView
import androidx.appcompat.app.AppCompatActivity
import java.util.concurrent.Executors
import java.util.concurrent.ScheduledExecutorService
import java.util.concurrent.ScheduledFuture
import java.util.concurrent.TimeUnit

class MetronomeActivity : AppCompatActivity() {

    private lateinit var tvPatternTitle: TextView
    private lateinit var tvCurrentStep: TextView
    private lateinit var tvBpmValue: TextView
    private lateinit var tvBeatIndicator: TextView
    private lateinit var seekBarBpm: SeekBar
    private lateinit var btnStartStop: Button

    private var bpm = 120
    private var isPlaying = false

    private var scheduler: ScheduledExecutorService? = null
    private var scheduledTask: ScheduledFuture<*>? = null
    private var toneGenerator: ToneGenerator? = null

    private var patternSteps = listOf<String>()
    private var currentStepIndex = 0

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_metronome)

        tvPatternTitle = findViewById(R.id.tvPatternTitle)
        tvCurrentStep = findViewById(R.id.tvCurrentStep)
        tvBpmValue = findViewById(R.id.tvBpmValue)
        tvBeatIndicator = findViewById(R.id.tvBeatIndicator)
        seekBarBpm = findViewById(R.id.seekBarBpm)
        btnStartStop = findViewById(R.id.btnStartStop)

        val patternTitle = intent.getStringExtra("patternTitle")
        val passedTempo = intent.getIntExtra("tempo", 120)
        val stepsString = intent.getStringExtra("steps")

        bpm = passedTempo

        seekBarBpm.max = 200
        seekBarBpm.progress = bpm - 40
        tvBpmValue.text = "$bpm BPM"

        tvPatternTitle.text = patternTitle ?: "Free Practice"

        if (!stepsString.isNullOrBlank()) {
            patternSteps = stepsString.split(",").map { it.trim() }
            tvCurrentStep.text = patternSteps.first()
        }

        seekBarBpm.setOnSeekBarChangeListener(object : SeekBar.OnSeekBarChangeListener {

            override fun onProgressChanged(
                seekBar: SeekBar?,
                progress: Int,
                fromUser: Boolean
            ) {
                bpm = progress + 40
                tvBpmValue.text = "$bpm BPM"

                if (isPlaying) restartClick()
            }

            override fun onStartTrackingTouch(seekBar: SeekBar?) {}

            override fun onStopTrackingTouch(seekBar: SeekBar?) {}
        })

        btnStartStop.setOnClickListener {
            if (isPlaying) stopClick() else startClick()
        }
    }

    private fun startClick() {

        isPlaying = true
        btnStartStop.text = "Stop"

        toneGenerator = ToneGenerator(AudioManager.STREAM_MUSIC, 80)

        scheduler = Executors.newSingleThreadScheduledExecutor()

        val intervalMs = 60000L / bpm

        scheduledTask = scheduler?.scheduleAtFixedRate({

            toneGenerator?.startTone(
                ToneGenerator.TONE_PROP_BEEP,
                50
            )

            runOnUiThread {

                tvBeatIndicator.alpha = 1f
                tvBeatIndicator.animate()
                    .alpha(0.3f)
                    .setDuration(intervalMs / 2)

                if (patternSteps.isNotEmpty()) {

                    tvCurrentStep.text = patternSteps[currentStepIndex]

                    currentStepIndex =
                        (currentStepIndex + 1) % patternSteps.size
                }
            }

        }, 0, intervalMs, TimeUnit.MILLISECONDS)
    }

    private fun stopClick() {

        isPlaying = false
        btnStartStop.text = "Start"

        scheduledTask?.cancel(false)
        scheduler?.shutdownNow()

        toneGenerator?.release()
        toneGenerator = null

        currentStepIndex = 0

        if (patternSteps.isNotEmpty()) {
            tvCurrentStep.text = patternSteps.first()
        }
    }

    private fun restartClick() {

        scheduledTask?.cancel(false)
        scheduler?.shutdownNow()

        scheduler = Executors.newSingleThreadScheduledExecutor()

        val intervalMs = 60000L / bpm

        scheduledTask = scheduler?.scheduleAtFixedRate({

            toneGenerator?.startTone(
                ToneGenerator.TONE_PROP_BEEP,
                50
            )

            runOnUiThread {

                tvBeatIndicator.alpha = 1f
                tvBeatIndicator.animate()
                    .alpha(0.3f)
                    .setDuration(intervalMs / 2)

                if (patternSteps.isNotEmpty()) {

                    tvCurrentStep.text = patternSteps[currentStepIndex]

                    currentStepIndex =
                        (currentStepIndex + 1) % patternSteps.size
                }
            }

        }, 0, intervalMs, TimeUnit.MILLISECONDS)
    }

    override fun onDestroy() {
        super.onDestroy()
        stopClick()
    }
}