package com.example.game.sheryadetnare.audio

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.math.PI
import kotlin.math.sin

class SongStructureAnalyzerTest {

    private fun generateSyntheticSong(sampleRate: Int = 8_000): ShortArray {
        val totalSeconds = 68
        val samples = ShortArray(totalSeconds * sampleRate)

        for (i in samples.indices) {
            val t = i.toDouble() / sampleRate
            val value = when {
                // 0..14s: Low-frequency instrumental bass intro (110 Hz)
                t < 14.0 -> 0.28 * sin(2.0 * PI * 110.0 * t)
                // 14..34s: Vocal-band onset (950 Hz + 1450 Hz) + light bass
                t < 34.0 -> 0.12 * sin(2.0 * PI * 110.0 * t) +
                    0.32 * sin(2.0 * PI * 950.0 * t) +
                    0.22 * sin(2.0 * PI * 1450.0 * t)
                // 34..46s: High-energy Chorus #1
                t < 46.0 -> 0.20 * sin(2.0 * PI * 120.0 * t) +
                    0.42 * sin(2.0 * PI * 1100.0 * t) +
                    0.32 * sin(2.0 * PI * 1900.0 * t)
                // 46..56s: Lower-energy verse bridge
                t < 56.0 -> 0.15 * sin(2.0 * PI * 110.0 * t) +
                    0.22 * sin(2.0 * PI * 750.0 * t)
                // 56..68s: Repeated High-energy Chorus #2 (matches Chorus #1!)
                else -> 0.20 * sin(2.0 * PI * 120.0 * t) +
                    0.42 * sin(2.0 * PI * 1100.0 * t) +
                    0.32 * sin(2.0 * PI * 1900.0 * t)
            }
            samples[i] = (value.coerceIn(-0.98, 0.98) * 32767.0).toInt().toShort()
        }
        return samples
    }

    @Test
    fun analyzePcmSamples_detectsIntroEndChorusPeakAnd48BarWaveform() {
        val sampleRate = 8_000
        val pcm = generateSyntheticSong(sampleRate)

        val result = SongStructureAnalyzer.analyzePcmSamples(pcm, sampleRate)

        assertEquals(68_000L, result.durationMs)
        assertFalse(result.usedLrcTiming)

        // Vocal onset happens at 14s -> expect accurate detection near 14s within clamp [8s, 28s]
        assertTrue(
            "Expected introEndMs near 14_000ms (8s..20s), got ${result.introEndMs}",
            result.introEndMs in 8_000L..20_000L
        )

        // Chorus #1 starts at 34s in middle 20%-75% (13.6s..51s)
        assertTrue(
            "Expected chorusStartMs near 34_000ms (30s..42s), got ${result.chorusStartMs}",
            result.chorusStartMs in 30_000L..42_000L
        )
        assertEquals(
            maxOf(0L, result.chorusStartMs - 10_000L),
            result.preChorusClipStartMs
        )

        // 48-bar normalized waveform
        assertEquals(48, result.waveformPeaks.size)
        assertTrue(result.waveformPeaks.all { it in 0.08f..1.0f })

        val introAvgBar = result.waveformPeaks.take(8).average()
        val chorusAvgBar = result.waveformPeaks.subList(25, 32).average()
        assertTrue(
            "Expected chorus waveform ($chorusAvgBar) louder than intro ($introAvgBar)",
            chorusAvgBar > introAvgBar
        )
    }

    @Test
    fun analyzePcmSamples_prefersLrcTimestampsWhenProvided() {
        val pcm = generateSyntheticSong(8_000)
        val lrc = ParsedLrcLyrics(
            lines = listOf(
                LrcLyricLine(13_750L, "خط اول"),
                LrcLyricLine(35_200L, "بند معروف ترجیع")
            ),
            firstLyricTimeMs = 13_750L,
            firstLyricText = "خط اول",
            chorusStartTimeMs = 35_200L,
            chorusLyricText = "بند معروف ترجیع"
        )

        val result = SongStructureAnalyzer.analyzePcmSamples(pcm, 8_000, lrc = lrc)
        assertTrue(result.usedLrcTiming)
        assertEquals(13_750L, result.introEndMs)
        assertEquals(35_200L, result.chorusStartMs)
        assertEquals(25_200L, result.preChorusClipStartMs)
    }

    @Test
    fun analyzePcmSamples_emptyInputReturnsSafeFallback() {
        val fallback = SongStructureAnalyzer.analyzePcmSamples(ShortArray(0), 44_100, durationMsOverride = 180_000L)
        assertEquals(48, fallback.waveformPeaks.size)
        assertTrue(fallback.introEndMs in 8_000L..28_000L)
        assertTrue(fallback.chorusStartMs > fallback.introEndMs)
    }

    @Test
    fun filenameFallbackParser_splitsArtistAndTitleCleanly() {
        val (artist, title) = LocalMusicScanner.parseArtistAndTitleFromFilename("01 - Ebi - Ghorbat.mp3")
        assertEquals("Ebi", artist)
        assertEquals("Ghorbat", title)

        val (fallbackArtist, fallbackTitle) = LocalMusicScanner.parseArtistAndTitleFromFilename("Solh_Va_Omid.m4a")
        assertEquals("خواننده ناشناس", fallbackArtist)
        assertEquals("Solh Va Omid", fallbackTitle)
    }
}
