package com.example.audio

import android.content.Context
import android.media.AudioAttributes
import android.media.AudioFormat
import android.media.AudioTrack
import android.media.MediaPlayer
import android.os.Build
import android.os.Handler
import android.os.Looper
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager
import android.speech.tts.TextToSpeech
import androidx.annotation.RawRes
import com.example.R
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
 * Shuffle-bag randomizer that guarantees every clip in the pool is played before repeating,
 * and never plays the same clip twice in a row across cycle boundaries.
 */
private data class BgmTrack(
    @RawRes val resId: Int,
    val titleFa: String
)

private class NonRepeatingPool<T>(private val items: List<T>) {
    private val queue = ArrayDeque<T>()
    private var lastPlayed: T? = null

    @Synchronized
    fun next(): T {
        if (queue.isEmpty()) {
            val shuffled = items.shuffled().toMutableList()
            if (shuffled.size > 1 && shuffled.first() == lastPlayed) {
                val swapIdx = (1 until shuffled.size).random()
                val tmp = shuffled[0]
                shuffled[0] = shuffled[swapIdx]
                shuffled[swapIdx] = tmp
            }
            queue.addAll(shuffled)
        }
        val picked = queue.removeFirst()
        lastPlayed = picked
        return picked
    }
}

private typealias NonRepeatingClipPool = NonRepeatingPool<Int>

/**
 * Procedural real-time truck sound synthesizer (diesel engine, turbo whine, dual-tone Iranian air horn,
 * gear air-shift hiss, tire screech, loading clang, reward fanfare, UI chimes) plus real Persian
 * MP3 voice playback for Akbar Mechanic, Naser's replies, pothole reactions, and trip start lines.
 */
class SoundEngine(private val context: Context) {

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Default)
    private val mainHandler = Handler(Looper.getMainLooper())
    private val sampleRate = 22050
    private var audioTrack: AudioTrack? = null
    private var tts: TextToSpeech? = null
    private var ttsReady = false
    private var faSupported = false

    private var voicePlayer: MediaPlayer? = null
    private val voiceLock = Any()
    private var voiceToken = 0L
    private var pendingQueuedVoice: QueuedVoice? = null

    private data class QueuedVoice(
        @RawRes val resId: Int,
        val onStarted: (() -> Unit)?,
        val onCompleted: (() -> Unit)?
    )

    private var bgmPlayer: MediaPlayer? = null
    private val bgmLock = Any()
    private var bgmToken = 0L

    private val bgmPool = NonRepeatingPool(
        listOf(
            BgmTrack(R.raw.bgm_1, "ترک ۱: جاده طلایی"),
            BgmTrack(R.raw.bgm_2, "ترک ۲: ریتم کویر"),
            BgmTrack(R.raw.bgm_3, "ترک ۳: سرعت ایرانی"),
            BgmTrack(R.raw.bgm_4, "ترک ۴: گردنه سالار")
        )
    )

    private val akbarMechanicPool = NonRepeatingClipPool(
        listOf(R.raw.mekanik_1, R.raw.mekanik_2, R.raw.mekanik_3)
    )
    private val naserReplyPool = NonRepeatingClipPool(
        listOf(R.raw.naser_mek_1, R.raw.naser_mek_2)
    )
    private val naserPotholePool = NonRepeatingClipPool(
        listOf(
            R.raw.naser_chale_1,
            R.raw.naser_chale_2,
            R.raw.naser_chale_3,
            R.raw.naser_chale_4,
            R.raw.naser_chale_5,
            R.raw.event_pothole
        )
    )
    // Exclude byte-identical duplicate naser_start_3 so start clips never repeat back-to-back
    private val naserStartPool = NonRepeatingClipPool(
        listOf(R.raw.naser_start_1, R.raw.naser_start_2, R.raw.naser_start_4, R.raw.event_start_drive)
    )
    private val rahmanPool = NonRepeatingClipPool(
        listOf(
            R.raw.rahman_1,
            R.raw.rahman_2,
            R.raw.rahman_3,
            R.raw.rahman_4,
            R.raw.rahman_5
        )
    )

    @Volatile var enabled = true
    @Volatile var musicEnabled = true
    @Volatile var sfxVolume = 0.85f
    @Volatile var voiceVolume = 1.0f
    @Volatile var musicVolume = 0.55f
    @Volatile var vibrationEnabled = true
    @Volatile var currentTrackTitleFa = "ترک ۱: جاده طلایی"
    @Volatile var appForeground = true
    @Volatile var engineActive = false
    @Volatile var rpmRatio = 0.2f
    @Volatile var throttle = 0f
    @Volatile var screechLevel = 0f
    @Volatile var isVoicePlaying = false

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
        mainHandler.postDelayed({ initTts() }, 600L)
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
                val voiceDuck = if (isVoicePlaying) 0.42 else 1.0
                val engVol = if (engineActive) (0.14 + thr * 0.14 + rpm * 0.06) * voiceDuck else 0.0
                val scr = screechLevel.coerceIn(0f, 1f)

                for (i in 0 until bufSamples) {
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

                    if (scr > 0.05f && engineActive) {
                        val mod = sin(i * 0.45 + phaseTurbo * 0.5)
                        s += (noise * 0.45 + mod * 0.25) * scr * 0.16
                    }

                    if (hornSamples > 0) {
                        phaseHornA += (2.0 * PI * 311.13) / sampleRate
                        phaseHornB += (2.0 * PI * 392.00) / sampleRate
                        val h = sin(phaseHornA) * 0.55 + sin(phaseHornA * 2.0) * 0.2 +
                            sin(phaseHornB) * 0.55 + sin(phaseHornB * 2.0) * 0.15
                        val env = (hornSamples.toDouble() / 1200.0).coerceAtMost(1.0)
                        s += h * 0.34 * env
                        hornSamples--
                    }

                    if (hissSamples > 0) {
                        val env = (hissSamples.toDouble() / 4500.0).coerceAtMost(1.0)
                        s += noise * 0.20 * env
                        hissSamples--
                    }

                    if (clangSamples > 0) {
                        val t = clangSamples.toDouble() / sampleRate
                        s += (sin(t * 980.0 * PI) + sin(t * 1470.0 * PI) * 0.5) * 0.24 *
                            (clangSamples.toDouble() / 6600.0)
                        clangSamples--
                    }

                    if (impactSamples > 0) {
                        val env = (impactSamples.toDouble() / 5500.0).coerceAtMost(1.0)
                        s += (lpfNoise * 0.75 + sin(phaseSub * 1.4) * 0.5) * 0.52 * env
                        impactSamples--
                    }

                    if (chimeSamples > 0) {
                        val t = chimeSamples.toDouble() / sampleRate
                        val env = (chimeSamples.toDouble() / 2200.0).coerceAtMost(1.0)
                        s += sin(2.0 * PI * chimeFreq * t) * 0.22 * env
                        chimeSamples--
                    }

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

                    val sScaled = s * sfxVolume.coerceIn(0f, 1f).toDouble()
                    val clamped = (sScaled.coerceIn(-0.95, 0.95) * 32767.0).toInt()
                    pcm[i] = clamped.toShort()
                }
                if (fanfareSamples > 0 && totalFanfare == 0) {
                    totalFanfare = fanfareSamples
                }
                track.write(pcm, 0, pcm.size)
            }
        }
    }

    fun playAkbarMechanic(onCompleted: (() -> Unit)? = null) {
        playVoiceClip(akbarMechanicPool.next(), onCompleted = onCompleted)
    }

    fun playNaserReplyToAkbar(onCompleted: (() -> Unit)? = null) {
        playVoiceClip(naserReplyPool.next(), onCompleted = onCompleted)
    }

    fun playNaserPothole(onCompleted: (() -> Unit)? = null) {
        playVoiceClip(naserPotholePool.next(), onCompleted = onCompleted)
    }

    fun playNaserStart(
        queueIfBusy: Boolean = false,
        onStarted: (() -> Unit)? = null,
        onCompleted: (() -> Unit)? = null
    ) {
        playVoiceClip(
            resId = naserStartPool.next(),
            queueIfBusy = queueIfBusy,
            onStarted = onStarted,
            onCompleted = onCompleted
        )
    }

    @Volatile private var lastRahmanAtMs = 0L

    fun playRahman(onCompleted: (() -> Unit)? = null) {
        val now = System.currentTimeMillis()
        if (now - lastRahmanAtMs < 1800L) return
        lastRahmanAtMs = now
        playVoiceClip(rahmanPool.next(), queueIfBusy = false, onCompleted = onCompleted)
    }

    fun playNaserBreakdown(queueIfBusy: Boolean = false, onCompleted: (() -> Unit)? = null) {
        playVoiceClip(R.raw.event_breakdown, queueIfBusy = queueIfBusy, onCompleted = onCompleted)
    }

    fun playNaserLowFuel(onCompleted: (() -> Unit)? = null) {
        playVoiceClip(R.raw.event_low_fuel, queueIfBusy = true, onCompleted = onCompleted)
    }

    fun playNaserNight(onCompleted: (() -> Unit)? = null) {
        playVoiceClip(R.raw.event_night, queueIfBusy = true, onCompleted = onCompleted)
    }

    fun playNaserBrake(onCompleted: (() -> Unit)? = null) {
        playVoiceClip(R.raw.event_brake, queueIfBusy = true, onCompleted = onCompleted)
    }

    fun playNaserHighSpeed(onCompleted: (() -> Unit)? = null) {
        playVoiceClip(R.raw.event_high_speed, queueIfBusy = true, onCompleted = onCompleted)
    }

    private fun playVoiceClip(
        @RawRes resId: Int,
        queueIfBusy: Boolean = false,
        onStarted: (() -> Unit)? = null,
        onCompleted: (() -> Unit)? = null
    ) {
        if (!enabled || !appForeground) return
        mainHandler.post {
            synchronized(voiceLock) {
                if (queueIfBusy && isVoicePlaying) {
                    pendingQueuedVoice = QueuedVoice(resId, onStarted, onCompleted)
                    return@post
                }
                pendingQueuedVoice = null
                startVoiceClipLocked(resId, onStarted, onCompleted)
            }
        }
    }

    private fun startVoiceClipLocked(
        @RawRes resId: Int,
        onStarted: (() -> Unit)?,
        onCompleted: (() -> Unit)?
    ) {
        releaseVoicePlayerLocked()
        val myToken = ++voiceToken
        try {
            val mp = MediaPlayer.create(context.applicationContext, resId)
            if (mp == null) {
                isVoicePlaying = false
                updateBgmDuckLocked()
                return
            }
            val vVol = voiceVolume.coerceIn(0f, 1f)
            mp.setVolume(vVol, vVol)
            mp.setOnCompletionListener { player ->
                var nextQueued: QueuedVoice? = null
                synchronized(voiceLock) {
                    if (voicePlayer === player) {
                        voicePlayer = null
                        isVoicePlaying = false
                    }
                    if (myToken == voiceToken && enabled && appForeground) {
                        nextQueued = pendingQueuedVoice
                        pendingQueuedVoice = null
                    }
                }
                updateBgmDuckLocked()
                try {
                    player.release()
                } catch (_: Throwable) {
                }
                if (myToken == voiceToken && enabled) {
                    onCompleted?.invoke()
                    nextQueued?.let { q ->
                        synchronized(voiceLock) {
                            startVoiceClipLocked(q.resId, q.onStarted, q.onCompleted)
                        }
                    }
                }
            }
            mp.setOnErrorListener { player, _, _ ->
                synchronized(voiceLock) {
                    if (voicePlayer === player) {
                        voicePlayer = null
                        isVoicePlaying = false
                    }
                    pendingQueuedVoice = null
                }
                updateBgmDuckLocked()
                try {
                    player.release()
                } catch (_: Throwable) {
                }
                true
            }
            voicePlayer = mp
            isVoicePlaying = true
            updateBgmDuckLocked()
            mp.start()
            onStarted?.invoke()
        } catch (_: Throwable) {
            isVoicePlaying = false
            pendingQueuedVoice = null
            updateBgmDuckLocked()
        }
    }

    fun stopVoice() {
        mainHandler.post {
            synchronized(voiceLock) {
                voiceToken++
                pendingQueuedVoice = null
                releaseVoicePlayerLocked()
            }
            updateBgmDuckLocked()
        }
    }

    private fun releaseVoicePlayerLocked() {
        isVoicePlaying = false
        val existing = voicePlayer
        voicePlayer = null
        if (existing != null) {
            try {
                if (existing.isPlaying) existing.stop()
            } catch (_: Throwable) {
            }
            try {
                existing.release()
            } catch (_: Throwable) {
            }
        }
    }

    fun syncMusicPlayback() {
        mainHandler.post {
            synchronized(bgmLock) {
                val shouldPlay = enabled && musicEnabled && appForeground
                if (!shouldPlay) {
                    val player = bgmPlayer
                    if (player != null) {
                        try {
                            if (player.isPlaying) player.pause()
                        } catch (_: Throwable) {
                        }
                    }
                    return@post
                }
                val existing = bgmPlayer
                if (existing != null) {
                    try {
                        updateBgmVolumeLocked(existing)
                        if (!existing.isPlaying) existing.start()
                        return@post
                    } catch (_: Throwable) {
                        releaseBgmPlayerLocked()
                    }
                }
                startNextBgmLocked()
            }
        }
    }

    fun nextRandomTrack() {
        mainHandler.post {
            synchronized(bgmLock) {
                bgmToken++
                releaseBgmPlayerLocked()
                if (enabled && musicEnabled && appForeground) {
                    startNextBgmLocked()
                } else {
                    currentTrackTitleFa = bgmPool.next().titleFa
                }
            }
        }
    }

    fun onContractStarted(autoShuffle: Boolean) {
        if (autoShuffle && enabled && musicEnabled && appForeground) {
            nextRandomTrack()
        }
    }

    fun refreshVolumes() {
        mainHandler.post {
            synchronized(bgmLock) {
                bgmPlayer?.let { updateBgmVolumeLocked(it) }
            }
            synchronized(voiceLock) {
                val v = voiceVolume.coerceIn(0f, 1f)
                try {
                    voicePlayer?.setVolume(v, v)
                } catch (_: Throwable) {
                }
            }
        }
    }

    private fun startNextBgmLocked() {
        if (!enabled || !musicEnabled || !appForeground) return
        releaseBgmPlayerLocked()
        val myToken = ++bgmToken
        try {
            val picked = bgmPool.next()
            currentTrackTitleFa = picked.titleFa
            val mp = MediaPlayer.create(context.applicationContext, picked.resId) ?: return
            updateBgmVolumeLocked(mp)
            mp.setOnCompletionListener { player ->
                synchronized(bgmLock) {
                    if (bgmPlayer === player) {
                        bgmPlayer = null
                    }
                    try {
                        player.release()
                    } catch (_: Throwable) {
                    }
                    if (myToken == bgmToken && enabled && musicEnabled && appForeground) {
                        startNextBgmLocked()
                    }
                }
            }
            mp.setOnErrorListener { player, _, _ ->
                synchronized(bgmLock) {
                    if (bgmPlayer === player) {
                        bgmPlayer = null
                    }
                }
                try {
                    player.release()
                } catch (_: Throwable) {
                }
                true
            }
            bgmPlayer = mp
            mp.start()
        } catch (_: Throwable) {
            releaseBgmPlayerLocked()
        }
    }

    private fun updateBgmDuckLocked() {
        synchronized(bgmLock) {
            bgmPlayer?.let { updateBgmVolumeLocked(it) }
        }
    }

    private fun updateBgmVolumeLocked(player: MediaPlayer) {
        val base = musicVolume.coerceIn(0f, 1f) * 0.56f
        val vol = if (isVoicePlaying) base * 0.28f else base
        try {
            player.setVolume(vol, vol)
        } catch (_: Throwable) {
        }
    }

    private fun releaseBgmPlayerLocked() {
        val existing = bgmPlayer
        bgmPlayer = null
        if (existing != null) {
            try {
                if (existing.isPlaying) existing.stop()
            } catch (_: Throwable) {
            }
            try {
                existing.release()
            } catch (_: Throwable) {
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
        // Don't talk over real MP3 voice lines
        if (isVoicePlaying) return
        if (ttsReady && faSupported) {
            try {
                tts?.speak(textFa, TextToSpeech.QUEUE_FLUSH, null, "naser_line")
            } catch (_: Throwable) {
                playUiClick(high = true)
            }
        } else {
            playUiClick(high = true)
        }
    }

    private fun vibrate(ms: Long) {
        if (!enabled || !vibrationEnabled) return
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
        stopVoice()
        mainHandler.post {
            synchronized(bgmLock) {
                bgmToken++
                releaseBgmPlayerLocked()
            }
        }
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
