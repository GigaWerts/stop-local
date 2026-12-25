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
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.EmojiEvents
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.gigawerts.stoplocal.game.AnswerEntry
import com.gigawerts.stoplocal.game.AnswerStatus
import com.gigawerts.stoplocal.game.AppUiState
import com.gigawerts.stoplocal.game.PlayerScore
import com.gigawerts.stoplocal.game.RoundEndReason
import com.gigawerts.stoplocal.game.RoundResult
import com.gigawerts.stoplocal.game.ThemeBreakdown
import com.gigawerts.stoplocal.ui.components.BigButton
import com.gigawerts.stoplocal.ui.components.BottomActionBar
import com.gigawerts.stoplocal.ui.components.InitialsAvatar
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

private val TimeUpPurple = Color(0xFF5B4BD6)
private val VetoBadgeSoft = Color(0xFFEDE7FF)
private val VetoBadgeText = Color(0xFF5B4BD6)

private fun joinVetoers(names: List<String>): String = when (names.size) {
    0 -> ""
    1 -> names[0]
    2 -> "${names[0]} e ${names[1]}"
    else -> names.dropLast(1).joinToString(", ") + " e " + names.last()
}

@Composable
fun ResultsScreen(
    state: AppUiState,
    onNextRound: () -> Unit,
    onEndGame: () -> Unit,
    onRequestLeave: () -> Unit
) {
    val result = state.results ?: return
    val isHost = state.isHost
    val lastRound = state.isLastRound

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
                        text = "Fim da rodada",
                        color = Ink,
                        fontSize = 22.sp,
                        fontWeight = FontWeight.ExtraBold,
                        maxLines = 1
                    )
                    Text(
                        text = "Veja o placar e confira cada resposta",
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
                    RoundHero(
                        result = result,
                        myId = state.myId,
                        totalRounds = state.totalRounds
                    )
                    Spacer(Modifier.height(14.dp))
                    ScoreboardCard(result = result, myId = state.myId)
                    Spacer(Modifier.height(20.dp))
                }

                item {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "Respostas da rodada",
                            color = Ink,
                            fontSize = 17.sp,
                            fontWeight = FontWeight.ExtraBold,
                            modifier = Modifier.weight(1f)
                        )
                        Pill(text = "LETRA ${result.letter}", background = Yellow, contentColor = Ink, fontSize = 10.5.sp)
                    }
                    Spacer(Modifier.height(4.dp))
                    Text(
                        text = "Única +10  •  repetida +5  •  vetada, repetida na rodada, inválida ou pulada +0",
                        color = InkSoft,
                        fontSize = 11.5.sp,
                        lineHeight = 16.sp
                    )
                    Spacer(Modifier.height(10.dp))
                }

                itemsIndexed(result.breakdown) { _, breakdown ->
                    ThemeReviewCard(
                        breakdown = breakdown,
                        result = result,
                        modifier = Modifier.padding(bottom = 9.dp)
                    )
                }

                item {
                    Spacer(Modifier.height(4.dp))
                    Text(
                        text = "Para valer, a resposta precisa começar com a letra ${result.letter} e ter 2 letras ou mais. Acentos e maiúsculas não fazem diferença. Usar a mesma palavra em dois temas da rodada zera as duas; respostas iguais entre jogadores valem 5 pontos para cada um. Uma palavra vetada por um oponente vale 0 e o placar é recalculado.",
                        color = InkSoft,
                        fontSize = 11.5.sp,
                        lineHeight = 16.sp,
                        textAlign = TextAlign.Center,
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 4.dp)
                    )
                }
            }

            BottomActionBar {
                if (isHost) {
                    if (lastRound) {
                        Text(
                            text = "Última rodada concluída! Veja o pódio e o placar final da partida.",
                            color = InkSoft,
                            fontSize = 11.5.sp,
                            lineHeight = 16.sp,
                            textAlign = TextAlign.Center,
                            modifier = Modifier.fillMaxWidth()
                        )
                        Spacer(Modifier.height(8.dp))
                        BigButton(
                            text = "Ver ranking final",
                            onClick = onEndGame,
                            modifier = Modifier.fillMaxWidth(),
                            icon = Icons.Rounded.EmojiEvents
                        )
                    } else {
                        Text(
                            text = if (state.totalRounds > 0) {
                                "Rodada ${result.roundNumber} de ${state.totalRounds} concluída. A próxima mantém os pontos."
                            } else {
                                "Próxima rodada: nova letra, mesmos jogadores e pontos mantidos."
                            },
                            color = InkSoft,
                            fontSize = 11.5.sp,
                            lineHeight = 16.sp,
                            textAlign = TextAlign.Center,
                            modifier = Modifier.fillMaxWidth()
                        )
                        Spacer(Modifier.height(8.dp))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(9.dp)
                        ) {
                            OutlinedButton(
                                onClick = onEndGame,
                                modifier = Modifier
                                    .weight(0.4f)
                                    .height(58.dp),
                                shape = RoundedCornerShape(18.dp),
                                border = BorderStroke(1.5.dp, Ink.copy(alpha = 0.16f)),
                                colors = ButtonDefaults.outlinedButtonColors(contentColor = Ink),
                                contentPadding = PaddingValues(horizontal = 8.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.EmojiEvents,
                                    contentDescription = null,
                                    modifier = Modifier.size(18.dp)
                                )
                                Spacer(Modifier.width(5.dp))
                                Text(text = "Encerrar", fontSize = 15.sp, fontWeight = FontWeight.Bold, maxLines = 1)
                            }
                            BigButton(
                                text = "Próxima rodada",
                                onClick = onNextRound,
                                modifier = Modifier.weight(0.6f),
                                icon = Icons.Rounded.PlayArrow
                            )
                        }
                    }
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
                                    text = if (lastRound) {
                                        "A última rodada acabou. Ele vai mostrar o ranking final."
                                    } else {
                                        "Ele escolhe a próxima rodada ou encerra o jogo."
                                    },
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
private fun RoundHero(result: RoundResult, myId: String, totalRounds: Int) {
    val stop = result.reason == RoundEndReason.STOP
    val title = if (stop) "STOP!" else "TEMPO!"
    val subtitle = if (stop) {
        if (result.stopperId == myId) {
            "Você completou todos os temas primeiro e parou a rodada!"
        } else {
            "${result.stopperName ?: "Um jogador"} completou todos os temas primeiro e parou a rodada."
        }
    } else {
        "O tempo acabou. Valem as respostas já registradas e os temas pulados."
    }
    SectionCard(
        modifier = Modifier.fillMaxWidth(),
        color = if (stop) Coral else TimeUpPurple,
        border = BorderStroke(0.dp, Color.Transparent),
        elevation = 3.dp,
        contentPadding = PaddingValues(18.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(64.dp)
                    .clip(CircleShape)
                    .background(Color.White),
                contentAlignment = Alignment.Center
            ) {
                if (stop) {
                    StopSign(modifier = Modifier.size(46.dp), label = "STOP")
                } else {
                    Text(text = "⏰", fontSize = 30.sp)
                }
            }
            Spacer(Modifier.width(13.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = title,
                    color = Color.White,
                    fontFamily = FontFamily.SansSerif,
                    fontSize = 29.sp,
                    lineHeight = 32.sp,
                    fontWeight = FontWeight.Black,
                    letterSpacing = (-0.6).sp
                )
                Spacer(Modifier.height(2.dp))
                Text(
                    text = subtitle,
                    color = Color.White.copy(alpha = 0.95f),
                    fontSize = 13.sp,
                    lineHeight = 18.sp,
                    fontWeight = FontWeight.Medium
                )
            }
        }
        Spacer(Modifier.height(12.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            Pill(
                text = if (totalRounds > 0) {
                    "RODADA ${result.roundNumber} DE $totalRounds"
                } else {
                    "RODADA ${result.roundNumber}"
                },
                background = Color.White.copy(alpha = 0.22f),
                contentColor = Color.White,
                fontSize = 10.5.sp
            )
            Pill(
                text = "LETRA ${result.letter}",
                background = Color.White.copy(alpha = 0.22f),
                contentColor = Color.White,
                fontSize = 10.5.sp
            )
            if (result.vetoes.isNotEmpty()) {
                Pill(
                    text = if (result.vetoes.size == 1) "1 VETO" else "${result.vetoes.size} VETOS",
                    background = Color.White.copy(alpha = 0.22f),
                    contentColor = Color.White,
                    fontSize = 10.5.sp
                )
            }
        }
    }
}

@Composable
private fun ScoreboardCard(result: RoundResult, myId: String) {
    SectionCard(
        modifier = Modifier.fillMaxWidth(),
        contentPadding = PaddingValues(horizontal = 14.dp, vertical = 14.dp)
    ) {
        Text(
            text = "Placar",
            color = Ink,
            fontSize = 17.sp,
            fontWeight = FontWeight.ExtraBold
        )
        Spacer(Modifier.height(6.dp))
        result.scores.forEachIndexed { index, score ->
            ScoreRow(
                position = index + 1,
                score = score,
                isMe = score.playerId == myId,
                isStopper = score.playerId == result.stopperId
            )
            if (index != result.scores.lastIndex) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 6.dp)
                        .height(1.dp)
                        .background(CardBorder)
                )
            }
        }
    }
}

@Composable
private fun ScoreRow(
    position: Int,
    score: PlayerScore,
    isMe: Boolean,
    isStopper: Boolean
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .background(if (isMe) YellowSoft.copy(alpha = 0.7f) else Color.Transparent)
            .padding(horizontal = 6.dp, vertical = 7.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = when (position) {
                1 -> "🥇"
                2 -> "🥈"
                3 -> "🥉"
                else -> "${position}º"
            },
            color = InkSoft,
            fontSize = if (position <= 3) 17.sp else 12.5.sp,
            fontWeight = FontWeight.Bold,
            textAlign = TextAlign.Center,
            modifier = Modifier.width(28.dp)
        )
        InitialsAvatar(name = score.name, colorIndex = score.colorIndex, size = 36.dp)
        Spacer(Modifier.width(9.dp))
        Column(modifier = Modifier.weight(1f)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    text = score.name,
                    color = Ink,
                    fontSize = 14.5.sp,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f, fill = false)
                )
                if (isStopper) {
                    Spacer(Modifier.width(6.dp))
                    Pill(text = "⚡ STOP", background = Yellow, contentColor = Ink, fontSize = 9.sp)
                }
            }
            if (isMe) {
                Text(
                    text = "você",
                    color = InkSoft,
                    fontSize = 10.5.sp,
                    fontWeight = FontWeight.SemiBold
                )
            }
        }
        Spacer(Modifier.width(8.dp))
        Column(horizontalAlignment = Alignment.End) {
            Text(
                text = "+${score.roundPoints}",
                color = if (score.roundPoints > 0) TealDark else InkSoft,
                fontSize = 14.sp,
                fontWeight = FontWeight.Black
            )
            Text(
                text = "${score.totalScore} pts",
                color = Ink,
                fontSize = 12.sp,
                fontWeight = FontWeight.Bold
            )
        }
    }
}

@Composable
private fun ThemeReviewCard(
    breakdown: ThemeBreakdown,
    result: RoundResult,
    modifier: Modifier = Modifier
) {
    val theme = result.themes.getOrNull(breakdown.themeIndex)
    val scoreById = result.scores.associateBy { it.playerId }

    SectionCard(
        modifier = modifier.fillMaxWidth(),
        contentPadding = PaddingValues(horizontal = 14.dp, vertical = 12.dp),
        elevation = 1.dp
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Box(
                modifier = Modifier
                    .size(32.dp)
                    .clip(CircleShape)
                    .background(YellowSoft),
                contentAlignment = Alignment.Center
            ) {
                Text(text = theme?.emoji ?: "•", fontSize = 15.sp)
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
        Spacer(Modifier.height(5.dp))
        breakdown.entries.forEach { entry ->
            val player = scoreById[entry.playerId]
            val name = player?.name ?: "Jogador"
            val colorIndex = player?.colorIndex ?: 0
            val vetoers = result.vetoes
                .filter { it.targetPlayerId == entry.playerId && it.themeIndex == breakdown.themeIndex }
                .mapNotNull { veto -> scoreById[veto.byPlayerId]?.name }
                .distinct()
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 7.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = Modifier
                        .size(8.dp)
                        .clip(CircleShape)
                        .background(playerColor(colorIndex))
                )
                Spacer(Modifier.width(8.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = name,
                        color = InkSoft,
                        fontSize = 10.5.sp,
                        fontWeight = FontWeight.SemiBold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = when (entry.status) {
                            AnswerStatus.SKIPPED -> "Pulou"
                            AnswerStatus.BLANK -> "—"
                            else -> entry.text.ifBlank { "—" }
                        },
                        color = when (entry.status) {
                            AnswerStatus.INVALID, AnswerStatus.SELF_DUPLICATE -> CoralDark
                            AnswerStatus.VETOED -> VetoBadgeText
                            AnswerStatus.BLANK, AnswerStatus.SKIPPED -> InkSoft
                            else -> Ink
                        },
                        fontStyle = if (entry.status == AnswerStatus.SKIPPED || entry.status == AnswerStatus.BLANK) {
                            FontStyle.Italic
                        } else {
                            FontStyle.Normal
                        },
                        textDecoration = if (entry.status == AnswerStatus.VETOED) TextDecoration.LineThrough else null,
                        fontSize = 14.sp,
                        lineHeight = 18.sp,
                        fontWeight = if (entry.status == AnswerStatus.UNIQUE || entry.status == AnswerStatus.DUPLICATE) {
                            FontWeight.Bold
                        } else {
                            FontWeight.Medium
                        },
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                    if (entry.status == AnswerStatus.VETOED && vetoers.isNotEmpty()) {
                        Text(
                            text = "Vetada por ${joinVetoers(vetoers)}",
                            color = VetoBadgeText,
                            fontSize = 10.sp,
                            lineHeight = 13.sp,
                            fontWeight = FontWeight.SemiBold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    } else if (entry.status == AnswerStatus.SELF_DUPLICATE) {
                        Text(
                            text = "Mesma palavra usada em outro tema",
                            color = CoralDark,
                            fontSize = 10.sp,
                            lineHeight = 13.sp,
                            fontWeight = FontWeight.SemiBold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
                Spacer(Modifier.width(8.dp))
                AnswerBadge(entry)
            }
        }
    }
}

@Composable
private fun AnswerBadge(entry: AnswerEntry) {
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
            background = VetoBadgeSoft
            foreground = VetoBadgeText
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
