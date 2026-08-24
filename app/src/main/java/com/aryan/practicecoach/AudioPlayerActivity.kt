package com.aryan.practicecoach

import android.media.MediaPlayer
import android.net.Uri
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.widget.ArrayAdapter
import android.widget.Button
import android.widget.SeekBar
import android.widget.Spinner
import android.widget.TextView
import android.widget.Toast
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.app.AppCompatActivity
import com.google.android.material.switchmaterial.SwitchMaterial
import java.util.Locale

class AudioPlayerActivity : AppCompatActivity() {

    private lateinit var btnUpload: Button
    private lateinit var btnPlayPause: Button
    private lateinit var btnRewind: Button
    private lateinit var btnForward: Button

    private lateinit var seekBar: SeekBar

    private lateinit var tvTrackName: TextView
    private lateinit var tvCurrentTime: TextView
    private lateinit var tvDuration: TextView

    private lateinit var spinnerSpeed: Spinner
    private lateinit var switchVoiceCallouts: SwitchMaterial

    private var mediaPlayer: MediaPlayer? = null

    private val handler = Handler(Looper.getMainLooper())

    private var audioUri: Uri? = null

    private val audioPicker =
        registerForActivityResult(ActivityResultContracts.GetContent()) { uri ->

            uri?.let {

                audioUri = it

                mediaPlayer?.release()

                mediaPlayer = MediaPlayer().apply {
                    setDataSource(this@AudioPlayerActivity, it)
                    prepare()
                }

                val fileName =
                    uri.lastPathSegment?.substringAfterLast("/")
                        ?: "Track Loaded"

                tvTrackName.text = fileName

                seekBar.max = mediaPlayer!!.duration

                tvDuration.text =
                    formatTime(mediaPlayer!!.duration)

                mediaPlayer?.setOnCompletionListener {

                    btnPlayPause.text = "Play"

                    seekBar.progress = 0

                    tvCurrentTime.text = "00:00"
                }
            }
        }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        setContentView(R.layout.activity_audio_player)
        setupBottomNav(NavTab.AUDIO)

        btnUpload = findViewById(R.id.btnUploadTrack)
        btnPlayPause = findViewById(R.id.btnPlayPause)
        btnRewind = findViewById(R.id.btnRewind)
        btnForward = findViewById(R.id.btnForward)

        seekBar = findViewById(R.id.seekAudio)

        tvTrackName = findViewById(R.id.tvTrackName)
        tvCurrentTime = findViewById(R.id.tvCurrentTime)
        tvDuration = findViewById(R.id.tvDuration)

        spinnerSpeed = findViewById(R.id.spinnerSpeed)

        switchVoiceCallouts =
            findViewById(R.id.switchVoiceCallouts)

        val speeds = listOf(
            "0.5",
            "0.75",
            "1.0",
            "1.25",
            "1.5"
        )

        spinnerSpeed.adapter =
            ArrayAdapter(
                this,
                android.R.layout.simple_spinner_dropdown_item,
                speeds
            )

        btnUpload.setOnClickListener {
            audioPicker.launch("audio/*")
        }

        btnPlayPause.setOnClickListener {

            val player = mediaPlayer ?: return@setOnClickListener

            if (player.isPlaying) {

                player.pause()

                btnPlayPause.text = "Play"

            } else {

                player.start()

                btnPlayPause.text = "Pause"

                updateSeekbar()
            }
        }

        btnRewind.setOnClickListener {

            mediaPlayer?.let {

                val newPosition =
                    maxOf(
                        0,
                        it.currentPosition - 10000
                    )

                it.seekTo(newPosition)
            }
        }

        btnForward.setOnClickListener {

            mediaPlayer?.let {

                val newPosition =
                    minOf(
                        it.duration,
                        it.currentPosition + 10000
                    )

                it.seekTo(newPosition)
            }
        }

        spinnerSpeed.onItemSelectedListener =
            object : android.widget.AdapterView.OnItemSelectedListener {

                override fun onItemSelected(
                    parent: android.widget.AdapterView<*>?,
                    view: android.view.View?,
                    position: Int,
                    id: Long
                ) {

                    mediaPlayer?.let {

                        try {

                            it.playbackParams =
                                it.playbackParams.setSpeed(
                                    speeds[position].toFloat()
                                )

                        } catch (_: Exception) {
                        }
                    }
                }

                override fun onNothingSelected(
                    parent: android.widget.AdapterView<*>?
                ) {
                }
            }

        switchVoiceCallouts.setOnCheckedChangeListener { _, checked ->

            Toast.makeText(
                this,
                if (checked)
                    "Voice Callouts Enabled"
                else
                    "Voice Callouts Disabled",
                Toast.LENGTH_SHORT
            ).show()
        }

        seekBar.setOnSeekBarChangeListener(
            object : SeekBar.OnSeekBarChangeListener {

                override fun onProgressChanged(
                    seekBar: SeekBar?,
                    progress: Int,
                    fromUser: Boolean
                ) {

                    if (fromUser) {
                        mediaPlayer?.seekTo(progress)
                    }
                }

                override fun onStartTrackingTouch(
                    seekBar: SeekBar?
                ) {
                }

                override fun onStopTrackingTouch(
                    seekBar: SeekBar?
                ) {
                }
            }
        )
    }

    private fun updateSeekbar() {

        mediaPlayer?.let {

            seekBar.progress = it.currentPosition

            tvCurrentTime.text =
                formatTime(it.currentPosition)

            if (it.isPlaying) {

                handler.postDelayed(
                    { updateSeekbar() },
                    500
                )
            }
        }
    }

    private fun formatTime(milliseconds: Int): String {

        val totalSeconds = milliseconds / 1000

        val minutes = totalSeconds / 60

        val seconds = totalSeconds % 60

        return String.format(
            Locale.getDefault(),
            "%02d:%02d",
            minutes,
            seconds
        )
    }

    override fun onDestroy() {

        handler.removeCallbacksAndMessages(null)

        mediaPlayer?.stop()
        mediaPlayer?.release()
        mediaPlayer = null

        super.onDestroy()
    }
}