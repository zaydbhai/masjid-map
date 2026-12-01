package com.example.audio

import android.content.Context
import android.content.Intent
import android.media.AudioAttributes
import android.media.AudioFocusRequest
import android.media.AudioManager
import android.os.Build
import androidx.core.content.ContextCompat
import com.example.data.NetworkMonitor
import com.example.data.QuranAudioPlayer
import com.example.domain.QuranReciterOption
import com.example.domain.SleepTimerOption
import com.example.domain.SurahCatalog
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.util.concurrent.atomic.AtomicLong

data class QuranPlaybackSnapshot(
    val playingSurah: Int? = null,
    val playingAyah: Int? = null,
    val reciter: QuranReciterOption = QuranReciterOption.MISHARY_ALAFASY,
    val isPlaying: Boolean = false,
    val isBuffering: Boolean = false,
    val progressFraction: Float = 0f,
    val positionMs: Long = 0L,
    val durationMs: Long = 0L,
    val playbackSpeed: Float = 1.0f,
    val autoAdvanceAyah: Boolean = true,
    val sleepTimerOption: SleepTimerOption = SleepTimerOption.OFF,
    val sleepTimerRemainingSec: Int = 0,
    val ayahRepeatTarget: Int = 1, // 1, 3, 5, or 0 (infinite)
    val currentAyahRepeatDone: Int = 0,
    val loopRangeStartAyah: Int? = null,
    val loopRangeEndAyah: Int? = null,
    val errorMessage: String? = null
)

/**
 * Process-scoped playback coordinator so Qur'an recitations continue seamlessly when the user
 * locks the screen, switches tabs, or interacts with lock-screen MediaSession controls.
 */
class QuranPlaybackController private constructor(context: Context) {

    private val appContext = context.applicationContext
    private val audioManager = appContext.getSystemService(Context.AUDIO_SERVICE) as? AudioManager
    private val networkMonitor = NetworkMonitor(appContext)
    val audioPlayer = QuranAudioPlayer(appContext)
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)

    private var playJob: Job? = null
    private var prefetchJob: Job? = null
    private var progressJob: Job? = null
    private var sleepTimerJob: Job? = null
    private var pausedByTransientFocusLoss = false
    private var audioFocusRequest: AudioFocusRequest? = null
    private val playbackSessionToken = AtomicLong(0L)

    private val focusChangeListener = AudioManager.OnAudioFocusChangeListener { focusChange ->
        when (focusChange) {
            AudioManager.AUDIOFOCUS_LOSS -> {
                pausedByTransientFocusLoss = false
                pausePlayback()
            }
            AudioManager.AUDIOFOCUS_LOSS_TRANSIENT -> {
                if (_snapshot.value.isPlaying) {
                    pausedByTransientFocusLoss = true
                    pausePlayback(byFocusLoss = true)
                }
            }
            AudioManager.AUDIOFOCUS_LOSS_TRANSIENT_CAN_DUCK -> {
                audioPlayer.setVolumeDuck(true)
            }
            AudioManager.AUDIOFOCUS_GAIN -> {
                audioPlayer.setVolumeDuck(false)
                if (pausedByTransientFocusLoss) {
                    pausedByTransientFocusLoss = false
                    resumePlayback()
                }
            }
        }
    }

    private fun requestAudioFocus(): Boolean {
        val am = audioManager ?: return true
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val req = audioFocusRequest ?: AudioFocusRequest.Builder(AudioManager.AUDIOFOCUS_GAIN)
                .setAudioAttributes(
                    AudioAttributes.Builder()
                        .setUsage(AudioAttributes.USAGE_MEDIA)
                        .setContentType(AudioAttributes.CONTENT_TYPE_SPEECH)
                        .build()
                )
                .setAcceptsDelayedFocusGain(true)
                .setOnAudioFocusChangeListener(focusChangeListener)
                .build()
                .also { audioFocusRequest = it }
            am.requestAudioFocus(req) == AudioManager.AUDIOFOCUS_REQUEST_GRANTED
        } else {
            @Suppress("DEPRECATION")
            am.requestAudioFocus(
                focusChangeListener,
                AudioManager.STREAM_MUSIC,
                AudioManager.AUDIOFOCUS_GAIN
            ) == AudioManager.AUDIOFOCUS_REQUEST_GRANTED
        }
    }

    private fun abandonAudioFocus() {
        val am = audioManager ?: return
        runCatching {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                audioFocusRequest?.let { am.abandonAudioFocusRequest(it) }
            } else {
                @Suppress("DEPRECATION")
                am.abandonAudioFocus(focusChangeListener)
            }
        }
    }

    private val _snapshot = MutableStateFlow(QuranPlaybackSnapshot())
    val snapshot: StateFlow<QuranPlaybackSnapshot> = _snapshot.asStateFlow()

    fun setReciter(reciter: QuranReciterOption) {
        val current = _snapshot.value
        if (current.reciter == reciter) return
        _snapshot.update { it.copy(reciter = reciter, errorMessage = null) }
        val surah = current.playingSurah
        val ayah = current.playingAyah
        if (surah != null && ayah != null && (current.isPlaying || current.isBuffering)) {
            playAyah(surah, ayah, reciter)
        }
    }

    fun togglePlayAyah(surahNumber: Int, ayahNumber: Int, reciter: QuranReciterOption = _snapshot.value.reciter) {
        val current = _snapshot.value
        if (current.playingSurah == surahNumber && current.playingAyah == ayahNumber) {
            if (current.isBuffering) return
            if (current.isPlaying) {
                pausePlayback()
            } else {
                resumePlayback()
            }
        } else {
            playAyah(surahNumber, ayahNumber, reciter)
        }
    }

    fun togglePlayPause(fallbackSurah: Int? = null, fallbackAyah: Int = 1, reciter: QuranReciterOption = _snapshot.value.reciter) {
        val current = _snapshot.value
        if (current.playingSurah != null && current.playingAyah != null) {
            togglePlayAyah(current.playingSurah, current.playingAyah, reciter)
        } else if (fallbackSurah != null) {
            playAyah(fallbackSurah, fallbackAyah, reciter)
        }
    }

    fun pausePlayback(byFocusLoss: Boolean = false) {
        val current = _snapshot.value
        if (current.playingSurah == null) return
        if (!byFocusLoss) {
            pausedByTransientFocusLoss = false
        }
        audioPlayer.pause()
        progressJob?.cancel()
        if (!pausedByTransientFocusLoss) {
            abandonAudioFocus()
        }
        _snapshot.update { it.copy(isPlaying = false, isBuffering = false) }
        syncServiceState()
    }

    fun resumePlayback() {
        pausedByTransientFocusLoss = false
        val current = _snapshot.value
        val surah = current.playingSurah ?: return
        val ayah = current.playingAyah ?: return
        if (!requestAudioFocus()) return
        audioPlayer.setVolumeDuck(false)
        if (audioPlayer.durationMs() > 0) {
            audioPlayer.resume(current.playbackSpeed)
            _snapshot.update { it.copy(isPlaying = true, errorMessage = null) }
            startProgressTicker()
            startForegroundServiceIfNeeded()
        } else {
            playAyah(surah, ayah, current.reciter)
        }
    }

    fun playNextAyah() {
        val current = _snapshot.value
        val surahNum = current.playingSurah ?: return
        val info = SurahCatalog.byNumber(surahNum)
        val currentAyah = current.playingAyah ?: 1
        if (currentAyah < info.ayahCount) {
            playAyah(surahNum, currentAyah + 1, current.reciter)
        }
    }

    fun playPreviousAyah() {
        val current = _snapshot.value
        val surahNum = current.playingSurah ?: return
        val currentAyah = current.playingAyah ?: 1
        playAyah(surahNum, (currentAyah - 1).coerceAtLeast(1), current.reciter)
    }

    fun cycleSpeed() {
        val nextSpeed = when (_snapshot.value.playbackSpeed) {
            1.0f -> 1.25f
            1.25f -> 1.5f
            1.5f -> 0.75f
            else -> 1.0f
        }
        audioPlayer.setSpeed(nextSpeed)
        _snapshot.update { it.copy(playbackSpeed = nextSpeed) }
        syncServiceState()
    }

    fun seekToFraction(fraction: Float) {
        val dur = audioPlayer.durationMs()
        if (dur <= 0) return
        val clamped = fraction.coerceIn(0f, 1f)
        val targetMs = (dur * clamped).toInt()
        audioPlayer.seekTo(targetMs)
        _snapshot.update {
            it.copy(
                progressFraction = clamped,
                positionMs = targetMs.toLong(),
                durationMs = dur.toLong()
            )
        }
        syncServiceState()
    }

    fun toggleAutoAdvance() {
        val nextValue = !_snapshot.value.autoAdvanceAyah
        _snapshot.update { it.copy(autoAdvanceAyah = nextValue) }
        val st = _snapshot.value
        val surah = st.playingSurah
        val ayah = st.playingAyah
        if (nextValue && surah != null && ayah != null && st.isPlaying) {
            scheduleLookaheadPrefetch(surah, ayah, st.reciter)
        } else if (!nextValue) {
            prefetchJob?.cancel()
        }
    }

    fun cycleAyahRepeat() {
        val nextTarget = when (_snapshot.value.ayahRepeatTarget) {
            1 -> 3
            3 -> 5
            5 -> 0 // infinite
            else -> 1
        }
        _snapshot.update {
            it.copy(
                ayahRepeatTarget = nextTarget,
                currentAyahRepeatDone = 0
            )
        }
        val st = _snapshot.value
        val surah = st.playingSurah
        val ayah = st.playingAyah
        if (surah != null && ayah != null && st.isPlaying) {
            scheduleLookaheadPrefetch(surah, ayah, st.reciter)
        }
    }

    fun setLoopRange(startAyah: Int?, endAyah: Int?) {
        val st = _snapshot.value
        val surahNum = st.playingSurah
        val maxAyah = surahNum?.let { SurahCatalog.byNumber(it).ayahCount } ?: 286
        if (startAyah == null || endAyah == null) {
            _snapshot.update {
                it.copy(loopRangeStartAyah = startAyah?.coerceIn(1, maxAyah), loopRangeEndAyah = null)
            }
            return
        }
        val low = minOf(startAyah, endAyah).coerceIn(1, maxAyah)
        val high = maxOf(startAyah, endAyah).coerceIn(low, maxAyah)
        _snapshot.update {
            it.copy(
                loopRangeStartAyah = low,
                loopRangeEndAyah = high,
                currentAyahRepeatDone = 0
            )
        }
        val playingAyah = st.playingAyah
        if (surahNum != null && playingAyah != null) {
            if (playingAyah !in low..high && (st.isPlaying || st.isBuffering)) {
                playAyah(surahNum, low, st.reciter)
            } else if (st.isPlaying) {
                scheduleLookaheadPrefetch(surahNum, playingAyah, st.reciter)
            }
        }
    }

    fun clearLoopRange() {
        _snapshot.update {
            it.copy(loopRangeStartAyah = null, loopRangeEndAyah = null, currentAyahRepeatDone = 0)
        }
        val st = _snapshot.value
        val surah = st.playingSurah
        val ayah = st.playingAyah
        if (surah != null && ayah != null && st.isPlaying) {
            scheduleLookaheadPrefetch(surah, ayah, st.reciter)
        }
    }

    fun setSleepTimer(option: SleepTimerOption) {
        sleepTimerJob?.cancel()
        val mins = option.durationMinutes
        if (option == SleepTimerOption.OFF) {
            _snapshot.update {
                it.copy(sleepTimerOption = SleepTimerOption.OFF, sleepTimerRemainingSec = 0)
            }
            return
        }
        if (mins == null) {
            // END_OF_SURAH
            _snapshot.update {
                it.copy(sleepTimerOption = SleepTimerOption.END_OF_SURAH, sleepTimerRemainingSec = 0)
            }
            return
        }
        val totalSec = mins * 60
        _snapshot.update {
            it.copy(sleepTimerOption = option, sleepTimerRemainingSec = totalSec)
        }
        sleepTimerJob = scope.launch {
            var remaining = totalSec
            while (remaining > 0) {
                delay(1_000L)
                remaining--
                _snapshot.update { it.copy(sleepTimerRemainingSec = remaining) }
            }
            // Countdown reached zero -> pause/stop gracefully
            pausePlayback()
            _snapshot.update {
                it.copy(sleepTimerOption = SleepTimerOption.OFF, sleepTimerRemainingSec = 0)
            }
            stopServiceOnly()
        }
    }

    fun stopAudio() {
        playbackSessionToken.incrementAndGet()
        playJob?.cancel()
        prefetchJob?.cancel()
        progressJob?.cancel()
        sleepTimerJob?.cancel()
        pausedByTransientFocusLoss = false
        audioPlayer.stop()
        abandonAudioFocus()
        _snapshot.update {
            it.copy(
                playingSurah = null,
                playingAyah = null,
                isPlaying = false,
                isBuffering = false,
                progressFraction = 0f,
                positionMs = 0L,
                durationMs = 0L,
                sleepTimerOption = SleepTimerOption.OFF,
                sleepTimerRemainingSec = 0,
                currentAyahRepeatDone = 0,
                loopRangeStartAyah = null,
                loopRangeEndAyah = null,
                errorMessage = null
            )
        }
        stopServiceOnly()
    }

    fun clearError() {
        _snapshot.update { it.copy(errorMessage = null) }
    }

    fun playAyah(
        surahNumber: Int,
        ayahNumber: Int,
        reciter: QuranReciterOption = _snapshot.value.reciter,
        preserveRepeatCounter: Boolean = false
    ) {
        pausedByTransientFocusLoss = false
        val token = playbackSessionToken.incrementAndGet()
        playJob?.cancel()
        prefetchJob?.cancel()
        progressJob?.cancel()
        val surahInfo = SurahCatalog.byNumber(surahNumber)
        val safeAyah = ayahNumber.coerceIn(1, surahInfo.ayahCount)
        val expectedLocalPath = audioPlayer.localAyahFile(reciter, surahNumber, safeAyah).absolutePath
        // Immediately stop any active/preparing track before fetching next Ayah so two Ayahs can never overlap
        audioPlayer.stopActiveAndInvalidate(preserveStandbyPath = expectedLocalPath)

        playJob = scope.launch {
            val alreadyCached = audioPlayer.isAyahCached(reciter, surahNumber, safeAyah)
            _snapshot.update {
                val sameSurah = it.playingSurah == surahNumber
                it.copy(
                    playingSurah = surahNumber,
                    playingAyah = safeAyah,
                    reciter = reciter,
                    isPlaying = false,
                    isBuffering = !alreadyCached,
                    progressFraction = 0f,
                    positionMs = 0L,
                    durationMs = 0L,
                    currentAyahRepeatDone = if (preserveRepeatCounter) it.currentAyahRepeatDone else 0,
                    loopRangeStartAyah = if (sameSurah) it.loopRangeStartAyah else null,
                    loopRangeEndAyah = if (sameSurah) it.loopRangeEndAyah else null,
                    errorMessage = null
                )
            }
            startForegroundServiceIfNeeded()

            try {
                requestAudioFocus()
                audioPlayer.setVolumeDuck(false)
                val localFile = audioPlayer.ensureAyahAudioCached(reciter, surahNumber, safeAyah)
                if (playbackSessionToken.get() != token) return@launch
                audioPlayer.playLocalFile(
                    file = localFile,
                    speed = _snapshot.value.playbackSpeed,
                    onPrepared = { durMs ->
                        if (playbackSessionToken.get() != token) return@playLocalFile
                        _snapshot.update {
                            it.copy(
                                isBuffering = false,
                                isPlaying = true,
                                durationMs = durMs.toLong(),
                                errorMessage = null
                            )
                        }
                        startProgressTicker()
                        syncServiceState()
                        scheduleLookaheadPrefetch(surahNumber, safeAyah, reciter)
                    },
                    onCompletion = {
                        if (playbackSessionToken.get() != token) return@playLocalFile
                        progressJob?.cancel()
                        val st = _snapshot.value
                        val step = resolveNextAyahStep(
                            currentAyah = safeAyah,
                            surahAyahCount = surahInfo.ayahCount,
                            ayahRepeatTarget = st.ayahRepeatTarget,
                            currentAyahRepeatDone = st.currentAyahRepeatDone,
                            loopRangeStartAyah = st.loopRangeStartAyah,
                            loopRangeEndAyah = st.loopRangeEndAyah,
                            autoAdvanceAyah = st.autoAdvanceAyah
                        )
                        val loopFinishedSurah = safeAyah >= surahInfo.ayahCount &&
                            st.sleepTimerOption == SleepTimerOption.END_OF_SURAH &&
                            step.nextAyah != safeAyah
                        if (loopFinishedSurah || step.nextAyah == null) {
                            if (st.sleepTimerOption == SleepTimerOption.END_OF_SURAH && safeAyah >= surahInfo.ayahCount) {
                                stopAudio()
                            } else {
                                _snapshot.update {
                                    it.copy(
                                        isPlaying = false,
                                        progressFraction = 1f,
                                        currentAyahRepeatDone = 0
                                    )
                                }
                                syncServiceState()
                            }
                        } else if (step.isRepeatingSameAyah) {
                            _snapshot.update { it.copy(currentAyahRepeatDone = step.nextRepeatDone) }
                            playAyah(surahNumber, safeAyah, st.reciter, preserveRepeatCounter = true)
                        } else {
                            val targetAyah = step.nextAyah
                            if (audioPlayer.isAyahCached(st.reciter, surahNumber, targetAyah) ||
                                networkMonitor.isCurrentlyOnline()
                            ) {
                                playAyah(surahNumber, targetAyah, st.reciter)
                            } else {
                                val nextCachedAyah = (targetAyah..surahInfo.ayahCount).firstOrNull { candidate ->
                                    audioPlayer.isAyahCached(st.reciter, surahNumber, candidate)
                                }
                                if (nextCachedAyah != null) {
                                    playAyah(surahNumber, nextCachedAyah, st.reciter)
                                } else {
                                    _snapshot.update {
                                        it.copy(
                                            isPlaying = false,
                                            isBuffering = false,
                                            progressFraction = 1f,
                                            currentAyahRepeatDone = 0,
                                            errorMessage = "Reached end of downloaded offline audio for this Surah."
                                        )
                                    }
                                    syncServiceState()
                                }
                            }
                        }
                    },
                    onError = { err ->
                        if (playbackSessionToken.get() != token) return@playLocalFile
                        progressJob?.cancel()
                        _snapshot.update {
                            it.copy(
                                isBuffering = false,
                                isPlaying = false,
                                errorMessage = err
                            )
                        }
                        syncServiceState()
                    }
                )
            } catch (ce: kotlinx.coroutines.CancellationException) {
                throw ce
            } catch (t: Throwable) {
                if (playbackSessionToken.get() != token) return@launch
                _snapshot.update {
                    it.copy(
                        isBuffering = false,
                        isPlaying = false,
                        errorMessage = t.message ?: "Unable to stream recitation audio offline."
                    )
                }
                syncServiceState()
            }
        }
    }

    private fun scheduleLookaheadPrefetch(
        surahNumber: Int,
        currentAyah: Int,
        reciter: QuranReciterOption
    ) {
        prefetchJob?.cancel()
        val surahInfo = SurahCatalog.byNumber(surahNumber)
        val st = _snapshot.value
        val step = resolveNextAyahStep(
            currentAyah = currentAyah,
            surahAyahCount = surahInfo.ayahCount,
            ayahRepeatTarget = st.ayahRepeatTarget,
            currentAyahRepeatDone = st.currentAyahRepeatDone,
            loopRangeStartAyah = st.loopRangeStartAyah,
            loopRangeEndAyah = st.loopRangeEndAyah,
            autoAdvanceAyah = st.autoAdvanceAyah
        )
        val nextAyah = step.nextAyah ?: return

        prefetchJob = scope.launch(Dispatchers.IO) {
            runCatching {
                val nextFile = audioPlayer.ensureAyahAudioCached(reciter, surahNumber, nextAyah)
                if (!isActive) return@runCatching
                withContext(Dispatchers.Main.immediate) {
                    val cur = _snapshot.value
                    if (cur.playingSurah == surahNumber &&
                        cur.playingAyah == currentAyah &&
                        cur.reciter == reciter
                    ) {
                        audioPlayer.prepareNextLocalFile(nextFile, cur.playbackSpeed)
                    }
                }
            }
            val secondNext = nextAyah + 1
            if (isActive && secondNext <= surahInfo.ayahCount) {
                runCatching {
                    audioPlayer.ensureAyahAudioCached(reciter, surahNumber, secondNext)
                }
            }
        }
    }

    private fun startProgressTicker() {
        progressJob?.cancel()
        progressJob = scope.launch {
            while (true) {
                val dur = audioPlayer.durationMs()
                val pos = audioPlayer.currentPositionMs()
                if (dur > 0) {
                    _snapshot.update {
                        it.copy(
                            progressFraction = (pos.toFloat() / dur.toFloat()).coerceIn(0f, 1f),
                            positionMs = pos.toLong(),
                            durationMs = dur.toLong()
                        )
                    }
                }
                delay(200L)
            }
        }
    }

    private fun startForegroundServiceIfNeeded() {
        runCatching {
            val intent = Intent(appContext, QuranPlaybackService::class.java).apply {
                action = QuranPlaybackService.ACTION_SYNC
            }
            ContextCompat.startForegroundService(appContext, intent)
        }
    }

    private fun syncServiceState() {
        if (_snapshot.value.playingSurah == null) {
            stopServiceOnly()
        } else {
            runCatching {
                val intent = Intent(appContext, QuranPlaybackService::class.java).apply {
                    action = QuranPlaybackService.ACTION_SYNC
                }
                appContext.startService(intent)
            }
        }
    }

    private fun stopServiceOnly() {
        runCatching {
            appContext.stopService(Intent(appContext, QuranPlaybackService::class.java))
        }
    }

    data class AyahStepDecision(
        val nextAyah: Int?,
        val isRepeatingSameAyah: Boolean,
        val nextRepeatDone: Int
    )

    companion object {
        @Volatile
        private var instance: QuranPlaybackController? = null

        fun getInstance(context: Context): QuranPlaybackController =
            instance ?: synchronized(this) {
                instance ?: QuranPlaybackController(context).also { instance = it }
            }

        fun resolveNextAyahStep(
            currentAyah: Int,
            surahAyahCount: Int,
            ayahRepeatTarget: Int,
            currentAyahRepeatDone: Int,
            loopRangeStartAyah: Int?,
            loopRangeEndAyah: Int?,
            autoAdvanceAyah: Boolean
        ): AyahStepDecision {
            val completedCount = currentAyahRepeatDone + 1
            if (ayahRepeatTarget == 0 || completedCount < ayahRepeatTarget) {
                return AyahStepDecision(
                    nextAyah = currentAyah,
                    isRepeatingSameAyah = true,
                    nextRepeatDone = completedCount
                )
            }
            if (loopRangeStartAyah != null && loopRangeEndAyah != null) {
                val low = minOf(loopRangeStartAyah, loopRangeEndAyah).coerceIn(1, surahAyahCount)
                val high = maxOf(loopRangeStartAyah, loopRangeEndAyah).coerceIn(low, surahAyahCount)
                val nextInLoop = if (currentAyah < low || currentAyah >= high) low else currentAyah + 1
                return AyahStepDecision(
                    nextAyah = nextInLoop,
                    isRepeatingSameAyah = nextInLoop == currentAyah,
                    nextRepeatDone = 0
                )
            }
            if (!autoAdvanceAyah) {
                return AyahStepDecision(
                    nextAyah = currentAyah,
                    isRepeatingSameAyah = true,
                    nextRepeatDone = 0
                )
            }
            return if (currentAyah < surahAyahCount) {
                AyahStepDecision(
                    nextAyah = currentAyah + 1,
                    isRepeatingSameAyah = false,
                    nextRepeatDone = 0
                )
            } else {
                AyahStepDecision(
                    nextAyah = null,
                    isRepeatingSameAyah = false,
                    nextRepeatDone = 0
                )
            }
        }
    }
}
