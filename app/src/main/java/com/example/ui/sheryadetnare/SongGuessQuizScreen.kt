package com.example.ui.sheryadetnare

import android.content.Intent
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.AudioFile
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.CloudOff
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material.icons.filled.ErrorOutline
import androidx.compose.material.icons.filled.FolderOpen
import androidx.compose.material.icons.filled.LibraryMusic
import androidx.compose.material.icons.filled.Lyrics
import androidx.compose.material.icons.filled.MusicNote
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Public
import androidx.compose.material.icons.filled.Remove
import androidx.compose.material.icons.filled.Replay
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.SkipNext
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.zIndex
import com.example.core.util.PersianDigits
import com.example.game.sheryadetnare.audio.LocalMusicScanner
import com.example.game.sheryadetnare.audio.LrcLyricsParser
import com.example.game.sheryadetnare.audio.OnlineSearchResult
import com.example.game.sheryadetnare.audio.OnlineSongPreviewClient
import com.example.game.sheryadetnare.audio.SongAudioPlaybackManager
import com.example.game.sheryadetnare.audio.SongChallengeMode
import com.example.game.sheryadetnare.audio.SongGuessGameController
import com.example.game.sheryadetnare.audio.SongPlayStyle
import com.example.game.sheryadetnare.audio.SongPresetCategory
import com.example.game.sheryadetnare.audio.SongQuizPhase
import com.example.game.sheryadetnare.audio.SongQuizState
import com.example.game.sheryadetnare.audio.SongSourceType
import com.example.game.sheryadetnare.audio.SongStructureAnalyzer
import com.example.game.sheryadetnare.audio.SongTrackItem
import com.example.ui.motion.ConfettiCannonOverlay
import com.example.ui.motion.GameSfxCue
import com.example.ui.motion.GameSfxSynthesizer
import com.example.ui.motion.PulsingUrgentTimerBar
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/**
 * صفحه کامل حالت‌های ۲ و ۳ «شعر یادت نره»:
 * - حالت ۲: حدس آهنگ از حافظه گوشی (آفلاین + تحلیل هوشمند صوتی مقدمه و قسمت معروف + پشتیبانی `.lrc`)
 * - حالت ۳: حدس آهنگ آنلاین (پخش ۳۰ ثانیه‌ای از iTunes / Deezer با مدیریت خطای آفلاین)
 */
@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun SongGuessQuizScreen(
    initialSourceType: SongSourceType,
    initialHostPlayerName: String = "شما",
    onExit: () -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    var sourceType by remember(initialSourceType) { mutableStateOf(initialSourceType) }
    var selectedMode by remember { mutableStateOf(SongChallengeMode.MIXED) }
    var playStyle by remember { mutableStateOf(SongPlayStyle.PARTY_JUDGE) }
    var playerCount by remember { mutableIntStateOf(2) }
    val playerNames = remember {
        mutableStateListOf(
            initialHostPlayerName.ifBlank { "بازیکن ۱" },
            "بازیکن ۲",
            "بازیکن ۳",
            "بازیکن ۴",
            "بازیکن ۵",
            "بازیکن ۶"
        )
    }

    var localTracks by remember { mutableStateOf<List<SongTrackItem>>(emptyList()) }
    var onlineTracks by remember { mutableStateOf<List<SongTrackItem>>(emptyList()) }
    var onlineProviderLabel by remember { mutableStateOf<String?>(null) }
    var searchQuery by remember { mutableStateOf("") }
    var activePreset by remember { mutableStateOf<SongPresetCategory?>(null) }
    var isLoading by remember { mutableStateOf(false) }
    var isAnalyzingLocal by remember { mutableStateOf(false) }
    var analysisProgressText by remember { mutableStateOf("") }
    var statusErrorFa by remember { mutableStateOf<String?>(null) }
    var statusErrorEn by remember { mutableStateOf<String?>(null) }

    var activeController by remember { mutableStateOf<SongGuessGameController?>(null) }
    var quizState by remember { mutableStateOf<SongQuizState?>(null) }

    var playbackPosMs by remember { mutableLongStateOf(0L) }
    var playbackIsPlaying by remember { mutableStateOf(false) }
    var guessRemainingSec by remember { mutableIntStateOf(SongGuessGameController.DEFAULT_GUESS_TIMEOUT_SEC) }
    var isPlayingContinuation by remember { mutableStateOf(false) }

    val playbackManager = remember(context) {
        SongAudioPlaybackManager(
            context = context.applicationContext,
            onProgress = { pos, _, playing ->
                playbackPosMs = pos
                playbackIsPlaying = playing
            },
            onCutoffReached = {
                playbackIsPlaying = false
                activeController?.onClipCutoffReached()
                quizState = activeController?.state
            },
            onError = { msg ->
                playbackIsPlaying = false
                statusErrorFa = msg
            }
        )
    }

    DisposableEffect(playbackManager) {
        onDispose { playbackManager.release() }
    }

    // Countdown timer while waiting for guess
    LaunchedEffect(quizState?.phase, quizState?.currentRound?.roundNumber) {
        val st = quizState ?: return@LaunchedEffect
        if (st.phase == SongQuizPhase.WAITING_GUESS) {
            guessRemainingSec = st.turnDurationSec
            while (guessRemainingSec > 0 && quizState?.phase == SongQuizPhase.WAITING_GUESS) {
                delay(1_000L)
                if (quizState?.phase == SongQuizPhase.WAITING_GUESS) {
                    guessRemainingSec--
                }
            }
            if (guessRemainingSec == 0 && quizState?.phase == SongQuizPhase.WAITING_GUESS) {
                activeController?.onGuessTimeout()
                quizState = activeController?.state
            }
        } else if (st.phase == SongQuizPhase.FINISHED) {
            GameSfxSynthesizer.play(GameSfxCue.VICTORY_FANFARE)
        }
    }

    fun startRoundPlayback(roundState: SongQuizState) {
        val r = roundState.currentRound
        statusErrorFa = null
        statusErrorEn = null
        isPlayingContinuation = false
        playbackPosMs = r.clipStartMs
        playbackManager.playClip(
            track = r.track,
            startMs = r.clipStartMs,
            cutoffMs = r.cutoffMs,
            stopAtCutoff = true
        )
    }

    fun runLocalAnalysis(rawTracks: List<SongTrackItem>) {
        if (rawTracks.isEmpty()) {
            statusErrorFa = "هیچ فایل صوتی معتبری در این انتخاب پیدا نشد."
            statusErrorEn = "No valid audio files found in this selection."
            return
        }
        statusErrorFa = null
        statusErrorEn = null
        localTracks = rawTracks
        isAnalyzingLocal = true
        scope.launch {
            val analyzed = rawTracks.mapIndexed { idx, track ->
                analysisProgressText = "تحلیل هوشمند آهنگ ${PersianDigits.format(idx + 1)} از ${PersianDigits.format(rawTracks.size)}: ${track.title}"
                val analysis = withContext(Dispatchers.Default) {
                    SongStructureAnalyzer.analyzeUri(
                        context = context.applicationContext,
                        uri = android.net.Uri.parse(track.audioUriOrUrl),
                        knownDurationMs = track.durationMs,
                        lrc = track.parsedLrc
                    )
                }
                track.copy(analysis = analysis)
            }
            localTracks = analyzed
            isAnalyzingLocal = false
            analysisProgressText = ""
        }
    }

    fun performOnlineSearch(query: String, preset: SongPresetCategory? = null) {
        activePreset = preset
        statusErrorFa = null
        statusErrorEn = null
        isLoading = true
        scope.launch {
            when (val res = OnlineSongPreviewClient.search(query)) {
                is OnlineSearchResult.Success -> {
                    onlineTracks = res.tracks
                    onlineProviderLabel = res.providerName
                }
                is OnlineSearchResult.OfflineOrError -> {
                    onlineTracks = emptyList()
                    onlineProviderLabel = null
                    statusErrorFa = res.messageFa
                    statusErrorEn = res.messageEn
                }
            }
            isLoading = false
        }
    }

    val pickAudioFilesLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenMultipleDocuments()
    ) { uris ->
        if (uris.isNotEmpty()) {
            uris.forEach { uri ->
                try {
                    context.contentResolver.takePersistableUriPermission(
                        uri,
                        Intent.FLAG_GRANT_READ_URI_PERMISSION
                    )
                } catch (_: Throwable) {
                }
            }
            isLoading = true
            scope.launch {
                val scanned = withContext(Dispatchers.IO) {
                    LocalMusicScanner.scanPickedAudioUris(context.applicationContext, uris)
                }
                isLoading = false
                runLocalAnalysis(scanned)
            }
        }
    }

    val pickFolderLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocumentTree()
    ) { treeUri ->
        if (treeUri != null) {
            try {
                context.contentResolver.takePersistableUriPermission(
                    treeUri,
                    Intent.FLAG_GRANT_READ_URI_PERMISSION
                )
            } catch (_: Throwable) {
            }
            isLoading = true
            scope.launch {
                val scanned = withContext(Dispatchers.IO) {
                    LocalMusicScanner.scanFolderTree(context.applicationContext, treeUri)
                }
                isLoading = false
                runLocalAnalysis(scanned)
            }
        }
    }

    val pickManualLrcLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { lrcUri ->
        if (lrcUri != null && localTracks.isNotEmpty()) {
            scope.launch {
                val text = withContext(Dispatchers.IO) {
                    LocalMusicScanner.readLrcText(context.applicationContext, lrcUri)
                }
                val parsed = text?.let { LrcLyricsParser.parse(it) }
                if (parsed == null) {
                    statusErrorFa = "فایل `.lrc` انتخاب‌شده معتبر نبود یا متنی نداشت."
                    statusErrorEn = "The selected .lrc file is empty or invalid."
                } else {
                    // Attach to the most recently added track without LRC (or first track)
                    val targetIdx = localTracks.indexOfFirst { it.parsedLrc == null }.takeIf { it >= 0 } ?: 0
                    val target = localTracks[targetIdx]
                    val updatedAnalysis = withContext(Dispatchers.Default) {
                        SongStructureAnalyzer.analyzeUri(
                            context = context.applicationContext,
                            uri = android.net.Uri.parse(target.audioUriOrUrl),
                            knownDurationMs = target.durationMs,
                            lrc = parsed
                        )
                    }
                    localTracks = localTracks.toMutableList().also {
                        it[targetIdx] = target.copy(
                            lrcUriString = lrcUri.toString(),
                            parsedLrc = parsed,
                            analysis = updatedAnalysis
                        )
                    }
                    statusErrorFa = null
                    statusErrorEn = null
                }
            }
        }
    }

    val handleBack: () -> Unit = {
        if (quizState != null) {
            playbackManager.pause()
            activeController = null
            quizState = null
        } else {
            playbackManager.release()
            onExit()
        }
    }
    BackHandler(onBack = handleBack)

    val activeTrackList = if (sourceType == SongSourceType.LOCAL_DEVICE) localTracks else onlineTracks

    Scaffold(
        modifier = modifier
            .fillMaxSize()
            .testTag("song_guess_screen"),
        containerColor = MaterialTheme.colorScheme.background,
        contentWindowInsets = WindowInsets.safeDrawing,
        topBar = {
            TopAppBar(
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.background
                ),
                title = {
                    Column {
                        Text(
                            text = if (quizState == null) "حدس آهنگ — شعر یادت نره" else quizState!!.currentRound.challengeMode.labelFa,
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = sourceType.labelFa,
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                },
                navigationIcon = {
                    IconButton(
                        onClick = handleBack,
                        modifier = Modifier
                            .size(48.dp)
                            .testTag("song_guess_back_button")
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = "بازگشت"
                        )
                    }
                }
            )
        }
    ) { innerPadding ->
        val currentQuiz = quizState
        if (currentQuiz == null) {
            // Setup & Music Loader Screen
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 16.dp, vertical = 10.dp)
                    .navigationBarsPadding(),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                // Source switcher (Offline Local vs Online 30s Preview)
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    FilterChip(
                        selected = sourceType == SongSourceType.LOCAL_DEVICE,
                        onClick = {
                            sourceType = SongSourceType.LOCAL_DEVICE
                            statusErrorFa = null
                            statusErrorEn = null
                        },
                        leadingIcon = {
                            Icon(Icons.Filled.LibraryMusic, contentDescription = null, modifier = Modifier.size(18.dp))
                        },
                        label = { Text("حافظه گوشی (آفلاین)", maxLines = 1) },
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 48.dp)
                            .testTag("song_source_local_chip")
                    )
                    FilterChip(
                        selected = sourceType == SongSourceType.ONLINE_PREVIEW,
                        onClick = {
                            sourceType = SongSourceType.ONLINE_PREVIEW
                            statusErrorFa = null
                            statusErrorEn = null
                        },
                        leadingIcon = {
                            Icon(Icons.Filled.Public, contentDescription = null, modifier = Modifier.size(18.dp))
                        },
                        label = { Text("آنلاین ۳۰ ثانیه‌ای", maxLines = 1) },
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 48.dp)
                            .testTag("song_source_online_chip")
                    )
                }

                // Source-specific loader card
                if (sourceType == SongSourceType.LOCAL_DEVICE) {
                    Surface(
                        shape = RoundedCornerShape(18.dp),
                        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f),
                        border = BorderStroke(1.dp, VinylTurquoise.copy(alpha = 0.4f))
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(14.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Text(
                                text = "انتخاب موسیقی از حافظه گوشی (۱۰۰٪ آفلاین)",
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = "هوش صوتی داخلی مقدمه بی‌کلام و اوج (قسمت معروف) آهنگ را به‌صورت آفلاین شناسایی می‌کند. در صورت وجود فایل `.lrc` هم‌نام، متن دقیق نیز خوانده می‌شود.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Button(
                                    onClick = {
                                        pickAudioFilesLauncher.launch(arrayOf("audio/*"))
                                    },
                                    modifier = Modifier
                                        .weight(1f)
                                        .heightIn(min = 48.dp)
                                        .testTag("song_pick_files_button")
                                ) {
                                    Icon(Icons.Filled.AudioFile, contentDescription = null, modifier = Modifier.size(18.dp))
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text("انتخاب آهنگ‌ها", maxLines = 1)
                                }
                                OutlinedButton(
                                    onClick = { pickFolderLauncher.launch(null) },
                                    modifier = Modifier
                                        .weight(1f)
                                        .heightIn(min = 48.dp)
                                        .testTag("song_pick_folder_button")
                                ) {
                                    Icon(Icons.Filled.FolderOpen, contentDescription = null, modifier = Modifier.size(18.dp))
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text("انتخاب پوشه", maxLines = 1)
                                }
                            }
                            if (localTracks.isNotEmpty()) {
                                OutlinedButton(
                                    onClick = { pickManualLrcLauncher.launch(arrayOf("*/*")) },
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .heightIn(min = 44.dp)
                                ) {
                                    Icon(Icons.Filled.Lyrics, contentDescription = null, modifier = Modifier.size(16.dp))
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text("افزودن فایل متن همگام (.lrc) دستی")
                                }
                            }
                        }
                    }
                } else {
                    Surface(
                        shape = RoundedCornerShape(18.dp),
                        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f),
                        border = BorderStroke(1.dp, VinylGold.copy(alpha = 0.5f))
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(14.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Text(
                                text = "جستجوی آنلاین پیش‌نمایش ۳۰ ثانیه‌ای",
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = "پیشنهادهای آماده فارسی را انتخاب کنید یا نام خواننده و آهنگ را جستجو نمایید (نیازمند اینترنت؛ منبع: iTunes / Deezer).",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            FlowRow(
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                                verticalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                SongPresetCategory.entries.forEach { preset ->
                                    FilterChip(
                                        selected = activePreset == preset,
                                        onClick = {
                                            searchQuery = preset.labelFa
                                            performOnlineSearch(preset.query, preset)
                                        },
                                        label = { Text(preset.labelFa, maxLines = 1) },
                                        modifier = Modifier
                                            .heightIn(min = 44.dp)
                                            .testTag("song_online_preset_${preset.id}")
                                    )
                                }
                            }
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                OutlinedTextField(
                                    value = searchQuery,
                                    onValueChange = { searchQuery = it },
                                    singleLine = true,
                                    label = { Text("نام خواننده یا آهنگ") },
                                    modifier = Modifier
                                        .weight(1f)
                                        .testTag("song_online_search_input")
                                )
                                Button(
                                    onClick = { performOnlineSearch(searchQuery) },
                                    enabled = !isLoading && searchQuery.isNotBlank(),
                                    modifier = Modifier
                                        .heightIn(min = 52.dp)
                                        .testTag("song_online_search_button")
                                ) {
                                    Icon(Icons.Filled.Search, contentDescription = "جستجو")
                                }
                            }
                            if (onlineProviderLabel != null) {
                                Text(
                                    text = "منبع نتایج: $onlineProviderLabel",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = VinylTurquoise
                                )
                            }
                        }
                    }
                }

                // Loading / Analyzing progress
                if (isLoading || isAnalyzingLocal) {
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.7f)
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(12.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                CircularProgressIndicator(modifier = Modifier.size(20.dp), strokeWidth = 2.dp)
                                Text(
                                    text = if (isAnalyzingLocal) {
                                        analysisProgressText.ifEmpty { "در حال تحلیل هوشمند ساختار آهنگ..." }
                                    } else {
                                        "در حال بارگذاری آهنگ‌ها..."
                                    },
                                    style = MaterialTheme.typography.bodySmall,
                                    fontWeight = FontWeight.Medium
                                )
                            }
                            LinearProgressIndicator(modifier = Modifier.fillMaxWidth())
                        }
                    }
                }

                // Graceful bilingual error banner (never crashes offline!)
                if (!statusErrorFa.isNullOrBlank()) {
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = MaterialTheme.colorScheme.errorContainer,
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.error.copy(alpha = 0.4f))
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(12.dp),
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                imageVector = Icons.Filled.CloudOff,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.error
                            )
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = statusErrorFa.orEmpty(),
                                    style = MaterialTheme.typography.bodySmall,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.onErrorContainer
                                )
                                if (!statusErrorEn.isNullOrBlank()) {
                                    Text(
                                        text = statusErrorEn.orEmpty(),
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onErrorContainer.copy(alpha = 0.8f)
                                    )
                                }
                            }
                        }
                    }
                }

                // Track pool summary
                if (activeTrackList.isNotEmpty()) {
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = MaterialTheme.colorScheme.surface,
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(12.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Text(
                                text = "${PersianDigits.format(activeTrackList.size)} آهنگ آماده برای مسابقه",
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.Bold,
                                color = VinylTurquoise
                            )
                            activeTrackList.take(5).forEach { track ->
                                val a = track.analysis
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = track.title,
                                            style = MaterialTheme.typography.bodySmall,
                                            fontWeight = FontWeight.Bold,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        Text(
                                            text = track.artist,
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                    if (track.parsedLrc != null) {
                                        Surface(
                                            shape = RoundedCornerShape(6.dp),
                                            color = VinylEmerald.copy(alpha = 0.16f)
                                        ) {
                                            Text(
                                                text = "LRC",
                                                style = MaterialTheme.typography.labelSmall,
                                                fontWeight = FontWeight.Bold,
                                                color = VinylEmerald,
                                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                            )
                                        }
                                    } else if (a != null) {
                                        Text(
                                            text = "مقدمه ${formatTimeMsFa(a.introEndMs)}",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                }
                            }
                            if (activeTrackList.size > 5) {
                                Text(
                                    text = "و ${PersianDigits.format(activeTrackList.size - 5)} آهنگ دیگر...",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                }

                // 4 Challenge Modes + Mixed
                Text(
                    text = "انتخاب نوع چالش (Challenge Mode)",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.primary
                )
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    SongChallengeMode.entries.forEach { mode ->
                        FilterChip(
                            selected = selectedMode == mode,
                            onClick = { selectedMode = mode },
                            label = { Text(mode.labelFa, maxLines = 1) },
                            modifier = Modifier
                                .heightIn(min = 48.dp)
                                .testTag("song_challenge_${mode.wireCode}_chip")
                        )
                    }
                }
                Text(
                    text = selectedMode.shortDescriptionFa,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )

                // Play Style (4-option quiz vs Party judge)
                Text(
                    text = "شیوه امتیازدهی",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.primary
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    SongPlayStyle.entries.forEach { style ->
                        FilterChip(
                            selected = playStyle == style,
                            onClick = { playStyle = style },
                            label = { Text(style.labelFa, maxLines = 1) },
                            modifier = Modifier
                                .weight(1f)
                                .heightIn(min = 48.dp)
                                .testTag("song_play_style_${style.name.lowercase()}_chip")
                        )
                    }
                }

                // Player count stepper
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "تعداد بازیکنان",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.primary
                    )
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        IconButton(
                            onClick = { if (playerCount > 1) playerCount-- },
                            modifier = Modifier.size(44.dp)
                        ) {
                            Icon(Icons.Filled.Remove, contentDescription = "کم کردن بازیکن")
                        }
                        Text(
                            text = "${PersianDigits.format(playerCount)} نفر",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.padding(horizontal = 8.dp)
                        )
                        IconButton(
                            onClick = { if (playerCount < 6) playerCount++ },
                            modifier = Modifier.size(44.dp)
                        ) {
                            Icon(Icons.Filled.Add, contentDescription = "افزودن بازیکن")
                        }
                    }
                }

                // Start Quiz Button
                Button(
                    onClick = {
                        val controller = SongGuessGameController(
                            trackPool = activeTrackList,
                            selectedMode = selectedMode,
                            playStyle = playStyle,
                            playerNames = playerNames.take(playerCount),
                            maxRounds = minOf(8, activeTrackList.size.coerceAtLeast(1))
                        )
                        activeController = controller
                        val st = controller.state
                        quizState = st
                        startRoundPlayback(st)
                    },
                    enabled = activeTrackList.isNotEmpty() && !isAnalyzingLocal && !isLoading,
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 54.dp)
                        .testTag("song_start_quiz_button"),
                    shape = RoundedCornerShape(16.dp)
                ) {
                    Icon(Icons.Filled.PlayArrow, contentDescription = null, modifier = Modifier.size(22.dp))
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = if (activeTrackList.isEmpty()) {
                            "ابتدا حداقل یک آهنگ انتخاب یا جستجو کنید"
                        } else {
                            "شروع مسابقه حدس آهنگ"
                        },
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold
                    )
                }
            }
        } else {
            // Active Gameplay or Final Scoreboard
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
            ) {
                if (currentQuiz.phase == SongQuizPhase.FINISHED) {
                    SongQuizFinishedView(
                        state = currentQuiz,
                        onPlayAgain = {
                            val c = activeController ?: return@SongQuizFinishedView
                            c.restart()
                            val st = c.state
                            quizState = st
                            startRoundPlayback(st)
                        },
                        onExit = {
                            playbackManager.release()
                            activeController = null
                            quizState = null
                        }
                    )
                    ConfettiCannonOverlay(
                        active = true,
                        modifier = Modifier
                            .fillMaxSize()
                            .zIndex(5f)
                    )
                } else {
                    val round = currentQuiz.currentRound
                    val isRevealed = currentQuiz.phase == SongQuizPhase.REVEAL
                    val isCutoffMode = round.challengeMode == SongChallengeMode.INTRO_FIRST_LINE ||
                        round.challengeMode == SongChallengeMode.PRE_CHORUS_HOOK
                    val remainingToCutoffMs = (round.cutoffMs - playbackPosMs).coerceAtLeast(0L)

                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .verticalScroll(rememberScrollState())
                            .padding(horizontal = 14.dp, vertical = 8.dp)
                            .navigationBarsPadding(),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        // Top scoreboard strip
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            currentQuiz.players.forEachIndexed { idx, p ->
                                val isActive = idx == currentQuiz.activePlayerIndex
                                Surface(
                                    shape = RoundedCornerShape(12.dp),
                                    color = if (isActive) VinylDark else MaterialTheme.colorScheme.surface,
                                    border = BorderStroke(
                                        width = if (isActive) 1.6.dp else 1.dp,
                                        color = if (isActive) VinylGold else MaterialTheme.colorScheme.outlineVariant
                                    )
                                ) {
                                    Column(
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                                    ) {
                                        Text(
                                            text = p.displayName,
                                            style = MaterialTheme.typography.labelMedium,
                                            fontWeight = FontWeight.Bold,
                                            color = if (isActive) Color.White else MaterialTheme.colorScheme.onSurface
                                        )
                                        Text(
                                            text = "${PersianDigits.format(p.score)} امتیاز",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = if (isActive) VinylGoldLight else VinylTurquoise
                                        )
                                    }
                                }
                            }
                        }

                        // Round banner
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.85f),
                            border = BorderStroke(1.dp, VinylGold.copy(alpha = 0.5f))
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 12.dp, vertical = 8.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = "دور ${PersianDigits.format(round.roundNumber)} از ${PersianDigits.format(round.totalRounds)}",
                                    style = MaterialTheme.typography.labelLarge,
                                    fontWeight = FontWeight.Bold
                                )
                                Text(
                                    text = round.challengeMode.labelFa,
                                    style = MaterialTheme.typography.labelMedium,
                                    color = MaterialTheme.colorScheme.primary,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }

                        if (currentQuiz.phase == SongQuizPhase.WAITING_GUESS) {
                            PulsingUrgentTimerBar(
                                remainingSeconds = guessRemainingSec,
                                totalSeconds = currentQuiz.turnDurationSec
                            )
                        }

                        // Spinning vinyl disc + Countdown ring
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceEvenly,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            SpinningVinylDiscCard(
                                track = round.track,
                                isPlaying = playbackIsPlaying,
                                revealAlbumArt = isRevealed
                            )
                            Column(
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                CutoffCountdownRing(
                                    remainingToCutoffMs = if (isPlayingContinuation) 0L else remainingToCutoffMs,
                                    clipDurationMs = round.clipDurationMs,
                                    isPlaying = playbackIsPlaying,
                                    isPausedAtCutoff = currentQuiz.phase == SongQuizPhase.WAITING_GUESS
                                )
                                PlaybackControlChipRow(
                                    isPlaying = playbackIsPlaying,
                                    onPlayPause = {
                                        if (playbackIsPlaying) {
                                            playbackManager.pause()
                                        } else if (isPlayingContinuation || isRevealed) {
                                            playbackManager.continueFromPosition(playbackPosMs, round.track)
                                        } else {
                                            playbackManager.playClip(
                                                track = round.track,
                                                startMs = round.clipStartMs,
                                                cutoffMs = round.cutoffMs,
                                                stopAtCutoff = true
                                            )
                                        }
                                    },
                                    onReplayClip = {
                                        isPlayingContinuation = false
                                        activeController?.replayClip()
                                        quizState = activeController?.state
                                        playbackManager.playClip(
                                            track = round.track,
                                            startMs = round.clipStartMs,
                                            cutoffMs = round.cutoffMs,
                                            stopAtCutoff = true
                                        )
                                    }
                                )
                            }
                        }

                        // Interactive 48-bar waveform with Host DJ smart trim controls
                        InteractiveWaveformTrimBar(
                            analysis = round.analysis,
                            currentPositionMs = playbackPosMs,
                            clipStartMs = round.clipStartMs,
                            cutoffMs = round.cutoffMs,
                            isPlaying = playbackIsPlaying,
                            onNudgeCutoffMs = { delta ->
                                activeController?.nudgeCutoffMs(delta)
                                quizState = activeController?.state
                            },
                            onSetCutoffFraction = { frac ->
                                activeController?.setCutoffFraction(frac)
                                quizState = activeController?.state
                            }
                        )

                        // Card3DFlip Mystery / Reveal Card
                        SongAnswerRevealFlipCard(
                            isRevealed = isRevealed,
                            track = round.track,
                            promptLineFa = round.promptLineFa,
                            revealLyricLine = round.revealLyricLine
                        )

                        // Phase-specific interaction buttons
                        if (!isRevealed) {
                            if (isCutoffMode) {
                                // Core Intro -> First Line / Pre-Chorus -> Hook reveal action
                                Button(
                                    onClick = {
                                        isPlayingContinuation = true
                                        activeController?.revealAnswerForVerification()
                                        quizState = activeController?.state
                                        playbackManager.continueFromPosition(round.cutoffMs, round.track)
                                    },
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .heightIn(min = 54.dp)
                                        .testTag("song_continue_and_reveal_button"),
                                    colors = ButtonDefaults.buttonColors(containerColor = VinylGold, contentColor = VinylDark),
                                    shape = RoundedCornerShape(14.dp)
                                ) {
                                    Icon(Icons.Filled.PlayArrow, contentDescription = null)
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Text(
                                        text = if (round.challengeMode == SongChallengeMode.INTRO_FIRST_LINE) {
                                            "پخش ادامه و بررسی جواب"
                                        } else {
                                            "ادامه آهنگ"
                                        },
                                        style = MaterialTheme.typography.titleSmall,
                                        fontWeight = FontWeight.ExtraBold
                                    )
                                }
                            } else if (round.playStyle == SongPlayStyle.MULTIPLE_CHOICE) {
                                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                    round.options.forEachIndexed { idx, label ->
                                        OutlinedButton(
                                            onClick = {
                                                val ok = activeController?.submitMultipleChoice(idx) ?: false
                                                quizState = activeController?.state
                                                playbackManager.pause()
                                                GameSfxSynthesizer.play(
                                                    if (ok) GameSfxCue.COIN_GAIN else GameSfxCue.COIN_PAY
                                                )
                                            },
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .heightIn(min = 50.dp)
                                                .testTag("song_option_$idx"),
                                            shape = RoundedCornerShape(12.dp)
                                        ) {
                                            Text(
                                                text = label,
                                                style = MaterialTheme.typography.bodyMedium,
                                                fontWeight = FontWeight.Bold,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                        }
                                    }
                                }
                            } else {
                                // Party judge mode
                                Button(
                                    onClick = {
                                        isPlayingContinuation = true
                                        activeController?.revealAnswerForVerification()
                                        quizState = activeController?.state
                                        playbackManager.continueFromPosition(round.cutoffMs, round.track)
                                    },
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .heightIn(min = 52.dp)
                                        .testTag("song_reveal_answer_button"),
                                    shape = RoundedCornerShape(14.dp)
                                ) {
                                    Icon(Icons.Filled.CheckCircle, contentDescription = null)
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Text("نمایش جواب و داوری میزبان")
                                }
                            }
                        } else {
                            // Revealed: Show result or host judge scoring buttons
                            if (round.awardedPlayerId == null && round.answeredCorrectly == null) {
                                Text(
                                    text = "امتیاز این دور را به چه کسی می‌دهید؟",
                                    style = MaterialTheme.typography.labelLarge,
                                    fontWeight = FontWeight.Bold
                                )
                                FlowRow(
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    verticalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    currentQuiz.players.forEachIndexed { idx, p ->
                                        Button(
                                            onClick = {
                                                activeController?.judgeAwardPointTo(idx)
                                                quizState = activeController?.state
                                                GameSfxSynthesizer.play(GameSfxCue.COIN_GAIN)
                                            },
                                            colors = ButtonDefaults.buttonColors(containerColor = VinylEmerald),
                                            modifier = Modifier
                                                .heightIn(min = 46.dp)
                                                .testTag("song_award_player_$idx")
                                        ) {
                                            Text("درست گفت: ${p.displayName}")
                                        }
                                    }
                                    OutlinedButton(
                                        onClick = {
                                            activeController?.judgeSkipRound()
                                            quizState = activeController?.state
                                        },
                                        modifier = Modifier.heightIn(min = 46.dp)
                                    ) {
                                        Text("هیچ‌کس ندانست")
                                    }
                                }
                            } else {
                                val wasCorrect = round.answeredCorrectly == true
                                Surface(
                                    shape = RoundedCornerShape(12.dp),
                                    color = (if (wasCorrect) VinylEmerald else VinylCrimson).copy(alpha = 0.14f),
                                    border = BorderStroke(1.dp, if (wasCorrect) VinylEmerald else VinylCrimson)
                                ) {
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(12.dp),
                                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Icon(
                                            imageVector = if (wasCorrect) Icons.Filled.CheckCircle else Icons.Filled.ErrorOutline,
                                            contentDescription = null,
                                            tint = if (wasCorrect) VinylEmerald else VinylCrimson
                                        )
                                        Text(
                                            text = if (wasCorrect) {
                                                "آفرین! +${PersianDigits.format(round.pointsAwarded)} امتیاز ثبت شد."
                                            } else {
                                                "اشکالی ندارد! در دور بعدی جبران کنید."
                                            },
                                            style = MaterialTheme.typography.bodyMedium,
                                            fontWeight = FontWeight.Bold
                                        )
                                    }
                                }
                            }

                            Button(
                                onClick = {
                                    val c = activeController ?: return@Button
                                    c.nextRound()
                                    val next = c.state
                                    quizState = next
                                    if (next.phase == SongQuizPhase.FINISHED) {
                                        playbackManager.pause()
                                    } else {
                                        startRoundPlayback(next)
                                    }
                                },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .heightIn(min = 52.dp)
                                    .testTag("song_next_round_button"),
                                shape = RoundedCornerShape(14.dp)
                            ) {
                                Icon(Icons.Filled.SkipNext, contentDescription = null)
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(
                                    text = if (round.roundNumber >= round.totalRounds) {
                                        "مشاهده جدول پایانی"
                                    } else {
                                        "آهنگ بعدی"
                                    },
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }

                        if (!statusErrorFa.isNullOrBlank()) {
                            Text(
                                text = statusErrorFa.orEmpty(),
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.error,
                                textAlign = TextAlign.Center,
                                modifier = Modifier.fillMaxWidth()
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun SongQuizFinishedView(
    state: SongQuizState,
    onPlayAgain: () -> Unit,
    onExit: () -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(20.dp)
            .navigationBarsPadding(),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        Box(
            modifier = Modifier
                .size(76.dp)
                .clip(CircleShape)
                .background(VinylGold.copy(alpha = 0.2f)),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = Icons.Filled.EmojiEvents,
                contentDescription = null,
                tint = VinylGold,
                modifier = Modifier.size(44.dp)
            )
        }
        Text(
            text = "پایان مسابقه حدس آهنگ!",
            style = MaterialTheme.typography.headlineSmall,
            fontWeight = FontWeight.ExtraBold,
            textAlign = TextAlign.Center
        )
        val winnersLabel = state.winners.joinToString("، ") { it.displayName }
        Text(
            text = "برنده: $winnersLabel",
            style = MaterialTheme.typography.titleMedium,
            color = VinylTurquoise,
            fontWeight = FontWeight.Bold
        )
        Column(
            modifier = Modifier.fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            state.leaderboard.forEachIndexed { idx, p ->
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = if (idx == 0) VinylGold.copy(alpha = 0.16f) else MaterialTheme.colorScheme.surface,
                    border = BorderStroke(1.dp, if (idx == 0) VinylGold else MaterialTheme.colorScheme.outlineVariant)
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 14.dp, vertical = 12.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "${PersianDigits.format(idx + 1)}. ${p.displayName}",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = "${PersianDigits.format(p.score)} امتیاز (${PersianDigits.format(p.correctCount)} درست)",
                            style = MaterialTheme.typography.labelLarge,
                            color = MaterialTheme.colorScheme.primary,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }
        }
        Spacer(modifier = Modifier.height(6.dp))
        Button(
            onClick = onPlayAgain,
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 52.dp)
        ) {
            Icon(Icons.Filled.Replay, contentDescription = null)
            Spacer(modifier = Modifier.width(8.dp))
            Text("بازی دوباره با همین آهنگ‌ها")
        }
        TextButton(onClick = onExit, modifier = Modifier.heightIn(min = 48.dp)) {
            Text("بازگشت به انتخاب آهنگ")
        }
    }
}
