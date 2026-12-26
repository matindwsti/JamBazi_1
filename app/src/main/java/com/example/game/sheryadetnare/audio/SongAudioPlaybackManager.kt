package com.example.game.sheryadetnare.audio

import android.content.Context
import android.media.AudioAttributes
import android.media.MediaPlayer
import android.net.Uri
import android.os.Handler
import android.os.Looper

/**
 * مدیر پخش صوتی سبک مبتنی بر `MediaPlayer` اندروید با پشتیبانی از:
 * - فایل‌های محلی SAF (`content://`)
 * - استریم پیش‌نمایش آنلاین ۳۰ ثانیه‌ای (`https://...`)
 * - توقف خودکار دقیق در `cutoffMs` (مقدمه بی‌کلام / قبل از قسمت معروف)
 * - ادامه پخش از نقطه توقف برای بررسی جواب
 */
class SongAudioPlaybackManager(
    private val context: Context,
    private val onProgress: (positionMs: Long, durationMs: Long, isPlaying: Boolean) -> Unit,
    private val onCutoffReached: () -> Unit,
    private val onError: (messageFa: String) -> Unit
) {
    private val mainHandler = Handler(Looper.getMainLooper())
    private var mediaPlayer: MediaPlayer? = null
    private var preparedSource: String? = null
    private var isPrepared = false
    private var activeCutoffMs: Long? = null
    private var notifyCutoffEnabled = false
    private var pendingStartMs: Long = 0L
    private var pendingAutoPlay = false

    private val progressTicker = object : Runnable {
        override fun run() {
            val mp = mediaPlayer ?: return
            if (!isPrepared) return
            val pos = try {
                mp.currentPosition.toLong().coerceAtLeast(0L)
            } catch (_: Throwable) {
                0L
            }
            val dur = try {
                mp.duration.toLong().coerceAtLeast(1L)
            } catch (_: Throwable) {
                1L
            }
            val playing = try {
                mp.isPlaying
            } catch (_: Throwable) {
                false
            }
            onProgress(pos, dur, playing)

            val cutoff = activeCutoffMs
            if (playing && notifyCutoffEnabled && cutoff != null && pos >= cutoff) {
                try {
                    mp.pause()
                } catch (_: Throwable) {
                }
                notifyCutoffEnabled = false
                onProgress(cutoff, dur, false)
                onCutoffReached()
                return
            }

            if (playing) {
                mainHandler.postDelayed(this, 60L)
            }
        }
    }

    fun playClip(
        track: SongTrackItem,
        startMs: Long,
        cutoffMs: Long?,
        stopAtCutoff: Boolean = true
    ) {
        activeCutoffMs = cutoffMs
        notifyCutoffEnabled = stopAtCutoff && cutoffMs != null
        pendingStartMs = startMs.coerceAtLeast(0L)
        pendingAutoPlay = true

        val source = track.audioUriOrUrl
        if (mediaPlayer != null && preparedSource == source && isPrepared) {
            seekAndStart(pendingStartMs)
            return
        }

        release()
        preparedSource = source
        isPrepared = false

        val mp = MediaPlayer().apply {
            setAudioAttributes(
                AudioAttributes.Builder()
                    .setContentType(AudioAttributes.CONTENT_TYPE_MUSIC)
                    .setUsage(AudioAttributes.USAGE_GAME)
                    .build()
            )
            setOnPreparedListener { player ->
                if (player !== mediaPlayer) return@setOnPreparedListener
                isPrepared = true
                if (pendingAutoPlay) {
                    seekAndStart(pendingStartMs)
                }
            }
            setOnCompletionListener { player ->
                if (player !== mediaPlayer) return@setOnCompletionListener
                mainHandler.removeCallbacks(progressTicker)
                val dur = try {
                    player.duration.toLong().coerceAtLeast(1L)
                } catch (_: Throwable) {
                    1L
                }
                onProgress(dur, dur, false)
                if (notifyCutoffEnabled) {
                    notifyCutoffEnabled = false
                    onCutoffReached()
                }
            }
            setOnErrorListener { player, _, _ ->
                if (player !== mediaPlayer) return@setOnErrorListener true
                mainHandler.removeCallbacks(progressTicker)
                isPrepared = false
                onError(
                    if (track.sourceType == SongSourceType.ONLINE_PREVIEW) {
                        "پخش آنلاین انجام نشد. اتصال اینترنت را بررسی کنید."
                    } else {
                        "پخش این فایل صوتی با خطا مواجه شد."
                    }
                )
                true
            }
        }
        mediaPlayer = mp

        try {
            if (track.sourceType == SongSourceType.LOCAL_DEVICE) {
                mp.setDataSource(context, Uri.parse(source))
            } else {
                mp.setDataSource(source)
            }
            mp.prepareAsync()
        } catch (_: Throwable) {
            release()
            onError(
                if (track.sourceType == SongSourceType.ONLINE_PREVIEW) {
                    "دسترسی به فایل پیش‌نمایش آنلاین ممکن نیست."
                } else {
                    "فایل صوتی قابل خواندن نیست."
                }
            )
        }
    }

    /**
     * ادامه پخش از لحظه توقف هوشمند (برای بررسی پاسخ در حالت مقدمه بی‌کلام و قبل از اوج).
     */
    fun continueFromPosition(positionMs: Long, track: SongTrackItem) {
        playClip(
            track = track,
            startMs = positionMs.coerceAtLeast(0L),
            cutoffMs = null,
            stopAtCutoff = false
        )
    }

    fun pause() {
        mainHandler.removeCallbacks(progressTicker)
        pendingAutoPlay = false
        try {
            val mp = mediaPlayer
            if (mp != null && isPrepared && mp.isPlaying) {
                mp.pause()
                onProgress(mp.currentPosition.toLong(), mp.duration.toLong().coerceAtLeast(1L), false)
            }
        } catch (_: Throwable) {
        }
    }

    fun release() {
        mainHandler.removeCallbacks(progressTicker)
        pendingAutoPlay = false
        isPrepared = false
        preparedSource = null
        val old = mediaPlayer
        mediaPlayer = null
        if (old != null) {
            try {
                old.stop()
            } catch (_: Throwable) {
            }
            try {
                old.reset()
            } catch (_: Throwable) {
            }
            try {
                old.release()
            } catch (_: Throwable) {
            }
        }
    }

    private fun seekAndStart(targetMs: Long) {
        val mp = mediaPlayer ?: return
        try {
            val dur = mp.duration.toLong().coerceAtLeast(1L)
            val safePos = targetMs.coerceIn(0L, (dur - 250L).coerceAtLeast(0L))
            mp.seekTo(safePos.toInt())
            mp.start()
            mainHandler.removeCallbacks(progressTicker)
            mainHandler.post(progressTicker)
        } catch (_: Throwable) {
            onError("خطا در شروع پخش صدا.")
        }
    }
}
