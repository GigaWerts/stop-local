package com.gigawerts.stoplocal.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.systemBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ArrowForward
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.ExpandLess
import androidx.compose.material.icons.rounded.ExpandMore
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Wifi
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.gigawerts.stoplocal.game.ALLOWED_DURATIONS
import com.gigawerts.stoplocal.game.ALLOWED_TOTAL_ROUNDS
import com.gigawerts.stoplocal.game.AppUiState
import com.gigawerts.stoplocal.game.MAX_PLAYERS
import com.gigawerts.stoplocal.game.Player
import com.gigawerts.stoplocal.game.THEMES
import com.gigawerts.stoplocal.game.Theme
import com.gigawerts.stoplocal.ui.components.BigButton
import com.gigawerts.stoplocal.ui.components.BottomActionBar
import com.gigawerts.stoplocal.ui.components.Pill
import com.gigawerts.stoplocal.ui.components.PlayerAvatar
import com.gigawerts.stoplocal.ui.components.ScreenBackground
import com.gigawerts.stoplocal.ui.components.SectionCard
import com.gigawerts.stoplocal.ui.components.SoftIconButton
import com.gigawerts.stoplocal.ui.theme.CardBorder
import com.gigawerts.stoplocal.ui.theme.CoralDark
import com.gigawerts.stoplocal.ui.theme.CoralSoft
import com.gigawerts.stoplocal.ui.theme.Green
import com.gigawerts.stoplocal.ui.theme.Ink
import com.gigawerts.stoplocal.ui.theme.InkSoft
import com.gigawerts.stoplocal.ui.theme.SurfaceWhite
import com.gigawerts.stoplocal.ui.theme.TealDark
import com.gigawerts.stoplocal.ui.theme.TealSoft
import com.gigawerts.stoplocal.ui.theme.Yellow
import com.gigawerts.stoplocal.ui.theme.YellowSoft

@Composable
fun LobbyScreen(
    state: AppUiState,
    onStartRound: () -> Unit,
    onDurationChange: (Long) -> Unit,
    onToggleTheme: (String) -> Unit,
    onTotalRoundsChange: (Int) -> Unit,
    onRequestLeave: () -> Unit
) {
    val players = state.players.sortedWith(compareBy<Player> { !it.isHost }.thenBy { it.colorIndex })
    val isHost = state.isHost
    var settingsExpanded by rememberSaveable { mutableStateOf(false) }

    val durationSeconds = (state.configuredDurationMs / 1000).toInt()
    val activeIds = state.activeThemeIds.toSet()
    val activeThemes = state.activeThemes
    val activeCount = activeThemes.size
    val roundsLabel = if (state.totalRounds == 0) {
        "rodadas livres"
    } else if (state.totalRounds == 1) {
        "1 rodada"
    } else {
        "${state.totalRounds} rodadas"
    }
    val settingsSummary = "${durationSeconds}s por rodada • $activeCount ${if (activeCount == 1) "tema" else "temas"} • $roundsLabel"

    ScreenBackground {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .systemBarsPadding()
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(start = 16.dp, end = 20.dp, top = 10.dp, bottom = 4.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                SoftIconButton(
                    icon = Icons.Rounded.Close,
                    contentDescription = if (isHost) "Fechar sala" else "Sair da sala",
                    onClick = onRequestLeave
                )
                Spacer(Modifier.width(12.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Sala de espera",
                        color = Ink,
                        fontSize = 22.sp,
                        fontWeight = FontWeight.ExtraBold,
                        maxLines = 1
                    )
                    Text(
                        text = if (isHost) "Você é o anfitrião desta sala" else "Conectado como ${state.playerName}",
                        color = InkSoft,
                        fontSize = 12.sp,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                Pill(
                    text = if (isHost) "ANFITRIÃO" else "CONVIDADO",
                    background = if (isHost) Yellow else TealSoft,
                    contentColor = if (isHost) Ink else TealDark,
                    fontSize = 10.sp
                )
            }

            Column(
                modifier = Modifier
                    .weight(1f)
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 20.dp)
            ) {
                Spacer(Modifier.height(10.dp))

                SectionCard(
                    modifier = Modifier.fillMaxWidth(),
                    contentPadding = PaddingValues(20.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "CÓDIGO DA SALA",
                                color = InkSoft,
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold,
                                letterSpacing = 1.2.sp
                            )
                            Spacer(Modifier.height(2.dp))
                            Text(
                                text = state.roomCode,
                                color = Ink,
                                fontFamily = FontFamily.SansSerif,
                                fontSize = 46.sp,
                                lineHeight = 50.sp,
                                fontWeight = FontWeight.Black,
                                letterSpacing = 5.sp
                            )
                        }
                        Box(
                            modifier = Modifier
                                .size(58.dp)
                                .clip(CircleShape)
                                .background(YellowSoft),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(text = "🎟️", fontSize = 26.sp)
                        }
                    }

                    Spacer(Modifier.height(14.dp))
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(1.dp)
                            .background(CardBorder)
                    )
                    Spacer(Modifier.height(14.dp))

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.Top
                    ) {
                        Box(
                            modifier = Modifier
                                .size(38.dp)
                                .clip(CircleShape)
                                .background(if (state.hostAddresses.isEmpty()) CoralSoft else TealSoft),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Wifi,
                                contentDescription = null,
                                tint = if (state.hostAddresses.isEmpty()) CoralDark else TealDark,
                                modifier = Modifier.size(21.dp)
                            )
                        }
                        Spacer(Modifier.width(11.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "IP DO ANFITRIÃO",
                                color = InkSoft,
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold,
                                letterSpacing = 1.2.sp
                            )
                            Spacer(Modifier.height(2.dp))
                            if (state.hostAddresses.isEmpty()) {
                                Text(
                                    text = "Sem Wi-Fi detectado",
                                    color = CoralDark,
                                    fontSize = 16.sp,
                                    fontWeight = FontWeight.Bold
                                )
                                Text(
                                    text = "Ative o Wi-Fi ou o roteador do celular para os convidados conseguirem entrar. Você ainda pode testar sozinho.",
                                    color = InkSoft,
                                    fontSize = 12.5.sp,
                                    lineHeight = 17.sp
                                )
                            } else {
                                Text(
                                    text = state.hostAddresses.first(),
                                    color = Ink,
                                    fontSize = 20.sp,
                                    fontWeight = FontWeight.ExtraBold
                                )
                                Text(
                                    text = if (state.hostAddresses.size > 1) {
                                        "Também em ${state.hostAddresses.drop(1).joinToString(" • ")}"
                                    } else {
                                        "Porta ${state.port} • use este IP se a sala não aparecer sozinha"
                                    },
                                    color = InkSoft,
                                    fontSize = 12.sp,
                                    lineHeight = 17.sp
                                )
                            }
                        }
                    }

                    Spacer(Modifier.height(14.dp))
                    Surface(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(16.dp),
                        color = YellowSoft
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.Top
                        ) {
                            Text(text = "💡", fontSize = 15.sp)
                            Spacer(Modifier.width(8.dp))
                            Text(
                                text = if (isHost) {
                                    "Peça para os amigos tocarem em Entrar em uma sala, no mesmo Wi-Fi ou hotspot. A sala aparece sozinha na lista; se não aparecer, eles usam o IP e o código acima."
                                } else {
                                    "Fique de olho: a rodada começa para todos de uma vez assim que o anfitrião iniciar. O código e o IP acima servem para conferir se você entrou na sala certa."
                                },
                                color = Ink,
                                fontSize = 12.5.sp,
                                lineHeight = 18.sp,
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }
                }

                Spacer(Modifier.height(14.dp))

                SettingsCard(
                    state = state,
                    expanded = settingsExpanded,
                    summary = settingsSummary,
                    activeIds = activeIds,
                    onToggleExpanded = { settingsExpanded = !settingsExpanded },
                    onDurationChange = onDurationChange,
                    onToggleTheme = onToggleTheme,
                    onTotalRoundsChange = onTotalRoundsChange
                )

                Spacer(Modifier.height(20.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Jogadores",
                        color = Ink,
                        fontSize = 17.sp,
                        fontWeight = FontWeight.ExtraBold
                    )
                    Spacer(Modifier.width(8.dp))
                    Pill(
                        text = "${players.size}/$MAX_PLAYERS",
                        background = Ink,
                        contentColor = Color.White,
                        fontSize = 11.sp
                    )
                    Spacer(Modifier.weight(1f))
                    Box(
                        modifier = Modifier
                            .size(8.dp)
                            .clip(CircleShape)
                            .background(Green)
                    )
                    Spacer(Modifier.width(5.dp))
                    Text(
                        text = "ao vivo",
                        color = InkSoft,
                        fontSize = 11.5.sp,
                        fontWeight = FontWeight.SemiBold
                    )
                }

                Spacer(Modifier.height(9.dp))

                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    players.forEach { player ->
                        PlayerRow(player = player, isMe = player.id == state.myId)
                    }
                }

                Spacer(Modifier.height(16.dp))
            }

            BottomActionBar {
                if (isHost) {
                    val alone = players.size <= 1
                    Text(
                        text = when {
                            alone -> "Só você na sala. Dá para testar ${if (activeCount == 1) "o tema" else "os $activeCount temas"}, mas o Stop fica melhor com 2 ou mais."
                            players.size >= MAX_PLAYERS -> "Sala cheia! A rodada começa para todos ao mesmo tempo."
                            else -> "${players.size} jogadores na sala. A rodada começa para todos ao mesmo tempo."
                        },
                        color = InkSoft,
                        fontSize = 12.5.sp,
                        lineHeight = 17.sp,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.fillMaxWidth()
                    )
                    Spacer(Modifier.height(9.dp))
                    BigButton(
                        text = if (alone) "Jogar sozinho para testar" else "Começar rodada",
                        onClick = onStartRound,
                        modifier = Modifier.fillMaxWidth(),
                        icon = Icons.Rounded.PlayArrow,
                        trailingIcon = if (alone) null else Icons.Rounded.ArrowForward
                    )
                    Spacer(Modifier.height(7.dp))
                    Text(
                        text = "$activeCount ${if (activeCount == 1) "tema" else "temas"} • ${durationSeconds}s por rodada • $roundsLabel",
                        color = InkSoft,
                        fontSize = 11.sp,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.fillMaxWidth()
                    )
                } else {
                    Surface(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(18.dp),
                        color = YellowSoft,
                        border = BorderStroke(1.dp, Yellow.copy(alpha = 0.5f))
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(22.dp),
                                color = TealDark,
                                strokeWidth = 2.4.dp
                            )
                            Spacer(Modifier.width(12.dp))
                            Column {
                                Text(
                                    text = "Aguardando o anfitrião…",
                                    color = Ink,
                                    fontSize = 14.5.sp,
                                    fontWeight = FontWeight.Bold
                                )
                                Text(
                                    text = "A rodada começa para todos de uma vez.",
                                    color = InkSoft,
                                    fontSize = 12.sp
                                )
                            }
                        }
                    }
                    Spacer(Modifier.height(2.dp))
                    TextButton(
                        onClick = onRequestLeave,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = "Sair da sala",
                            color = CoralDark,
                            fontSize = 13.5.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun SettingsCard(
    state: AppUiState,
    expanded: Boolean,
    summary: String,
    activeIds: Set<String>,
    onToggleExpanded: () -> Unit,
    onDurationChange: (Long) -> Unit,
    onToggleTheme: (String) -> Unit,
    onTotalRoundsChange: (Int) -> Unit
) {
    val isHost = state.isHost
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(22.dp),
        color = SurfaceWhite,
        border = BorderStroke(1.dp, CardBorder),
        shadowElevation = 1.dp
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = Modifier
                        .size(38.dp)
                        .clip(CircleShape)
                        .background(YellowSoft),
                    contentAlignment = Alignment.Center
                ) {
                    Text(text = "⚙️", fontSize = 18.sp)
                }
                Spacer(Modifier.width(10.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Configurações",
                        color = Ink,
                        fontSize = 14.5.sp,
                        fontWeight = FontWeight.ExtraBold
                    )
                    Text(
                        text = summary,
                        color = InkSoft,
                        fontSize = 12.sp,
                        lineHeight = 16.sp
                    )
                }
                if (isHost) {
                    TextButton(
                        onClick = onToggleExpanded,
                        contentPadding = PaddingValues(horizontal = 6.dp, vertical = 4.dp)
                    ) {
                        Text(
                            text = if (expanded) "Fechar" else "Editar",
                            color = CoralDark,
                            fontSize = 13.sp,
                            fontWeight = FontWeight.Bold
                        )
                        Icon(
                            imageVector = if (expanded) Icons.Rounded.ExpandLess else Icons.Rounded.ExpandMore,
                            contentDescription = null,
                            tint = CoralDark,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }
            }

            if (isHost && expanded) {
                Spacer(Modifier.height(8.dp))
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(1.dp)
                        .background(CardBorder)
                )
                Spacer(Modifier.height(12.dp))

                Text(
                    text = "Tempo por rodada",
                    color = Ink,
                    fontSize = 12.5.sp,
                    fontWeight = FontWeight.Bold
                )
                Spacer(Modifier.height(6.dp))
                ALLOWED_DURATIONS.chunked(3).forEach { rowItems ->
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(7.dp)
                    ) {
                        rowItems.forEach { durationMs ->
                            SettingChip(
                                label = "${durationMs / 1000}s",
                                selected = state.configuredDurationMs == durationMs,
                                onClick = { onDurationChange(durationMs) },
                                modifier = Modifier.weight(1f)
                            )
                        }
                        repeat(3 - rowItems.size) {
                            Spacer(Modifier.weight(1f))
                        }
                    }
                    Spacer(Modifier.height(6.dp))
                }

                Spacer(Modifier.height(4.dp))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        text = "Temas ativos",
                        color = Ink,
                        fontSize = 12.5.sp,
                        fontWeight = FontWeight.Bold
                    )
                    Spacer(Modifier.width(6.dp))
                    Text(
                        text = "${activeIds.size}/${THEMES.size}",
                        color = InkSoft,
                        fontSize = 11.5.sp,
                        fontWeight = FontWeight.SemiBold
                    )
                }
                Spacer(Modifier.height(2.dp))
                Text(
                    text = "Desmarque os temas que não quer nesta partida.",
                    color = InkSoft,
                    fontSize = 11.5.sp,
                    lineHeight = 15.sp
                )
                Spacer(Modifier.height(6.dp))
                THEMES.chunked(2).forEach { rowThemes ->
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(7.dp)
                    ) {
                        rowThemes.forEach { theme ->
                            val active = theme.id in activeIds
                            ThemeToggleChip(
                                theme = theme,
                                selected = active,
                                enabled = !(active && activeIds.size == 1),
                                onClick = { onToggleTheme(theme.id) },
                                modifier = Modifier.weight(1f)
                            )
                        }
                        if (rowThemes.size == 1) {
                            Spacer(Modifier.weight(1f))
                        }
                    }
                    Spacer(Modifier.height(6.dp))
                }

                Spacer(Modifier.height(4.dp))
                Text(
                    text = "Rodadas da partida",
                    color = Ink,
                    fontSize = 12.5.sp,
                    fontWeight = FontWeight.Bold
                )
                Spacer(Modifier.height(6.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(7.dp)
                ) {
                    ALLOWED_TOTAL_ROUNDS.forEach { rounds ->
                        SettingChip(
                            label = if (rounds == 0) "Sem limite" else rounds.toString(),
                            selected = state.totalRounds == rounds,
                            onClick = { onTotalRoundsChange(rounds) },
                            modifier = Modifier.weight(if (rounds == 0) 1.45f else 0.85f)
                        )
                    }
                }
                Spacer(Modifier.height(9.dp))
                Text(
                    text = "As alterações valem para as próximas rodadas e só podem ser feitas enquanto a sala estiver na espera.",
                    color = InkSoft,
                    fontSize = 11.sp,
                    lineHeight = 15.sp
                )
            }
        }
    }
}

@Composable
private fun SettingChip(
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        onClick = onClick,
        modifier = modifier.height(38.dp),
        shape = RoundedCornerShape(12.dp),
        color = if (selected) Ink else SurfaceWhite,
        contentColor = if (selected) Color.White else Ink,
        border = BorderStroke(1.dp, if (selected) Ink else CardBorder)
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 6.dp),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = label,
                fontSize = 12.5.sp,
                fontWeight = FontWeight.Bold,
                maxLines = 1
            )
        }
    }
}

@Composable
private fun ThemeToggleChip(
    theme: Theme,
    selected: Boolean,
    enabled: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        onClick = onClick,
        enabled = enabled,
        modifier = modifier
            .height(40.dp)
            .graphicsLayer { alpha = if (enabled) 1f else 0.5f },
        shape = RoundedCornerShape(12.dp),
        color = if (selected) Ink else SurfaceWhite,
        contentColor = if (selected) Color.White else Ink,
        border = BorderStroke(1.dp, if (selected) Ink else CardBorder)
    ) {
        Row(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(text = theme.emoji, fontSize = 14.sp)
            Spacer(Modifier.width(5.dp))
            Text(
                text = theme.title,
                fontSize = 11.5.sp,
                fontWeight = FontWeight.SemiBold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f)
            )
            Spacer(Modifier.width(3.dp))
            if (selected) {
                Icon(
                    imageVector = Icons.Rounded.Check,
                    contentDescription = null,
                    tint = Yellow,
                    modifier = Modifier.size(15.dp)
                )
            } else {
                Box(
                    modifier = Modifier
                        .size(15.dp)
                        .clip(CircleShape)
                        .border(1.dp, Ink.copy(alpha = 0.2f), CircleShape)
                )
            }
        }
    }
}

@Composable
private fun PlayerRow(player: Player, isMe: Boolean) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(18.dp),
        color = SurfaceWhite,
        border = BorderStroke(1.dp, CardBorder),
        shadowElevation = 1.dp
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            PlayerAvatar(player = player, size = 38.dp)
            Spacer(Modifier.width(10.dp))
            Text(
                text = player.name,
                color = Ink,
                fontSize = 15.sp,
                fontWeight = FontWeight.Bold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f)
            )
            if (player.isHost) {
                Pill(
                    text = "ANFITRIÃO",
                    background = YellowSoft,
                    contentColor = Ink,
                    fontSize = 9.sp
                )
            }
            if (isMe) {
                Spacer(Modifier.width(5.dp))
                Pill(
                    text = "VOCÊ",
                    background = if (player.isHost) CoralSoft else TealSoft,
                    contentColor = if (player.isHost) CoralDark else TealDark,
                    fontSize = 9.sp
                )
            }
        }
    }
}
