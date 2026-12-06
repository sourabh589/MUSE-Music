package com.syvra.music.playback

import android.content.ComponentName
import android.content.Context
import android.net.Uri
import androidx.media3.common.MediaItem
import androidx.media3.common.MediaMetadata
import androidx.media3.common.PlaybackException
import androidx.media3.common.PlaybackParameters
import androidx.media3.common.Player
import androidx.media3.session.MediaController
import androidx.media3.session.SessionToken
import com.syvra.music.data.model.Song
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.guava.await
import kotlinx.coroutines.launch

enum class RepeatMode {
    OFF, ALL, ONE
}

data class PlaybackUiState(
    val currentSong: Song? = null,
    val queue: List<Song> = emptyList(),
    val currentIndex: Int = -1,
    val isPlaying: Boolean = false,
    val positionMs: Long = 0L,
    val durationMs: Long = 0L,
    val shuffleEnabled: Boolean = false,
    val repeatMode: RepeatMode = RepeatMode.OFF,
    val playbackSpeed: Float = 1.0f,
    val isBuffering: Boolean = false
)

class PlayerController(
    private val context: Context,
    private val scope: CoroutineScope,
    private val audioEffectController: AudioEffectController
) {
    private var controller: MediaController? = null
    private var progressJob: Job? = null
    private var activeQueue: MutableList<Song> = mutableListOf()

    var onTrackTransitionCompleted: (() -> Unit)? = null
    var onPlaybackError: ((String) -> Unit)? = null
    var onHostPlaybackChanged: ((song: Song?, isPlaying: Boolean, positionMs: Long, speed: Float) -> Unit)? = null

    private val _state = MutableStateFlow(PlaybackUiState())
    val state: StateFlow<PlaybackUiState> = _state.asStateFlow()

    private val _positionMs = MutableStateFlow(0L)
    val positionMs: StateFlow<Long> = _positionMs.asStateFlow()

    private var suppressHostBroadcast: Boolean = false

    fun connect() {
        if (controller != null) return
        scope.launch {
            try {
                val token = SessionToken(context, ComponentName(context, SyvraPlaybackService::class.java))
                val mc = MediaController.Builder(context, token).buildAsync().await()
                controller = mc
                mc.addListener(playerListener)
                if (SyvraPlaybackService.audioSessionIdHolder > 0) {
                    audioEffectController.attachToSession(SyvraPlaybackService.audioSessionIdHolder)
                }
                startProgressLoop()
                syncStateFromPlayer()
            } catch (_: Exception) {
            }
        }
    }

    fun playQueue(songs: List<Song>, startIndex: Int = 0, playImmediately: Boolean = true) {
        if (songs.isEmpty()) return
        val safeIndex = startIndex.coerceIn(0, songs.lastIndex)
        activeQueue = songs.toMutableList()
        val mc = controller ?: run {
            connect()
            return
        }

        mc.setMediaItems(songs.map { it.toMediaItem() }, safeIndex, 0L)
        mc.prepare()
        mc.playWhenReady = playImmediately
        if (SyvraPlaybackService.audioSessionIdHolder > 0) {
            audioEffectController.attachToSession(SyvraPlaybackService.audioSessionIdHolder)
        }
        syncStateFromPlayer()
        notifyHostEvent()
    }

    fun playNext(song: Song) {
        val mc = controller ?: return
        if (activeQueue.isEmpty()) {
            playQueue(listOf(song), 0)
            return
        }
        val insertIndex = (mc.currentMediaItemIndex + 1).coerceIn(0, activeQueue.size)
        activeQueue.add(insertIndex, song)
        mc.addMediaItem(insertIndex, song.toMediaItem())
        syncStateFromPlayer()
    }

    fun addToQueue(song: Song) {
        val mc = controller ?: return
        if (activeQueue.isEmpty()) {
            playQueue(listOf(song), 0)
            return
        }
        activeQueue.add(song)
        mc.addMediaItem(song.toMediaItem())
        syncStateFromPlayer()
    }

    fun moveQueueItem(fromIndex: Int, toIndex: Int) {
        val mc = controller ?: return
        if (fromIndex !in activeQueue.indices || toIndex !in activeQueue.indices || fromIndex == toIndex) return
        val item = activeQueue.removeAt(fromIndex)
        activeQueue.add(toIndex, item)
        mc.moveMediaItem(fromIndex, toIndex)
        syncStateFromPlayer()
    }

    fun removeQueueItem(index: Int) {
        val mc = controller ?: return
        if (index !in activeQueue.indices) return
        activeQueue.removeAt(index)
        mc.removeMediaItem(index)
        syncStateFromPlayer()
    }

    fun clearQueue() {
        val mc = controller ?: return
        activeQueue.clear()
        mc.clearMediaItems()
        syncStateFromPlayer()
    }

    fun playRemoteRoomStream(
        streamUrl: String,
        title: String,
        artist: String,
        album: String,
        durationMs: Long,
        startPositionMs: Long,
        playImmediately: Boolean,
        speed: Float
    ) {
        val remoteSong = Song(
            id = -streamUrl.hashCode().toLong(),
            title = title,
            artist = artist,
            album = album,
            albumId = -1L,
            durationMs = durationMs,
            contentUri = Uri.parse(streamUrl),
            albumArtUri = null,
            isRemoteStream = true
        )
        suppressHostBroadcast = true
        try {
            activeQueue = mutableListOf(remoteSong)
            val mc = controller ?: return
            mc.setMediaItems(listOf(remoteSong.toMediaItem()), 0, startPositionMs.coerceAtLeast(0L))
            mc.setPlaybackParameters(PlaybackParameters(speed.coerceIn(0.5f, 2.0f)))
            mc.prepare()
            mc.playWhenReady = playImmediately
            syncStateFromPlayer()
        } finally {
            suppressHostBroadcast = false
        }
    }

    fun applyRemoteSyncState(isPlaying: Boolean, targetPositionMs: Long, speed: Float, forceSeek: Boolean = false) {
        val mc = controller ?: return
        suppressHostBroadcast = true
        try {
            val currentPos = mc.currentPosition
            val drift = kotlin.math.abs(currentPos - targetPositionMs)
            if (forceSeek || drift > 65L) {
                mc.seekTo(targetPositionMs.coerceAtLeast(0L))
            }
            if (kotlin.math.abs(mc.playbackParameters.speed - speed) > 0.01f) {
                mc.setPlaybackParameters(PlaybackParameters(speed.coerceIn(0.5f, 2.0f)))
            }
            if (mc.playWhenReady != isPlaying) {
                mc.playWhenReady = isPlaying
            }
            syncStateFromPlayer()
        } finally {
            suppressHostBroadcast = false
        }
    }

    fun togglePlayPause() {
        val mc = controller ?: return
        if (mc.isPlaying) mc.pause() else mc.play()
        syncStateFromPlayer()
        notifyHostEvent()
    }

    fun pause() {
        controller?.pause()
        syncStateFromPlayer()
        notifyHostEvent()
    }

    fun seekTo(positionMs: Long) {
        val mc = controller ?: return
        mc.seekTo(positionMs.coerceAtLeast(0L))
        _positionMs.value = positionMs.coerceAtLeast(0L)
        notifyHostEvent()
    }

    fun skipNext() {
        val mc = controller ?: return
        if (mc.hasNextMediaItem()) {
            mc.seekToNextMediaItem()
            syncStateFromPlayer()
            notifyHostEvent()
        }
    }

    fun skipPrevious() {
        val mc = controller ?: return
        if (mc.currentPosition > 3500L) {
            mc.seekTo(0L)
        } else if (mc.hasPreviousMediaItem()) {
            mc.seekToPreviousMediaItem()
        } else {
            mc.seekTo(0L)
        }
        syncStateFromPlayer()
        notifyHostEvent()
    }

    fun jumpToQueueIndex(index: Int) {
        val mc = controller ?: return
        if (index in activeQueue.indices) {
            mc.seekTo(index, 0L)
            mc.play()
            syncStateFromPlayer()
            notifyHostEvent()
        }
    }

    fun toggleShuffle() {
        val mc = controller ?: return
        mc.shuffleModeEnabled = !mc.shuffleModeEnabled
        syncStateFromPlayer()
    }

    fun cycleRepeatMode() {
        val mc = controller ?: return
        mc.repeatMode = when (mc.repeatMode) {
            Player.REPEAT_MODE_OFF -> Player.REPEAT_MODE_ALL
            Player.REPEAT_MODE_ALL -> Player.REPEAT_MODE_ONE
            else -> Player.REPEAT_MODE_OFF
        }
        syncStateFromPlayer()
    }

    fun setPlaybackSpeed(speed: Float) {
        val clamped = speed.coerceIn(0.5f, 2.0f)
        controller?.setPlaybackParameters(PlaybackParameters(clamped))
        _state.value = _state.value.copy(playbackSpeed = clamped)
        notifyHostEvent()
    }

    fun setVolume(volume: Float) {
        controller?.volume = volume.coerceIn(0f, 1f)
    }

    private fun startProgressLoop() {
        progressJob?.cancel()
        progressJob = scope.launch {
            while (true) {
                val mc = controller
                if (mc != null && mc.mediaItemCount > 0) {
                    val pos = mc.currentPosition.coerceAtLeast(0L)
                    _positionMs.value = pos
                }
                delay(250L)
            }
        }
    }

    private fun syncStateFromPlayer() {
        val mc = controller ?: return
        val idx = mc.currentMediaItemIndex
        val currentSong = activeQueue.getOrNull(idx)
        val repeat = when (mc.repeatMode) {
            Player.REPEAT_MODE_ALL -> RepeatMode.ALL
            Player.REPEAT_MODE_ONE -> RepeatMode.ONE
            else -> RepeatMode.OFF
        }
        _state.value = _state.value.copy(
            currentSong = currentSong,
            queue = activeQueue.toList(),
            currentIndex = idx,
            isPlaying = mc.isPlaying || mc.playWhenReady,
            positionMs = mc.currentPosition.coerceAtLeast(0L),
            durationMs = mc.duration.takeIf { it > 0L } ?: currentSong?.durationMs ?: 0L,
            shuffleEnabled = mc.shuffleModeEnabled,
            repeatMode = repeat,
            playbackSpeed = mc.playbackParameters.speed,
            isBuffering = mc.playbackState == Player.STATE_BUFFERING
        )
    }

    private fun notifyHostEvent() {
        if (suppressHostBroadcast) return
        val s = _state.value
        onHostPlaybackChanged?.invoke(s.currentSong, s.isPlaying, s.positionMs, s.playbackSpeed)
    }

    private val playerListener = object : Player.Listener {
        override fun onIsPlayingChanged(isPlaying: Boolean) {
            syncStateFromPlayer()
            notifyHostEvent()
        }

        override fun onMediaItemTransition(mediaItem: MediaItem?, reason: Int) {
            if (reason == Player.MEDIA_ITEM_TRANSITION_REASON_AUTO) {
                onTrackTransitionCompleted?.invoke()
            }
            syncStateFromPlayer()
            notifyHostEvent()
        }

        override fun onPlayerError(error: PlaybackException) {
            onPlaybackError?.invoke("Stream unavailable—try another station")
        }

        override fun onPlaybackStateChanged(playbackState: Int) {
            if (playbackState == Player.STATE_ENDED) {
                onTrackTransitionCompleted?.invoke()
            }
            syncStateFromPlayer()
        }
    }

    private fun Song.toMediaItem(): MediaItem {
        return MediaItem.Builder()
            .setMediaId(id.toString())
            .setUri(contentUri)
            .setMediaMetadata(
                MediaMetadata.Builder()
                    .setTitle(title)
                    .setArtist(artist)
                    .setAlbumTitle(album)
                    .setArtworkUri(albumArtUri)
                    .build()
            )
            .build()
    }

    fun release() {
        progressJob?.cancel()
        controller?.removeListener(playerListener)
        controller?.release()
        controller = null
    }
}
