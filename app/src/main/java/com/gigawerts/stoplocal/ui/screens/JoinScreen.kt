package com.gigawerts.stoplocal.ui.screens

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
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
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.systemBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Login
import androidx.compose.material.icons.rounded.Radar
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.gigawerts.stoplocal.game.AppUiState
import com.gigawerts.stoplocal.game.DiscoveredRoom
import com.gigawerts.stoplocal.ui.components.BigButton
import com.gigawerts.stoplocal.ui.components.ErrorBanner
import com.gigawerts.stoplocal.ui.components.InitialsAvatar
import com.gigawerts.stoplocal.ui.components.Pill
import com.gigawerts.stoplocal.ui.components.ScreenBackground
import com.gigawerts.stoplocal.ui.components.SectionCard
import com.gigawerts.stoplocal.ui.components.SoftIconButton
import com.gigawerts.stoplocal.ui.components.StopTextField
import com.gigawerts.stoplocal.ui.theme.CardBorder
import com.gigawerts.stoplocal.ui.theme.Coral
import com.gigawerts.stoplocal.ui.theme.Ink
import com.gigawerts.stoplocal.ui.theme.InkSoft
import com.gigawerts.stoplocal.ui.theme.SurfaceWhite
import com.gigawerts.stoplocal.ui.theme.Teal
import com.gigawerts.stoplocal.ui.theme.TealDark
import com.gigawerts.stoplocal.ui.theme.TealSoft
import com.gigawerts.stoplocal.ui.theme.Yellow
import com.gigawerts.stoplocal.ui.theme.YellowSoft

@Composable
fun JoinScreen(
    state: AppUiState,
    onBack: () -> Unit,
    onRefresh: () -> Unit,
    onJoinRoom: (DiscoveredRoom) -> Unit,
    onAddressChange: (String) -> Unit,
    onCodeChange: (String) -> Unit,
    onManualJoin: () -> Unit
) {
    val focusManager = LocalFocusManager.current

    ScreenBackground {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .systemBarsPadding()
                .imePadding()
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(start = 16.dp, end = 20.dp, top = 10.dp, bottom = 6.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                SoftIconButton(
                    icon = Icons.Rounded.ArrowBack,
                    contentDescription = "Voltar",
                    onClick = onBack
                )
                Spacer(Modifier.width(12.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Entrar em uma sala",
                        color = Ink,
                        fontSize = 22.sp,
                        fontWeight = FontWeight.ExtraBold,
                        maxLines = 1
                    )
                    Text(
                        text = "Você é ${state.playerName.ifBlank { "convidado" }} • mesma rede do anfitrião",
                        color = InkSoft,
                        fontSize = 12.sp,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }

            Column(
                modifier = Modifier
                    .weight(1f)
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 20.dp)
            ) {
                Spacer(Modifier.height(10.dp))

                if (state.connecting) {
                    SectionCard(
                        modifier = Modifier.fillMaxWidth(),
                        color = YellowSoft,
                        border = BorderStroke(1.dp, Yellow.copy(alpha = 0.55f)),
                        elevation = 0.dp,
                        contentPadding = PaddingValues(14.dp)
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(24.dp),
                                color = TealDark,
                                strokeWidth = 2.6.dp
                            )
                            Spacer(Modifier.width(12.dp))
                            Column {
                                Text(
                                    text = "Conectando ao anfitrião…",
                                    color = Ink,
                                    fontSize = 15.sp,
                                    fontWeight = FontWeight.Bold
                                )
                                Text(
                                    text = "Abrindo a sala pela rede local. Isso leva só um instante.",
                                    color = InkSoft,
                                    fontSize = 12.5.sp,
                                    lineHeight = 17.sp
                                )
                            }
                        }
                    }
                    Spacer(Modifier.height(12.dp))
                }

                if (state.joinError != null) {
                    ErrorBanner(state.joinError)
                    Spacer(Modifier.height(12.dp))
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Salas por perto",
                            color = Ink,
                            fontSize = 17.sp,
                            fontWeight = FontWeight.ExtraBold
                        )
                        Text(
                            text = when {
                                state.connecting -> "Conexão em andamento…"
                                state.joinRooms.isEmpty() -> "Buscando na sua rede local…"
                                state.joinRooms.size == 1 -> "1 sala encontrada agora"
                                else -> "${state.joinRooms.size} salas encontradas agora"
                            },
                            color = InkSoft,
                            fontSize = 12.sp
                        )
                    }
                    RadarIndicator(active = !state.connecting)
                    Spacer(Modifier.width(6.dp))
                    SoftIconButton(
                        icon = Icons.Rounded.Refresh,
                        contentDescription = "Buscar salas novamente",
                        onClick = onRefresh,
                        enabled = !state.connecting
                    )
                }

                Spacer(Modifier.height(10.dp))

                if (state.joinRooms.isEmpty()) {
                    Surface(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(22.dp),
                        color = SurfaceWhite.copy(alpha = 0.78f),
                        border = BorderStroke(1.dp, CardBorder)
                    ) {
                        Column(
                            modifier = Modifier.padding(horizontal = 18.dp, vertical = 20.dp),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Text(text = "📡", fontSize = 30.sp)
                            Spacer(Modifier.height(6.dp))
                            Text(
                                text = "Nenhuma sala por perto ainda",
                                color = Ink,
                                fontSize = 15.sp,
                                fontWeight = FontWeight.Bold
                            )
                            Spacer(Modifier.height(4.dp))
                            Text(
                                text = "Peça ao anfitrião para criar a sala e aguarde alguns segundos. Os dois celulares precisam estar no mesmo Wi-Fi ou hotspot. Se não aparecer, use o IP abaixo.",
                                color = InkSoft,
                                fontSize = 12.5.sp,
                                lineHeight = 18.sp,
                                textAlign = TextAlign.Center
                            )
                        }
                    }
                } else {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        state.joinRooms.forEach { room ->
                            DiscoveredRoomCard(
                                room = room,
                                enabled = !state.connecting,
                                onJoin = { onJoinRoom(room) }
                            )
                        }
                    }
                }

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 18.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .height(1.dp)
                            .background(CardBorder)
                    )
                    Text(
                        text = "ou entre com o endereço",
                        color = InkSoft,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.SemiBold,
                        modifier = Modifier.padding(horizontal = 10.dp)
                    )
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .height(1.dp)
                            .background(CardBorder)
                    )
                }

                SectionCard(modifier = Modifier.fillMaxWidth()) {
                    Text(
                        text = "Entrar pelo IP",
                        color = Ink,
                        fontSize = 16.sp,
                        fontWeight = FontWeight.ExtraBold
                    )
                    Spacer(Modifier.height(3.dp))
                    Text(
                        text = "O IP e o código de 4 números aparecem na tela do anfitrião.",
                        color = InkSoft,
                        fontSize = 12.5.sp,
                        lineHeight = 17.sp
                    )
                    Spacer(Modifier.height(12.dp))

                    Text(
                        text = "IP do anfitrião",
                        color = Ink,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.padding(start = 4.dp, bottom = 5.dp)
                    )
                    StopTextField(
                        value = state.manualAddress,
                        onValueChange = onAddressChange,
                        placeholder = "Ex.: 192.168.0.10",
                        modifier = Modifier.fillMaxWidth(),
                        leadingEmoji = "🌐",
                        enabled = !state.connecting,
                        keyboardOptions = KeyboardOptions(
                            keyboardType = KeyboardType.Uri,
                            imeAction = ImeAction.Next
                        ),
                        keyboardActions = KeyboardActions(
                            onNext = { focusManager.moveFocus(androidx.compose.ui.focus.FocusDirection.Down) }
                        )
                    )

                    Spacer(Modifier.height(11.dp))

                    Text(
                        text = "Código da sala",
                        color = Ink,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.padding(start = 4.dp, bottom = 5.dp)
                    )
                    StopTextField(
                        value = state.manualCode,
                        onValueChange = onCodeChange,
                        placeholder = "4 números",
                        modifier = Modifier.fillMaxWidth(),
                        leadingEmoji = "🔑",
                        enabled = !state.connecting,
                        keyboardOptions = KeyboardOptions(
                            keyboardType = KeyboardType.Number,
                            imeAction = ImeAction.Done
                        ),
                        keyboardActions = KeyboardActions(
                            onDone = {
                                focusManager.clearFocus()
                                onManualJoin()
                            }
                        )
                    )

                    Spacer(Modifier.height(14.dp))
                    BigButton(
                        text = "Entrar com endereço",
                        onClick = {
                            focusManager.clearFocus()
                            onManualJoin()
                        },
                        modifier = Modifier.fillMaxWidth(),
                        enabled = !state.connecting && state.manualAddress.isNotBlank() && state.manualCode.length == 4,
                        loading = state.connecting,
                        icon = Icons.Rounded.Login
                    )
                }

                Spacer(Modifier.height(14.dp))
                Text(
                    text = "Dica: o anfitrião pode ativar o roteador de celular (hotspot). Assim os convidados entram sem depender do Wi-Fi de casa.",
                    color = InkSoft,
                    fontSize = 12.sp,
                    lineHeight = 17.sp,
                    textAlign = TextAlign.Center,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 6.dp)
                )
                Spacer(Modifier.height(24.dp))
            }
        }
    }
}

@Composable
private fun RadarIndicator(active: Boolean) {
    val transition = rememberInfiniteTransition(label = "radar")
    val rotation by transition.animateFloat(
        initialValue = 0f,
        targetValue = 360f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 2200, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "radarRotation"
    )
    val angle = if (active) rotation else 0f
    Box(
        modifier = Modifier
            .size(36.dp)
            .clip(CircleShape)
            .background(TealSoft),
        contentAlignment = Alignment.Center
    ) {
        Icon(
            imageVector = Icons.Rounded.Radar,
            contentDescription = null,
            tint = TealDark,
            modifier = Modifier
                .size(21.dp)
                .graphicsLayer { rotationZ = angle }
        )
    }
}

@Composable
private fun DiscoveredRoomCard(
    room: DiscoveredRoom,
    enabled: Boolean,
    onJoin: () -> Unit
) {
    val avatarColor = ((room.code.toIntOrNull() ?: 7) % 7) + 1
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(20.dp),
        color = SurfaceWhite,
        border = BorderStroke(1.dp, CardBorder),
        shadowElevation = 2.dp
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            InitialsAvatar(name = room.hostName, colorIndex = avatarColor, size = 44.dp)
            Spacer(Modifier.width(11.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = room.hostName,
                    color = Ink,
                    fontSize = 15.sp,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Spacer(Modifier.height(4.dp))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Pill(
                        text = "SALA ${room.code}",
                        background = YellowSoft,
                        contentColor = Ink,
                        fontSize = 10.sp
                    )
                    Spacer(Modifier.width(6.dp))
                    Text(
                        text = "${room.playerCount}/${room.maxPlayers} jogadores",
                        color = InkSoft,
                        fontSize = 11.5.sp,
                        fontWeight = FontWeight.SemiBold,
                        maxLines = 1
                    )
                }
            }
            Spacer(Modifier.width(8.dp))
            Button(
                onClick = onJoin,
                enabled = enabled,
                shape = RoundedCornerShape(14.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = Coral,
                    contentColor = SurfaceWhite,
                    disabledContainerColor = Color(0xFFE7DBC9),
                    disabledContentColor = InkSoft
                ),
                contentPadding = PaddingValues(horizontal = 16.dp),
                elevation = ButtonDefaults.buttonElevation(defaultElevation = 0.dp)
            ) {
                Text(text = "Entrar", fontSize = 13.sp, fontWeight = FontWeight.Bold)
            }
        }
    }
}
