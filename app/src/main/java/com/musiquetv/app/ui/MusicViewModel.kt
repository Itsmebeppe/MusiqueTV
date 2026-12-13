package com.musiquetv.app.ui

import android.app.Application
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import androidx.media3.common.MediaItem
import androidx.media3.common.MediaMetadata
import androidx.media3.common.Player
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.session.MediaSession
import com.musiquetv.app.data.Catalogs
import com.musiquetv.app.data.Source
import com.musiquetv.app.data.Track
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch

class MusicViewModel(app: Application) : AndroidViewModel(app) {

    val player: ExoPlayer = ExoPlayer.Builder(app).build()
    // Permet d'utiliser les touches Lecture/Pause de la télécommande
    private val session = MediaSession.Builder(app, player).build()

    var source by mutableStateOf(Source.RADIO)
        private set
    var query by mutableStateOf("")
    var items by mutableStateOf<List<Track>>(emptyList())
        private set
    var loading by mutableStateOf(false)
        private set
    var error by mutableStateOf<String?>(null)
        private set
    /** Album Internet Archive ouvert (null = liste des albums). */
    var openAlbum by mutableStateOf<Track?>(null)
        private set

    var nowPlaying by mutableStateOf<Track?>(null)
        private set
    var isPlaying by mutableStateOf(false)
        private set
    var hasStoragePermission by mutableStateOf(false)

    private var queue: List<Track> = emptyList()
    private var loadJob: Job? = null

    init {
        player.addListener(object : Player.Listener {
            override fun onIsPlayingChanged(playing: Boolean) { isPlaying = playing }
            override fun onMediaItemTransition(item: MediaItem?, reason: Int) {
                nowPlaying = queue.getOrNull(player.currentMediaItemIndex)
            }
            override fun onPlayerError(e: androidx.media3.common.PlaybackException) {
                error = "Lecture impossible : ${e.errorCodeName}"
            }
        })
        load()
    }

    fun selectSource(s: Source) {
        if (s == source && openAlbum == null) return
        source = s
        openAlbum = null
        load()
    }

    fun search() = load()

    fun load() {
        loadJob?.cancel()
        loadJob = viewModelScope.launch {
            loading = true
            error = null
            try {
                val q = query.trim().ifBlank { null }
                items = when (source) {
                    Source.RADIO -> Catalogs.radios(q)
                    Source.JAMENDO -> {
                        if (!Catalogs.jamendoReady) {
                            error = "Jamendo : ajoute ta clé gratuite (voir le guide)."
                        }
                        Catalogs.jamendo(q)
                    }
                    Source.ARCHIVE -> Catalogs.archive(q)
                    Source.LOCAL -> {
                        if (!hasStoragePermission) error = "Autorise l'accès aux fichiers audio."
                        Catalogs.localFiles(getApplication(), q)
                    }
                }
                if (items.isEmpty() && error == null) error = "Aucun résultat."
            } catch (e: Exception) {
                items = emptyList()
                error = "Problème de connexion : ${e.message}"
            } finally {
                loading = false
            }
        }
    }

    fun onItemClick(track: Track, list: List<Track>) {
        if (track.source == Source.ARCHIVE && track.streamUrl == null) {
            openArchiveAlbum(track)
        } else {
            playList(list, list.indexOf(track).coerceAtLeast(0))
        }
    }

    fun closeAlbum() {
        openAlbum = null
        load()
    }

    private fun openArchiveAlbum(album: Track) {
        loadJob?.cancel()
        loadJob = viewModelScope.launch {
            loading = true
            error = null
            try {
                openAlbum = album
                items = Catalogs.archiveAlbumTracks(album)
                if (items.isEmpty()) error = "Pas de MP3 dans cet album."
            } catch (e: Exception) {
                error = "Problème de connexion : ${e.message}"
            } finally {
                loading = false
            }
        }
    }

    private fun playList(list: List<Track>, start: Int) {
        // Une radio se joue seule ; des morceaux s'enchaînent
        queue = if (list[start].isLive) listOf(list[start]) else list.filter { it.streamUrl != null }
        val startIndex = queue.indexOf(list[start]).coerceAtLeast(0)
        val mediaItems = queue.map { t ->
            MediaItem.Builder()
                .setUri(t.streamUrl)
                .setMediaId(t.id)
                .setMediaMetadata(
                    MediaMetadata.Builder().setTitle(t.title).setArtist(t.subtitle).build(),
                )
                .build()
        }
        error = null
        player.setMediaItems(mediaItems, startIndex, 0)
        player.prepare()
        player.play()
        nowPlaying = queue[startIndex]
    }

    fun togglePlay() { if (player.isPlaying) player.pause() else player.play() }
    fun next() { if (player.hasNextMediaItem()) player.seekToNextMediaItem() }
    fun previous() { player.seekToPrevious() }
    fun stop() { player.stop(); player.clearMediaItems(); nowPlaying = null }

    override fun onCleared() {
        session.release()
        player.release()
    }
}
