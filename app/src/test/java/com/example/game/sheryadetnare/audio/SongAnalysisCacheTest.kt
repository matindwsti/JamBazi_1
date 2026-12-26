package com.example.game.sheryadetnare.audio

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class SongAnalysisCacheTest {

    @get:Rule
    val tempFolder = TemporaryFolder()

    @Test
    fun cache_roundTripsAnalysisAndInvalidatesWhenSizeOrTimestampChanges() {
        val file = tempFolder.newFile("song_analysis_cache.json")
        val peaks = List(SongStructureAnalysis.WAVEFORM_BAR_COUNT) { idx ->
            (0.15f + (idx % 10) * 0.07f).coerceIn(0.1f, 0.95f)
        }
        val analysis = SongStructureAnalysis(
            introEndMs = 14_250L,
            chorusStartMs = 46_800L,
            preChorusClipStartMs = 36_800L,
            durationMs = 212_000L,
            waveformPeaks = peaks,
            usedLrcTiming = true,
            confidence = 0.94f
        )
        val track = SongTrackItem(
            id = "local_1",
            title = "تقدیر",
            artist = "شادمهر عقیلی",
            durationMs = 212_000L,
            sourceType = SongSourceType.LOCAL_DEVICE,
            audioUriOrUrl = "content://music/taghdir.mp3",
            sizeBytes = 4_200_000L,
            lastModifiedMs = 1_700_000_000_000L
        )

        val writer = SongAnalysisCache(file)
        writer.putForTrack(track, analysis)
        assertTrue(writer.flush())

        // Reload from disk in a brand-new instance
        val reader = SongAnalysisCache(file)
        reader.load()
        val hit = reader.getForTrack(track)
        assertNotNull(hit)
        hit!!
        assertEquals(14_250L, hit.introEndMs)
        assertEquals(46_800L, hit.chorusStartMs)
        assertEquals(36_800L, hit.preChorusClipStartMs)
        assertEquals("تقدیر", hit.title)
        assertEquals("شادمهر عقیلی", hit.artist)
        assertEquals(212_000L, hit.durationMs)
        assertTrue(hit.usedLrcTiming)
        assertEquals(48, hit.waveformPeaks.size)

        // Changing sizeBytes or lastModifiedMs invalidates cache hit
        val changedSize = track.copy(sizeBytes = 4_200_001L)
        val changedTime = track.copy(lastModifiedMs = 1_700_000_999_000L)
        assertNull(reader.getForTrack(changedSize))
        assertNull(reader.getForTrack(changedTime))

        // applyCachedToTracks hydrates matching track and skips uncached one
        val uncached = changedSize.copy(id = "local_2")
        val hydrated = reader.applyCachedToTracks(listOf(track.copy(title = "fallback"), uncached))
        assertNotNull(hydrated[0].analysis)
        assertEquals("تقدیر", hydrated[0].title)
        assertNull(hydrated[1].analysis)
    }

    @Test
    fun cache_handlesCorruptJsonGracefullyAndRespectsMaxEntries() {
        val file = tempFolder.newFile("corrupt_cache.json")
        file.writeText("{not valid json!!!", Charsets.UTF_8)

        val cache = SongAnalysisCache(file, maxEntries = 2)
        cache.load()
        assertEquals(0, cache.size())

        val fallbackAnalysis = SongStructureAnalysis.fallback(120_000L)
        val t1 = SongTrackItem("1", "A", "X", 120_000L, SongSourceType.LOCAL_DEVICE, "content://1")
        val t2 = SongTrackItem("2", "B", "Y", 120_000L, SongSourceType.LOCAL_DEVICE, "content://2")
        val t3 = SongTrackItem("3", "C", "Z", 120_000L, SongSourceType.LOCAL_DEVICE, "content://3")
        cache.putForTrack(t1, fallbackAnalysis)
        cache.putForTrack(t2, fallbackAnalysis)
        cache.putForTrack(t3, fallbackAnalysis)
        assertEquals(2, cache.size())
        assertNull(cache.getForTrack(t1))
        assertNotNull(cache.getForTrack(t2))
        assertNotNull(cache.getForTrack(t3))
    }
}
