package com.example.game.sheryadetnare.audio

import android.content.Context
import android.media.MediaCodec
import android.media.MediaExtractor
import android.media.MediaFormat
import android.net.Uri
import android.os.SystemClock
import java.io.File
import java.io.FileInputStream
import java.nio.ByteOrder
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.ceil
import kotlin.math.exp
import kotlin.math.max
import kotlin.math.min
import kotlin.math.sqrt

/**
 * تحلیل‌گر ساختار صوتی کاملاً آفلاین و بدون نیاز به مدل سنگین ML.
 * On-device DSP analyzer detecting:
 * - Instrumental intro cutoff (`introEndMs`) via vocal-band (300–3400 Hz) energy, zero-crossing,
 *   and spectral-centroid heuristics across the first 45 seconds.
 * - Famous chorus / hook entry (`chorusStartMs` & `preChorusClipStartMs`) via 1-second RMS energy,
 *   spectral flux, and self-similarity windows across the middle 20%–75% of the track.
 * - Normalized 48-bar `waveformPeaks` for live animated playback visualization.
 */
object SongStructureAnalyzer {

    private const val FRAME_MS = 100
    private const val MAX_INTRO_SCAN_MS = 45_000L
    private const val MAX_DECODE_WALL_MS = 4_500L
    private const val CODEC_TIMEOUT_US = 10_000L
    private const val VOCAL_LOW_HZ = 300.0
    private const val VOCAL_HIGH_HZ = 3_400.0

    internal data class FrameFeatures(
        val rms: Float,
        val vocalBandRms: Float,
        val lowBandRms: Float,
        val highBandRms: Float,
        val vocalRatio: Float,
        val zcr: Float,
        val spectralCentroidHz: Float,
        val spectralFlux: Float,
        val peak: Float
    )

    /**
     * هسته خالص کاتلین و قابل تست در JVM برای تحلیل نمونه‌های صوتی PCM 16-bit مونو.
     */
    fun analyzePcmSamples(
        samples: ShortArray,
        sampleRate: Int,
        durationMsOverride: Long = 0L,
        lrc: ParsedLrcLyrics? = null
    ): SongStructureAnalysis {
        if (samples.isEmpty() || sampleRate <= 0) {
            return SongStructureAnalysis.fallback(durationMsOverride, lrc)
        }
        val frameLen = max(1, (sampleRate * FRAME_MS) / 1_000)
        val frameCount = ceil(samples.size.toDouble() / frameLen).toInt().coerceAtLeast(1)
        val frames = ArrayList<FrameFeatures>(frameCount)

        val alphaLow = onePoleAlpha(VOCAL_LOW_HZ, sampleRate)
        val alphaHigh = onePoleAlpha(VOCAL_HIGH_HZ, sampleRate)
        var lowState = 0.0
        var highLpState = 0.0
        var prevVocalEnergy = 0.0
        var prevTotalEnergy = 0.0

        var offset = 0
        while (offset < samples.size) {
            val end = min(samples.size, offset + frameLen)
            val count = end - offset
            var sumSq = 0.0
            var lowSumSq = 0.0
            var vocalSumSq = 0.0
            var highSumSq = 0.0
            var peakAbs = 0.0
            var zeroCrossings = 0
            var prevSample = 0.0

            for (i in offset until end) {
                val x = samples[i].toDouble() / 32768.0
                val ax = abs(x)
                if (ax > peakAbs) peakAbs = ax
                sumSq += x * x

                // Cascaded 1-pole crossover into Low (<300 Hz), Vocal (300..3400 Hz), High (>3400 Hz)
                lowState += alphaLow * (x - lowState)
                highLpState += alphaHigh * (x - highLpState)
                val low = lowState
                val vocal = highLpState - lowState
                val high = x - highLpState

                lowSumSq += low * low
                vocalSumSq += vocal * vocal
                highSumSq += high * high

                if (i > offset && ((x >= 0.0 && prevSample < 0.0) || (x < 0.0 && prevSample >= 0.0))) {
                    zeroCrossings++
                }
                prevSample = x
            }

            val rms = sqrt(sumSq / count).toFloat()
            val lowRms = sqrt(lowSumSq / count).toFloat()
            val vocalRms = sqrt(vocalSumSq / count).toFloat()
            val highRms = sqrt(highSumSq / count).toFloat()
            val bandSum = lowRms + vocalRms + highRms + 1e-6f
            val vocalRatio = (vocalRms / (rms + 1e-6f)).coerceIn(0f, 1.5f)
            val zcr = zeroCrossings.toFloat() / max(1, count - 1)
            val centroidHz = (160f * lowRms + 1_650f * vocalRms + 5_200f * highRms) / bandSum

            val fluxTotal = max(0.0, rms.toDouble() - prevTotalEnergy)
            val fluxVocal = max(0.0, vocalRms.toDouble() - prevVocalEnergy)
            prevTotalEnergy = rms.toDouble()
            prevVocalEnergy = vocalRms.toDouble()

            frames += FrameFeatures(
                rms = rms,
                vocalBandRms = vocalRms,
                lowBandRms = lowRms,
                highBandRms = highRms,
                vocalRatio = vocalRatio,
                zcr = zcr,
                spectralCentroidHz = centroidHz,
                spectralFlux = (fluxTotal * 0.45 + fluxVocal * 0.55).toFloat(),
                peak = peakAbs.toFloat()
            )
            offset = end
        }

        val computedDurationMs = max(durationMsOverride, (samples.size * 1_000L) / sampleRate)
        return analyzeFrameFeatures(frames, computedDurationMs, lrc)
    }

    /**
     * رمزگشایی سبک فایل محلی کش‌شده (مثلاً MP3 کامل دانلودشده در حالت آنلاین) برای تحلیل ساختار صوتی.
     */
    fun analyzeFile(
        file: File,
        knownDurationMs: Long = 0L,
        lrc: ParsedLrcLyrics? = null
    ): SongStructureAnalysis {
        if (!file.isFile || file.length() == 0L) {
            return SongStructureAnalysis.fallback(knownDurationMs, lrc)
        }
        val extractor = MediaExtractor()
        return try {
            FileInputStream(file).use { fis ->
                extractor.setDataSource(fis.fd)
            }
            analyzeWithConfiguredExtractor(extractor, knownDurationMs, lrc)
        } catch (_: Throwable) {
            try {
                extractor.release()
            } catch (_: Throwable) {
            }
            SongStructureAnalysis.fallback(knownDurationMs, lrc)
        }
    }

    /**
     * رمزگشایی سبک و آفلاین فایل صوتی با `MediaExtractor` + `MediaCodec` روی دستگاه اندروید.
     * در صورت خطا یا فرمت پشتیبانی‌نشده، بدون کرش خروجی جایگزین منطقی برمی‌گرداند.
     */
    fun analyzeUri(
        context: Context,
        uri: Uri,
        knownDurationMs: Long = 0L,
        lrc: ParsedLrcLyrics? = null
    ): SongStructureAnalysis {
        val extractor = MediaExtractor()
        return try {
            extractor.setDataSource(context, uri, null)
            analyzeWithConfiguredExtractor(extractor, knownDurationMs, lrc)
        } catch (_: Throwable) {
            try {
                extractor.release()
            } catch (_: Throwable) {
            }
            SongStructureAnalysis.fallback(knownDurationMs, lrc)
        }
    }

    private fun analyzeWithConfiguredExtractor(
        extractor: MediaExtractor,
        knownDurationMs: Long,
        lrc: ParsedLrcLyrics?
    ): SongStructureAnalysis {
        var codec: MediaCodec? = null
        val startWallMs = SystemClock.elapsedRealtime()
        return try {
            var audioTrackIndex = -1
            var selectedFormat: MediaFormat? = null
            for (i in 0 until extractor.trackCount) {
                val fmt = extractor.getTrackFormat(i)
                val mime = fmt.getString(MediaFormat.KEY_MIME).orEmpty()
                if (mime.startsWith("audio/")) {
                    audioTrackIndex = i
                    selectedFormat = fmt
                    break
                }
            }
            if (audioTrackIndex < 0 || selectedFormat == null) {
                return SongStructureAnalysis.fallback(knownDurationMs, lrc)
            }

            extractor.selectTrack(audioTrackIndex)
            val mime = selectedFormat.getString(MediaFormat.KEY_MIME).orEmpty()
            var sampleRate = if (selectedFormat.containsKey(MediaFormat.KEY_SAMPLE_RATE)) {
                selectedFormat.getInteger(MediaFormat.KEY_SAMPLE_RATE).coerceAtLeast(8_000)
            } else {
                44_100
            }
            var channelCount = if (selectedFormat.containsKey(MediaFormat.KEY_CHANNEL_COUNT)) {
                selectedFormat.getInteger(MediaFormat.KEY_CHANNEL_COUNT).coerceAtLeast(1)
            } else {
                1
            }
            val durationUs = if (selectedFormat.containsKey(MediaFormat.KEY_DURATION)) {
                selectedFormat.getLong(MediaFormat.KEY_DURATION)
            } else {
                knownDurationMs * 1_000L
            }
            val resolvedDurationMs = max(knownDurationMs, durationUs / 1_000L)

            codec = MediaCodec.createDecoderByType(mime)
            codec.configure(selectedFormat, null, null, 0)
            codec.start()

            val frames = ArrayList<FrameFeatures>(3_000)
            val accumulator = StreamingFrameAccumulator(sampleRate)
            val bufferInfo = MediaCodec.BufferInfo()
            var sawInputEos = false
            var sawOutputEos = false

            while (!sawOutputEos) {
                if (SystemClock.elapsedRealtime() - startWallMs > MAX_DECODE_WALL_MS) {
                    break
                }
                if (!sawInputEos) {
                    val inIndex = codec.dequeueInputBuffer(CODEC_TIMEOUT_US)
                    if (inIndex >= 0) {
                        val inBuffer = codec.getInputBuffer(inIndex)
                        if (inBuffer != null) {
                            val readSize = extractor.readSampleData(inBuffer, 0)
                            if (readSize < 0) {
                                codec.queueInputBuffer(
                                    inIndex,
                                    0,
                                    0,
                                    0L,
                                    MediaCodec.BUFFER_FLAG_END_OF_STREAM
                                )
                                sawInputEos = true
                            } else {
                                codec.queueInputBuffer(
                                    inIndex,
                                    0,
                                    readSize,
                                    extractor.sampleTime.coerceAtLeast(0L),
                                    0
                                )
                                extractor.advance()
                            }
                        }
                    }
                }

                val outIndex = codec.dequeueOutputBuffer(bufferInfo, CODEC_TIMEOUT_US)
                when {
                    outIndex == MediaCodec.INFO_OUTPUT_FORMAT_CHANGED -> {
                        val outFmt = codec.outputFormat
                        if (outFmt.containsKey(MediaFormat.KEY_SAMPLE_RATE)) {
                            sampleRate = outFmt.getInteger(MediaFormat.KEY_SAMPLE_RATE).coerceAtLeast(8_000)
                            accumulator.updateSampleRate(sampleRate)
                        }
                        if (outFmt.containsKey(MediaFormat.KEY_CHANNEL_COUNT)) {
                            channelCount = outFmt.getInteger(MediaFormat.KEY_CHANNEL_COUNT).coerceAtLeast(1)
                        }
                    }
                    outIndex >= 0 -> {
                        val outBuffer = codec.getOutputBuffer(outIndex)
                        if (outBuffer != null && bufferInfo.size > 0) {
                            outBuffer.position(bufferInfo.offset)
                            outBuffer.limit(bufferInfo.offset + bufferInfo.size)
                            val shortBuf = outBuffer.order(ByteOrder.LITTLE_ENDIAN).asShortBuffer()
                            val totalShorts = shortBuf.remaining()
                            val ch = channelCount.coerceAtLeast(1)
                            var idx = 0
                            while (idx + ch <= totalShorts) {
                                var monoSum = 0.0
                                for (c in 0 until ch) {
                                    monoSum += shortBuf.get(idx + c).toDouble()
                                }
                                accumulator.pushSample(monoSum / (ch * 32768.0), frames)
                                idx += ch
                            }
                        }
                        codec.releaseOutputBuffer(outIndex, false)
                        if ((bufferInfo.flags and MediaCodec.BUFFER_FLAG_END_OF_STREAM) != 0) {
                            sawOutputEos = true
                        }
                    }
                }
            }
            accumulator.flush(frames)

            if (frames.size < 10) {
                SongStructureAnalysis.fallback(resolvedDurationMs, lrc)
            } else {
                val frameDurationMs = max(resolvedDurationMs, frames.size.toLong() * FRAME_MS)
                analyzeFrameFeatures(frames, frameDurationMs, lrc)
            }
        } catch (_: Throwable) {
            SongStructureAnalysis.fallback(knownDurationMs, lrc)
        } finally {
            try {
                codec?.stop()
            } catch (_: Throwable) {
            }
            try {
                codec?.release()
            } catch (_: Throwable) {
            }
            try {
                extractor.release()
            } catch (_: Throwable) {
            }
        }
    }

    internal fun analyzeFrameFeatures(
        frames: List<FrameFeatures>,
        durationMs: Long,
        lrc: ParsedLrcLyrics?
    ): SongStructureAnalysis {
        if (frames.isEmpty()) {
            return SongStructureAnalysis.fallback(durationMs, lrc)
        }
        val safeDurationMs = max(durationMs, frames.size.toLong() * FRAME_MS)
        val waveform = buildWaveformPeaks(frames, SongStructureAnalysis.WAVEFORM_BAR_COUNT)

        val detectedIntroMs = detectIntroEndMs(frames, safeDurationMs)
        val resolvedIntroMs = if (lrc != null && lrc.firstLyricTimeMs in 1_000L until safeDurationMs) {
            lrc.firstLyricTimeMs
        } else {
            detectedIntroMs
        }

        val detectedChorusMs = detectChorusStartMs(frames, safeDurationMs, resolvedIntroMs)
        val resolvedChorusMs = if (
            lrc?.chorusStartTimeMs != null &&
            lrc.chorusStartTimeMs in 2_000L until safeDurationMs
        ) {
            lrc.chorusStartTimeMs
        } else {
            detectedChorusMs
        }

        val preChorusClipStartMs = max(0L, resolvedChorusMs - 10_000L)
        val confidence = when {
            lrc?.chorusStartTimeMs != null -> 0.96f
            lrc != null -> 0.85f
            frames.size >= 400 -> 0.78f
            frames.size >= 150 -> 0.68f
            else -> 0.55f
        }

        return SongStructureAnalysis(
            introEndMs = resolvedIntroMs,
            chorusStartMs = resolvedChorusMs,
            preChorusClipStartMs = preChorusClipStartMs,
            durationMs = safeDurationMs,
            waveformPeaks = waveform,
            usedLrcTiming = lrc != null,
            confidence = confidence
        )
    }

    private fun detectIntroEndMs(frames: List<FrameFeatures>, durationMs: Long): Long {
        val scanFrames = min(frames.size, (MAX_INTRO_SCAN_MS / FRAME_MS).toInt())
        if (scanFrames < 10) return (durationMs * 0.25f).toLong().coerceAtLeast(1_000L)

        val maxRms = frames.take(scanFrames).maxOfOrNull { it.rms } ?: 0f
        if (maxRms <= 1e-4f) {
            return if (durationMs >= 45_000L) 12_000L else (durationMs * 0.25f).toLong()
        }

        // Skip leading silence (< 5% of peak)
        var musicStartIdx = 0
        while (musicStartIdx < scanFrames && frames[musicStartIdx].rms < maxRms * 0.05f) {
            musicStartIdx++
        }

        // Estimate instrumental baseline from the first 4 seconds after audio begins
        val baselineStart = musicStartIdx
        val baselineEnd = min(scanFrames, baselineStart + 40)
        val baselineSlice = frames.subList(baselineStart, max(baselineStart + 1, baselineEnd))
        val baseVocalRatio = baselineSlice.map { it.vocalRatio }.average().toFloat()
        val baseVocalRms = baselineSlice.map { it.vocalBandRms }.average().toFloat()
        val baseCentroid = baselineSlice.map { it.spectralCentroidHz }.average().toFloat()

        // Vocal presence score per 100ms frame
        val vocalScores = FloatArray(scanFrames) { idx ->
            val f = frames[idx]
            val ratioGain = ((f.vocalRatio - baseVocalRatio) / max(0.18f, 1f - baseVocalRatio)).coerceIn(0f, 1.5f)
            val vocalEnergyGain = (f.vocalBandRms - baseVocalRms) / max(0.05f, maxRms)
            val centroidInVocalBand = if (f.spectralCentroidHz in 500f..3_100f) 1f else 0.15f
            val centroidJump = ((f.spectralCentroidHz - baseCentroid) / 1_200f).coerceIn(0f, 1f)
            val zcrFactor = if (f.zcr in 0.02f..0.28f) 1f else 0.4f
            val energyGate = if (f.rms >= maxRms * 0.14f) 1f else 0f

            energyGate * (
                0.42f * ratioGain +
                    0.34f * vocalEnergyGain.coerceAtLeast(0f) +
                    0.14f * (centroidJump * centroidInVocalBand) +
                    0.10f * (f.vocalRatio.coerceIn(0f, 1f) * zcrFactor)
                )
        }

        // Smooth with 0.6s causal window and look for sustained onset after at least 3s (or 15% of short clips)
        val minSearchIdx = if (durationMs >= 45_000L) {
            max(baselineStart + 40, 60) // >= 6s
        } else {
            max(baselineStart + 20, (scanFrames * 0.15f).toInt())
        }
        val smoothWindow = 6
        val smoothed = FloatArray(scanFrames)
        for (i in 0 until scanFrames) {
            val wStart = max(0, i - smoothWindow + 1)
            var sum = 0f
            for (j in wStart..i) sum += vocalScores[j]
            smoothed[i] = sum / (i - wStart + 1)
        }

        val maxScore = (minSearchIdx until scanFrames).maxOfOrNull { smoothed[it] } ?: 0f
        var detectedMs: Long? = null
        if (maxScore > 0.22f) {
            val threshold = max(0.22f, maxScore * 0.56f)
            var consecutive = 0
            for (i in minSearchIdx until scanFrames) {
                if (smoothed[i] >= threshold) {
                    consecutive++
                    if (consecutive >= 5) { // sustained >= 0.5s
                        val onsetIdx = max(0, i - 4)
                        detectedMs = onsetIdx.toLong() * FRAME_MS
                        break
                    }
                } else {
                    consecutive = 0
                }
            }
        }

        val rawResult = detectedMs ?: if (durationMs >= 45_000L) 14_000L else (durationMs * 0.28f).toLong()
        return if (durationMs >= 45_000L) {
            rawResult.coerceIn(8_000L, 28_000L)
        } else {
            rawResult.coerceIn(
                min(4_000L, durationMs / 4),
                max(4_000L, (durationMs * 0.65f).toLong())
            )
        }
    }

    private fun detectChorusStartMs(
        frames: List<FrameFeatures>,
        durationMs: Long,
        introEndMs: Long
    ): Long {
        val framesPerSec = 1_000 / FRAME_MS // 10
        val secCount = frames.size / framesPerSec
        if (secCount < 12) {
            return (durationMs * 0.55f).toLong().coerceIn(introEndMs.coerceAtMost(durationMs), durationMs)
        }

        val secRms = FloatArray(secCount)
        val secVocal = FloatArray(secCount)
        val secCentroid = FloatArray(secCount)
        val secFlux = FloatArray(secCount)
        for (s in 0 until secCount) {
            var r = 0f
            var v = 0f
            var c = 0f
            var fx = 0f
            val base = s * framesPerSec
            for (k in 0 until framesPerSec) {
                val f = frames[base + k]
                r += f.rms
                v += f.vocalRatio
                c += f.spectralCentroidHz
                fx += f.spectralFlux
            }
            secRms[s] = r / framesPerSec
            secVocal[s] = v / framesPerSec
            secCentroid[s] = c / framesPerSec
            secFlux[s] = fx / framesPerSec
        }

        val maxSecRms = secRms.maxOrNull()?.coerceAtLeast(1e-4f) ?: 1e-4f
        val maxSecFlux = secFlux.maxOrNull()?.coerceAtLeast(1e-4f) ?: 1e-4f
        val maxSecCentroid = secCentroid.maxOrNull()?.coerceAtLeast(1f) ?: 1f

        val startSec = max((secCount * 0.20f).toInt(), (introEndMs / 1_000L).toInt())
            .coerceIn(0, (secCount - 5).coerceAtLeast(0))
        val endSec = (secCount * 0.75f).toInt().coerceIn(startSec + 1, (secCount - 4).coerceAtLeast(startSec + 1))

        val winLen = min(4, max(2, secCount / 10))
        val minSeparationSec = max(8, secCount / 6)

        var bestSec = startSec
        var bestScore = -1f

        for (s in startSec until endSec) {
            // 1) Window RMS energy (0..1)
            var energySum = 0f
            var fluxPeak = 0f
            for (k in 0 until winLen) {
                val idx = min(secCount - 1, s + k)
                energySum += secRms[idx] / maxSecRms
                if (k <= 1) {
                    fluxPeak = max(fluxPeak, secFlux[idx] / maxSecFlux)
                }
            }
            val normEnergy = energySum / winLen

            // 2) Self-similarity: find the best matching distant window (>= minSeparationSec away)
            var bestSim = 0f
            for (t in 0..(secCount - winLen)) {
                if (abs(t - s) < minSeparationSec) continue
                val sim = windowCosineSimilarity(
                    s, t, winLen, secRms, maxSecRms, secVocal, secCentroid, maxSecCentroid
                )
                if (sim > bestSim) bestSim = sim
            }

            // 3) Entry boost: prefer points where energy jumps sharply relative to preceding 3s
            val prevStart = max(0, s - 3)
            var prevEnergySum = 0f
            val prevCount = max(1, s - prevStart)
            for (p in prevStart until s) prevEnergySum += secRms[p] / maxSecRms
            val energyJump = (normEnergy - (prevEnergySum / prevCount)).coerceIn(0f, 1f)

            val score = 0.40f * normEnergy +
                0.20f * fluxPeak +
                0.15f * energyJump +
                0.25f * bestSim

            if (score > bestScore) {
                bestScore = score
                bestSec = s
            }
        }

        return (bestSec * 1_000L).coerceIn(
            min(introEndMs + 2_000L, durationMs),
            durationMs
        )
    }

    private fun windowCosineSimilarity(
        a: Int,
        b: Int,
        winLen: Int,
        secRms: FloatArray,
        maxRms: Float,
        secVocal: FloatArray,
        secCentroid: FloatArray,
        maxCentroid: Float
    ): Float {
        var dot = 0f
        var normA = 0f
        var normB = 0f
        for (k in 0 until winLen) {
            val ai = a + k
            val bi = b + k
            if (ai >= secRms.size || bi >= secRms.size) break
            val a0 = secRms[ai] / maxRms
            val a1 = secVocal[ai].coerceIn(0f, 1.2f)
            val a2 = secCentroid[ai] / maxCentroid
            val b0 = secRms[bi] / maxRms
            val b1 = secVocal[bi].coerceIn(0f, 1.2f)
            val b2 = secCentroid[bi] / maxCentroid
            dot += a0 * b0 + a1 * b1 + a2 * b2
            normA += a0 * a0 + a1 * a1 + a2 * a2
            normB += b0 * b0 + b1 * b1 + b2 * b2
        }
        val denom = sqrt(normA * normB)
        return if (denom > 1e-5f) (dot / denom).coerceIn(0f, 1f) else 0f
    }

    private fun buildWaveformPeaks(frames: List<FrameFeatures>, barCount: Int): List<Float> {
        if (frames.isEmpty() || barCount <= 0) return List(barCount.coerceAtLeast(1)) { 0.1f }
        val rawBars = FloatArray(barCount)
        val total = frames.size
        for (b in 0 until barCount) {
            val start = (b * total) / barCount
            val end = max(start + 1, ((b + 1) * total) / barCount).coerceAtMost(total)
            var sumRms = 0f
            var maxPeak = 0f
            for (i in start until end) {
                sumRms += frames[i].rms
                if (frames[i].peak > maxPeak) maxPeak = frames[i].peak
            }
            val avgRms = sumRms / (end - start)
            rawBars[b] = avgRms * 0.65f + maxPeak * 0.35f
        }
        val maxVal = rawBars.maxOrNull() ?: 0f
        if (maxVal <= 1e-4f) {
            return List(barCount) { 0.1f }
        }
        return rawBars.map { (it / maxVal).coerceIn(0.08f, 1f) }
    }

    private fun onePoleAlpha(cutoffHz: Double, sampleRate: Int): Double {
        val clampedCutoff = cutoffHz.coerceIn(20.0, sampleRate * 0.45)
        return 1.0 - exp(-2.0 * PI * clampedCutoff / sampleRate)
    }

    /**
     * انباشت‌کننده کم‌مصرف حافظه برای محاسبه ویژگی‌های فریم ۱۰۰ میلی‌ثانیه‌ای حین رمزگشایی.
     */
    private class StreamingFrameAccumulator(sampleRate: Int) {
        private var frameLen = max(1, (sampleRate * FRAME_MS) / 1_000)
        private var alphaLow = onePoleAlpha(VOCAL_LOW_HZ, sampleRate)
        private var alphaHigh = onePoleAlpha(VOCAL_HIGH_HZ, sampleRate)
        private var lowState = 0.0
        private var highLpState = 0.0
        private var prevVocalEnergy = 0.0
        private var prevTotalEnergy = 0.0
        private var prevSample = 0.0

        private var count = 0
        private var sumSq = 0.0
        private var lowSumSq = 0.0
        private var vocalSumSq = 0.0
        private var highSumSq = 0.0
        private var peakAbs = 0.0
        private var zeroCrossings = 0

        fun updateSampleRate(sampleRate: Int) {
            frameLen = max(1, (sampleRate * FRAME_MS) / 1_000)
            alphaLow = onePoleAlpha(VOCAL_LOW_HZ, sampleRate)
            alphaHigh = onePoleAlpha(VOCAL_HIGH_HZ, sampleRate)
        }

        fun pushSample(x: Double, outFrames: MutableList<FrameFeatures>) {
            val ax = abs(x)
            if (ax > peakAbs) peakAbs = ax
            sumSq += x * x

            lowState += alphaLow * (x - lowState)
            highLpState += alphaHigh * (x - highLpState)
            val low = lowState
            val vocal = highLpState - lowState
            val high = x - highLpState

            lowSumSq += low * low
            vocalSumSq += vocal * vocal
            highSumSq += high * high

            if (count > 0 && ((x >= 0.0 && prevSample < 0.0) || (x < 0.0 && prevSample >= 0.0))) {
                zeroCrossings++
            }
            prevSample = x
            count++

            if (count >= frameLen) {
                flush(outFrames)
            }
        }

        fun flush(outFrames: MutableList<FrameFeatures>) {
            if (count == 0) return
            val rms = sqrt(sumSq / count).toFloat()
            val lowRms = sqrt(lowSumSq / count).toFloat()
            val vocalRms = sqrt(vocalSumSq / count).toFloat()
            val highRms = sqrt(highSumSq / count).toFloat()
            val bandSum = lowRms + vocalRms + highRms + 1e-6f
            val vocalRatio = (vocalRms / (rms + 1e-6f)).coerceIn(0f, 1.5f)
            val zcr = zeroCrossings.toFloat() / max(1, count - 1)
            val centroidHz = (160f * lowRms + 1_650f * vocalRms + 5_200f * highRms) / bandSum
            val fluxTotal = max(0.0, rms.toDouble() - prevTotalEnergy)
            val fluxVocal = max(0.0, vocalRms.toDouble() - prevVocalEnergy)
            prevTotalEnergy = rms.toDouble()
            prevVocalEnergy = vocalRms.toDouble()

            outFrames += FrameFeatures(
                rms = rms,
                vocalBandRms = vocalRms,
                lowBandRms = lowRms,
                highBandRms = highRms,
                vocalRatio = vocalRatio,
                zcr = zcr,
                spectralCentroidHz = centroidHz,
                spectralFlux = (fluxTotal * 0.45 + fluxVocal * 0.55).toFloat(),
                peak = peakAbs.toFloat()
            )
            count = 0
            sumSq = 0.0
            lowSumSq = 0.0
            vocalSumSq = 0.0
            highSumSq = 0.0
            peakAbs = 0.0
            zeroCrossings = 0
        }
    }
}
