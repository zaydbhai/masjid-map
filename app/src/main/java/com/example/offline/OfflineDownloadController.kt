package com.example.offline

import android.content.Context
import android.content.Intent
import androidx.core.content.ContextCompat
import com.example.audio.QuranPlaybackController
import com.example.data.AdhanAudioPlayer
import com.example.data.HadithRepository
import com.example.data.LocationProvider
import com.example.data.MasjidRepository
import com.example.data.NetworkMonitor
import com.example.data.OfflineMapTileCache
import com.example.data.QuranRepository
import com.example.domain.AsrMadhab
import com.example.domain.CalculationMethod
import com.example.domain.LatLngPoint
import com.example.domain.OfflineDownloadEstimator
import com.example.domain.OfflineDownloadSelection
import com.example.domain.OfflineLibraryStatus
import com.example.domain.PrayerAlertSound
import com.example.domain.QuranReciterOption
import com.example.domain.QuranTafsirOption
import com.example.domain.QuranTranslationOption
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class OfflineBatchUiState(
    val isDownloading: Boolean = false,
    val progressFraction: Float = 0f,
    val progressText: String? = null,
    val statsRefreshTick: Int = 0,
    val completionTick: Int = 0,
    val completionMessage: String? = null
)

/**
 * Process-scoped offline pack downloader backed by [OfflineDownloadService]
 * (`foregroundServiceType="dataSync"`) so large downloads continue uninterrupted when the user
 * switches apps or leaves the screen, and emit smooth weighted progress.
 */
class OfflineDownloadController private constructor(context: Context) {

    private val appContext = context.applicationContext
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    private val repository by lazy { MasjidRepository(appContext) }
    private val quranRepository by lazy { QuranRepository(appContext) }
    private val hadithRepository by lazy { HadithRepository(appContext) }
    private val audioPlayer by lazy { QuranPlaybackController.getInstance(appContext).audioPlayer }
    private val locationProvider by lazy { LocationProvider(appContext) }
    private val networkMonitor by lazy { NetworkMonitor(appContext) }

    private var downloadJob: Job? = null
    @Volatile
    private var lastServiceSyncAtMs: Long = 0L

    private val _state = MutableStateFlow(OfflineBatchUiState())
    val state: StateFlow<OfflineBatchUiState> = _state.asStateFlow()

    fun startDownload(
        selection: OfflineDownloadSelection,
        status: OfflineLibraryStatus,
        mapPointHint: LatLngPoint?,
        searchRadiusKm: Int,
        calculationMethod: CalculationMethod,
        asrMadhab: AsrMadhab
    ) {
        if (!networkMonitor.isCurrentlyOnline()) {
            _state.update {
                it.copy(
                    completionTick = it.completionTick + 1,
                    completionMessage = "Connect to the internet to download offline packs."
                )
            }
            return
        }
        if (_state.value.isDownloading) return

        val selectedTafsirs = QuranTafsirOption.entries.filter {
            selection.selectedTafsirIds.contains(it.id) && !status.isTafsirComplete(it)
        }
        val selectedReciters = QuranReciterOption.entries.filter {
            selection.selectedReciterIds.contains(it.id) && !status.isReciterComplete(it)
        }
        val needMap = selection.includeAreaMap && !status.areaSaved
        val pendingQuranEditions = if (selection.includeQuranText) {
            QuranTranslationOption.entries.filter {
                quranRepository.getCachedSurahNumbers(it.editionId).size < 114
            }
        } else {
            emptyList()
        }
        val needHadith = selection.includeHadithBooks && !status.isAllHadithComplete
        val needAdhan = selection.includeAdhanAlerts && !status.isAllAdhanComplete

        data class WeightedStep(
            val weightMb: Double,
            val run: suspend (onProgress: (label: String, subFraction: Float) -> Unit) -> Unit
        )

        var missingLocationForMap = false
        val steps = ArrayList<WeightedStep>()

        if (needMap) {
            val weight = OfflineDownloadEstimator.remainingMapMb(status).coerceAtLeast(3.0)
            steps.add(
                WeightedStep(weight) { onProgress ->
                    val mapPoint = mapPointHint ?: locationProvider.getCurrentOrLastLocation()
                    if (mapPoint != null) {
                        onProgress("Saving nearby masjids & routes…", 0.08f)
                        repository.cacheNearbyMasjidsAndRoutesOffline(
                            center = mapPoint,
                            method = calculationMethod,
                            madhab = asrMadhab,
                            radiusMeters = searchRadiusKm * 1000.0
                        )
                        val tilesResult = OfflineMapTileCache.downloadAreaTiles(
                            context = appContext,
                            center = mapPoint,
                            radiusKm = 4.0
                        ) { done, total ->
                            val sub = if (total > 0) done.toFloat() / total.toFloat() else 0f
                            onProgress("Map tiles ($done / $total)…", 0.2f + 0.8f * sub)
                        }
                        if (tilesResult.downloadedTiles > 0) {
                            OfflineMapTileCache.markAreaOfflineSaved(appContext)
                        }
                    } else {
                        missingLocationForMap = true
                    }
                }
            )
        }

        if (pendingQuranEditions.isNotEmpty()) {
            val perEditionWeight = (OfflineDownloadEstimator.remainingQuranTextMb(status) /
                pendingQuranEditions.size.toDouble()).coerceAtLeast(1.5)
            for (edition in pendingQuranEditions) {
                steps.add(
                    WeightedStep(perEditionWeight) { onProgress ->
                        onProgress("Qur'an (${edition.shortLabel})…", 0f)
                        quranRepository.downloadCompleteEditionOffline(edition) { done, _ ->
                            onProgress("Qur'an ${edition.shortLabel} ($done / 114)…", done / 114f)
                        }
                    }
                )
            }
        }

        for (tafsir in selectedTafsirs) {
            val weight = OfflineDownloadEstimator.remainingTafsirMb(status, tafsir).coerceAtLeast(1.5)
            steps.add(
                WeightedStep(weight) { onProgress ->
                    onProgress("Tafsir ${tafsir.shortLabel}…", 0f)
                    quranRepository.downloadCompleteTafsirOffline(tafsir) { done, _ ->
                        onProgress("Tafsir ${tafsir.shortLabel} ($done / 114)…", done / 114f)
                    }
                }
            )
        }

        if (needHadith) {
            val weight = OfflineDownloadEstimator.remainingHadithMb(status).coerceAtLeast(4.0)
            steps.add(
                WeightedStep(weight) { onProgress ->
                    onProgress("Hadith Library (21 books)…", 0f)
                    hadithRepository.downloadAllBooksOffline(
                        onProgress = { done, total, bookTitle ->
                            val sub = if (total > 0) done.toFloat() / total.toFloat() else 0f
                            onProgress("Hadith: $bookTitle ($done / $total)…", sub)
                        },
                        onBookSubProgress = { completedBooks, bookFrac, total, bookTitle ->
                            val sub = if (total > 0) {
                                ((completedBooks + bookFrac.coerceIn(0f, 1f)) / total.toFloat())
                            } else {
                                0f
                            }
                            val pct = (bookFrac * 100f).toInt().coerceIn(0, 99)
                            val label = if (bookFrac > 0.01f && bookFrac < 0.99f) {
                                "Hadith ($completedBooks/$total): $bookTitle $pct%…"
                            } else {
                                "Hadith: $bookTitle (${completedBooks}/$total)…"
                            }
                            onProgress(label, sub)
                        }
                    )
                }
            )
        }

        if (needAdhan) {
            val weight = OfflineDownloadEstimator.remainingAdhanMb(status).coerceAtLeast(1.0)
            steps.add(
                WeightedStep(weight) { onProgress ->
                    val adhanSounds = PrayerAlertSound.entries.filter { it.isAdhanAudio }
                    adhanSounds.forEachIndexed { idx, sound ->
                        onProgress("Adhan alert: ${sound.displayName}…", idx.toFloat() / adhanSounds.size.toFloat())
                        AdhanAudioPlayer.downloadAndCache(appContext, sound)
                    }
                }
            )
        }

        for (reciter in selectedReciters) {
            val weight = OfflineDownloadEstimator.remainingReciterMb(status, reciter).coerceAtLeast(15.0)
            steps.add(
                WeightedStep(weight) { onProgress ->
                    onProgress("Recitation: ${reciter.shortLabel}…", 0f)
                    audioPlayer.downloadFullReciterAudioOffline(
                        reciter = reciter,
                        onAyahProgress = { doneAyahs, totalAyahs, surahName ->
                            val sub = if (totalAyahs > 0) doneAyahs.toFloat() / totalAyahs.toFloat() else 0f
                            onProgress("${reciter.shortLabel} · $surahName ($doneAyahs/$totalAyahs ayahs)…", sub)
                        },
                        onProgress = { doneSurahs, totalSurahs, surahName ->
                            val sub = if (totalSurahs > 0) doneSurahs.toFloat() / totalSurahs.toFloat() else 0f
                            onProgress("${reciter.shortLabel} · $surahName ($doneSurahs/$totalSurahs Surahs)…", sub)
                        }
                    )
                }
            )
        }

        if (steps.isEmpty()) {
            _state.update {
                it.copy(
                    completionTick = it.completionTick + 1,
                    completionMessage = "Everything selected is already downloaded offline."
                )
            }
            return
        }

        val totalWeightMb = steps.sumOf { it.weightMb }.coerceAtLeast(1.0)
        downloadJob?.cancel()
        downloadJob = scope.launch {
            _state.update {
                it.copy(
                    isDownloading = true,
                    progressFraction = 0.005f,
                    progressText = "Preparing offline download…"
                )
            }
            startOrSyncForegroundService(force = true)

            var completedWeightMb = 0.0
            try {
                for (step in steps) {
                    step.run { label, subFraction ->
                        val frac = computeWeightedFraction(
                            completedWeight = completedWeightMb,
                            currentWeight = step.weightMb,
                            subFraction = subFraction,
                            totalWeight = totalWeightMb
                        )
                        _state.update {
                            it.copy(
                                isDownloading = true,
                                progressFraction = frac,
                                progressText = label
                            )
                        }
                        maybeThrottledServiceSync()
                    }
                    completedWeightMb += step.weightMb
                    _state.update {
                        it.copy(
                            statsRefreshTick = it.statsRefreshTick + 1,
                            progressFraction = (completedWeightMb / totalWeightMb).toFloat().coerceIn(0f, 0.99f)
                        )
                    }
                    startOrSyncForegroundService(force = true)
                }

                _state.update {
                    it.copy(
                        isDownloading = false,
                        progressFraction = 1f,
                        progressText = null,
                        statsRefreshTick = it.statsRefreshTick + 1,
                        completionTick = it.completionTick + 1,
                        completionMessage = if (missingLocationForMap) {
                            "Offline packs downloaded. Enable GPS or search a city to cache local map tiles."
                        } else {
                            "Offline download complete!"
                        }
                    )
                }
            } catch (_: CancellationException) {
                _state.update {
                    it.copy(
                        isDownloading = false,
                        progressText = null,
                        statsRefreshTick = it.statsRefreshTick + 1
                    )
                }
            } catch (t: Throwable) {
                _state.update {
                    it.copy(
                        isDownloading = false,
                        progressText = null,
                        statsRefreshTick = it.statsRefreshTick + 1,
                        completionTick = it.completionTick + 1,
                        completionMessage = t.message
                            ?: "Offline download paused. Connect to the internet and resume anytime."
                    )
                }
            } finally {
                stopServiceOnly()
            }
        }
    }

    fun cancelDownload() {
        downloadJob?.cancel()
        downloadJob = null
        _state.update {
            it.copy(
                isDownloading = false,
                progressText = null,
                statsRefreshTick = it.statsRefreshTick + 1
            )
        }
        stopServiceOnly()
    }

    private fun startOrSyncForegroundService(force: Boolean) {
        val now = System.currentTimeMillis()
        if (!force && now - lastServiceSyncAtMs < 750L) return
        lastServiceSyncAtMs = now
        runCatching {
            val intent = Intent(appContext, OfflineDownloadService::class.java).apply {
                action = OfflineDownloadService.ACTION_SYNC
            }
            ContextCompat.startForegroundService(appContext, intent)
        }
    }

    private fun maybeThrottledServiceSync() {
        startOrSyncForegroundService(force = false)
    }

    private fun stopServiceOnly() {
        runCatching {
            appContext.stopService(Intent(appContext, OfflineDownloadService::class.java))
        }
    }

    companion object {
        @Volatile
        private var instance: OfflineDownloadController? = null

        fun getInstance(context: Context): OfflineDownloadController =
            instance ?: synchronized(this) {
                instance ?: OfflineDownloadController(context).also { instance = it }
            }

        fun computeWeightedFraction(
            completedWeight: Double,
            currentWeight: Double,
            subFraction: Float,
            totalWeight: Double
        ): Float {
            if (totalWeight <= 0.0) return 0f
            val clampedSub = subFraction.coerceIn(0f, 1f).toDouble()
            return ((completedWeight + currentWeight * clampedSub) / totalWeight)
                .toFloat()
                .coerceIn(0f, 1f)
        }
    }
}
