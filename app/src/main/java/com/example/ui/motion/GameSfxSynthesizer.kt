package com.example.ui.motion

import android.media.AudioAttributes
import android.media.AudioFormat
import android.media.AudioTrack
import java.util.concurrent.Executors
import kotlin.math.PI
import kotlin.math.exp
import kotlin.math.sin
import kotlin.random.Random

/**
 * Procedural SFX cues shared across all JamBazi games.
 */
enum class GameSfxCue {
    DICE_ROLL,
    PAWN_HOP,
    CARD_FLIP,
    COIN_GAIN,
    COIN_PAY,
    BUTTON_TAP,
    HIT_EXPLOSION,
    WATER_SPLASH,
    LADDER_CLIMB,
    SNAKE_SLIDE,
    VICTORY_FANFARE
}

/**
 * Pure-Android `AudioTrack` procedural PCM sound-effect synthesizer.
 * - Zero external audio assets required.
 * - Runs asynchronously off the main thread.
 * - Safely no-ops under Robolectric / JVM unit tests where `AudioTrack` is unavailable.
 */
object GameSfxSynthesizer {

    private const val SAMPLE_RATE = 22_050
    private val audioExecutor = Executors.newSingleThreadExecutor { runnable ->
        Thread(runnable, "jambazi-sfx-synth").apply { isDaemon = true }
    }

    @Volatile
    var isEnabled: Boolean = true

    /**
     * Synthesizes and plays [cue] asynchronously if [enabled] and global [isEnabled] are true.
     */
    fun play(cue: GameSfxCue, enabled: Boolean = true) {
        if (!isEnabled || !enabled) return
        audioExecutor.execute {
            runCatching {
                val pcm = generatePcm(cue)
                playPcm(pcm)
            }
        }
    }

    internal fun generatePcm(cue: GameSfxCue): ShortArray = when (cue) {
        GameSfxCue.BUTTON_TAP -> tone(freqStart = 520.0, freqEnd = 740.0, durationMs = 55, gain = 0.25)
        GameSfxCue.PAWN_HOP -> tone(freqStart = 280.0, freqEnd = 560.0, durationMs = 95, gain = 0.30)
        GameSfxCue.CARD_FLIP -> filteredNoiseBurst(durationMs = 70, gain = 0.22)
        GameSfxCue.DICE_ROLL -> multiClack(clacks = 4, totalMs = 280, gain = 0.28)
        GameSfxCue.COIN_GAIN -> arpeggio(freqs = listOf(880.0, 1174.66, 1567.98), stepMs = 55, gain = 0.28)
        GameSfxCue.COIN_PAY -> arpeggio(freqs = listOf(523.25, 392.0), stepMs = 75, gain = 0.26)
        GameSfxCue.HIT_EXPLOSION -> explosion(durationMs = 260, gain = 0.42)
        GameSfxCue.WATER_SPLASH -> waterSplash(durationMs = 210, gain = 0.30)
        GameSfxCue.LADDER_CLIMB -> arpeggio(
            freqs = listOf(440.0, 523.25, 659.25, 783.99, 1046.50),
            stepMs = 70,
            gain = 0.28
        )
        GameSfxCue.SNAKE_SLIDE -> tone(freqStart = 760.0, freqEnd = 165.0, durationMs = 420, gain = 0.30)
        GameSfxCue.VICTORY_FANFARE -> arpeggio(
            freqs = listOf(523.25, 659.25, 783.99, 1046.50),
            stepMs = 95,
            gain = 0.34
        )
    }

    private fun tone(freqStart: Double, freqEnd: Double, durationMs: Int, gain: Double): ShortArray {
        val count = (SAMPLE_RATE * durationMs) / 1000
        val out = ShortArray(count)
        var phase = 0.0
        for (i in 0 until count) {
            val t = i.toDouble() / count.coerceAtLeast(1)
            val freq = freqStart + (freqEnd - freqStart) * t
            phase += 2.0 * PI * freq / SAMPLE_RATE
            val env = (1.0 - t) * exp(-2.5 * t)
            out[i] = (sin(phase) * env * gain * Short.MAX_VALUE).toInt().coerceIn(Short.MIN_VALUE.toInt(), Short.MAX_VALUE.toInt()).toShort()
        }
        return out
    }

    private fun arpeggio(freqs: List<Double>, stepMs: Int, gain: Double): ShortArray {
        val stepSamples = (SAMPLE_RATE * stepMs) / 1000
        val out = ShortArray(stepSamples * freqs.size)
        var idx = 0
        freqs.forEach { freq ->
            var phase = 0.0
            for (i in 0 until stepSamples) {
                val t = i.toDouble() / stepSamples.coerceAtLeast(1)
                phase += 2.0 * PI * freq / SAMPLE_RATE
                val env = (1.0 - t * 0.75) * (if (t < 0.06) t / 0.06 else 1.0)
                val sample = (sin(phase) * env * gain * Short.MAX_VALUE).toInt()
                out[idx++] = sample.coerceIn(Short.MIN_VALUE.toInt(), Short.MAX_VALUE.toInt()).toShort()
            }
        }
        return out
    }

    private fun filteredNoiseBurst(durationMs: Int, gain: Double): ShortArray {
        val count = (SAMPLE_RATE * durationMs) / 1000
        val out = ShortArray(count)
        val rng = Random(1234)
        var prev = 0.0
        for (i in 0 until count) {
            val t = i.toDouble() / count.coerceAtLeast(1)
            val raw = rng.nextDouble(-1.0, 1.0)
            // Soft high-pass emphasis for crisp paper flick
            val hp = raw - 0.65 * prev
            prev = raw
            val env = sin(PI * t)
            out[i] = (hp * env * gain * Short.MAX_VALUE).toInt().coerceIn(Short.MIN_VALUE.toInt(), Short.MAX_VALUE.toInt()).toShort()
        }
        return out
    }

    private fun multiClack(clacks: Int, totalMs: Int, gain: Double): ShortArray {
        val count = (SAMPLE_RATE * totalMs) / 1000
        val out = ShortArray(count)
        val rng = Random(5678)
        val spacing = count / clacks.coerceAtLeast(1)
        for (c in 0 until clacks) {
            val start = c * spacing
            val len = (spacing * 0.45).toInt().coerceAtLeast(1)
            val baseFreq = 260.0 + c * 75.0
            for (i in 0 until len) {
                val pos = start + i
                if (pos >= count) break
                val t = i.toDouble() / len
                val env = exp(-8.0 * t)
                val body = sin(2.0 * PI * baseFreq * i / SAMPLE_RATE) * 0.6 + rng.nextDouble(-0.4, 0.4)
                out[pos] = (body * env * gain * Short.MAX_VALUE).toInt().coerceIn(Short.MIN_VALUE.toInt(), Short.MAX_VALUE.toInt()).toShort()
            }
        }
        return out
    }

    private fun explosion(durationMs: Int, gain: Double): ShortArray {
        val count = (SAMPLE_RATE * durationMs) / 1000
        val out = ShortArray(count)
        val rng = Random(9911)
        var lp = 0.0
        for (i in 0 until count) {
            val t = i.toDouble() / count.coerceAtLeast(1)
            val noise = rng.nextDouble(-1.0, 1.0)
            lp = lp * 0.82 + noise * 0.18
            val boom = sin(2.0 * PI * (120.0 - 75.0 * t) * i / SAMPLE_RATE) * 0.55
            val env = exp(-4.0 * t)
            out[i] = ((lp * 0.75 + boom) * env * gain * Short.MAX_VALUE).toInt().coerceIn(Short.MIN_VALUE.toInt(), Short.MAX_VALUE.toInt()).toShort()
        }
        return out
    }

    private fun waterSplash(durationMs: Int, gain: Double): ShortArray {
        val count = (SAMPLE_RATE * durationMs) / 1000
        val out = ShortArray(count)
        val rng = Random(4422)
        var lp = 0.0
        for (i in 0 until count) {
            val t = i.toDouble() / count.coerceAtLeast(1)
            val noise = rng.nextDouble(-1.0, 1.0)
            lp = lp * 0.55 + noise * 0.45
            val bubble = sin(2.0 * PI * (420.0 + 380.0 * t) * i / SAMPLE_RATE) * 0.25
            val env = (1.0 - t) * (if (t < 0.08) t / 0.08 else 1.0)
            out[i] = ((lp * 0.8 + bubble) * env * gain * Short.MAX_VALUE).toInt().coerceIn(Short.MIN_VALUE.toInt(), Short.MAX_VALUE.toInt()).toShort()
        }
        return out
    }

    private fun playPcm(samples: ShortArray) {
        val bufferBytes = samples.size * 2
        val track = AudioTrack.Builder()
            .setAudioAttributes(
                AudioAttributes.Builder()
                    .setUsage(AudioAttributes.USAGE_GAME)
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
            .setBufferSizeInBytes(bufferBytes.coerceAtLeast(1024))
            .setTransferMode(AudioTrack.MODE_STATIC)
            .build()
        try {
            track.write(samples, 0, samples.size)
            track.play()
        } finally {
            runCatching {
                Thread.sleep((samples.size * 1000L / SAMPLE_RATE) + 40L)
                track.stop()
                track.release()
            }
        }
    }
}
