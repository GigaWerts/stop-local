package com.gigawerts.stoplocal.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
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
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.ArrowForward
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.Login
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material3.Icon
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.gigawerts.stoplocal.game.AppUiState
import com.gigawerts.stoplocal.ui.components.BigButton
import com.gigawerts.stoplocal.ui.components.ErrorBanner
import com.gigawerts.stoplocal.ui.components.ScreenBackground
import com.gigawerts.stoplocal.ui.components.SectionCard
import com.gigawerts.stoplocal.ui.components.StopSign
import com.gigawerts.stoplocal.ui.components.StopTextField
import com.gigawerts.stoplocal.ui.theme.Coral
import com.gigawerts.stoplocal.ui.theme.Ink
import com.gigawerts.stoplocal.ui.theme.InkSoft
import com.gigawerts.stoplocal.ui.theme.Purple
import com.gigawerts.stoplocal.ui.theme.Teal
import com.gigawerts.stoplocal.ui.theme.Yellow
import com.gigawerts.stoplocal.ui.theme.YellowSoft

@Composable
fun HomeScreen(
    state: AppUiState,
    onNameChange: (String) -> Unit,
    onCreateRoom: () -> Unit,
    onOpenJoin: () -> Unit
) {
    val focusManager = LocalFocusManager.current
    val nameReady = state.playerName.isNotBlank()

    ScreenBackground {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .systemBarsPadding()
                .imePadding()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 24.dp)
        ) {
            Spacer(Modifier.height(18.dp))

            Column(
                modifier = Modifier.fillMaxWidth(),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                StopSign(modifier = Modifier.size(98.dp))
                Spacer(Modifier.height(10.dp))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        text = "STOP!",
                        color = Ink,
                        fontFamily = FontFamily.SansSerif,
                        fontWeight = FontWeight.Black,
                        fontSize = 44.sp,
                        lineHeight = 46.sp,
                        letterSpacing = (-1.6).sp
                    )
                    Spacer(Modifier.width(8.dp))
                    Surface(shape = CircleShape, color = Yellow, contentColor = Ink) {
                        Text(
                            text = "LOCAL",
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Black,
                            letterSpacing = 1.2.sp
                        )
                    }
                }
                Spacer(Modifier.height(6.dp))
                Text(
                    text = "10 temas. Uma letra. Quem completa primeiro grita STOP!",
                    color = InkSoft,
                    fontSize = 14.sp,
                    lineHeight = 20.sp,
                    fontWeight = FontWeight.Medium,
                    textAlign = TextAlign.Center
                )
            }

            Spacer(Modifier.height(18.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                MetaChip("📝", "10 temas", Modifier.weight(1f))
                MetaChip("👥", "até 8 amigos", Modifier.weight(1f))
                MetaChip("📶", "100% local", Modifier.weight(1f))
            }

            Spacer(Modifier.height(20.dp))

            Text(
                text = "Seu nome",
                color = Ink,
                fontSize = 13.sp,
                fontWeight = FontWeight.Bold,
                modifier = Modifier.padding(start = 4.dp, bottom = 6.dp)
            )
            StopTextField(
                value = state.playerName,
                onValueChange = onNameChange,
                placeholder = "Como vamos te chamar?",
                modifier = Modifier.fillMaxWidth(),
                leadingIcon = Icons.Rounded.Person,
                enabled = !state.busy,
                keyboardOptions = KeyboardOptions(
                    capitalization = KeyboardCapitalization.Words,
                    imeAction = ImeAction.Done
                ),
                keyboardActions = KeyboardActions(onDone = { focusManager.clearFocus() })
            )

            if (state.homeError != null) {
                Spacer(Modifier.height(10.dp))
                ErrorBanner(state.homeError)
            }

            Spacer(Modifier.height(14.dp))
            BigButton(
                text = "Criar uma sala",
                onClick = {
                    focusManager.clearFocus()
                    onCreateRoom()
                },
                modifier = Modifier.fillMaxWidth(),
                enabled = nameReady && !state.busy,
                loading = state.busy,
                icon = Icons.Rounded.Add,
                trailingIcon = Icons.Rounded.ArrowForward
            )
            Spacer(Modifier.height(10.dp))
            BigButton(
                text = "Entrar em uma sala",
                onClick = {
                    focusManager.clearFocus()
                    onOpenJoin()
                },
                modifier = Modifier.fillMaxWidth(),
                enabled = nameReady && !state.busy,
                containerColor = Yellow,
                contentColor = Ink,
                icon = Icons.Rounded.Login
            )
            Spacer(Modifier.height(8.dp))
            Text(
                text = if (nameReady) {
                    "Você abre uma sala por vez como anfitrião. Para entrar, use a sala de outra pessoa."
                } else {
                    "Digite seu nome para liberar os botões."
                },
                color = InkSoft,
                fontSize = 12.sp,
                lineHeight = 17.sp,
                textAlign = TextAlign.Center,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 8.dp)
            )

            Spacer(Modifier.height(22.dp))

            SectionCard(modifier = Modifier.fillMaxWidth()) {
                Text(
                    text = "Como funciona",
                    color = Ink,
                    fontSize = 17.sp,
                    fontWeight = FontWeight.ExtraBold
                )
                Spacer(Modifier.height(12.dp))
                StepRow(
                    number = "1",
                    numberColor = Coral,
                    title = "Abra a sala",
                    description = "Escolha tempo, temas e rodadas e mostre o código e o IP para os amigos."
                )
                Spacer(Modifier.height(11.dp))
                StepRow(
                    number = "2",
                    numberColor = Teal,
                    title = "Todos na mesma rede",
                    description = "No mesmo Wi-Fi ou hotspot, cada um toca em Entrar em uma sala. A sala aparece sozinha."
                )
                Spacer(Modifier.height(11.dp))
                StepRow(
                    number = "3",
                    numberColor = Purple,
                    title = "Corrida de temas",
                    description = "Preencha ou pule cada tema com a letra sorteada. O primeiro envio encerra a rodada; depois, cada um pode vetar 1 palavra de um oponente."
                )
            }

            Spacer(Modifier.height(16.dp))
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 8.dp),
                horizontalArrangement = Arrangement.Center,
                verticalAlignment = Alignment.Top
            ) {
                Icon(
                    imageVector = Icons.Rounded.Lock,
                    contentDescription = null,
                    tint = InkSoft.copy(alpha = 0.8f),
                    modifier = Modifier
                        .padding(top = 2.dp)
                        .size(14.dp)
                )
                Spacer(Modifier.width(6.dp))
                Text(
                    text = "Sem internet, sem cadastro e sem servidores. A partida acontece só entre os celulares da rede.",
                    color = InkSoft,
                    fontSize = 12.sp,
                    lineHeight = 17.sp,
                    textAlign = TextAlign.Center
                )
            }
            Spacer(Modifier.height(22.dp))
        }
    }
}

@Composable
private fun MetaChip(emoji: String, label: String, modifier: Modifier = Modifier) {
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(14.dp),
        color = YellowSoft.copy(alpha = 0.82f)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 6.dp, vertical = 8.dp),
            horizontalArrangement = Arrangement.Center,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(text = emoji, fontSize = 13.sp)
            Spacer(Modifier.width(4.dp))
            Text(
                text = label,
                color = Ink,
                fontSize = 11.sp,
                fontWeight = FontWeight.Bold,
                maxLines = 1
            )
        }
    }
}

@Composable
private fun StepRow(
    number: String,
    numberColor: Color,
    title: String,
    description: String
) {
    Row(verticalAlignment = Alignment.Top) {
        Box(
            modifier = Modifier
                .padding(top = 1.dp)
                .size(26.dp)
                .clip(CircleShape)
                .background(numberColor),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = number,
                color = Color.White,
                fontSize = 13.sp,
                fontWeight = FontWeight.Black
            )
        }
        Spacer(Modifier.width(10.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                color = Ink,
                fontSize = 14.sp,
                fontWeight = FontWeight.Bold
            )
            Text(
                text = description,
                color = InkSoft,
                fontSize = 12.5.sp,
                lineHeight = 17.sp
            )
        }
    }
}
