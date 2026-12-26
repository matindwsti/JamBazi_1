package com.example.game.sheryadetnare.audio

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class OnlineSongPreviewClientTest {

    @Test
    fun onlinePreviewJsonParsers_parseItunesAndDeezerPayloads() {
        val itunesJson = """
            {"resultCount":1,"results":[{"trackId":101,"trackName":"Khalij Fars","artistName":"Ebi","previewUrl":"https://audio.example/1.m4a","artworkUrl100":"https://img.example/100x100bb.jpg"}]}
        """.trimIndent()
        val itunesTracks = OnlineSongPreviewClient.parseItunesResponse(itunesJson)
        assertEquals(1, itunesTracks.size)
        assertEquals("Khalij Fars", itunesTracks[0].title)
        assertEquals("Ebi", itunesTracks[0].artist)
        assertEquals("https://img.example/300x300bb.jpg", itunesTracks[0].albumArtUriOrUrl)

        val deezerJson = """
            {"data":[{"id":202,"title":"Taghdir","preview":"https://dz.example/2.mp3","artist":{"name":"Shadmehr"},"album":{"cover_medium":"https://dz.example/cover.jpg"}}]}
        """.trimIndent()
        val deezerTracks = OnlineSongPreviewClient.parseDeezerResponse(deezerJson)
        assertEquals(1, deezerTracks.size)
        assertEquals("Taghdir", deezerTracks[0].title)
        assertEquals("Shadmehr", deezerTracks[0].artist)
        assertEquals(SongSourceType.ONLINE_PREVIEW, deezerTracks[0].sourceType)
    }

    @Test
    fun wordPressPostsParser_extractsPersianArtistTitlePreferred128Mp3AndCover() {
        val wpJson = """
            [
              {
                "id": 9001,
                "title": { "rendered": "دانلود آهنگ جدید شادمهر عقیلی به نام تقدیر با متن" },
                "content": {
                  "rendered": "<img src=\"https://dl.music-fa.ir/covers/taghdir.jpg\" /><a href=\"http://dl.music-fa.ir/taghdir_320.mp3\">320</a><a href=\"https://dl.music-fa.ir/taghdir_128.mp3\">128</a><a href=\"https://dl.music-fa.ir/taghdir_teaser.mp3\">teaser</a>"
                }
              },
              {
                "id": 9002,
                "title": { "rendered": "دانلود آهنگ رضا بهرام &#8211; گل عشق (320 و 128)" },
                "content": {
                  "rendered": "<p>https:\/\/dl.upmusics.ir\/gol-eshgh-320.mp3</p><p>https:\/\/dl.upmusics.ir\/gol-eshgh-128.mp3?v=2&amp;dl=1</p>"
                }
              },
              {
                "id": 9003,
                "title": { "rendered": "پست بدون لینک صوتی" },
                "content": { "rendered": "<p>فقط متن</p>" }
              }
            ]
        """.trimIndent()

        val tracks = OnlineSongPreviewClient.parseWordPressPostsResponse(
            rawJson = "\uFEFF  $wpJson",
            providerTag = "musicfa"
        )

        assertEquals(2, tracks.size)

        val first = tracks[0]
        assertEquals("musicfa_9001", first.id)
        assertEquals("شادمهر عقیلی", first.artist)
        assertEquals("تقدیر", first.title)
        assertEquals("https://dl.music-fa.ir/taghdir_128.mp3", first.audioUriOrUrl)
        assertEquals("https://dl.music-fa.ir/covers/taghdir.jpg", first.albumArtUriOrUrl)
        assertEquals(SongSourceType.ONLINE_PREVIEW, first.sourceType)
        // Null so DSP analyzes full MP3 lazily after download
        assertNull(first.analysis)

        val second = tracks[1]
        assertEquals("رضا بهرام", second.artist)
        assertEquals("گل عشق", second.title)
        assertEquals("https://dl.upmusics.ir/gol-eshgh-128.mp3?v=2&dl=1", second.audioUriOrUrl)
    }

    @Test
    fun parsePersianPostTitle_handlesKnownArtistPrefixAndEntities() {
        val (artist1, title1) = OnlineSongPreviewClient.parsePersianPostTitle(
            "دانلود آهنگ محسن چاوشی کجایی + متن آهنگ"
        )
        assertEquals("محسن چاوشی", artist1)
        assertEquals("کجایی", title1)

        val (artist2, title2) = OnlineSongPreviewClient.parsePersianPostTitle(
            "دانلود آهنگ همایون شجریان &ndash; آرایش غلیظ"
        )
        assertEquals("همایون شجریان", artist2)
        assertEquals("آرایش غلیظ", title2)
    }

    @Test
    fun selectPreferredMp3Url_prefersHttpsAnd128AndFiltersTeasers() {
        val chosen = OnlineSongPreviewClient.selectPreferredMp3Url(
            listOf(
                "http://cdn.example/song_128.mp3",
                "https://cdn.example/song_teaser_128.mp3",
                "https://cdn.example/song_320.mp3",
                "https://cdn.example/song_128.mp3"
            )
        )
        assertEquals("https://cdn.example/song_128.mp3", chosen)

        assertTrue(
            OnlineSongPreviewClient.decodeHtmlEntities("A &amp; B &#8211; C &laquo;D&raquo;") == "A & B – C «D»"
        )
    }
}
