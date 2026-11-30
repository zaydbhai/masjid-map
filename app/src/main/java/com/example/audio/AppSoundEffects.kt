package com.example.audio

import android.content.Context
import android.media.AudioAttributes
import android.media.AudioFormat
import android.media.AudioManager
import android.media.AudioTrack
import java.util.concurrent.ConcurrentHashMap
import java.util.concurrent.Executors
import kotlin.math.PI
import kotlin.math.exp
import kotlin.math.roundToInt
import kotlin.math.sin

enum class SoundEffectType {
    SOFT_TAP,
    TASBEEH_TICK,
    TASBEEH_MILESTONE,
    BOOKMARK_SAVE,
    SUCCESS_CHIME,
    SHEET_OPEN
}

/**
 * Lightweight synthesized acoustic feedback engine generating gentle wooden bead clicks and warm
 * harmonic chimes in memory (zero audio file bloat, 100% offline). Automatically respects user
 * sound toggle, system ringer/music state, and avoids playing UI clicks over active recitation.
 */
object AppSoundEffects {

    private const val SAMPLE_RATE = 24_000
    private val executor = Executors.newSingleThreadExecutor { r ->
        Thread(r, "app-sfx-thread").apply { isDaemon = true }
    }
    private val pcmCache = ConcurrentHashMap<SoundEffectType, ShortArray>()

    @Volatile
    var isEnabled: Boolean = true

    @Volatile
    private var suppressNonTasbeehProvider: (() -> Boolean)? = null

    fun attachPlaybackGuard(isRecitationPlaying: () -> Boolean) {
        suppressNonTasbeehProvider = isRecitationPlaying
    }

    fun play(context: Context, type: SoundEffectType) {
        if (!isEnabled) return
        val isReciting = suppressNonTasbeehProvider?.invoke() == true
        if (isReciting && type != SoundEffectType.TASBEEH_TICK && type != SoundEffectType.TASBEEH_MILESTONE) {
            return
        }
        val appContext = context.applicationContext
        executor.execute {
            runCatching {
                val am = appContext.getSystemService(Context.AUDIO_SERVICE) as? AudioManager
                if (am != null && am.ringerMode == AudioManager.RINGER_MODE_SILENT) {
                    return@runCatching
                }
                val pcm = pcmCache.getOrPut(type) { synthesizePcm(type) }
                playPcmBuffer(pcm)
            }
        }
    }

    fun synthesizePcm(type: SoundEffectType): ShortArray = when (type) {
        SoundEffectType.SOFT_TAP -> synthesizeToneSequence(
            listOf(ToneSpec(freqHz = 620.0, startMs = 0, durationMs = 24, decayRate = 110.0, amp = 0.14))
        )
        SoundEffectType.TASBEEH_TICK -> synthesizeToneSequence(
            listOf(
                ToneSpec(freqHz = 760.0, startMs = 0, durationMs = 28, decayRate = 115.0, amp = 0.22),
                ToneSpec(freqHz = 1140.0, startMs = 0, durationMs = 18, decayRate = 150.0, amp = 0.10)
            )
        )
        SoundEffectType.TASBEEH_MILESTONE -> synthesizeToneSequence(
            listOf(
                ToneSpec(freqHz = 523.25, startMs = 0, durationMs = 150, decayRate = 18.0, amp = 0.20),
                ToneSpec(freqHz = 659.25, startMs = 55, durationMs = 180, decayRate = 16.0, amp = 0.22),
                ToneSpec(freqHz = 783.99, startMs = 110, durationMs = 240, decayRate = 12.0, amp = 0.24)
            )
        )
        SoundEffectType.BOOKMARK_SAVE -> synthesizeToneSequence(
            listOf(
                ToneSpec(freqHz = 587.33, startMs = 0, durationMs = 95, decayRate = 26.0, amp = 0.16),
                ToneSpec(freqHz = 880.0, startMs = 48, durationMs = 150, decayRate = 18.0, amp = 0.18)
            )
        )
        SoundEffectType.SUCCESS_CHIME -> synthesizeToneSequence(
            listOf(
                ToneSpec(freqHz = 440.0, startMs = 0, durationMs = 130, decayRate = 20.0, amp = 0.16),
                ToneSpec(freqHz = 554.37, startMs = 55, durationMs = 150, decayRate = 18.0, amp = 0.18),
                ToneSpec(freqHz = 659.25, startMs = 115, durationMs = 220, decayRate = 13.0, amp = 0.20)
            )
        )
        SoundEffectType.SHEET_OPEN -> synthesizeToneSequence(
            listOf(
                ToneSpec(freqHz = 493.88, startMs = 0, durationMs = 70, decayRate = 34.0, amp = 0.11),
                ToneSpec(freqHz = 659.25, startMs = 30, durationMs = 95, decayRate = 28.0, amp = 0.12)
            )
        )
    }

    private data class ToneSpec(
        val freqHz: Double,
        val startMs: Int,
        val durationMs: Int,
        val decayRate: Double,
        val amp: Double
    )

    private fun synthesizeToneSequence(specs: List<ToneSpec>): ShortArray {
        val totalMs = specs.maxOfOrNull { it.startMs + it.durationMs } ?: 40
        val totalSamples = ((totalMs * SAMPLE_RATE) / 1000.0).roundToInt().coerceAtLeast(1)
        val mix = DoubleArray(totalSamples)

        for (spec in specs) {
            val startSample = (spec.startMs * SAMPLE_RATE) / 1000
            val durSamples = ((spec.durationMs * SAMPLE_RATE) / 1000.0).roundToInt().coerceAtLeast(1)
            val attackSamples = (SAMPLE_RATE * 0.003).roundToInt().coerceAtLeast(1)
            for (i in 0 until durSamples) {
                val idx = startSample + i
                if (idx >= totalSamples) break
                val t = i.toDouble() / SAMPLE_RATE.toDouble()
                val attack = if (i < attackSamples) i.toDouble() / attackSamples.toDouble() else 1.0
                val env = attack * exp(-spec.decayRate * t)
                val fundamental = sin(2.0 * PI * spec.freqHz * t)
                val overtone = 0.22 * sin(2.0 * PI * (spec.freqHz * 2.0) * t)
                mix[idx] += spec.amp * env * (fundamental + overtone)
            }
        }

        val out = ShortArray(totalSamples)
        for (i in mix.indices) {
            val clamped = (mix[i] * Short.MAX_VALUE).roundToInt()
                .coerceIn(Short.MIN_VALUE.toInt(), Short.MAX_VALUE.toInt())
            out[i] = clamped.toShort()
        }
        return out
    }

    private fun playPcmBuffer(pcm: ShortArray) {
        val byteLen = pcm.size * 2
        val minBuf = AudioTrack.getMinBufferSize(
            SAMPLE_RATE,
            AudioFormat.CHANNEL_OUT_MONO,
            AudioFormat.ENCODING_PCM_16BIT
        )
        val bufSize = maxOf(byteLen, minBuf.coerceAtLeast(byteLen))
        val track = AudioTrack.Builder()
            .setAudioAttributes(
                AudioAttributes.Builder()
                    .setUsage(AudioAttributes.USAGE_ASSISTANCE_SONIFICATION)
                    .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                    .build()
            )
            .setAudioFormat(
                AudioFormat.Builder()
                    .setEncoding(AudioFormat.ENCODING_PCM_16BIT)
                    .setSampleRate(SAMPLE_RATE)
                    .setChannelMask(AudioFormat.CHANNEL_OUT_MONO)
                    .build()
            )
            .setBufferSizeInBytes(bufSize)
            .setTransferMode(AudioTrack.MODE_STATIC)
            .build()

        try {
            track.write(pcm, 0, pcm.size)
            track.play()
            val sleepMs = ((pcm.size * 1000L) / SAMPLE_RATE) + 35L
            Thread.sleep(sleepMs)
        } finally {
            runCatching { track.stop() }
            runCatching { track.release() }
        }
    }
}
