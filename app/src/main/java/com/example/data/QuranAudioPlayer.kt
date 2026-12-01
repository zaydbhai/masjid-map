package com.example.data

import android.content.Context
import android.media.AudioAttributes
import android.media.MediaPlayer
import android.os.Build
import android.os.PowerManager
import com.example.domain.QuranReciterOption
import com.example.domain.SurahCatalog
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.sync.Semaphore
import kotlinx.coroutines.sync.withPermit
import kotlinx.coroutines.withContext
import okhttp3.Request
import java.io.File
import java.io.FileOutputStream
import java.util.concurrent.atomic.AtomicInteger
import java.util.concurrent.atomic.AtomicLong

/**
 * Manages streaming, local offline MP3 caching, and MediaPlayer playback for
 * Qur'an recitations in Arabic, Urdu, and English using free Islamic Network & EveryAyah CDNs.
 */
class QuranAudioPlayer(private val context: Context) {

    private val appContext = context.applicationContext
    private val networkMonitor by lazy { NetworkMonitor(appContext) }

    private val audioCacheRoot: File by lazy {
        File(appContext.filesDir, "quran_audio_cache").apply { mkdirs() }
    }

    private val playerLock = Any()
    private val activeGeneration = AtomicLong(0L)

    @Volatile
    private var mediaPlayer: MediaPlayer? = null
    @Volatile
    private var prepared = false

    @Volatile
    private var standbyPlayer: MediaPlayer? = null
    @Volatile
    private var standbyPrepared = false
    @Volatile
    private var standbyPath: String? = null

    fun localAyahFile(reciter: QuranReciterOption, surahNumber: Int, ayahNumber: Int): File {
        val dir = File(audioCacheRoot, reciter.id).apply { mkdirs() }
        val code = SurahCatalog.everyAyahCode(surahNumber, ayahNumber)
        return File(dir, "$code.mp3")
    }

    fun isAyahCached(reciter: QuranReciterOption, surahNumber: Int, ayahNumber: Int): Boolean {
        val f = localAyahFile(reciter, surahNumber, ayahNumber)
        return f.exists() && f.length() > MIN_VALID_MP3_BYTES
    }

    fun getCachedAyahCount(reciter: QuranReciterOption, surahNumber: Int, ayahCount: Int): Int {
        val dir = File(audioCacheRoot, reciter.id)
        if (!dir.exists()) return 0
        var count = 0
        for (ayah in 1..ayahCount) {
            val code = SurahCatalog.everyAyahCode(surahNumber, ayah)
            val f = File(dir, "$code.mp3")
            if (f.exists() && f.length() > MIN_VALID_MP3_BYTES) count++
        }
        return count
    }

    fun isSurahAudioComplete(reciter: QuranReciterOption, surahNumber: Int, ayahCount: Int): Boolean =
        getCachedAyahCount(reciter, surahNumber, ayahCount) >= ayahCount

    fun getFullAudioCachedSurahNumbers(reciter: QuranReciterOption): Set<Int> {
        val dir = File(audioCacheRoot, reciter.id)
        if (!dir.exists()) return emptySet()
        val files = dir.listFiles()?.mapNotNull { f ->
            if (f.isFile && f.length() > MIN_VALID_MP3_BYTES && f.name.endsWith(".mp3")) {
                f.name.removeSuffix(".mp3")
            } else {
                null
            }
        }?.toHashSet() ?: return emptySet()

        if (files.isEmpty()) return emptySet()
        val ready = HashSet<Int>()
        for (surah in SurahCatalog.surahs) {
            var complete = true
            for (ayah in 1..surah.ayahCount) {
                if (!files.contains(SurahCatalog.everyAyahCode(surah.number, ayah))) {
                    complete = false
                    break
                }
            }
            if (complete) ready.add(surah.number)
        }
        return ready
    }

    fun getCachedReciterIds(): Set<String> {
        if (!audioCacheRoot.exists()) return emptySet()
        return QuranReciterOption.entries.filter { reciter ->
            val dir = File(audioCacheRoot, reciter.id)
            dir.exists() && (dir.listFiles()?.any { it.isFile && it.length() > MIN_VALID_MP3_BYTES } == true)
        }.map { it.id }.toSet()
    }

    fun getCachedAudioSurahsCountByReciterId(): Map<String, Int> =
        QuranReciterOption.entries.associate { reciter ->
            reciter.id to getFullAudioCachedSurahNumbers(reciter).size
        }

    fun getReciterCacheSizeBytes(reciter: QuranReciterOption): Long {
        val dir = File(audioCacheRoot, reciter.id)
        if (!dir.exists()) return 0L
        return dir.walkTopDown().filter { it.isFile }.sumOf { it.length() }
    }

    fun getCacheSizeBytes(): Long =
        audioCacheRoot.walkTopDown().filter { it.isFile }.sumOf { it.length() }

    fun clearCache() {
        stop()
        runCatching { audioCacheRoot.deleteRecursively() }
    }

    suspend fun ensureAyahAudioCached(
        reciter: QuranReciterOption,
        surahNumber: Int,
        ayahNumber: Int
    ): File = withContext(Dispatchers.IO) {
        val target = localAyahFile(reciter, surahNumber, ayahNumber)
        if (target.exists() && target.length() > MIN_VALID_MP3_BYTES) {
            return@withContext target
        }

        if (!networkMonitor.isCurrentlyOnline()) {
            throw IllegalStateException(
                "Offline: Ayah $surahNumber:$ayahNumber (${reciter.shortLabel}) isn't downloaded yet."
            )
        }

        val urls = buildCandidateAudioUrls(reciter, surahNumber, ayahNumber)
        val permanentlyMissing = HashSet<String>()
        var lastError: Throwable? = null

        for (attempt in 0 until 2) {
            if (attempt > 0) {
                kotlinx.coroutines.delay(350L * attempt)
            }
            for (url in urls) {
                if (permanentlyMissing.contains(url)) continue
                kotlin.coroutines.coroutineContext.let { ctx ->
                    if (ctx[kotlinx.coroutines.Job]?.isActive == false) {
                        throw kotlinx.coroutines.CancellationException()
                    }
                }
                val tmpFile = File(target.parentFile, "${target.name}.${Thread.currentThread().id}.tmp")
                try {
                    val req = Request.Builder().url(url).build()
                    NetworkClients.downloadOkHttpClient.newCall(req).execute().use { resp ->
                        if (resp.code == 404 || resp.code == 410) {
                            permanentlyMissing.add(url)
                            throw IllegalStateException("HTTP ${resp.code} from audio CDN")
                        }
                        if (!resp.isSuccessful) {
                            throw IllegalStateException("HTTP ${resp.code} from audio CDN")
                        }
                        val body = resp.body ?: throw IllegalStateException("Empty audio response")
                        body.byteStream().use { input ->
                            FileOutputStream(tmpFile).use { output ->
                                input.copyTo(output)
                            }
                        }
                        if (tmpFile.length() <= MIN_VALID_MP3_BYTES) {
                            throw IllegalStateException("Corrupt or empty MP3 payload")
                        }
                        if (target.exists()) target.delete()
                        if (!tmpFile.renameTo(target)) {
                            tmpFile.copyTo(target, overwrite = true)
                            tmpFile.delete()
                        }
                        return@withContext target
                    }
                } catch (ce: kotlinx.coroutines.CancellationException) {
                    runCatching { tmpFile.delete() }
                    throw ce
                } catch (t: Throwable) {
                    runCatching { tmpFile.delete() }
                    lastError = t
                }
            }
        }
        throw lastError ?: IllegalStateException("Unable to load recitation audio offline or online.")
    }

    suspend fun downloadSurahAudioOffline(
        reciter: QuranReciterOption,
        surahNumber: Int,
        ayahCount: Int,
        onProgress: (completedAyahs: Int, totalAyahs: Int) -> Unit
    ): Int = withContext(Dispatchers.IO) {
        val missingAyahs = ArrayList<Int>()
        var cachedInitial = 0
        for (ayah in 1..ayahCount) {
            if (isAyahCached(reciter, surahNumber, ayah)) {
                cachedInitial++
            } else {
                missingAyahs.add(ayah)
            }
        }
        val completed = AtomicInteger(cachedInitial)
        if (cachedInitial > 0) {
            onProgress(cachedInitial, ayahCount)
        }
        if (missingAyahs.isEmpty()) {
            return@withContext ayahCount
        }

        val semaphore = Semaphore(3)
        val failedAyahs = java.util.Collections.synchronizedList(ArrayList<Int>())
        coroutineScope {
            missingAyahs.map { ayah ->
                async {
                    semaphore.withPermit {
                        try {
                            ensureAyahAudioCached(reciter, surahNumber, ayah)
                            val done = completed.incrementAndGet()
                            onProgress(done.coerceAtMost(ayahCount), ayahCount)
                        } catch (ce: kotlinx.coroutines.CancellationException) {
                            throw ce
                        } catch (_: Throwable) {
                            failedAyahs.add(ayah)
                        }
                    }
                }
            }.awaitAll()
        }

        if (failedAyahs.isNotEmpty()) {
            kotlinx.coroutines.delay(700L)
            var lastErr: Throwable? = null
            for (ayah in failedAyahs.sorted()) {
                try {
                    ensureAyahAudioCached(reciter, surahNumber, ayah)
                    val done = completed.incrementAndGet()
                    onProgress(done.coerceAtMost(ayahCount), ayahCount)
                } catch (ce: kotlinx.coroutines.CancellationException) {
                    throw ce
                } catch (t: Throwable) {
                    lastErr = t
                }
            }
            if (lastErr != null && !isSurahAudioComplete(reciter, surahNumber, ayahCount)) {
                throw lastErr
            }
        }
        completed.get().coerceAtMost(ayahCount)
    }

    suspend fun downloadEssentialSurahsAudioOffline(
        reciter: QuranReciterOption,
        onProgress: (completedSurahs: Int, totalSurahs: Int, currentSurahName: String) -> Unit
    ): Int = withContext(Dispatchers.IO) {
        val targets = ESSENTIAL_AUDIO_SURAH_NUMBERS.sorted()
        val total = targets.size
        var doneSurahs = 0
        for (surahNum in targets) {
            val info = SurahCatalog.byNumber(surahNum)
            if (!isSurahAudioComplete(reciter, info.number, info.ayahCount)) {
                downloadSurahAudioOffline(reciter, info.number, info.ayahCount) { _, _ -> }
            }
            doneSurahs++
            onProgress(doneSurahs, total, info.nameEnglish)
        }
        doneSurahs
    }

    suspend fun downloadFullReciterAudioOffline(
        reciter: QuranReciterOption,
        onAyahProgress: ((doneAyahs: Int, totalAyahs: Int, currentSurahName: String) -> Unit)? = null,
        onProgress: (completedSurahs: Int, totalSurahs: Int, currentSurahName: String) -> Unit
    ): Int = withContext(Dispatchers.IO) {
        val totalSurahs = SurahCatalog.surahs.size
        val totalAyahsAll = SurahCatalog.surahs.sumOf { it.ayahCount }.coerceAtLeast(1)
        val priorAyahs = IntArray(totalSurahs)
        var acc = 0
        for (idx in SurahCatalog.surahs.indices) {
            priorAyahs[idx] = acc
            acc += SurahCatalog.surahs[idx].ayahCount
        }

        var doneSurahs = 0
        val failedSurahs = ArrayList<Int>()
        for ((idx, info) in SurahCatalog.surahs.withIndex()) {
            try {
                if (!isSurahAudioComplete(reciter, info.number, info.ayahCount)) {
                    downloadSurahAudioOffline(reciter, info.number, info.ayahCount) { doneInSurah, _ ->
                        onAyahProgress?.invoke(
                            (priorAyahs[idx] + doneInSurah).coerceAtMost(totalAyahsAll),
                            totalAyahsAll,
                            info.nameEnglish
                        )
                    }
                } else {
                    onAyahProgress?.invoke(
                        (priorAyahs[idx] + info.ayahCount).coerceAtMost(totalAyahsAll),
                        totalAyahsAll,
                        info.nameEnglish
                    )
                }
            } catch (ce: kotlinx.coroutines.CancellationException) {
                throw ce
            } catch (_: Throwable) {
                failedSurahs.add(idx)
            }
            doneSurahs++
            onProgress(doneSurahs, totalSurahs, info.nameEnglish)
        }

        // Recovery pass for any transiently failed Surahs
        if (failedSurahs.isNotEmpty()) {
            kotlinx.coroutines.delay(1_000L)
            var lastError: Throwable? = null
            for (idx in failedSurahs) {
                val info = SurahCatalog.surahs[idx]
                if (isSurahAudioComplete(reciter, info.number, info.ayahCount)) continue
                try {
                    downloadSurahAudioOffline(reciter, info.number, info.ayahCount) { doneInSurah, _ ->
                        onAyahProgress?.invoke(
                            (priorAyahs[idx] + doneInSurah).coerceAtMost(totalAyahsAll),
                            totalAyahsAll,
                            "${info.nameEnglish} (retry)"
                        )
                    }
                } catch (ce: kotlinx.coroutines.CancellationException) {
                    throw ce
                } catch (t: Throwable) {
                    lastError = t
                }
            }
            if (lastError != null && getFullAudioCachedSurahNumbers(reciter).size < totalSurahs) {
                throw lastError
            }
        }
        doneSurahs
    }

    /**
     * Pre-decodes the next Ayah on a standby MediaPlayer so transitioning when the current
     * Ayah finishes takes only a few milliseconds without re-buffering gaps.
     */
    fun prepareNextLocalFile(file: File, speed: Float) {
        if (!file.exists() || file.length() <= MIN_VALID_MP3_BYTES) return
        val path = file.absolutePath
        synchronized(playerLock) {
            if (standbyPath == path && standbyPlayer != null) return
            releaseStandbyPlayerLocked()
            val expectedGen = activeGeneration.get()
            standbyPath = path
            runCatching {
                val nextMp = MediaPlayer().apply {
                    setWakeMode(appContext, PowerManager.PARTIAL_WAKE_LOCK)
                    setAudioAttributes(
                        AudioAttributes.Builder()
                            .setContentType(AudioAttributes.CONTENT_TYPE_SPEECH)
                            .setUsage(AudioAttributes.USAGE_MEDIA)
                            .build()
                    )
                    setDataSource(path)
                    setOnPreparedListener { mp ->
                        var keep = false
                        synchronized(playerLock) {
                            if (activeGeneration.get() == expectedGen &&
                                standbyPlayer === mp &&
                                standbyPath == path
                            ) {
                                // Keep standby silent and NEVER call setPlaybackParams before start(),
                                // because MediaPlayer.setPlaybackParams(speed > 0) implicitly starts playback on Android.
                                runCatching { mp.setVolume(0f, 0f) }
                                standbyPrepared = true
                                keep = true
                            }
                        }
                        if (!keep) {
                            safeTearDownMediaPlayer(mp)
                        }
                    }
                    setOnErrorListener { mp, _, _ ->
                        synchronized(playerLock) {
                            if (standbyPlayer === mp) {
                                releaseStandbyPlayerLocked()
                            } else {
                                safeTearDownMediaPlayer(mp)
                            }
                        }
                        true
                    }
                    prepareAsync()
                }
                standbyPlayer = nextMp
            }.onFailure {
                releaseStandbyPlayerLocked()
            }
        }
    }

    /**
     * Stops and invalidates any currently active or preparing player immediately so a superseded
     * track can never finish preparing and overlap, optionally preserving a matching pre-decoded standby player.
     */
    fun stopActiveAndInvalidate(preserveStandbyPath: String? = null) {
        synchronized(playerLock) {
            activeGeneration.incrementAndGet()
            stopActiveOnlyLocked()
            if (preserveStandbyPath == null || standbyPath != preserveStandbyPath) {
                releaseStandbyPlayerLocked()
            }
        }
    }

    fun playLocalFile(
        file: File,
        speed: Float,
        onPrepared: (durationMs: Int) -> Unit,
        onCompletion: () -> Unit,
        onError: (String) -> Unit
    ) {
        val targetPath = file.absolutePath
        synchronized(playerLock) {
            val myGen = activeGeneration.incrementAndGet()
            val readyStandby = standbyPlayer
            if (readyStandby != null && standbyPrepared && standbyPath == targetPath) {
                standbyPlayer = null
                standbyPrepared = false
                standbyPath = null
                stopActiveOnlyLocked()
                try {
                    readyStandby.setOnPreparedListener(null)
                    readyStandby.setOnCompletionListener { mp ->
                        val isCurrent = synchronized(playerLock) {
                            val match = activeGeneration.get() == myGen && mediaPlayer === mp
                            if (match) prepared = false
                            match
                        }
                        if (isCurrent) {
                            onCompletion()
                        }
                    }
                    readyStandby.setOnErrorListener { mp, what, extra ->
                        val isCurrent = synchronized(playerLock) {
                            val match = activeGeneration.get() == myGen && mediaPlayer === mp
                            if (match) prepared = false
                            match
                        }
                        if (isCurrent) {
                            onError("Audio playback error ($what/$extra)")
                        }
                        true
                    }
                    mediaPlayer = readyStandby
                    prepared = true
                    runCatching { readyStandby.setVolume(1.0f, 1.0f) }
                    readyStandby.start()
                    if (speed != 1.0f) {
                        applySpeed(readyStandby, speed)
                    }
                    onPrepared(readyStandby.duration.coerceAtLeast(1))
                    return
                } catch (_: Throwable) {
                    safeTearDownMediaPlayer(readyStandby)
                    mediaPlayer = null
                    prepared = false
                }
            }

            stopActiveOnlyLocked()
            releaseStandbyPlayerLocked()
            try {
                val player = MediaPlayer().apply {
                    setWakeMode(appContext, PowerManager.PARTIAL_WAKE_LOCK)
                    setAudioAttributes(
                        AudioAttributes.Builder()
                            .setContentType(AudioAttributes.CONTENT_TYPE_SPEECH)
                            .setUsage(AudioAttributes.USAGE_MEDIA)
                            .build()
                    )
                    setDataSource(targetPath)
                    setOnPreparedListener { mp ->
                        val shouldStart = synchronized(playerLock) {
                            activeGeneration.get() == myGen && mediaPlayer === mp
                        }
                        if (!shouldStart) {
                            safeTearDownMediaPlayer(mp)
                            return@setOnPreparedListener
                        }
                        var startedDur = 1
                        val startOk = runCatching {
                            synchronized(playerLock) {
                                if (activeGeneration.get() != myGen || mediaPlayer !== mp) {
                                    throw IllegalStateException("Superseded player")
                                }
                                prepared = true
                                mp.start()
                                if (speed != 1.0f) {
                                    applySpeed(mp, speed)
                                }
                                startedDur = mp.duration.coerceAtLeast(1)
                            }
                        }.isSuccess
                        if (startOk) {
                            onPrepared(startedDur)
                        } else {
                            safeTearDownMediaPlayer(mp)
                        }
                    }
                    setOnCompletionListener { mp ->
                        val isCurrent = synchronized(playerLock) {
                            val match = activeGeneration.get() == myGen && mediaPlayer === mp
                            if (match) prepared = false
                            match
                        }
                        if (isCurrent) {
                            onCompletion()
                        }
                    }
                    setOnErrorListener { mp, what, extra ->
                        val isCurrent = synchronized(playerLock) {
                            val match = activeGeneration.get() == myGen && mediaPlayer === mp
                            if (match) prepared = false
                            match
                        }
                        if (isCurrent) {
                            onError("Audio playback error ($what/$extra)")
                        } else {
                            safeTearDownMediaPlayer(mp)
                        }
                        true
                    }
                    prepareAsync()
                }
                mediaPlayer = player
            } catch (t: Throwable) {
                prepared = false
                onError(t.message ?: "Unable to play recitation audio")
            }
        }
    }

    fun pause() {
        synchronized(playerLock) {
            runCatching {
                val mp = mediaPlayer
                if (mp != null && prepared && mp.isPlaying) {
                    mp.pause()
                }
            }
        }
    }

    fun resume(speed: Float) {
        synchronized(playerLock) {
            runCatching {
                val mp = mediaPlayer
                if (mp != null && prepared && !mp.isPlaying) {
                    mp.start()
                    applySpeed(mp, speed)
                }
            }
        }
    }

    fun setSpeed(speed: Float) {
        synchronized(playerLock) {
            val mp = mediaPlayer
            if (mp != null && prepared && mp.isPlaying) {
                applySpeed(mp, speed)
            }
        }
    }

    fun seekTo(positionMs: Int) {
        synchronized(playerLock) {
            val mp = mediaPlayer ?: return
            if (!prepared) return
            runCatching {
                val dur = mp.duration.coerceAtLeast(0)
                mp.seekTo(positionMs.coerceIn(0, dur))
            }
        }
    }

    fun isPlaying(): Boolean = synchronized(playerLock) {
        runCatching { mediaPlayer?.isPlaying == true }.getOrDefault(false)
    }

    fun currentPositionMs(): Int = synchronized(playerLock) {
        runCatching { if (prepared) mediaPlayer?.currentPosition ?: 0 else 0 }.getOrDefault(0)
    }

    fun durationMs(): Int = synchronized(playerLock) {
        runCatching { if (prepared) mediaPlayer?.duration ?: 0 else 0 }.getOrDefault(0)
    }

    private fun safeTearDownMediaPlayer(mp: MediaPlayer) {
        runCatching { mp.setVolume(0f, 0f) }
        runCatching { mp.setOnPreparedListener(null) }
        runCatching { mp.setOnCompletionListener(null) }
        runCatching { mp.setOnErrorListener(null) }
        runCatching { if (mp.isPlaying) mp.stop() }
        runCatching { mp.reset() }
        runCatching { mp.release() }
    }

    private fun stopActiveOnlyLocked() {
        prepared = false
        val old = mediaPlayer
        mediaPlayer = null
        if (old != null) {
            safeTearDownMediaPlayer(old)
        }
    }

    private fun releaseStandbyPlayerLocked() {
        standbyPrepared = false
        standbyPath = null
        val old = standbyPlayer
        standbyPlayer = null
        if (old != null) {
            safeTearDownMediaPlayer(old)
        }
    }

    fun stop() {
        synchronized(playerLock) {
            activeGeneration.incrementAndGet()
            stopActiveOnlyLocked()
            releaseStandbyPlayerLocked()
        }
    }

    fun release() {
        stop()
    }

    fun setVolumeDuck(ducked: Boolean) {
        val vol = if (ducked) 0.25f else 1.0f
        synchronized(playerLock) {
            runCatching { mediaPlayer?.setVolume(vol, vol) }
        }
    }

    private fun applySpeed(mp: MediaPlayer, speed: Float) {
        runCatching {
            val target = speed.coerceIn(0.5f, 2.0f)
            val params = mp.playbackParams
            if (kotlin.math.abs(params.speed - target) > 0.01f) {
                params.speed = target
                mp.playbackParams = params
            }
        }
    }

    companion object {
        private const val MIN_VALID_MP3_BYTES = 512L

        /**
         * 43 most-recited Surahs for offline listening:
         * Al-Fatihah (1), Al-Kahf (18), Ya-Sin (36), Ar-Rahman (55), Al-Waqi'ah (56),
         * Al-Mulk (67), and complete Juz 'Amma (78..114).
         */
        val ESSENTIAL_AUDIO_SURAH_NUMBERS: Set<Int> =
            (setOf(1, 18, 36, 55, 56, 67) + (78..114)).toSet()

        fun buildCandidateAudioUrls(
            reciter: QuranReciterOption,
            surahNumber: Int,
            ayahNumber: Int
        ): List<String> {
            val globalAyah = SurahCatalog.globalAyahNumber(surahNumber, ayahNumber)
            val code = SurahCatalog.everyAyahCode(surahNumber, ayahNumber)
            val urls = LinkedHashSet<String>()
            val edition = reciter.islamicNetworkEdition
            if (!edition.isNullOrBlank()) {
                urls.add("https://cdn.islamic.network/quran/audio/${reciter.preferredBitrate}/$edition/$globalAyah.mp3")
                urls.add("https://cdn.islamic.network/quran/audio/128/$edition/$globalAyah.mp3")
                urls.add("https://cdn.islamic.network/quran/audio/192/$edition/$globalAyah.mp3")
                urls.add("https://cdn.islamic.network/quran/audio/64/$edition/$globalAyah.mp3")
            }
            urls.add("https://everyayah.com/data/${reciter.everyAyahFolder}/$code.mp3")
            when (reciter) {
                QuranReciterOption.MISHARY_ALAFASY -> {
                    urls.add("https://everyayah.com/data/Alafasy_64kbps/$code.mp3")
                }
                QuranReciterOption.ABDURRAHMAN_SUDAIS -> {
                    urls.add("https://everyayah.com/data/Abdurrahmaan_As-Sudais_64kbps/$code.mp3")
                }
                QuranReciterOption.SAUD_SHURAIM -> {
                    urls.add("https://everyayah.com/data/Saood_ash-Shuraym_64kbps/$code.mp3")
                }
                QuranReciterOption.MAHER_MUAIQLY -> {
                    urls.add("https://everyayah.com/data/Maher_AlMuaiqly_64kbps/$code.mp3")
                }
                QuranReciterOption.AL_HUSARY -> {
                    urls.add("https://everyayah.com/data/Husary_64kbps/$code.mp3")
                }
                QuranReciterOption.AL_HUSARY_MUJAWWAD -> {
                    urls.add("https://everyayah.com/data/Husary_Mujawwad_128kbps/$code.mp3")
                }
                QuranReciterOption.ABDUL_BASIT -> {
                    urls.add("https://everyayah.com/data/Abdul_Basit_Murattal_192kbps/$code.mp3")
                    urls.add("https://everyayah.com/data/Abdul_Basit_Murattal_64kbps/$code.mp3")
                }
                QuranReciterOption.ABDUL_BASIT_MUJAWWAD -> {
                    urls.add("https://everyayah.com/data/AbdulSamad_64kbps_QuranExplorer.Com/$code.mp3")
                }
                QuranReciterOption.ABU_BAKR_SHATRI -> {
                    urls.add("https://everyayah.com/data/Abu_Bakr_Ash-Shaatree_64kbps/$code.mp3")
                }
                QuranReciterOption.ALI_HUDHAIFY -> {
                    urls.add("https://everyayah.com/data/Hudhaify_64kbps/$code.mp3")
                }
                QuranReciterOption.AHMED_AJAMY -> {
                    urls.add("https://everyayah.com/data/Ahmed_ibn_Ali_al-Ajamy_64kbps_QuranExplorer.Com/$code.mp3")
                }
                else -> Unit
            }
            return urls.toList()
        }
    }
}
