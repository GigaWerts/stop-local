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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Replay
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.gigawerts.stoplocal.game.AppUiState
import com.gigawerts.stoplocal.game.Player
import com.gigawerts.stoplocal.game.rankedPlayers
import com.gigawerts.stoplocal.ui.components.BigButton
import com.gigawerts.stoplocal.ui.components.BottomActionBar
import com.gigawerts.stoplocal.ui.components.InitialsAvatar
import com.gigawerts.stoplocal.ui.components.Pill
import com.gigawerts.stoplocal.ui.components.ScreenBackground
import com.gigawerts.stoplocal.ui.components.SectionCard
import com.gigawerts.stoplocal.ui.components.SoftIconButton
import com.gigawerts.stoplocal.ui.theme.CardBorder
import com.gigawerts.stoplocal.ui.theme.CoralDark
import com.gigawerts.stoplocal.ui.theme.Ink
import com.gigawerts.stoplocal.ui.theme.InkSoft
import com.gigawerts.stoplocal.ui.theme.SurfaceWhite
import com.gigawerts.stoplocal.ui.theme.TealDark
import com.gigawerts.stoplocal.ui.theme.Yellow
import com.gigawerts.stoplocal.ui.theme.YellowSoft

@Composable
fun FinalScreen(
    state: AppUiState,
    onPlayAgain: () -> Unit,
    onRequestLeave: () -> Unit
) {
    val ranking = state.finalRanking.ifEmpty { state.players }
    val isHost = state.isHost
    val ranked = rankedPlayers(ranking)
    val topScore = ranking.maxOfOrNull { it.score } ?: 0
    val champions = ranking.filter { it.score == topScore }
    val championNames = when (champions.size) {
        0 -> "—"
        1 -> champions[0].name
        2 -> "${champions[0].name} & ${champions[1].name}"
        else -> champions.dropLast(1).joinToString(", ") { it.name } + " & " + champions.last().name
    }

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
                        text = "Fim de jogo",
                        color = Ink,
                        fontSize = 22.sp,
                        fontWeight = FontWeight.ExtraBold,
                        maxLines = 1
                    )
                    Text(
                        text = "Placar final da partida",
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
                    SectionCard(
                        modifier = Modifier.fillMaxWidth(),
                        color = Yellow,
                        border = BorderStroke(0.dp, Color.Transparent),
                        elevation = 3.dp,
                        contentPadding = PaddingValues(horizontal = 20.dp, vertical = 20.dp)
                    ) {
                        Column(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Text(text = "🏆", fontSize = 46.sp, lineHeight = 50.sp)
                            Spacer(Modifier.height(6.dp))
                            Pill(
                                text = if (champions.size > 1) "EMPATE NO TOPO" else "CAMPEÃO",
                                background = Ink,
                                contentColor = Yellow,
                                fontSize = 10.5.sp
                            )
                            Spacer(Modifier.height(8.dp))
                            Text(
                                text = championNames,
                                color = Ink,
                                fontFamily = FontFamily.SansSerif,
                                fontSize = 27.sp,
                                lineHeight = 31.sp,
                                fontWeight = FontWeight.Black,
                                textAlign = TextAlign.Center,
                                letterSpacing = (-0.4).sp,
                                maxLines = 3,
                                overflow = TextOverflow.Ellipsis
                            )
                            Spacer(Modifier.height(3.dp))
                            Text(
                                text = if (topScore == 1) "1 ponto" else "$topScore pontos",
                                color = Ink.copy(alpha = 0.78f),
                                fontSize = 16.sp,
                                fontWeight = FontWeight.ExtraBold
                            )
                        }
                    }

                    Spacer(Modifier.height(14.dp))

                    SectionCard(
                        modifier = Modifier.fillMaxWidth(),
                        contentPadding = PaddingValues(horizontal = 14.dp, vertical = 14.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "Classificação final",
                                color = Ink,
                                fontSize = 17.sp,
                                fontWeight = FontWeight.ExtraBold,
                                modifier = Modifier.weight(1f)
                            )
                            Pill(
                                text = if (state.roundNumber == 1) "1 RODADA" else "${state.roundNumber} RODADAS",
                                background = YellowSoft,
                                contentColor = Ink,
                                fontSize = 10.sp
                            )
                        }
                        Spacer(Modifier.height(7.dp))

                        ranked.forEachIndexed { index, (rank, player) ->
                            FinalRankRow(
                                rank = rank,
                                player = player,
                                isMe = player.id == state.myId,
                                isLeader = player.score == topScore && topScore > 0,
                                tied = ranking.count { it.score == player.score } > 1
                            )
                            if (index != ranked.lastIndex) {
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

                    Spacer(Modifier.height(16.dp))

                    Text(
                        text = "A sala continua aberta. Se o anfitrião tocar em Jogar novamente, os pontos voltam a zero e todos seguem juntos. Ao fechar a sala, a conexão de todos é encerrada.",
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
                if (isHost) {
                    Text(
                        text = "Jogar novamente zera os pontos e mantém todos na mesma sala.",
                        color = InkSoft,
                        fontSize = 11.5.sp,
                        lineHeight = 16.sp,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.fillMaxWidth()
                    )
                    Spacer(Modifier.height(8.dp))
                    BigButton(
                        text = "Jogar novamente",
                        onClick = onPlayAgain,
                        modifier = Modifier.fillMaxWidth(),
                        icon = Icons.Rounded.Replay
                    )
                    TextButton(
                        onClick = onRequestLeave,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = "Fechar sala e sair",
                            color = CoralDark,
                            fontSize = 13.5.sp,
                            fontWeight = FontWeight.Bold
                        )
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
                                    text = "Ele pode iniciar outra partida ou fechar a sala.",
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
private fun FinalRankRow(
    rank: Int,
    player: Player,
    isMe: Boolean,
    isLeader: Boolean,
    tied: Boolean
) {
    val rankLabel = when {
        rank == 1 -> "🥇"
        rank == 2 -> "🥈"
        rank == 3 -> "🥉"
        else -> "${rank}º"
    }
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .background(
                when {
                    isMe && isLeader -> Yellow.copy(alpha = 0.45f)
                    isMe -> YellowSoft.copy(alpha = 0.7f)
                    isLeader -> YellowSoft.copy(alpha = 0.45f)
                    else -> Color.Transparent
                }
            )
            .padding(horizontal = 6.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = rankLabel,
            color = InkSoft,
            fontSize = if (rank <= 3) 17.sp else 12.5.sp,
            fontWeight = FontWeight.Bold,
            textAlign = TextAlign.Center,
            modifier = Modifier.width(30.dp)
        )
        InitialsAvatar(name = player.name, colorIndex = player.colorIndex, size = 38.dp)
        Spacer(Modifier.width(10.dp))
        Column(modifier = Modifier.weight(1f)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    text = player.name,
                    color = Ink,
                    fontSize = 15.sp,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f, fill = false)
                )
                if (player.isHost) {
                    Spacer(Modifier.width(6.dp))
                    Pill(text = "ANFITRIÃO", background = Ink.copy(alpha = 0.07f), contentColor = InkSoft, fontSize = 8.5.sp)
                }
            }
            if (isMe || (tied && rank == 1)) {
                Text(
                    text = listOfNotNull(
                        "você".takeIf { isMe },
                        "empate".takeIf { tied && rank == 1 }
                    ).joinToString(" • "),
                    color = InkSoft,
                    fontSize = 10.5.sp,
                    fontWeight = FontWeight.SemiBold
                )
            }
        }
        Spacer(Modifier.width(8.dp))
        Text(
            text = if (player.score == 1) "1 pt" else "${player.score} pts",
            color = Ink,
            fontSize = 16.sp,
            fontWeight = FontWeight.Black
        )
    }
}
