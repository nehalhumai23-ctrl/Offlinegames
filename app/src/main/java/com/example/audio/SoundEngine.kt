package com.example.audio

import android.content.Context
import android.media.AudioAttributes
import android.media.AudioFormat
import android.media.AudioManager
import android.media.AudioTrack
import android.media.ToneGenerator
import android.os.Build
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlin.math.PI
import kotlin.math.sin

class SoundEngine(context: Context) {
    private val appContext = context.applicationContext
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Default)
    private var toneGenerator: ToneGenerator? = null
    private var musicJob: Job? = null

    @Volatile var soundEnabled: Boolean = true
    @Volatile var musicEnabled: Boolean = true
    @Volatile var hapticsEnabled: Boolean = true

    init {
        runCatching {
            toneGenerator = ToneGenerator(AudioManager.STREAM_MUSIC, 42)
        }
    }

    fun playTap() = playTone(ToneGenerator.TONE_PROP_BEEP, 35)
    fun playScore() = playTone(ToneGenerator.TONE_PROP_ACK, 70)
    fun playCombo() = playTone(ToneGenerator.TONE_SUP_PIP, 110)
    fun playJump() = playTone(ToneGenerator.TONE_DTMF_9, 45)
    fun playWin() = playTone(ToneGenerator.TONE_CDMA_ALERT_CALL_GUARD, 220)
    fun playFail() = playTone(ToneGenerator.TONE_SUP_ERROR, 180)
    fun playCard() = playTone(ToneGenerator.TONE_DTMF_3, 30)

    private fun playTone(tone: Int, durationMs: Int) {
        if (!soundEnabled) return
        scope.launch {
            runCatching {
                toneGenerator?.startTone(tone, durationMs)
            }
        }
    }

    fun vibrateLight() {
        if (!hapticsEnabled) return
        triggerVibration(18L, 80)
    }

    fun vibrateMedium() {
        if (!hapticsEnabled) return
        triggerVibration(36L, 140)
    }

    fun vibrateHeavy() {
        if (!hapticsEnabled) return
        triggerVibration(65L, 210)
    }

    @Suppress("DEPRECATION")
    private fun triggerVibration(durationMs: Long, amplitude: Int) {
        runCatching {
            val vibrator: Vibrator? = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                appContext.getSystemService(VibratorManager::class.java)?.defaultVibrator
            } else {
                appContext.getSystemService(Context.VIBRATOR_SERVICE) as? Vibrator
            }
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                vibrator?.vibrate(VibrationEffect.createOneShot(durationMs, amplitude))
            } else {
                vibrator?.vibrate(durationMs)
            }
        }
    }

    fun setAmbientLoopActive(active: Boolean) {
        if (active && musicEnabled) {
            if (musicJob?.isActive == true) return
            musicJob = scope.launch {
                val notes = doubleArrayOf(220.0, 261.63, 329.63, 293.66, 220.0, 246.94, 329.63, 392.0)
                var idx = 0
                while (isActive && musicEnabled) {
                    playSoftNote(notes[idx % notes.size], 280)
                    idx++
                    delay(460L)
                }
            }
        } else {
            musicJob?.cancel()
            musicJob = null
        }
    }

    private fun playSoftNote(freqHz: Double, durationMs: Int) {
        runCatching {
            val sampleRate = 22050
            val count = (sampleRate * durationMs) / 1000
            val samples = ShortArray(count)
            for (i in 0 until count) {
                val env = (1.0 - i.toDouble() / count).coerceIn(0.0, 1.0)
                val attack = (i.toDouble() / (sampleRate * 0.02)).coerceIn(0.0, 1.0)
                val wave = sin(2.0 * PI * i * freqHz / sampleRate)
                samples[i] = (wave * env * attack * 1800).toInt().toShort()
            }
            val track = AudioTrack.Builder()
                .setAudioAttributes(
                    AudioAttributes.Builder()
                        .setUsage(AudioAttributes.USAGE_GAME)
                        .setContentType(AudioAttributes.CONTENT_TYPE_MUSIC)
                        .build()
                )
                .setAudioFormat(
                    AudioFormat.Builder()
                        .setSampleRate(sampleRate)
                        .setEncoding(AudioFormat.ENCODING_PCM_16BIT)
                        .setChannelMask(AudioFormat.CHANNEL_OUT_MONO)
                        .build()
                )
                .setBufferSizeInBytes(samples.size * 2)
                .setTransferMode(AudioTrack.MODE_STATIC)
                .build()
            track.write(samples, 0, samples.size)
            track.play()
            Thread.sleep(durationMs.toLong() + 20L)
            track.release()
        }
    }

    fun release() {
        musicJob?.cancel()
        runCatching { toneGenerator?.release() }
    }
}
