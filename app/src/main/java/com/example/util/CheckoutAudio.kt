package com.example.util

import android.content.Context
import android.media.AudioManager
import android.media.ToneGenerator
import android.os.Build
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager
import android.speech.tts.TextToSpeech
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import java.util.Locale

class CheckoutAudio(context: Context) {

    private val appContext = context.applicationContext
    private var toneGenerator: ToneGenerator? = try {
        ToneGenerator(AudioManager.STREAM_MUSIC, 75)
    } catch (_: RuntimeException) {
        null
    }

    private var tts: TextToSpeech? = null
    private var isTtsReady = false
    private val audioScope = CoroutineScope(Dispatchers.Default)

    init {
        tts = TextToSpeech(appContext) { status ->
            if (status == TextToSpeech.SUCCESS) {
                val result = tts?.setLanguage(Locale.getDefault())
                isTtsReady = result != TextToSpeech.LANG_MISSING_DATA &&
                    result != TextToSpeech.LANG_NOT_SUPPORTED
                tts?.setSpeechRate(0.95f)
            }
        }
    }

    fun playScanBeep(soundEnabled: Boolean, hapticsEnabled: Boolean) {
        if (soundEnabled) {
            toneGenerator?.startTone(ToneGenerator.TONE_PROP_BEEP, 110)
        }
        if (hapticsEnabled) {
            vibrate(40L)
        }
    }

    fun playRemoveBeep(soundEnabled: Boolean, hapticsEnabled: Boolean) {
        if (soundEnabled) {
            audioScope.launch {
                toneGenerator?.startTone(ToneGenerator.TONE_PROP_ACK, 85)
                delay(100)
                toneGenerator?.startTone(ToneGenerator.TONE_PROP_NACK, 95)
            }
        }
        if (hapticsEnabled) {
            vibrate(55L)
        }
    }

    fun playDeclinedTone(soundEnabled: Boolean, hapticsEnabled: Boolean) {
        if (soundEnabled) {
            audioScope.launch {
                toneGenerator?.startTone(ToneGenerator.TONE_SUP_ERROR, 180)
                delay(200)
                toneGenerator?.startTone(ToneGenerator.TONE_PROP_NACK, 200)
            }
        }
        if (hapticsEnabled) {
            vibrateDouble()
        }
    }

    fun playSuccessChime(soundEnabled: Boolean, hapticsEnabled: Boolean) {
        if (soundEnabled) {
            audioScope.launch {
                toneGenerator?.startTone(ToneGenerator.TONE_PROP_BEEP, 90)
                delay(100)
                toneGenerator?.startTone(ToneGenerator.TONE_PROP_BEEP2, 160)
                delay(175)
                toneGenerator?.startTone(ToneGenerator.TONE_PROP_ACK, 220)
            }
        }
        if (hapticsEnabled) {
            vibrateSuccess()
        }
    }

    fun playWriteSuccess(soundEnabled: Boolean, hapticsEnabled: Boolean) {
        if (soundEnabled) {
            toneGenerator?.startTone(ToneGenerator.TONE_PROP_BEEP2, 140)
        }
        if (hapticsEnabled) {
            vibrate(60L)
        }
    }

    fun playGentleNudge(soundEnabled: Boolean, hapticsEnabled: Boolean) {
        if (soundEnabled) {
            toneGenerator?.startTone(ToneGenerator.TONE_PROP_NACK, 120)
        }
        if (hapticsEnabled) {
            vibrate(70L)
        }
    }

    fun speak(text: String, speechEnabled: Boolean) {
        if (!speechEnabled || !isTtsReady || text.isBlank()) return
        tts?.speak(text, TextToSpeech.QUEUE_FLUSH, null, "toptapshop_${System.nanoTime()}")
    }

    @Suppress("DEPRECATION")
    private fun vibrator(): Vibrator? {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            val manager = appContext.getSystemService(Context.VIBRATOR_MANAGER_SERVICE) as? VibratorManager
            manager?.defaultVibrator
        } else {
            appContext.getSystemService(Context.VIBRATOR_SERVICE) as? Vibrator
        }
    }

    private fun vibrate(durationMs: Long) {
        val vib = vibrator() ?: return
        if (!vib.hasVibrator()) return
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            vib.vibrate(VibrationEffect.createOneShot(durationMs, VibrationEffect.DEFAULT_AMPLITUDE))
        } else {
            @Suppress("DEPRECATION")
            vib.vibrate(durationMs)
        }
    }

    private fun vibrateDouble() {
        val vib = vibrator() ?: return
        if (!vib.hasVibrator()) return
        val pattern = longArrayOf(0, 75, 60, 110)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            vib.vibrate(VibrationEffect.createWaveform(pattern, -1))
        } else {
            @Suppress("DEPRECATION")
            vib.vibrate(pattern, -1)
        }
    }

    private fun vibrateSuccess() {
        val vib = vibrator() ?: return
        if (!vib.hasVibrator()) return
        val pattern = longArrayOf(0, 45, 50, 80)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            vib.vibrate(VibrationEffect.createWaveform(pattern, -1))
        } else {
            @Suppress("DEPRECATION")
            vib.vibrate(pattern, -1)
        }
    }

    fun release() {
        try {
            toneGenerator?.release()
            toneGenerator = null
        } catch (_: Exception) {
        }
        try {
            tts?.stop()
            tts?.shutdown()
            tts = null
        } catch (_: Exception) {
        }
    }
}
