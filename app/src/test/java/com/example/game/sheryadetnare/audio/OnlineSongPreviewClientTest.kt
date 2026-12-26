package com.example.game.sheryadetnare.audio

import org.junit.Assert.assertEquals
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
}
