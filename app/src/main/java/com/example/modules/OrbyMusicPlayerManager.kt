package com.example.modules

import android.content.ContentUris
import android.content.Context
import android.media.AudioAttributes
import android.media.MediaPlayer
import android.net.Uri
import android.provider.MediaStore
import android.provider.OpenableColumns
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
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL
import java.net.URLEncoder

data class OrbyTrack(
    val id: String,
    val title: String,
    val artist: String,
    val sourceUri: String,
    val durationMs: Long = 30_000L,
    val isLocal: Boolean = false
)

data class MusicPlayerState(
    val tracks: List<OrbyTrack> = emptyList(),
    val localTracks: List<OrbyTrack> = emptyList(),
    val currentTrack: OrbyTrack? = null,
    val isPlaying: Boolean = false,
    val isBuffering: Boolean = false,
    val currentPositionMs: Long = 0L,
    val durationMs: Long = 0L,
    val searchQuery: String = "",
    val activeTabIsLocal: Boolean = false,
    val statusMessage: String = "Pesquise músicas online ou toque arquivos do seu celular aqui dentro."
)

/**
 * Player de Música nativo dentro do próprio Orby / ORBOS.
 * Suporta músicas locais do dispositivo (MediaStore / Seletor) e busca + streaming gratuito (iTunes API, sem chave).
 */
class OrbyMusicPlayerManager(private val context: Context) {

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main)
    private val _state = MutableStateFlow(MusicPlayerState())
    val state: StateFlow<MusicPlayerState> = _state.asStateFlow()

    private var mediaPlayer: MediaPlayer? = null
    private var progressJob: Job? = null

    init {
        refreshLocalMusic()
        scope.launch {
            searchOnlineTracks("synthwave lofi chill", autoPlayFirst = false)
        }
    }

    fun setTabLocal(isLocal: Boolean) {
        _state.update { it.copy(activeTabIsLocal = isLocal) }
        if (isLocal) refreshLocalMusic()
    }

    fun updateSearchQuery(query: String) {
        _state.update { it.copy(searchQuery = query) }
    }

    fun refreshLocalMusic() {
        scope.launch(Dispatchers.IO) {
            val found = mutableListOf<OrbyTrack>()
            try {
                val projection = arrayOf(
                    MediaStore.Audio.Media._ID,
                    MediaStore.Audio.Media.TITLE,
                    MediaStore.Audio.Media.ARTIST,
                    MediaStore.Audio.Media.DURATION
                )
                val selection = "${MediaStore.Audio.Media.IS_MUSIC} != 0"
                context.contentResolver.query(
                    MediaStore.Audio.Media.EXTERNAL_CONTENT_URI,
                    projection,
                    selection,
                    null,
                    "${MediaStore.Audio.Media.TITLE} ASC"
                )?.use { cursor ->
                    val idCol = cursor.getColumnIndexOrThrow(MediaStore.Audio.Media._ID)
                    val titleCol = cursor.getColumnIndexOrThrow(MediaStore.Audio.Media.TITLE)
                    val artistCol = cursor.getColumnIndexOrThrow(MediaStore.Audio.Media.ARTIST)
                    val durCol = cursor.getColumnIndexOrThrow(MediaStore.Audio.Media.DURATION)

                    while (cursor.moveToNext() && found.size < 60) {
                        val id = cursor.getLong(idCol)
                        val title = cursor.getString(titleCol) ?: "Faixa sem título"
                        val artist = cursor.getString(artistCol)?.takeIf { it != "<unknown>" } ?: "Artista Desconhecido"
                        val duration = cursor.getLong(durCol).coerceAtLeast(1000L)
                        val contentUri = ContentUris.withAppendedId(
                            MediaStore.Audio.Media.EXTERNAL_CONTENT_URI,
                            id
                        )
                        found.add(
                            OrbyTrack(
                                id = "local_$id",
                                title = title,
                                artist = artist,
                                sourceUri = contentUri.toString(),
                                durationMs = duration,
                                isLocal = true
                            )
                        )
                    }
                }
            } catch (_: Exception) {}

            _state.update { it.copy(localTracks = found) }
        }
    }

    fun addAndPlayPickedAudioUri(uri: Uri) {
        var displayName = "Áudio Selecionado"
        try {
            context.contentResolver.query(uri, null, null, null, null)?.use { cursor ->
                val idx = cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME)
                if (cursor.moveToFirst() && idx >= 0) {
                    displayName = cursor.getString(idx)?.substringBeforeLast(".") ?: displayName
                }
            }
        } catch (_: Exception) {}

        val track = OrbyTrack(
            id = "picked_${System.currentTimeMillis()}",
            title = displayName,
            artist = "Arquivo do Dispositivo",
            sourceUri = uri.toString(),
            durationMs = 0L,
            isLocal = true
        )
        _state.update { current ->
            current.copy(
                localTracks = listOf(track) + current.localTracks,
                activeTabIsLocal = true
            )
        }
        playTrack(track)
    }

    suspend fun searchOnlineTracks(
        query: String,
        autoPlayFirst: Boolean = false
    ): List<OrbyTrack> = withContext(Dispatchers.IO) {
        val clean = query.trim().ifBlank { "lofi chill beats" }
        _state.update {
            it.copy(
                searchQuery = query,
                isBuffering = true,
                statusMessage = "Buscando '$clean' para tocar no Orby..."
            )
        }

        val list = mutableListOf<OrbyTrack>()
        try {
            val encoded = URLEncoder.encode(clean, "UTF-8")
            val url = "https://itunes.apple.com/search?term=$encoded&media=music&entity=song&limit=15&country=BR"
            val conn = (URL(url).openConnection() as HttpURLConnection).apply {
                connectTimeout = 6000
                readTimeout = 6000
                setRequestProperty("User-Agent", "OrbyAssistant/2.0 (Android)")
            }
            if (conn.responseCode == 200) {
                val jsonText = conn.inputStream.bufferedReader().use { it.readText() }
                val root = JSONObject(jsonText)
                val results = root.optJSONArray("results")
                if (results != null) {
                    for (i in 0 until results.length()) {
                        val item = results.optJSONObject(i) ?: continue
                        val previewUrl = item.optString("previewUrl")
                        if (previewUrl.isBlank()) continue
                        val title = item.optString("trackName", "Música")
                        val artist = item.optString("artistName", "Artista")
                        val trackId = item.optLong("trackId", i.toLong())
                        list.add(
                            OrbyTrack(
                                id = "net_$trackId",
                                title = title,
                                artist = artist,
                                sourceUri = previewUrl,
                                durationMs = 30_000L,
                                isLocal = false
                            )
                        )
                    }
                }
            }
        } catch (_: Exception) {}

        withContext(Dispatchers.Main) {
            if (list.isNotEmpty()) {
                _state.update {
                    it.copy(
                        tracks = list,
                        isBuffering = false,
                        activeTabIsLocal = false,
                        statusMessage = "${list.size} faixas encontradas para '$clean'."
                    )
                }
                if (autoPlayFirst) {
                    playTrack(list.first())
                }
            } else {
                val localMatch = _state.value.localTracks.filter {
                    it.title.contains(clean, ignoreCase = true) || it.artist.contains(clean, ignoreCase = true)
                }
                _state.update {
                    it.copy(
                        isBuffering = false,
                        statusMessage = if (localMatch.isNotEmpty()) {
                            "Tocando música local correspondente."
                        } else {
                            "Nenhuma faixa encontrada para '$clean' agora."
                        }
                    )
                }
                if (autoPlayFirst && localMatch.isNotEmpty()) {
                    playTrack(localMatch.first())
                }
            }
        }
        list
    }

    fun playTrack(track: OrbyTrack) {
        progressJob?.cancel()
        releasePlayerOnly()

        _state.update {
            it.copy(
                currentTrack = track,
                isBuffering = true,
                isPlaying = false,
                currentPositionMs = 0L,
                durationMs = track.durationMs,
                statusMessage = "Carregando '${track.title}'..."
            )
        }

        try {
            val mp = MediaPlayer().apply {
                setAudioAttributes(
                    AudioAttributes.Builder()
                        .setUsage(AudioAttributes.USAGE_MEDIA)
                        .setContentType(AudioAttributes.CONTENT_TYPE_MUSIC)
                        .build()
                )
                if (track.sourceUri.startsWith("content://")) {
                    setDataSource(context, Uri.parse(track.sourceUri))
                } else {
                    setDataSource(track.sourceUri)
                }
                setOnPreparedListener { player ->
                    val dur = player.duration.toLong().coerceAtLeast(track.durationMs)
                    player.start()
                    _state.update {
                        it.copy(
                            isBuffering = false,
                            isPlaying = true,
                            durationMs = dur,
                            statusMessage = "Tocando agora: ${track.title} — ${track.artist}"
                        )
                    }
                    startProgressTicker()
                }
                setOnCompletionListener {
                    nextTrack()
                }
                setOnErrorListener { _, _, _ ->
                    _state.update {
                        it.copy(
                            isBuffering = false,
                            isPlaying = false,
                            statusMessage = "Não foi possível reproduzir '${track.title}'."
                        )
                    }
                    true
                }
                prepareAsync()
            }
            mediaPlayer = mp
        } catch (_: Exception) {
            _state.update {
                it.copy(
                    isBuffering = false,
                    isPlaying = false,
                    statusMessage = "Erro ao iniciar reprodução de '${track.title}'."
                )
            }
        }
    }

    fun togglePlayPause() {
        val mp = mediaPlayer
        if (mp == null) {
            val activeList = currentPlaylist()
            if (activeList.isNotEmpty()) {
                playTrack(_state.value.currentTrack ?: activeList.first())
            }
            return
        }
        try {
            if (mp.isPlaying) {
                mp.pause()
                progressJob?.cancel()
                _state.update { it.copy(isPlaying = false, statusMessage = "Música pausada.") }
            } else {
                mp.start()
                startProgressTicker()
                _state.update {
                    it.copy(
                        isPlaying = true,
                        statusMessage = "Tocando agora: ${it.currentTrack?.title ?: ""}"
                    )
                }
            }
        } catch (_: Exception) {}
    }

    fun pausePlayback() {
        try {
            if (mediaPlayer?.isPlaying == true) {
                mediaPlayer?.pause()
                progressJob?.cancel()
                _state.update { it.copy(isPlaying = false, statusMessage = "Música pausada.") }
            }
        } catch (_: Exception) {}
    }

    fun nextTrack() {
        val list = currentPlaylist()
        if (list.isEmpty()) return
        val curIdx = list.indexOfFirst { it.id == _state.value.currentTrack?.id }
        val next = list[(curIdx + 1) % list.size]
        playTrack(next)
    }

    fun previousTrack() {
        val list = currentPlaylist()
        if (list.isEmpty()) return
        val curIdx = list.indexOfFirst { it.id == _state.value.currentTrack?.id }
        val prevIdx = if (curIdx <= 0) list.lastIndex else curIdx - 1
        playTrack(list[prevIdx])
    }

    fun seekTo(positionMs: Long) {
        try {
            mediaPlayer?.seekTo(positionMs.toInt().coerceAtLeast(0))
            _state.update { it.copy(currentPositionMs = positionMs) }
        } catch (_: Exception) {}
    }

    private fun currentPlaylist(): List<OrbyTrack> {
        val st = _state.value
        val active = if (st.activeTabIsLocal) st.localTracks else st.tracks
        return active.ifEmpty { st.tracks + st.localTracks }
    }

    private fun startProgressTicker() {
        progressJob?.cancel()
        progressJob = scope.launch {
            while (isActive) {
                try {
                    val mp = mediaPlayer
                    if (mp != null && mp.isPlaying) {
                        _state.update {
                            it.copy(
                                currentPositionMs = mp.currentPosition.toLong(),
                                durationMs = mp.duration.toLong().coerceAtLeast(it.durationMs)
                            )
                        }
                    }
                } catch (_: Exception) {}
                delay(400)
            }
        }
    }

    private fun releasePlayerOnly() {
        try {
            mediaPlayer?.reset()
            mediaPlayer?.release()
        } catch (_: Exception) {}
        mediaPlayer = null
    }

    fun release() {
        progressJob?.cancel()
        releasePlayerOnly()
    }
}
