package com.example.game.sheryadetnare.audio

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class LocalMusicScannerTest {

    @Test
    fun supportedExtensions_acceptAllAndroidAudioFormatsCaseInsensitively() {
        val validFiles = listOf(
            "track.flac",
            "voice.opus",
            "HITS.MP3",
            "Summer.M4A",
            "beat.wav",
            "song.aac",
            "audio.ogg",
            "old.wma",
            "memo.amr",
            "clip.3gp",
            "track.webm",
            "song.mpeg",
            "classic.mp2",
            "audio_only.mp4"
        )
        validFiles.forEach { fileName ->
            assertTrue("Expected supported audio: $fileName", LocalMusicScanner.isSupportedAudioFile(fileName))
        }

        // MIME-based acceptance
        assertTrue(LocalMusicScanner.isSupportedAudioFile("no_ext_file", "audio/flac"))
        assertTrue(LocalMusicScanner.isSupportedAudioFile("stream", "application/ogg"))

        // Reject video and non-audio files
        assertFalse(LocalMusicScanner.isSupportedAudioFile("movie.mp4", "video/mp4"))
        assertFalse(LocalMusicScanner.isSupportedAudioFile("cover.jpg", "image/jpeg"))
        assertFalse(LocalMusicScanner.isSupportedAudioFile("lyrics.lrc", "text/plain"))
        assertFalse(LocalMusicScanner.isSupportedAudioFile("readme.txt", "text/plain"))
    }

    @Test
    fun lyricsFilesAndNormalization_matchLrcAndTxtAcrossSpacingAndCase() {
        assertTrue(LocalMusicScanner.isLyricsFile("song.lrc"))
        assertTrue(LocalMusicScanner.isLyricsFile("SONG.LRC"))
        assertTrue(LocalMusicScanner.isLyricsFile("lyrics.txt"))
        assertFalse(LocalMusicScanner.isLyricsFile("song.mp3"))

        assertEquals(
            LocalMusicScanner.normalizeMatchKey("شادمهر عقیلی - تقدیر"),
            LocalMusicScanner.normalizeMatchKey("شادمهر  عقيلي _ تقدير!")
        )
    }

    @Test
    fun maxFolderTracks_removesOld98And150Cap() {
        assertTrue(
            "Expected MAX_FOLDER_TRACKS >= 2000, was ${LocalMusicScanner.MAX_FOLDER_TRACKS}",
            LocalMusicScanner.MAX_FOLDER_TRACKS >= 2_000
        )
    }
}
