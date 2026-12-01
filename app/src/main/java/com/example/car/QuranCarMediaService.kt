package com.example.car

import android.app.PendingIntent
import android.content.ContentResolver
import android.content.Intent
import android.content.pm.ApplicationInfo
import android.net.Uri
import android.os.Bundle
import android.support.v4.media.MediaBrowserCompat
import android.support.v4.media.MediaDescriptionCompat
import android.support.v4.media.MediaMetadataCompat
import android.support.v4.media.session.MediaSessionCompat
import android.support.v4.media.session.PlaybackStateCompat
import androidx.media.MediaBrowserServiceCompat
import com.example.MainActivity
import com.example.R
import com.example.audio.QuranPlaybackController
import com.example.audio.QuranPlaybackSnapshot
import com.example.data.BookmarksAndMasjidExtrasRepository
import com.example.data.UserPreferencesRepository
import com.example.domain.IslamicCalendar
import com.example.domain.SurahCatalog
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import java.util.Locale

/**
 * Android Auto & Bluetooth MediaBrowserServiceCompat exposing Qur'an recitations,
 * Jumu'ah Quick Play, 114 Surahs, 30 Juz, Bookmarks, and Qari selection.
 */
class QuranCarMediaService : MediaBrowserServiceCompat() {

    private lateinit var playbackController: QuranPlaybackController
    private lateinit var prefs: UserPreferencesRepository
    private lateinit var extrasRepo: BookmarksAndMasjidExtrasRepository
    private lateinit var mediaSession: MediaSessionCompat
    private val serviceScope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
    private var snapshotJob: Job? = null

    override fun onCreate() {
        super.onCreate()
        playbackController = QuranPlaybackController.getInstance(applicationContext)
        prefs = UserPreferencesRepository(applicationContext)
        extrasRepo = BookmarksAndMasjidExtrasRepository.getInstance(applicationContext)

        val sessionActivityPi = PendingIntent.getActivity(
            this,
            910,
            Intent(this, MainActivity::class.java).apply {
                flags = Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP
            },
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        mediaSession = MediaSessionCompat(this, "MasjidMapCarMediaSession").apply {
            setSessionActivity(sessionActivityPi)
            setCallback(CarMediaSessionCallback())
            isActive = true
        }
        sessionToken = mediaSession.sessionToken

        snapshotJob = serviceScope.launch {
            playbackController.snapshot.collect { snap ->
                syncMediaSession(snap)
            }
        }
    }

    override fun onGetRoot(
        clientPackageName: String,
        clientUid: Int,
        rootHints: Bundle?
    ): BrowserRoot? {
        if (!isAllowedMediaBrowserClient(clientPackageName)) {
            return null
        }
        val extras = Bundle().apply {
            putInt(
                KEY_CONTENT_STYLE_BROWSABLE,
                VALUE_CONTENT_STYLE_LIST_ITEM
            )
            putInt(
                KEY_CONTENT_STYLE_PLAYABLE,
                VALUE_CONTENT_STYLE_LIST_ITEM
            )
        }
        return BrowserRoot(QuranCarBrowseHelper.ROOT_ID, extras)
    }

    override fun onLoadChildren(
        parentId: String,
        result: Result<MutableList<MediaBrowserCompat.MediaItem>>
    ) {
        if (parentId == QuranCarBrowseHelper.ROOT_ID) {
            val rootItems = QuranCarBrowseHelper.rootTabs().map(::toMediaItem).toMutableList()
            result.sendResult(rootItems)
            return
        }

        result.detach()
        serviceScope.launch(Dispatchers.IO) {
            val settings = runCatching { prefs.settingsFlow.first() }.getOrNull()
            val snap = playbackController.snapshot.value
            val bookmarks = extrasRepo.quranBookmarks.value
            val isJumuah = IslamicCalendar.resolveJumuahWindowStatus().isActive ||
                IslamicCalendar.isJumuah()

            val nodes = QuranCarBrowseHelper.childrenFor(
                parentId = parentId,
                lastReadSurah = settings?.lastReadSurah ?: snap.playingSurah ?: 1,
                lastReadAyah = settings?.lastReadAyah ?: snap.playingAyah ?: 1,
                activeReciter = snap.reciter,
                bookmarks = bookmarks,
                isJumuahWindow = isJumuah
            )
            result.sendResult(nodes.map(::toMediaItem).toMutableList())
        }
    }

    private fun toMediaItem(node: CarMediaNode): MediaBrowserCompat.MediaItem {
        val descBuilder = MediaDescriptionCompat.Builder()
            .setMediaId(node.mediaId)
            .setTitle(node.title)
            .setSubtitle(node.subtitle)

        iconUriForName(node.iconResName)?.let { descBuilder.setIconUri(it) }

        var flags = 0
        if (node.isBrowsable) flags = flags or MediaBrowserCompat.MediaItem.FLAG_BROWSABLE
        if (node.isPlayable) flags = flags or MediaBrowserCompat.MediaItem.FLAG_PLAYABLE

        return MediaBrowserCompat.MediaItem(descBuilder.build(), flags)
    }

    private fun iconUriForName(name: String?): Uri? {
        val resId = when (name) {
            "ic_car_quick_play" -> R.drawable.ic_car_quick_play
            "ic_car_book" -> R.drawable.ic_car_book
            "ic_car_reciter" -> R.drawable.ic_car_reciter
            else -> return null
        }
        return Uri.Builder()
            .scheme(ContentResolver.SCHEME_ANDROID_RESOURCE)
            .authority(packageName)
            .appendPath(resId.toString())
            .build()
    }

    private fun syncMediaSession(snap: QuranPlaybackSnapshot) {
        val surahNum = snap.playingSurah
        val ayahNum = snap.playingAyah

        if (surahNum != null && ayahNum != null) {
            val surah = SurahCatalog.byNumber(surahNum)
            val meta = MediaMetadataCompat.Builder()
                .putString(MediaMetadataCompat.METADATA_KEY_MEDIA_ID, "play_ayah:$surahNum:$ayahNum")
                .putString(MediaMetadataCompat.METADATA_KEY_TITLE, "${surah.nameEnglish} · Ayah $surahNum:$ayahNum")
                .putString(MediaMetadataCompat.METADATA_KEY_DISPLAY_TITLE, "${surah.nameEnglish} ($surahNum:$ayahNum)")
                .putString(MediaMetadataCompat.METADATA_KEY_DISPLAY_SUBTITLE, snap.reciter.displayName)
                .putString(MediaMetadataCompat.METADATA_KEY_ARTIST, snap.reciter.displayName)
                .putString(MediaMetadataCompat.METADATA_KEY_ALBUM, "Al-Qur'an · ${surah.nameMeaning}")
                .putLong(MediaMetadataCompat.METADATA_KEY_DURATION, snap.durationMs.coerceAtLeast(0L))
                .putLong(MediaMetadataCompat.METADATA_KEY_TRACK_NUMBER, ayahNum.toLong())
                .putLong(MediaMetadataCompat.METADATA_KEY_NUM_TRACKS, surah.ayahCount.toLong())
                .build()
            mediaSession.setMetadata(meta)
        }

        val stateCode = when {
            snap.isBuffering -> PlaybackStateCompat.STATE_BUFFERING
            snap.isPlaying -> PlaybackStateCompat.STATE_PLAYING
            snap.playingSurah != null -> PlaybackStateCompat.STATE_PAUSED
            else -> PlaybackStateCompat.STATE_NONE
        }

        val actions = PlaybackStateCompat.ACTION_PLAY or
            PlaybackStateCompat.ACTION_PAUSE or
            PlaybackStateCompat.ACTION_PLAY_PAUSE or
            PlaybackStateCompat.ACTION_SKIP_TO_NEXT or
            PlaybackStateCompat.ACTION_SKIP_TO_PREVIOUS or
            PlaybackStateCompat.ACTION_SEEK_TO or
            PlaybackStateCompat.ACTION_STOP or
            PlaybackStateCompat.ACTION_PLAY_FROM_MEDIA_ID or
            PlaybackStateCompat.ACTION_PLAY_FROM_SEARCH

        val speedLabel = String.format(Locale.US, "Speed %.2gx", snap.playbackSpeed).replace(".00x", "x")
        val autoLabel = if (snap.autoAdvanceAyah) "Auto-Next On" else "Auto-Next Off"

        val stateBuilder = PlaybackStateCompat.Builder()
            .setActions(actions)
            .setState(
                stateCode,
                snap.positionMs.coerceAtLeast(0L),
                if (snap.isPlaying) snap.playbackSpeed else 0f
            )
            .addCustomAction(
                PlaybackStateCompat.CustomAction.Builder(
                    ACTION_CYCLE_SPEED,
                    speedLabel,
                    R.drawable.ic_car_speed
                ).build()
            )
            .addCustomAction(
                PlaybackStateCompat.CustomAction.Builder(
                    ACTION_TOGGLE_AUTO_ADVANCE,
                    autoLabel,
                    R.drawable.ic_car_auto_next
                ).build()
            )

        snap.errorMessage?.let { err ->
            stateBuilder.setErrorMessage(PlaybackStateCompat.ERROR_CODE_APP_ERROR, err)
        }

        mediaSession.setPlaybackState(stateBuilder.build())
    }

    private fun playFromLastSavedOrDefault() {
        val current = playbackController.snapshot.value
        if (current.playingSurah != null) {
            playbackController.resumePlayback()
            return
        }
        serviceScope.launch {
            val settings = runCatching { prefs.settingsFlow.first() }.getOrNull()
            val surah = settings?.lastReadSurah ?: 1
            val ayah = settings?.lastReadAyah ?: 1
            val reciter = settings?.quranReciter ?: current.reciter
            playbackController.playAyah(surah, ayah, reciter)
        }
    }

    private fun executeCarPlayCommand(command: CarPlayCommand) {
        when (command) {
            is CarPlayCommand.PlayAyah -> {
                val reciter = command.reciter ?: playbackController.snapshot.value.reciter
                if (command.reciter != null) {
                    serviceScope.launch { prefs.setQuranReciter(command.reciter) }
                }
                playbackController.playAyah(command.surahNumber, command.ayahNumber, reciter)
                serviceScope.launch { prefs.setLastReadPosition(command.surahNumber, command.ayahNumber) }
            }
            is CarPlayCommand.SelectReciter -> {
                serviceScope.launch { prefs.setQuranReciter(command.reciter) }
                val current = playbackController.snapshot.value
                if (current.playingSurah != null && current.playingAyah != null) {
                    playbackController.setReciter(command.reciter)
                    if (!current.isPlaying) {
                        playbackController.playAyah(current.playingSurah, current.playingAyah, command.reciter)
                    }
                } else {
                    serviceScope.launch {
                        val settings = runCatching { prefs.settingsFlow.first() }.getOrNull()
                        val surah = settings?.lastReadSurah ?: 1
                        val ayah = settings?.lastReadAyah ?: 1
                        playbackController.playAyah(surah, ayah, command.reciter)
                    }
                }
            }
        }
    }

    private fun isAllowedMediaBrowserClient(clientPackage: String): Boolean {
        val isDebuggable = (applicationInfo.flags and ApplicationInfo.FLAG_DEBUGGABLE) != 0
        if (isDebuggable) return true
        return clientPackage == packageName ||
            clientPackage in ALLOWED_CAR_AND_ASSISTANT_PACKAGES
    }

    private inner class CarMediaSessionCallback : MediaSessionCompat.Callback() {
        override fun onPlay() {
            playFromLastSavedOrDefault()
        }

        override fun onPause() {
            playbackController.pausePlayback()
        }

        override fun onSkipToNext() {
            playbackController.playNextAyah()
        }

        override fun onSkipToPrevious() {
            playbackController.playPreviousAyah()
        }

        override fun onStop() {
            playbackController.stopAudio()
        }

        override fun onSeekTo(pos: Long) {
            val dur = playbackController.snapshot.value.durationMs
            if (dur > 0L) {
                playbackController.seekToFraction((pos.toFloat() / dur.toFloat()).coerceIn(0f, 1f))
            }
        }

        override fun onPlayFromMediaId(mediaId: String?, extras: Bundle?) {
            val cmd = QuranCarBrowseHelper.resolvePlayCommand(mediaId)
            if (cmd != null) {
                executeCarPlayCommand(cmd)
            } else {
                playFromLastSavedOrDefault()
            }
        }

        override fun onPlayFromSearch(query: String?, extras: Bundle?) {
            val currentSurah = playbackController.snapshot.value.playingSurah
            val cmd = QuranCarBrowseHelper.resolveVoiceSearch(query, currentSurah)
            executeCarPlayCommand(cmd)
        }

        override fun onCustomAction(action: String?, extras: Bundle?) {
            when (action) {
                ACTION_CYCLE_SPEED -> playbackController.cycleSpeed()
                ACTION_TOGGLE_AUTO_ADVANCE -> playbackController.toggleAutoAdvance()
            }
        }
    }

    override fun onDestroy() {
        super.onDestroy()
        snapshotJob?.cancel()
        mediaSession.isActive = false
        mediaSession.release()
        serviceScope.cancel()
    }

    companion object {
        private const val ACTION_CYCLE_SPEED = "com.example.car.ACTION_CYCLE_SPEED"
        private const val ACTION_TOGGLE_AUTO_ADVANCE = "com.example.car.ACTION_TOGGLE_AUTO_ADVANCE"
        private const val KEY_CONTENT_STYLE_BROWSABLE = "android.media.browse.CONTENT_STYLE_BROWSABLE_HINT"
        private const val KEY_CONTENT_STYLE_PLAYABLE = "android.media.browse.CONTENT_STYLE_PLAYABLE_HINT"
        private const val VALUE_CONTENT_STYLE_LIST_ITEM = 1

        private val ALLOWED_CAR_AND_ASSISTANT_PACKAGES = setOf(
            "com.google.android.projection.gearhead", // Android Auto
            "com.android.car.media",                  // AAOS Media
            "com.google.android.googlequicksearchbox", // Google Assistant
            "com.android.bluetooth",
            "com.android.systemui",
            "com.google.android.wearable.app"
        )
    }
}
