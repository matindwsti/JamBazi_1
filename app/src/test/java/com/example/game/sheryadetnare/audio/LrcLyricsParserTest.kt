package com.example.game.sheryadetnare.audio

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class LrcLyricsParserTest {

    @Test
    fun parse_extractsFirstLyricAndMostRepeatedChorusStanza() {
        val lrc = """
            [ar:Shadmehr]
            [ti:Taghdir]
            [al:Taghdir]
            [00:05.00]♪
            [00:12.50]Instrumental
            [00:16.20]باید تو رو پیدا کنم شاید هنوز هم دیر نیست
            [00:22.40]تو ساده دل کندی ولی تقدیر بی‌تقصیر نیست
            [00:35.00]من که تموم لحظه‌هام پر از خیال چشم توست
            [00:41.00]هرجا که می‌رم رد پات روی مسیر راه من است
            [00:52.10][01:44.60]عشق تو آتیشی شده تو جون من
            [00:57.30][01:49.80]اسمت نمی‌ره لحظه‌ای از زبون من
        """.trimIndent()

        val parsed = LrcLyricsParser.parse(lrc)
        assertNotNull(parsed)
        parsed!!

        // Instrumental and ♪ lines must be skipped
        assertEquals(16_200L, parsed.firstLyricTimeMs)
        assertEquals("باید تو رو پیدا کنم شاید هنوز هم دیر نیست", parsed.firstLyricText)

        // Most-repeated 2-line stanza identified as chorus
        assertEquals(52_100L, parsed.chorusStartTimeMs)
        assertTrue(parsed.chorusLyricText?.contains("عشق تو آتیشی شده تو جون من") == true)
        assertTrue(parsed.chorusLyricText?.contains("اسمت نمی‌ره لحظه‌ای از زبون من") == true)

        // Total parsed lines (6 unique + 2 repeated timestamps expanded = 8)
        assertEquals(8, parsed.lines.size)
    }

    @Test
    fun parse_appliesOffsetTagAndHandlesSingleLineRepeatedChorus() {
        val lrc = """
            [offset:-500]
            [00:10.00]خط شروع آهنگ اول
            [00:20.00]ای ایران ای مرز پرگهر
            [00:45.00]دور تو می‌گردم شب و روز
            [01:02.00]ای ایران ای مرز پرگهر
        """.trimIndent()

        val parsed = LrcLyricsParser.parse(lrc)
        assertNotNull(parsed)
        parsed!!

        assertEquals(9_500L, parsed.firstLyricTimeMs)
        assertEquals("خط شروع آهنگ اول", parsed.firstLyricText)
        assertEquals(19_500L, parsed.chorusStartTimeMs)
        assertEquals("ای ایران ای مرز پرگهر", parsed.chorusLyricText)
    }

    @Test
    fun parse_returnsNullForBlankOrMetadataOnly() {
        assertNull(LrcLyricsParser.parse(""))
        assertNull(LrcLyricsParser.parse("[ar:Artist]\n[ti:Title]\n[00:04.00]***"))
    }

    @Test
    fun matchLrcFilename_swapsAudioExtensionToLrc() {
        assertEquals("Ebi - Khalij Fars.lrc", LrcLyricsParser.matchLrcFilename("Ebi - Khalij Fars.mp3"))
        assertEquals("track.name.v2.lrc", LrcLyricsParser.matchLrcFilename("track.name.v2.m4a"))
    }
}
