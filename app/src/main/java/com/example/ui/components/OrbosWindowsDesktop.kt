package com.example.ui.components

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.filled.Apps
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.CameraAlt
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Computer
import androidx.compose.material.icons.filled.DeleteSweep
import androidx.compose.material.icons.filled.Email
import androidx.compose.material.icons.filled.FolderOpen
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.Minimize
import androidx.compose.material.icons.filled.MusicNote
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Public
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material.icons.filled.SkipNext
import androidx.compose.material.icons.filled.SkipPrevious
import androidx.compose.material.icons.filled.TravelExplore
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ai.WebSearchResultItem
import com.example.modules.InstalledAppInfo
import com.example.modules.MusicPlayerState
import com.example.modules.OrbyTrack
import com.example.ui.theme.CyberBlack
import com.example.ui.theme.CyberDarkSurface
import com.example.ui.theme.NeonAmber
import com.example.ui.theme.NeonGreen
import com.example.ui.theme.OrbosEmerald
import com.example.ui.theme.OrbosSky
import com.example.ui.theme.SpaceGroteskFontFamily

enum class ActiveOrbosWindow {
    NONE,
    MUSIC_PLAYER,
    CHAT_SEARCH,
    JARVIS_FACE_SECURITY
}

data class OrbyChatTurn(
    val id: Long,
    val isUser: Boolean,
    val text: String,
    val webResults: List<WebSearchResultItem> = emptyList(),
    val actionBadge: String? = null
)

/**
 * Barra de Tarefas estilo Windows / Desktop para o Modo Computador e Launcher do ORBOS.
 */
@Composable
fun OrbosWindowsTaskbar(
    activeWindow: ActiveOrbosWindow,
    isStartMenuOpen: Boolean,
    isMusicPlaying: Boolean,
    currentTrackTitle: String?,
    isLauncherModeEnabled: Boolean,
    accentColor: Color,
    onToggleStartMenu: () -> Unit,
    onOpenChatSearch: () -> Unit,
    onOpenMusicPlayer: () -> Unit,
    onOpenJarvisSecurity: () -> Unit,
    onOpenFiles: () -> Unit,
    onOpenMicroFolder: () -> Unit,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .liquidGlassSurface(cornerRadius = 20.dp, heavy = true)
            .padding(horizontal = 8.dp, vertical = 6.dp)
            .testTag("orbos_windows_taskbar"),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        // Botão Iniciar estilo Windows
        Box(
            modifier = Modifier
                .clip(RoundedCornerShape(14.dp))
                .background(if (isStartMenuOpen) accentColor else accentColor.copy(alpha = 0.22f))
                .border(1.dp, accentColor.copy(alpha = 0.6f), RoundedCornerShape(14.dp))
                .clickable { onToggleStartMenu() }
                .padding(horizontal = 10.dp, vertical = 7.dp)
                .testTag("windows_start_button"),
            contentAlignment = Alignment.Center
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(5.dp)
            ) {
                Icon(
                    imageVector = Icons.Default.Computer,
                    contentDescription = "Menu Iniciar",
                    tint = if (isStartMenuOpen) CyberBlack else Color.White,
                    modifier = Modifier.size(16.dp)
                )
                Text(
                    text = if (isLauncherModeEnabled) "Launcher" else "Iniciar",
                    fontFamily = SpaceGroteskFontFamily,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Bold,
                    color = if (isStartMenuOpen) CyberBlack else Color.White
                )
            }
        }

        Row(
            modifier = Modifier
                .weight(1f)
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            TaskbarWindowPill(
                icon = Icons.Default.TravelExplore,
                label = "Chat & Busca",
                isActive = activeWindow == ActiveOrbosWindow.CHAT_SEARCH,
                accentColor = accentColor,
                onClick = onOpenChatSearch
            )
            TaskbarWindowPill(
                icon = Icons.Default.MusicNote,
                label = if (isMusicPlaying && !currentTrackTitle.isNullOrBlank()) {
                    currentTrackTitle.take(12)
                } else {
                    "Música"
                },
                isActive = activeWindow == ActiveOrbosWindow.MUSIC_PLAYER || isMusicPlaying,
                accentColor = OrbosEmerald,
                onClick = onOpenMusicPlayer
            )
            TaskbarWindowPill(
                icon = Icons.Default.Shield,
                label = "Face ID",
                isActive = activeWindow == ActiveOrbosWindow.JARVIS_FACE_SECURITY,
                accentColor = OrbosEmerald,
                onClick = onOpenJarvisSecurity
            )
            TaskbarWindowPill(
                icon = Icons.Default.FolderOpen,
                label = "Arquivos",
                isActive = false,
                accentColor = OrbosSky,
                onClick = onOpenFiles
            )
            TaskbarWindowPill(
                icon = Icons.Default.Apps,
                label = "Apps",
                isActive = false,
                accentColor = NeonAmber,
                onClick = onOpenMicroFolder
            )
        }
    }
}

@Composable
private fun TaskbarWindowPill(
    icon: ImageVector,
    label: String,
    isActive: Boolean,
    accentColor: Color,
    onClick: () -> Unit
) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(5.dp),
        modifier = Modifier
            .clip(RoundedCornerShape(12.dp))
            .background(if (isActive) accentColor.copy(alpha = 0.25f) else Color.White.copy(alpha = 0.08f))
            .border(
                1.dp,
                if (isActive) accentColor.copy(alpha = 0.75f) else Color.White.copy(alpha = 0.14f),
                RoundedCornerShape(12.dp)
            )
            .clickable { onClick() }
            .padding(horizontal = 9.dp, vertical = 6.dp)
    ) {
        Icon(
            imageVector = icon,
            contentDescription = label,
            tint = if (isActive) accentColor else Color.White.copy(alpha = 0.85f),
            modifier = Modifier.size(14.dp)
        )
        Text(
            text = label,
            fontSize = 11.sp,
            fontWeight = if (isActive) FontWeight.Bold else FontWeight.Medium,
            color = Color.White,
            maxLines = 1
        )
    }
}

/**
 * Janela Interna do Player de Música dentro do próprio Orby (Online sem chave + Músicas Locais).
 */
@Composable
fun OrbyMusicPlayerWindow(
    musicState: MusicPlayerState,
    accentColor: Color,
    onSearchTracks: (String) -> Unit,
    onSelectTabLocal: (Boolean) -> Unit,
    onPickAudioFile: () -> Unit,
    onPlayTrack: (OrbyTrack) -> Unit,
    onTogglePlayPause: () -> Unit,
    onNext: () -> Unit,
    onPrevious: () -> Unit,
    onSeekTo: (Long) -> Unit,
    onMinimize: () -> Unit,
    onClose: () -> Unit
) {
    var searchQuery by remember(musicState.searchQuery) { mutableStateOf(musicState.searchQuery) }
    val activeTracks = if (musicState.activeTabIsLocal) musicState.localTracks else musicState.tracks

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Black.copy(alpha = 0.62f))
            .clickable { onMinimize() }
            .testTag("orby_music_player_window"),
        contentAlignment = Alignment.Center
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth(0.95f)
                .fillMaxHeight(0.84f)
                .statusBarsPadding()
                .navigationBarsPadding()
                .imePadding()
                .liquidGlassSurface(cornerRadius = 26.dp, heavy = true)
                .clickable(enabled = false) {}
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            // Barra de título estilo janela Windows
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(30.dp)
                            .clip(CircleShape)
                            .background(OrbosEmerald.copy(alpha = 0.22f)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Default.MusicNote,
                            contentDescription = null,
                            tint = OrbosEmerald,
                            modifier = Modifier.size(16.dp)
                        )
                    }
                    Column {
                        Text(
                            text = "Orby Music Player",
                            fontFamily = SpaceGroteskFontFamily,
                            fontSize = 15.sp,
                            fontWeight = FontWeight.Bold,
                            color = Color.White
                        )
                        Text(
                            text = "Reprodução interna dentro do Orby",
                            fontSize = 10.sp,
                            color = Color.White.copy(alpha = 0.65f)
                        )
                    }
                }
                Row {
                    IconButton(onClick = onMinimize, modifier = Modifier.size(34.dp)) {
                        Icon(Icons.Default.Minimize, contentDescription = "Minimizar", tint = Color.White)
                    }
                    IconButton(onClick = onClose, modifier = Modifier.size(34.dp)) {
                        Icon(Icons.Default.Close, contentDescription = "Fechar Player", tint = Color.White)
                    }
                }
            }

            // Card Tocando Agora + Equalizador Animado + Controles
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(18.dp))
                    .background(Color.White.copy(alpha = 0.08f))
                    .border(1.dp, accentColor.copy(alpha = 0.35f), RoundedCornerShape(18.dp))
                    .padding(12.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    MusicEqualizerBadge(
                        isPlaying = musicState.isPlaying,
                        accentColor = OrbosEmerald
                    )
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = musicState.currentTrack?.title ?: "Nenhuma faixa selecionada",
                            fontSize = 14.sp,
                            fontWeight = FontWeight.Bold,
                            color = Color.White,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = musicState.currentTrack?.artist ?: musicState.statusMessage,
                            fontSize = 11.sp,
                            color = Color.White.copy(alpha = 0.72f),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    if (musicState.isBuffering) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(20.dp),
                            color = OrbosEmerald,
                            strokeWidth = 2.dp
                        )
                    }
                }

                val duration = musicState.durationMs.coerceAtLeast(1000L)
                val progress = (musicState.currentPositionMs.toFloat() / duration.toFloat()).coerceIn(0f, 1f)
                Slider(
                    value = progress,
                    onValueChange = { frac -> onSeekTo((frac * duration).toLong()) },
                    colors = SliderDefaults.colors(
                        thumbColor = OrbosEmerald,
                        activeTrackColor = OrbosEmerald,
                        inactiveTrackColor = Color.White.copy(alpha = 0.18f)
                    ),
                    modifier = Modifier.fillMaxWidth()
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = formatMillis(musicState.currentPositionMs),
                        fontSize = 10.sp,
                        color = Color.White.copy(alpha = 0.65f)
                    )
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(14.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        IconButton(onClick = onPrevious, modifier = Modifier.size(38.dp)) {
                            Icon(Icons.Default.SkipPrevious, contentDescription = "Anterior", tint = Color.White)
                        }
                        Box(
                            modifier = Modifier
                                .size(46.dp)
                                .clip(CircleShape)
                                .background(OrbosEmerald)
                                .clickable { onTogglePlayPause() }
                                .testTag("music_play_pause_button"),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = if (musicState.isPlaying) Icons.Default.Pause else Icons.Default.PlayArrow,
                                contentDescription = if (musicState.isPlaying) "Pausar" else "Tocar",
                                tint = CyberBlack,
                                modifier = Modifier.size(24.dp)
                            )
                        }
                        IconButton(onClick = onNext, modifier = Modifier.size(38.dp)) {
                            Icon(Icons.Default.SkipNext, contentDescription = "Próxima", tint = Color.White)
                        }
                    }
                    Text(
                        text = formatMillis(duration),
                        fontSize = 10.sp,
                        color = Color.White.copy(alpha = 0.65f)
                    )
                }
            }

            // Barra de busca de música
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(44.dp)
                    .clip(RoundedCornerShape(14.dp))
                    .background(Color.White.copy(alpha = 0.10f))
                    .border(1.dp, Color.White.copy(alpha = 0.22f), RoundedCornerShape(14.dp))
                    .padding(horizontal = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Icon(Icons.Default.Search, contentDescription = null, tint = OrbosEmerald, modifier = Modifier.size(18.dp))
                Box(modifier = Modifier.weight(1f), contentAlignment = Alignment.CenterStart) {
                    if (searchQuery.isEmpty()) {
                        Text(
                            text = "Buscar artista, música ou gênero...",
                            fontSize = 12.sp,
                            color = Color.White.copy(alpha = 0.50f)
                        )
                    }
                    BasicTextField(
                        value = searchQuery,
                        onValueChange = { searchQuery = it },
                        singleLine = true,
                        textStyle = TextStyle(color = Color.White, fontSize = 12.5.sp),
                        cursorBrush = SolidColor(OrbosEmerald),
                        keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                        keyboardActions = KeyboardActions(onSearch = { onSearchTracks(searchQuery) }),
                        modifier = Modifier.fillMaxWidth()
                    )
                }
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(10.dp))
                        .background(OrbosEmerald)
                        .clickable { onSearchTracks(searchQuery) }
                        .padding(horizontal = 10.dp, vertical = 5.dp)
                ) {
                    Text("Buscar", fontSize = 11.sp, fontWeight = FontWeight.Bold, color = CyberBlack)
                }
            }

            // Abas: Online vs Músicas do Celular + Escolher Áudio
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .clip(RoundedCornerShape(12.dp))
                        .background(if (!musicState.activeTabIsLocal) OrbosEmerald.copy(alpha = 0.25f) else Color.White.copy(alpha = 0.08f))
                        .border(1.dp, if (!musicState.activeTabIsLocal) OrbosEmerald else Color.White.copy(alpha = 0.16f), RoundedCornerShape(12.dp))
                        .clickable { onSelectTabLocal(false) }
                        .padding(vertical = 7.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text("Catálogo Online", fontSize = 11.sp, fontWeight = FontWeight.Bold, color = Color.White)
                }
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .clip(RoundedCornerShape(12.dp))
                        .background(if (musicState.activeTabIsLocal) accentColor.copy(alpha = 0.25f) else Color.White.copy(alpha = 0.08f))
                        .border(1.dp, if (musicState.activeTabIsLocal) accentColor else Color.White.copy(alpha = 0.16f), RoundedCornerShape(12.dp))
                        .clickable { onSelectTabLocal(true) }
                        .padding(vertical = 7.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text("Do Celular (${musicState.localTracks.size})", fontSize = 11.sp, fontWeight = FontWeight.Bold, color = Color.White)
                }
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(12.dp))
                        .background(Color.White.copy(alpha = 0.12f))
                        .border(1.dp, Color.White.copy(alpha = 0.24f), RoundedCornerShape(12.dp))
                        .clickable { onPickAudioFile() }
                        .padding(horizontal = 10.dp, vertical = 7.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text("+ MP3", fontSize = 11.sp, fontWeight = FontWeight.Bold, color = accentColor)
                }
            }

            // Lista de faixas
            if (activeTracks.isEmpty()) {
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth(),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = if (musicState.activeTabIsLocal) {
                            "Nenhuma música encontrada no armazenamento ou use '+ MP3' para abrir um arquivo."
                        } else {
                            musicState.statusMessage
                        },
                        fontSize = 12.sp,
                        color = Color.White.copy(alpha = 0.65f),
                        textAlign = TextAlign.Center,
                        modifier = Modifier.padding(16.dp)
                    )
                }
            } else {
                LazyColumn(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth(),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    items(activeTracks, key = { it.id }) { track ->
                        val isSelected = musicState.currentTrack?.id == track.id
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(14.dp))
                                .background(
                                    if (isSelected) OrbosEmerald.copy(alpha = 0.20f) else Color.White.copy(alpha = 0.06f)
                                )
                                .border(
                                    1.dp,
                                    if (isSelected) OrbosEmerald.copy(alpha = 0.7f) else Color.White.copy(alpha = 0.12f),
                                    RoundedCornerShape(14.dp)
                                )
                                .clickable { onPlayTrack(track) }
                                .padding(horizontal = 12.dp, vertical = 9.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Icon(
                                imageVector = if (isSelected && musicState.isPlaying) Icons.Default.Pause else Icons.Default.PlayArrow,
                                contentDescription = "Tocar",
                                tint = if (isSelected) OrbosEmerald else Color.White.copy(alpha = 0.8f),
                                modifier = Modifier.size(18.dp)
                            )
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = track.title,
                                    fontSize = 12.5.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    color = Color.White,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = track.artist,
                                    fontSize = 10.5.sp,
                                    color = Color.White.copy(alpha = 0.65f),
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                            Text(
                                text = if (track.isLocal) "LOCAL" else "STREAM",
                                fontSize = 9.sp,
                                fontWeight = FontWeight.Bold,
                                color = if (track.isLocal) accentColor else OrbosEmerald
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun MusicEqualizerBadge(isPlaying: Boolean, accentColor: Color) {
    val inf = rememberInfiniteTransition(label = "musicEq")
    val bars = listOf(
        inf.animateFloat(0.3f, 1.0f, infiniteRepeatable(tween(420, easing = LinearEasing), RepeatMode.Reverse), "b1"),
        inf.animateFloat(0.8f, 0.25f, infiniteRepeatable(tween(340, easing = LinearEasing), RepeatMode.Reverse), "b2"),
        inf.animateFloat(0.25f, 0.95f, infiniteRepeatable(tween(510, easing = LinearEasing), RepeatMode.Reverse), "b3")
    )
    Row(
        modifier = Modifier
            .size(38.dp)
            .clip(RoundedCornerShape(10.dp))
            .background(accentColor.copy(alpha = 0.16f))
            .padding(horizontal = 7.dp, vertical = 8.dp),
        horizontalArrangement = Arrangement.spacedBy(3.dp),
        verticalAlignment = Alignment.Bottom
    ) {
        bars.forEach { state ->
            val h = if (isPlaying) state.value else 0.3f
            Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxHeight(h)
                    .clip(RoundedCornerShape(2.dp))
                    .background(accentColor)
            )
        }
    }
}

/**
 * Janela Interna de Conversa + Busca Web Integrada (não sai do app, exibe respostas do Gemini + resultados da Web).
 */
@Composable
fun OrbyChatSearchWindow(
    chatMessages: List<OrbyChatTurn>,
    autoWebSearchEnabled: Boolean,
    isThinking: Boolean,
    accentColor: Color,
    onToggleAutoWebSearch: (Boolean) -> Unit,
    onSendQuery: (String) -> Unit,
    onMicTap: () -> Unit,
    onClearChat: () -> Unit,
    onMinimize: () -> Unit,
    onClose: () -> Unit
) {
    var inputText by remember { mutableStateOf("") }
    val listState = rememberLazyListState()
    val uriHandler = LocalUriHandler.current

    LaunchedEffect(chatMessages.size) {
        if (chatMessages.isNotEmpty()) {
            listState.animateScrollToItem(chatMessages.lastIndex)
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Black.copy(alpha = 0.62f))
            .clickable { onMinimize() }
            .testTag("orby_chat_search_window"),
        contentAlignment = Alignment.Center
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth(0.95f)
                .fillMaxHeight(0.85f)
                .statusBarsPadding()
                .navigationBarsPadding()
                .imePadding()
                .liquidGlassSurface(cornerRadius = 26.dp, heavy = true)
                .clickable(enabled = false) {}
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            // Título da janela estilo Windows
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(30.dp)
                            .clip(CircleShape)
                            .background(accentColor.copy(alpha = 0.22f)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Default.TravelExplore,
                            contentDescription = null,
                            tint = accentColor,
                            modifier = Modifier.size(16.dp)
                        )
                    }
                    Column {
                        Text(
                            text = "Orby IA • Chat & Busca",
                            fontFamily = SpaceGroteskFontFamily,
                            fontSize = 15.sp,
                            fontWeight = FontWeight.Bold,
                            color = Color.White
                        )
                        Text(
                            text = "Gemini 3.8 + Pesquisa Web dentro do Orby",
                            fontSize = 10.sp,
                            color = Color.White.copy(alpha = 0.65f)
                        )
                    }
                }
                Row(verticalAlignment = Alignment.CenterVertically) {
                    IconButton(onClick = onClearChat, modifier = Modifier.size(32.dp)) {
                        Icon(Icons.Default.DeleteSweep, contentDescription = "Limpar conversa", tint = Color.White.copy(alpha = 0.8f), modifier = Modifier.size(17.dp))
                    }
                    IconButton(onClick = onMinimize, modifier = Modifier.size(32.dp)) {
                        Icon(Icons.Default.Minimize, contentDescription = "Minimizar", tint = Color.White)
                    }
                    IconButton(onClick = onClose, modifier = Modifier.size(32.dp)) {
                        Icon(Icons.Default.Close, contentDescription = "Fechar", tint = Color.White)
                    }
                }
            }

            // Barra de opção de Busca Web Integrada
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(14.dp))
                    .background(Color.White.copy(alpha = 0.08f))
                    .padding(horizontal = 12.dp, vertical = 6.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Icon(Icons.Default.Public, contentDescription = null, tint = NeonGreen, modifier = Modifier.size(15.dp))
                    Text(
                        text = "Pesquisar na Web ao conversar",
                        fontSize = 11.5.sp,
                        fontWeight = FontWeight.Medium,
                        color = Color.White
                    )
                }
                Switch(
                    checked = autoWebSearchEnabled,
                    onCheckedChange = onToggleAutoWebSearch,
                    colors = SwitchDefaults.colors(checkedThumbColor = CyberBlack, checkedTrackColor = NeonGreen)
                )
            }

            // Lista de mensagens + resultados de pesquisa web integrados
            LazyColumn(
                state = listState,
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                if (chatMessages.isEmpty()) {
                    item {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(20.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = "Converse comigo sobre qualquer tema! Eu pesquiso na Wikipedia e na Web em tempo real aqui dentro e respondo com o Gemini 3.8.",
                                fontSize = 12.5.sp,
                                color = Color.White.copy(alpha = 0.7f),
                                textAlign = TextAlign.Center
                            )
                        }
                    }
                }
                items(chatMessages, key = { it.id }) { turn ->
                    Column(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalAlignment = if (turn.isUser) Alignment.End else Alignment.Start
                    ) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth(0.88f)
                                .clip(RoundedCornerShape(16.dp))
                                .background(
                                    if (turn.isUser) accentColor.copy(alpha = 0.24f) else Color.White.copy(alpha = 0.10f)
                                )
                                .border(
                                    1.dp,
                                    if (turn.isUser) accentColor.copy(alpha = 0.6f) else Color.White.copy(alpha = 0.18f),
                                    RoundedCornerShape(16.dp)
                                )
                                .padding(12.dp)
                        ) {
                            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                Text(
                                    text = if (turn.isUser) "Você" else "Orby • ORBOS",
                                    fontSize = 10.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = if (turn.isUser) accentColor else OrbosEmerald
                                )
                                Text(
                                    text = turn.text,
                                    fontSize = 12.5.sp,
                                    lineHeight = 18.sp,
                                    color = Color.White
                                )
                                if (!turn.actionBadge.isNullOrBlank()) {
                                    val isErrorBadge = turn.actionBadge.startsWith("Erro", ignoreCase = true)
                                    Text(
                                        text = if (isErrorBadge) "⚠ ${turn.actionBadge}" else "✓ ${turn.actionBadge}",
                                        fontSize = 10.sp,
                                        fontWeight = FontWeight.SemiBold,
                                        color = if (isErrorBadge) NeonAmber else OrbosEmerald
                                    )
                                }
                                if (turn.webResults.isNotEmpty()) {
                                    Spacer(modifier = Modifier.height(2.dp))
                                    Text(
                                        text = "Fontes encontradas dentro do Orby:",
                                        fontSize = 10.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = OrbosSky
                                    )
                                    turn.webResults.forEach { res ->
                                        Column(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .clip(RoundedCornerShape(10.dp))
                                                .background(CyberBlack.copy(alpha = 0.55f))
                                                .border(1.dp, OrbosSky.copy(alpha = 0.35f), RoundedCornerShape(10.dp))
                                                .then(
                                                    if (res.url.isNotBlank()) {
                                                        Modifier.clickable {
                                                            runCatching { uriHandler.openUri(res.url) }
                                                        }
                                                    } else {
                                                        Modifier
                                                    }
                                                )
                                                .padding(8.dp)
                                        ) {
                                            Row(
                                                modifier = Modifier.fillMaxWidth(),
                                                horizontalArrangement = Arrangement.SpaceBetween,
                                                verticalAlignment = Alignment.CenterVertically
                                            ) {
                                                Text(
                                                    text = res.title,
                                                    fontSize = 11.sp,
                                                    fontWeight = FontWeight.Bold,
                                                    color = OrbosSky,
                                                    maxLines = 1,
                                                    overflow = TextOverflow.Ellipsis,
                                                    modifier = Modifier.weight(1f)
                                                )
                                                Spacer(modifier = Modifier.width(6.dp))
                                                Text(
                                                    text = if (res.url.isNotBlank()) "${res.source} ↗" else res.source,
                                                    fontSize = 9.5.sp,
                                                    color = OrbosEmerald
                                                )
                                            }
                                            Spacer(modifier = Modifier.height(2.dp))
                                            Text(
                                                text = res.snippet,
                                                fontSize = 11.sp,
                                                lineHeight = 15.sp,
                                                color = Color.White.copy(alpha = 0.85f),
                                                maxLines = 3,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }

            if (isThinking) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    CircularProgressIndicator(modifier = Modifier.size(16.dp), color = accentColor, strokeWidth = 2.dp)
                    Text("Pesquisando e formulando resposta...", fontSize = 11.sp, color = accentColor)
                }
            }

            // Campo de digitação / voz dentro da janela
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp)
                    .clip(RoundedCornerShape(24.dp))
                    .background(Color.White.copy(alpha = 0.12f))
                    .border(1.dp, Color.White.copy(alpha = 0.24f), RoundedCornerShape(24.dp))
                    .padding(horizontal = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(34.dp)
                        .clip(CircleShape)
                        .background(accentColor.copy(alpha = 0.22f))
                        .clickable { onMicTap() },
                    contentAlignment = Alignment.Center
                ) {
                    Icon(Icons.Default.Mic, contentDescription = "Falar", tint = Color.White, modifier = Modifier.size(17.dp))
                }
                Box(modifier = Modifier.weight(1f), contentAlignment = Alignment.CenterStart) {
                    if (inputText.isEmpty()) {
                        Text(
                            text = "Pergunte ou pesquise dentro do Orby...",
                            fontSize = 12.sp,
                            color = Color.White.copy(alpha = 0.50f),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    BasicTextField(
                        value = inputText,
                        onValueChange = { inputText = it },
                        singleLine = true,
                        textStyle = TextStyle(color = Color.White, fontSize = 13.sp),
                        cursorBrush = SolidColor(accentColor),
                        keyboardOptions = KeyboardOptions(imeAction = ImeAction.Send),
                        keyboardActions = KeyboardActions(onSend = {
                            if (inputText.isNotBlank()) {
                                onSendQuery(inputText)
                                inputText = ""
                            }
                        }),
                        modifier = Modifier.fillMaxWidth()
                    )
                }
                Box(
                    modifier = Modifier
                        .size(34.dp)
                        .clip(CircleShape)
                        .background(if (inputText.isNotBlank()) accentColor else Color.White.copy(alpha = 0.14f))
                        .clickable {
                            if (inputText.isNotBlank()) {
                                onSendQuery(inputText)
                                inputText = ""
                            }
                        },
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        Icons.AutoMirrored.Filled.Send,
                        contentDescription = "Enviar",
                        tint = if (inputText.isNotBlank()) CyberBlack else Color.White,
                        modifier = Modifier.size(16.dp)
                    )
                }
            }
        }
    }
}

/**
 * Menu Iniciar estilo Windows 11 + Launcher de Aplicativos do Celular.
 */
@Composable
fun OrbosStartMenuModal(
    installedApps: List<InstalledAppInfo>,
    isLauncherModeEnabled: Boolean,
    isDefaultLauncher: Boolean,
    activeAssistantName: String = "Orby",
    accentColor: Color,
    onOpenChatSearch: () -> Unit,
    onOpenMusicPlayer: () -> Unit,
    onOpenJarvisSecurity: () -> Unit,
    onOpenCameraLive: () -> Unit,
    onOpenFiles: () -> Unit,
    onOpenControlCenter: () -> Unit,
    onOpenSettingsDrawer: () -> Unit,
    onRequestLauncherRole: () -> Unit,
    onDisableLauncher: () -> Unit,
    onLaunchInstalledApp: (InstalledAppInfo) -> Unit,
    onLaunchShortcut: (String) -> Unit,
    onDismiss: () -> Unit
) {
    var filterQuery by remember { mutableStateOf("") }
    val filteredApps = remember(installedApps, filterQuery) {
        if (filterQuery.isBlank()) installedApps
        else installedApps.filter { it.label.contains(filterQuery, ignoreCase = true) }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Black.copy(alpha = 0.58f))
            .clickable { onDismiss() }
            .testTag("orbos_start_menu_overlay")
    ) {
        Column(
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .statusBarsPadding()
                .navigationBarsPadding()
                .padding(horizontal = 14.dp, vertical = 12.dp)
                .fillMaxWidth()
                .heightIn(max = 560.dp)
                .liquidGlassSurface(cornerRadius = 28.dp, heavy = true)
                .clickable(enabled = false) {}
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Text(
                        text = "Menu Iniciar • ORBOS Desktop",
                        fontFamily = SpaceGroteskFontFamily,
                        fontSize = 15.sp,
                        fontWeight = FontWeight.Bold,
                        color = Color.White
                    )
                    Text(
                        text = if (isDefaultLauncher) "Launcher padrão do celular ativo" else if (isLauncherModeEnabled) "Modo Launcher habilitado" else "Modo Computador Windows",
                        fontSize = 10.5.sp,
                        color = if (isDefaultLauncher) OrbosEmerald else accentColor
                    )
                }
                IconButton(onClick = onDismiss, modifier = Modifier.size(34.dp)) {
                    Icon(Icons.Default.Close, contentDescription = "Fechar Menu Iniciar", tint = Color.White)
                }
            }

            // Busca rápida do Menu Iniciar
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(42.dp)
                    .clip(RoundedCornerShape(14.dp))
                    .background(Color.White.copy(alpha = 0.10f))
                    .border(1.dp, Color.White.copy(alpha = 0.22f), RoundedCornerShape(14.dp))
                    .padding(horizontal = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Icon(Icons.Default.Search, contentDescription = null, tint = accentColor, modifier = Modifier.size(17.dp))
                Box(modifier = Modifier.weight(1f), contentAlignment = Alignment.CenterStart) {
                    if (filterQuery.isEmpty()) {
                        Text("Pesquisar programas e apps do celular...", fontSize = 12.sp, color = Color.White.copy(alpha = 0.5f))
                    }
                    BasicTextField(
                        value = filterQuery,
                        onValueChange = { filterQuery = it },
                        singleLine = true,
                        textStyle = TextStyle(color = Color.White, fontSize = 12.5.sp),
                        cursorBrush = SolidColor(accentColor),
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            }

            // Programas internos do ORBOS
            Text("Programas do Sistema ORBOS", fontSize = 11.sp, fontWeight = FontWeight.Bold, color = Color.White.copy(alpha = 0.72f))
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                StartProgramTile(Icons.Default.TravelExplore, "Chat & Busca", accentColor) {
                    onDismiss()
                    onOpenChatSearch()
                }
                StartProgramTile(Icons.Default.MusicNote, "Música Orby", OrbosEmerald) {
                    onDismiss()
                    onOpenMusicPlayer()
                }
                StartProgramTile(Icons.Default.Shield, "Face $activeAssistantName", Color(0xFF00FF78)) {
                    onDismiss()
                    onOpenJarvisSecurity()
                }
                StartProgramTile(Icons.Default.CameraAlt, "Visão Live", OrbosSky) {
                    onDismiss()
                    onOpenCameraLive()
                }
                StartProgramTile(Icons.Default.FolderOpen, "Arquivos", NeonAmber) {
                    onDismiss()
                    onOpenFiles()
                }
                StartProgramTile(Icons.Default.CalendarMonth, "Agenda", Color(0xFF818CF8)) {
                    onDismiss()
                    onLaunchShortcut("agenda")
                }
                StartProgramTile(Icons.Default.Email, "E-mail", Color(0xFFF472B6)) {
                    onDismiss()
                    onLaunchShortcut("email")
                }
                StartProgramTile(Icons.Default.Settings, "Ajustes", Color.White) {
                    onDismiss()
                    onOpenSettingsDrawer()
                }
            }

            // Grade de Apps do Celular (Launcher)
            Text("Aplicativos do Celular (${filteredApps.size})", fontSize = 11.sp, fontWeight = FontWeight.Bold, color = Color.White.copy(alpha = 0.72f))
            LazyVerticalGrid(
                columns = GridCells.Fixed(4),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
            ) {
                items(filteredApps, key = { it.packageName }) { app ->
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        modifier = Modifier
                            .clip(RoundedCornerShape(14.dp))
                            .background(Color.White.copy(alpha = 0.08f))
                            .border(1.dp, Color.White.copy(alpha = 0.14f), RoundedCornerShape(14.dp))
                            .clickable { onLaunchInstalledApp(app) }
                            .padding(horizontal = 4.dp, vertical = 10.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(34.dp)
                                .clip(RoundedCornerShape(10.dp))
                                .background(accentColor.copy(alpha = 0.22f)),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = app.label.take(1).uppercase(),
                                fontWeight = FontWeight.Bold,
                                fontSize = 14.sp,
                                color = accentColor
                            )
                        }
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = app.label,
                            fontSize = 10.sp,
                            color = Color.White,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }

            // Rodapé Launcher Opt-in
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Button(
                    onClick = {
                        if (isLauncherModeEnabled && isDefaultLauncher) {
                            onDisableLauncher()
                        } else {
                            onRequestLauncherRole()
                        }
                    },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = if (isDefaultLauncher) OrbosEmerald else accentColor,
                        contentColor = CyberBlack
                    ),
                    shape = RoundedCornerShape(14.dp),
                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    Icon(Icons.Default.Home, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = if (isDefaultLauncher) "Orby é seu Launcher (Desativar)" else "Permitir como Launcher do Celular",
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                Button(
                    onClick = {
                        onDismiss()
                        onOpenControlCenter()
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = Color.White.copy(alpha = 0.14f)),
                    shape = RoundedCornerShape(14.dp),
                    border = BorderStroke(1.dp, Color.White.copy(alpha = 0.24f)),
                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp)
                ) {
                    Text("Painel", fontSize = 11.sp, color = Color.White)
                }
            }
        }
    }
}

@Composable
private fun StartProgramTile(
    icon: ImageVector,
    label: String,
    color: Color,
    onClick: () -> Unit
) {
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = Modifier
            .width(74.dp)
            .clip(RoundedCornerShape(14.dp))
            .background(Color.White.copy(alpha = 0.08f))
            .border(1.dp, color.copy(alpha = 0.35f), RoundedCornerShape(14.dp))
            .clickable { onClick() }
            .padding(horizontal = 6.dp, vertical = 9.dp)
    ) {
        Icon(icon, contentDescription = label, tint = color, modifier = Modifier.size(20.dp))
        Spacer(modifier = Modifier.height(4.dp))
        Text(label, fontSize = 10.sp, color = Color.White, maxLines = 1, overflow = TextOverflow.Ellipsis)
    }
}

private fun formatMillis(ms: Long): String {
    val totalSec = (ms / 1000).coerceAtLeast(0)
    val min = totalSec / 60
    val sec = totalSec % 60
    return String.format("%d:%02d", min, sec)
}
