package com.gigawerts.stoplocal.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Block
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.gigawerts.stoplocal.game.AnswerEntry
import com.gigawerts.stoplocal.game.AnswerStatus
import com.gigawerts.stoplocal.game.AppUiState
import com.gigawerts.stoplocal.game.PlayerScore
import com.gigawerts.stoplocal.game.RoundEndReason
import com.gigawerts.stoplocal.game.RoundResult
import com.gigawerts.stoplocal.game.Theme
import com.gigawerts.stoplocal.game.ThemeBreakdown
import com.gigawerts.stoplocal.game.VetoSelection
import com.gigawerts.stoplocal.game.isVetoCandidate
import com.gigawerts.stoplocal.ui.components.BigButton
import com.gigawerts.stoplocal.ui.components.BottomActionBar
import com.gigawerts.stoplocal.ui.components.Pill
import com.gigawerts.stoplocal.ui.components.ScreenBackground
import com.gigawerts.stoplocal.ui.components.SectionCard
import com.gigawerts.stoplocal.ui.components.SoftIconButton
import com.gigawerts.stoplocal.ui.components.StopSign
import com.gigawerts.stoplocal.ui.theme.CardBorder
import com.gigawerts.stoplocal.ui.theme.Coral
import com.gigawerts.stoplocal.ui.theme.CoralDark
import com.gigawerts.stoplocal.ui.theme.CoralSoft
import com.gigawerts.stoplocal.ui.theme.Ink
import com.gigawerts.stoplocal.ui.theme.InkSoft
import com.gigawerts.stoplocal.ui.theme.SurfaceWhite
import com.gigawerts.stoplocal.ui.theme.TealDark
import com.gigawerts.stoplocal.ui.theme.TealSoft
import com.gigawerts.stoplocal.ui.theme.Yellow
import com.gigawerts.stoplocal.ui.theme.YellowSoft
import com.gigawerts.stoplocal.ui.theme.playerColor

private val VetoTimePurple = Color(0xFF5B4BD6)
private val VetoedPurpleSoft = Color(0xFFEDE7FF)
private val VetoedPurple = Color(0xFF5B4BD6)

@Composable
fun VetoScreen(
    state: AppUiState,
    onSelectVeto: (String, Int) -> Unit,
    onClearSelection: () -> Unit,
    onConfirmVeto: () -> Unit,
    onFinalizeVetoes: () -> Unit,
    onRequestLeave: () -> Unit
) {
    val base = state.vetoBase ?: return
    val scoreById = remember(base) { base.scores.associateBy { it.playerId } }
    val selection = state.vetoSelection
    val selectionEntry = selection?.let { picked ->
        base.breakdown.getOrNull(picked.themeIndex)
            ?.entries
            ?.firstOrNull { it.playerId == picked.targetPlayerId }
    }
    val selectionPlayer = selection?.let { scoreById[it.targetPlayerId] }
    val pendingNames = state.vetoPendingIds.mapNotNull { id ->
        scoreById[id]?.name ?: if (id == state.myId) state.playerName else null
    }
    val stop = base.reason == RoundEndReason.STOP
    val roundSuffix = if (state.totalRounds > 0) " de ${state.totalRounds}" else ""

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
                    contentDescription = if (state.isHost) "Fechar sala" else "Sair da sala",
                    onClick = onRequestLeave
                )
                Spacer(Modifier.width(12.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Vetos da rodada",
                        color = Ink,
                        fontSize = 22.sp,
                        fontWeight = FontWeight.ExtraBold,
                        maxLines = 1
                    )
                    Text(
                        text = "Letra ${base.letter} • Rodada ${base.roundNumber}$roundSuffix",
                        color = InkSoft,
                        fontSize = 12.sp,
                        maxLines = 1
                    )
                }
            }

            LazyColumn(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth(),
                contentPadding = PaddingValues(start = 20.dp, end = 20.dp, top = 8.dp, bottom = 16.dp)
            ) {
                item {
                    VetoHeroCard(base = base, stop = stop)
                    Spacer(Modifier.height(12.dp))

                    if (state.vetoConfirmed) {
                        VetoConfirmationCard(
                            vetoedText = selectionEntry?.text,
                            vetoedPlayerName = selectionPlayer?.name
                        )
                        Spacer(Modifier.height(12.dp))
                    } else {
                        Text(
                            text = "Escolha uma palavra de um oponente para vetar ou continue sem vetar. Toque em “Vetar” para selecionar; a pontuação é recalculada depois.",
                            color = InkSoft,
                            fontSize = 12.5.sp,
                            lineHeight = 17.sp,
                            modifier = Modifier.padding(horizontal = 4.dp, vertical = 2.dp)
                        )
                        Spacer(Modifier.height(8.dp))
                    }
                }

                itemsIndexed(base.breakdown) { _, breakdown ->
                    VetoThemeCard(
                        breakdown = breakdown,
                        theme = base.themes.getOrNull(breakdown.themeIndex),
                        scoreById = scoreById,
                        myId = state.myId,
                        confirmed = state.vetoConfirmed,
                        selection = selection,
                        onSelectVeto = onSelectVeto,
                        modifier = Modifier.padding(bottom = 9.dp)
                    )
                }

                item {
                    Spacer(Modifier.height(3.dp))
                    Text(
                        text = "Respostas inválidas, em branco, puladas ou repetidas pelo próprio jogador já valem 0 e não podem ser vetadas.",
                        color = InkSoft,
                        fontSize = 11.5.sp,
                        lineHeight = 16.sp,
                        textAlign = TextAlign.Center,
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 6.dp)
                    )
                }
            }

            BottomActionBar {
                if (!state.vetoConfirmed) {
                    if (selection == null || selectionEntry == null || selectionPlayer == null) {
                        Text(
                            text = "Você pode vetar 1 palavra de um oponente ou continuar sem vetar.",
                            color = InkSoft,
                            fontSize = 12.5.sp,
                            lineHeight = 17.sp,
                            textAlign = TextAlign.Center,
                            modifier = Modifier.fillMaxWidth()
                        )
                        Spacer(Modifier.height(8.dp))
                        BigButton(
                            text = "Continuar sem vetar",
                            onClick = onConfirmVeto,
                            modifier = Modifier.fillMaxWidth()
                        )
                    } else {
                        Text(
                            text = "Vetar “${selectionEntry.text}” de ${selectionPlayer.name}?",
                            color = Ink,
                            fontSize = 13.sp,
                            lineHeight = 18.sp,
                            fontWeight = FontWeight.Bold,
                            textAlign = TextAlign.Center,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.fillMaxWidth()
                        )
                        Spacer(Modifier.height(8.dp))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(9.dp)
                        ) {
                            OutlinedButton(
                                onClick = onClearSelection,
                                modifier = Modifier
                                    .weight(0.36f)
                                    .height(58.dp),
                                shape = RoundedCornerShape(18.dp),
                                border = BorderStroke(1.5.dp, Ink.copy(alpha = 0.16f)),
                                colors = ButtonDefaults.outlinedButtonColors(contentColor = Ink),
                                contentPadding = PaddingValues(horizontal = 8.dp)
                            ) {
                                Text(text = "Limpar", fontSize = 15.sp, fontWeight = FontWeight.Bold, maxLines = 1)
                            }
                            BigButton(
                                text = "Confirmar veto",
                                onClick = onConfirmVeto,
                                modifier = Modifier.weight(0.64f),
                                icon = Icons.Rounded.Block
                            )
                        }
                    }
                } else if (state.vetoPendingIds.isNotEmpty()) {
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
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "Aguardando os outros jogadores…",
                                    color = Ink,
                                    fontSize = 14.5.sp,
                                    fontWeight = FontWeight.Bold
                                )
                                Text(
                                    text = if (pendingNames.isEmpty()) {
                                        "${state.vetoPendingIds.size} jogador(es) ainda não confirmaram."
                                    } else {
                                        "Faltam: ${pendingNames.joinToString(", ")}"
                                    },
                                    color = InkSoft,
                                    fontSize = 12.sp,
                                    maxLines = 2,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                    }
                    if (state.isHost) {
                        Spacer(Modifier.height(7.dp))
                        Text(
                            text = "Quem não confirmar perde o direito de veto.",
                            color = InkSoft,
                            fontSize = 11.5.sp,
                            textAlign = TextAlign.Center,
                            modifier = Modifier.fillMaxWidth()
                        )
                        Spacer(Modifier.height(6.dp))
                        OutlinedButton(
                            onClick = onFinalizeVetoes,
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(50.dp),
                            shape = RoundedCornerShape(16.dp),
                            border = BorderStroke(1.5.dp, Ink.copy(alpha = 0.16f)),
                            colors = ButtonDefaults.outlinedButtonColors(contentColor = Ink),
                            contentPadding = PaddingValues(horizontal = 12.dp)
                        ) {
                            Text(text = "Concluir vetos agora", fontSize = 15.sp, fontWeight = FontWeight.Bold, maxLines = 1)
                        }
                    } else {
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
                } else {
                    Surface(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(18.dp),
                        color = TealSoft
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
                                    text = "Todos confirmaram!",
                                    color = Ink,
                                    fontSize = 14.5.sp,
                                    fontWeight = FontWeight.Bold
                                )
                                Text(
                                    text = "Calculando o placar com os vetos…",
                                    color = InkSoft,
                                    fontSize = 12.sp
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun VetoHeroCard(base: RoundResult, stop: Boolean) {
    SectionCard(
        modifier = Modifier.fillMaxWidth(),
        color = if (stop) Coral else VetoTimePurple,
        border = BorderStroke(0.dp, Color.Transparent),
        elevation = 3.dp,
        contentPadding = PaddingValues(16.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(54.dp)
                    .clip(CircleShape)
                    .background(Color.White),
                contentAlignment = Alignment.Center
            ) {
                if (stop) {
                    StopSign(modifier = Modifier.size(39.dp), label = "STOP")
                } else {
                    Text(text = "⏰", fontSize = 25.sp)
                }
            }
            Spacer(Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = if (stop) "STOP!" else "TEMPO!",
                    color = Color.White,
                    fontFamily = FontFamily.SansSerif,
                    fontSize = 25.sp,
                    lineHeight = 28.sp,
                    fontWeight = FontWeight.Black,
                    letterSpacing = (-0.4).sp
                )
                Text(
                    text = if (stop) {
                        "${base.stopperName ?: "Um jogador"} completou todos os temas primeiro."
                    } else {
                        "O tempo acabou. Confira as respostas antes dos vetos."
                    },
                    color = Color.White.copy(alpha = 0.95f),
                    fontSize = 12.5.sp,
                    lineHeight = 17.sp,
                    fontWeight = FontWeight.Medium
                )
            }
        }
        Spacer(Modifier.height(10.dp))
        Surface(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(14.dp),
            color = Color.White.copy(alpha = 0.16f)
        ) {
            Text(
                text = "Cada jogador pode vetar 1 palavra de um oponente. A palavra vetada vale 0 e a pontuação é recalculada.",
                color = Color.White,
                fontSize = 12.5.sp,
                lineHeight = 17.sp,
                modifier = Modifier.padding(horizontal = 12.dp, vertical = 9.dp)
            )
        }
        Spacer(Modifier.height(8.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            Pill(
                text = "1 VETO POR JOGADOR",
                background = Color.White.copy(alpha = 0.22f),
                contentColor = Color.White,
                fontSize = 10.sp
            )
            Pill(
                text = "PONTUAÇÃO PROVISÓRIA",
                background = Color.White.copy(alpha = 0.22f),
                contentColor = Color.White,
                fontSize = 10.sp
            )
        }
    }
}

@Composable
private fun VetoConfirmationCard(vetoedText: String?, vetoedPlayerName: String?) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(18.dp),
        color = YellowSoft,
        border = BorderStroke(1.dp, Yellow.copy(alpha = 0.55f))
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 11.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(36.dp)
                    .clip(CircleShape)
                    .background(Color.White),
                contentAlignment = Alignment.Center
            ) {
                Text(text = if (vetoedText != null) "🗳️" else "✅", fontSize = 17.sp)
            }
            Spacer(Modifier.width(10.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = if (vetoedText != null) "Veto registrado" else "Você não vetou nenhuma palavra",
                    color = Ink,
                    fontSize = 14.5.sp,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    text = if (vetoedText != null) {
                        "Você vetou “$vetoedText” de ${vetoedPlayerName ?: "um oponente"}. O placar será recalculado."
                    } else {
                        "Tudo certo. Aguarde os outros jogadores ou o resultado."
                    },
                    color = InkSoft,
                    fontSize = 12.sp,
                    lineHeight = 16.5.sp
                )
            }
        }
    }
}

@Composable
private fun VetoThemeCard(
    breakdown: ThemeBreakdown,
    theme: Theme?,
    scoreById: Map<String, PlayerScore>,
    myId: String,
    confirmed: Boolean,
    selection: VetoSelection?,
    onSelectVeto: (String, Int) -> Unit,
    modifier: Modifier = Modifier
) {
    SectionCard(
        modifier = modifier.fillMaxWidth(),
        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 12.dp),
        elevation = 1.dp
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Box(
                modifier = Modifier
                    .size(30.dp)
                    .clip(CircleShape)
                    .background(YellowSoft),
                contentAlignment = Alignment.Center
            ) {
                Text(text = theme?.emoji ?: "•", fontSize = 14.sp)
            }
            Spacer(Modifier.width(9.dp))
            Text(
                text = "${breakdown.themeIndex + 1}. ${theme?.title ?: "Tema"}",
                color = Ink,
                fontSize = 14.5.sp,
                fontWeight = FontWeight.Bold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
        Spacer(Modifier.height(3.dp))

        breakdown.entries.forEach { entry ->
            val player = scoreById[entry.playerId]
            val isMine = entry.playerId == myId
            val canVeto = !confirmed && !isMine && entry.isVetoCandidate()
            val isSelected = selection != null &&
                selection.targetPlayerId == entry.playerId &&
                selection.themeIndex == breakdown.themeIndex
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 4.dp)
                    .clip(RoundedCornerShape(14.dp))
                    .background(if (isSelected) CoralSoft.copy(alpha = 0.75f) else Color.Transparent)
                    .padding(horizontal = 6.dp, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = Modifier
                        .size(8.dp)
                        .clip(CircleShape)
                        .background(playerColor(player?.colorIndex ?: 0))
                )
                Spacer(Modifier.width(8.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(
                            text = player?.name ?: "Jogador",
                            color = InkSoft,
                            fontSize = 10.5.sp,
                            fontWeight = FontWeight.SemiBold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f, fill = false)
                        )
                        if (isMine) {
                            Spacer(Modifier.width(5.dp))
                            Text(
                                text = "você",
                                color = InkSoft,
                                fontSize = 10.sp,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                    Text(
                        text = when (entry.status) {
                            AnswerStatus.SKIPPED -> "Pulou"
                            AnswerStatus.BLANK -> "—"
                            else -> entry.text.ifBlank { "—" }
                        },
                        color = when (entry.status) {
                            AnswerStatus.INVALID, AnswerStatus.SELF_DUPLICATE -> CoralDark
                            AnswerStatus.BLANK, AnswerStatus.SKIPPED -> InkSoft
                            else -> Ink
                        },
                        fontStyle = if (entry.status == AnswerStatus.SKIPPED || entry.status == AnswerStatus.BLANK) {
                            FontStyle.Italic
                        } else {
                            FontStyle.Normal
                        },
                        fontSize = 14.5.sp,
                        lineHeight = 18.sp,
                        fontWeight = if (entry.isVetoCandidate()) FontWeight.Bold else FontWeight.Medium,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                Spacer(Modifier.width(6.dp))
                VetoStatusBadge(entry)
                if (canVeto) {
                    Spacer(Modifier.width(6.dp))
                    Surface(
                        onClick = { onSelectVeto(entry.playerId, breakdown.themeIndex) },
                        shape = CircleShape,
                        color = if (isSelected) Coral else SurfaceWhite,
                        contentColor = if (isSelected) Color.White else CoralDark,
                        border = BorderStroke(1.2.dp, Coral)
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 5.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                imageVector = if (isSelected) Icons.Rounded.Check else Icons.Rounded.Block,
                                contentDescription = null,
                                modifier = Modifier.size(13.dp)
                            )
                            Spacer(Modifier.width(2.dp))
                            Text(
                                text = if (isSelected) "Vetado" else "Vetar",
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold,
                                maxLines = 1
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun VetoStatusBadge(entry: AnswerEntry) {
    val background: Color
    val foreground: Color
    val label: String
    when (entry.status) {
        AnswerStatus.UNIQUE -> {
            background = TealSoft
            foreground = TealDark
            label = "✓ +${entry.points}"
        }
        AnswerStatus.DUPLICATE -> {
            background = Yellow.copy(alpha = 0.62f)
            foreground = Ink
            label = "= +${entry.points}"
        }
        AnswerStatus.INVALID -> {
            background = CoralSoft
            foreground = CoralDark
            label = "inválida"
        }
        AnswerStatus.BLANK -> {
            background = Color(0xFFF0E8DB)
            foreground = InkSoft
            label = "em branco"
        }
        AnswerStatus.SKIPPED -> {
            background = Color(0xFFF0E8DB)
            foreground = InkSoft
            label = "pulada"
        }
        AnswerStatus.SELF_DUPLICATE -> {
            background = CoralSoft
            foreground = CoralDark
            label = "repetiu 2x"
        }
        AnswerStatus.VETOED -> {
            background = VetoedPurpleSoft
            foreground = VetoedPurple
            label = "vetada"
        }
    }
    Surface(shape = CircleShape, color = background) {
        Text(
            text = label,
            color = foreground,
            fontSize = 10.5.sp,
            fontWeight = FontWeight.Black,
            maxLines = 1,
            modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp)
        )
    }
}
