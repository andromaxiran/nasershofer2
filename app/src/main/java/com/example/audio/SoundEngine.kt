package com.example.audio

import android.content.Context
import android.media.AudioAttributes
import android.media.AudioFormat
import android.media.AudioTrack
import android.os.Build
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager
import android.speech.tts.TextToSpeech
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import java.util.Locale
import kotlin.math.PI
import kotlin.math.sin

/**
 * Procedural real-time truck sound synthesizer (diesel engine, turbo whine, dual-tone Iranian air horn,
 * gear air-shift hiss, tire screech, loading clang, reward fanfare, UI chimes) plus optional Persian TTS.
 */
class SoundEngine(private val context: Context) {

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Default)
    private val sampleRate = 22050
    private var audioTrack: AudioTrack? = null
    private var tts: TextToSpeech? = null
    private var ttsReady = false
    private var faSupported = false

    @Volatile var enabled = true
    @Volatile var engineActive = false
    @Volatile var rpmRatio = 0.2f
    @Volatile var throttle = 0f
    @Volatile var screechLevel = 0f

    // One-shot effect timers (in samples)
    @Volatile private var hornSamples = 0
    @Volatile private var hissSamples = 0
    @Volatile private var clangSamples = 0
    @Volatile private var chimeSamples = 0
    @Volatile private var chimeFreq = 660f
    @Volatile private var fanfareSamples = 0
    @Volatile private var impactSamples = 0

    init {
        startSynthLoop()
        initTts()
    }

    private fun initTts() {
        try {
            tts = TextToSpeech(context.applicationContext) { status ->
                if (status == TextToSpeech.SUCCESS) {
                    val res = tts?.setLanguage(Locale.forLanguageTag("fa-IR"))
                    faSupported = res != TextToSpeech.LANG_MISSING_DATA &&
                        res != TextToSpeech.LANG_NOT_SUPPORTED
                    tts?.setPitch(0.92f)
                    tts?.setSpeechRate(1.04f)
                    ttsReady = true
                }
            }
        } catch (_: Throwable) {
            ttsReady = false
        }
    }

    private fun startSynthLoop() {
        scope.launch {
            val bufSamples = 512
            val minBuf = AudioTrack.getMinBufferSize(
                sampleRate,
                AudioFormat.CHANNEL_OUT_MONO,
                AudioFormat.ENCODING_PCM_16BIT
            ).coerceAtLeast(bufSamples * 4)

            val track = try {
                AudioTrack.Builder()
                    .setAudioAttributes(
                        AudioAttributes.Builder()
                            .setUsage(AudioAttributes.USAGE_GAME)
                            .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                            .build()
                    )
                    .setAudioFormat(
                        AudioFormatBuilderCompat.build(sampleRate)
                    )
                    .setBufferSizeInBytes(minBuf)
                    .setTransferMode(AudioTrack.MODE_STREAM)
                    .build()
            } catch (_: Throwable) {
                return@launch
            }

            audioTrack = track
            try {
                track.play()
            } catch (_: Throwable) {
                return@launch
            }

            val pcm = ShortArray(bufSamples)
            var phaseEngine = 0.0
            var phaseSub = 0.0
            var phaseTurbo = 0.0
            var phaseHornA = 0.0
            var phaseHornB = 0.0
            var noiseSeed = 1337
            var lpfNoise = 0.0
            var totalFanfare = 0

            while (isActive) {
                if (!enabled) {
                    pcm.fill(0)
                    track.write(pcm, 0, pcm.size)
                    Thread.sleep(16)
                    continue
                }

                val rpm = rpmRatio.coerceIn(0.15f, 1.0f)
                val thr = throttle.coerceIn(0f, 1f)
                val baseFreq = 36.0 + rpm * 68.0
                val turboFreq = 620.0 + rpm * 950.0
                val engVol = if (engineActive) (0.14 + thr * 0.14 + rpm * 0.06) else 0.0
                val scr = screechLevel.coerceIn(0f, 1f)

                for (i in 0 until bufSamples) {
                    // Pseudo-random noise for diesel exhaust / air hiss / tires
                    noiseSeed = noiseSeed * 1103515245 + 12345
                    val noise = (((noiseSeed shr 16) and 0x7FFF) / 16384.0) - 1.0
                    lpfNoise = lpfNoise * 0.88 + noise * 0.12

                    var s = 0.0

                    if (engVol > 0.001) {
                        phaseEngine += (2.0 * PI * baseFreq) / sampleRate
                        phaseSub += (2.0 * PI * baseFreq * 0.5) / sampleRate
                        phaseTurbo += (2.0 * PI * turboFreq) / sampleRate
                        if (phaseEngine > 2.0 * PI) phaseEngine -= 2.0 * PI
                        if (phaseSub > 2.0 * PI) phaseSub -= 2.0 * PI
                        if (phaseTurbo > 2.0 * PI) phaseTurbo -= 2.0 * PI

                        val piston = sin(phaseEngine) * 0.65 +
                            sin(phaseEngine * 2.0) * 0.25 +
                            sin(phaseEngine * 3.0) * 0.12 +
                            sin(phaseSub) * 0.45
                        val turbo = sin(phaseTurbo) * (0.04 * rpm * thr)
                        val rumble = lpfNoise * (0.28 + thr * 0.22)
                        s += (piston + rumble) * engVol + turbo
                    }

                    // Tire screech
                    if (scr > 0.05f && engineActive) {
                        val mod = sin(i * 0.45 + phaseTurbo * 0.5)
                        s += (noise * 0.45 + mod * 0.25) * scr * 0.16
                    }

                    // Classic dual-tone Iranian truck air horn
                    if (hornSamples > 0) {
                        phaseHornA += (2.0 * PI * 311.13) / sampleRate
                        phaseHornB += (2.0 * PI * 392.00) / sampleRate
                        val h = sin(phaseHornA) * 0.55 + sin(phaseHornA * 2.0) * 0.2 +
                            sin(phaseHornB) * 0.55 + sin(phaseHornB * 2.0) * 0.15
                        val env = (hornSamples.toDouble() / 1200.0).coerceAtMost(1.0)
                        s += h * 0.34 * env
                        hornSamples--
                    }

                    // Air brake / gear shift hiss
                    if (hissSamples > 0) {
                        val env = (hissSamples.toDouble() / 4500.0).coerceAtMost(1.0)
                        s += noise * 0.20 * env
                        hissSamples--
                    }

                    // Metallic cargo clang
                    if (clangSamples > 0) {
                        val t = clangSamples.toDouble() / sampleRate
                        s += (sin(t * 980.0 * PI) + sin(t * 1470.0 * PI) * 0.5) * 0.24 *
                            (clangSamples.toDouble() / 6600.0)
                        clangSamples--
                    }

                    // Impact thud
                    if (impactSamples > 0) {
                        val env = (impactSamples.toDouble() / 5500.0).coerceAtMost(1.0)
                        s += (lpfNoise * 0.75 + sin(phaseSub * 1.4) * 0.5) * 0.52 * env
                        impactSamples--
                    }

                    // UI click / confirmation chime
                    if (chimeSamples > 0) {
                        val t = chimeSamples.toDouble() / sampleRate
                        val env = (chimeSamples.toDouble() / 2200.0).coerceAtMost(1.0)
                        s += sin(2.0 * PI * chimeFreq * t) * 0.22 * env
                        chimeSamples--
                    }

                    // Delivery victory fanfare
                    if (fanfareSamples > 0) {
                        val elapsed = totalFanfare - fanfareSamples
                        val noteFreq = when {
                            elapsed < 3800 -> 523.25
                            elapsed < 7600 -> 659.25
                            elapsed < 11400 -> 783.99
                            else -> 1046.50
                        }
                        val env = (fanfareSamples.toDouble() / 4000.0).coerceAtMost(1.0)
                        s += sin(2.0 * PI * noteFreq * elapsed / sampleRate) * 0.26 * env
                        fanfareSamples--
                        if (fanfareSamples == 0) totalFanfare = 0
                    } else if (totalFanfare != 0) {
                        totalFanfare = 0
                    }

                    val clamped = (s.coerceIn(-0.95, 0.95) * 32767.0).toInt()
                    pcm[i] = clamped.toShort()
                }
                if (fanfareSamples > 0 && totalFanfare == 0) {
                    totalFanfare = fanfareSamples
                }
                track.write(pcm, 0, pcm.size)
            }
        }
    }

    fun playHorn() {
        hornSamples = (sampleRate * 0.65).toInt()
        vibrate(45)
    }

    fun playGearShift() {
        hissSamples = (sampleRate * 0.22).toInt()
    }

    fun playCargoClang() {
        clangSamples = (sampleRate * 0.30).toInt()
        vibrate(35)
    }

    fun playImpact() {
        impactSamples = (sampleRate * 0.25).toInt()
        vibrate(95)
    }

    fun playUiClick(high: Boolean = false) {
        chimeFreq = if (high) 880f else 620f
        chimeSamples = (sampleRate * 0.08).toInt()
    }

    fun playFanfare() {
        fanfareSamples = (sampleRate * 0.95).toInt()
        vibrate(120)
    }

    fun speakNaser(textFa: String) {
        if (!enabled) return
        if (ttsReady && faSupported) {
            try {
                tts?.speak(textFa, TextToSpeech.QUEUE_FLUSH, null, "naser_line")
            } catch (_: Throwable) {
                playUiClick(high = true)
            }
        } else {
            // Friendly short chime so comedic bubbles feel alive even when fa-IR TTS isn't installed
            playUiClick(high = true)
        }
    }

    private fun vibrate(ms: Long) {
        try {
            val vibrator = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                val vm = context.getSystemService(VibratorManager::class.java)
                vm?.defaultVibrator
            } else {
                @Suppress("DEPRECATION")
                context.getSystemService(Context.VIBRATOR_SERVICE) as? Vibrator
            }
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                vibrator?.vibrate(VibrationEffect.createOneShot(ms, VibrationEffect.DEFAULT_AMPLITUDE))
            } else {
                @Suppress("DEPRECATION")
                vibrator?.vibrate(ms)
            }
        } catch (_: Throwable) {
            // ignore on devices without vibrator
        }
    }

    fun release() {
        scope.cancel()
        try {
            audioTrack?.stop()
            audioTrack?.release()
        } catch (_: Throwable) {
        }
        try {
            tts?.stop()
            tts?.shutdown()
        } catch (_: Throwable) {
        }
    }
}

private object AudioFormatBuilderCompat {
    fun build(sampleRate: Int): AudioFormat = AudioFormat.Builder()
        .setSampleRate(sampleRate)
        .setEncoding(AudioFormat.ENCODING_PCM_16BIT)
        .setChannelMask(AudioFormat.CHANNEL_OUT_MONO)
        .build()
}
