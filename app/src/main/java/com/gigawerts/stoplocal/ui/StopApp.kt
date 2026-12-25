package com.gigawerts.stoplocal.ui

import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import android.view.WindowManager
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Snackbar
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.gigawerts.stoplocal.GameController
import com.gigawerts.stoplocal.game.AppUiState
import com.gigawerts.stoplocal.game.Phase
import com.gigawerts.stoplocal.ui.screens.FinalScreen
import com.gigawerts.stoplocal.ui.screens.GameScreen
import com.gigawerts.stoplocal.ui.screens.HomeScreen
import com.gigawerts.stoplocal.ui.screens.JoinScreen
import com.gigawerts.stoplocal.ui.screens.LobbyScreen
import com.gigawerts.stoplocal.ui.screens.ResultsScreen
import com.gigawerts.stoplocal.ui.screens.VetoScreen
import com.gigawerts.stoplocal.ui.theme.Coral
import com.gigawerts.stoplocal.ui.theme.Ink
import com.gigawerts.stoplocal.ui.theme.InkSoft
import com.gigawerts.stoplocal.ui.theme.SurfaceWhite
import com.gigawerts.stoplocal.ui.theme.Yellow
import kotlinx.coroutines.flow.collectLatest

private data class LeaveDialogCopy(
    val title: String,
    val message: String,
    val confirm: String
)

@Composable
fun StopApp(controller: GameController) {
    val state by controller.state.collectAsState()
    val snackbarHostState = remember { SnackbarHostState() }
    val context = LocalContext.current
    val activity = remember(context) { context.findActivity() }
    val focusManager = LocalFocusManager.current
    val keyboard = LocalSoftwareKeyboardController.current
    var showLeaveDialog by remember { mutableStateOf(false) }

    LaunchedEffect(Unit) {
        controller.messages.collectLatest { message ->
            snackbarHostState.currentSnackbarData?.dismiss()
            snackbarHostState.showSnackbar(
                message = message,
                withDismissAction = true,
                duration = SnackbarDuration.Short
            )
        }
    }

    // Keep the screen awake while inside a room so the host's Wi-Fi and server do not sleep.
    val keepScreenOn = state.phase == Phase.LOBBY || state.phase == Phase.PLAYING ||
        state.phase == Phase.VETO || state.phase == Phase.RESULTS || state.phase == Phase.FINAL
    DisposableEffect(keepScreenOn, activity) {
        if (keepScreenOn) {
            activity?.window?.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        }
        onDispose {
            if (keepScreenOn) {
                activity?.window?.clearFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
            }
        }
    }

    LaunchedEffect(state.phase) {
        if (state.phase == Phase.HOME) showLeaveDialog = false
        if (state.phase == Phase.RESULTS || state.phase == Phase.FINAL ||
            state.phase == Phase.LOBBY || state.phase == Phase.VETO
        ) {
            focusManager.clearFocus()
            keyboard?.hide()
        }
        if (state.phase == Phase.HOME) {
            // Do not let Compose restore focus to the name field after a room is closed or lost.
            focusManager.clearFocus(force = true)
        }
    }

    BackHandler(enabled = state.phase != Phase.HOME) {
        when (state.phase) {
            Phase.JOIN -> controller.leaveJoin()
            Phase.LOBBY, Phase.PLAYING, Phase.VETO, Phase.RESULTS, Phase.FINAL -> showLeaveDialog = true
            Phase.HOME -> Unit
        }
    }

    Box(modifier = Modifier.fillMaxSize()) {
        when (state.phase) {
            Phase.HOME -> HomeScreen(
                state = state,
                onNameChange = controller::onNameChanged,
                onCreateRoom = controller::createRoom,
                onOpenJoin = controller::openJoin
            )

            Phase.JOIN -> JoinScreen(
                state = state,
                onBack = controller::leaveJoin,
                onRefresh = controller::refreshJoinScan,
                onJoinRoom = controller::joinDiscoveredRoom,
                onAddressChange = controller::onManualAddressChanged,
                onCodeChange = controller::onManualCodeChanged,
                onManualJoin = controller::joinManual
            )

            Phase.LOBBY -> LobbyScreen(
                state = state,
                onStartRound = controller::startRound,
                onDurationChange = controller::setRoundDuration,
                onToggleTheme = controller::toggleActiveTheme,
                onTotalRoundsChange = controller::setTotalRounds,
                onRequestLeave = { showLeaveDialog = true }
            )

            Phase.PLAYING -> GameScreen(
                state = state,
                onAnswerChange = controller::onAnswerChanged,
                onToggleSkip = controller::toggleSkip,
                onSubmit = controller::submitAnswers,
                onRequestLeave = { showLeaveDialog = true }
            )

            Phase.VETO -> VetoScreen(
                state = state,
                onSelectVeto = controller::selectVeto,
                onClearSelection = controller::clearVetoSelection,
                onConfirmVeto = controller::confirmVeto,
                onFinalizeVetoes = controller::finalizeVetoes,
                onRequestLeave = { showLeaveDialog = true }
            )

            Phase.RESULTS -> ResultsScreen(
                state = state,
                onNextRound = controller::nextRound,
                onEndGame = controller::endGame,
                onRequestLeave = { showLeaveDialog = true }
            )

            Phase.FINAL -> FinalScreen(
                state = state,
                onPlayAgain = controller::playAgain,
                onRequestLeave = { showLeaveDialog = true }
            )
        }

        Box(
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .navigationBarsPadding()
                .padding(start = 12.dp, end = 12.dp, bottom = 96.dp)
        ) {
            SnackbarHost(hostState = snackbarHostState) { data ->
                Snackbar(
                    snackbarData = data,
                    shape = RoundedCornerShape(16.dp),
                    containerColor = Ink,
                    contentColor = Color.White,
                    actionColor = Yellow,
                    dismissActionContentColor = Color.White.copy(alpha = 0.8f)
                )
            }
        }
    }

    if (showLeaveDialog) {
        val copy = leaveDialogCopy(state)
        AlertDialog(
            onDismissRequest = { showLeaveDialog = false },
            containerColor = SurfaceWhite,
            shape = RoundedCornerShape(26.dp),
            title = {
                Text(
                    text = copy.title,
                    color = Ink,
                    fontSize = 20.sp,
                    fontWeight = FontWeight.ExtraBold
                )
            },
            text = {
                Text(
                    text = copy.message,
                    color = InkSoft,
                    fontSize = 14.sp,
                    lineHeight = 20.sp
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        showLeaveDialog = false
                        controller.leaveRoom()
                    },
                    shape = RoundedCornerShape(14.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = Coral, contentColor = Color.White)
                ) {
                    Text(text = copy.confirm, fontSize = 14.sp, fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { showLeaveDialog = false }) {
                    Text(text = "Continuar", color = Ink, fontSize = 14.sp, fontWeight = FontWeight.Bold)
                }
            }
        )
    }
}

private fun leaveDialogCopy(state: AppUiState): LeaveDialogCopy {
    val isHost = state.isHost
    return when (state.phase) {
        Phase.LOBBY -> if (isHost) {
            LeaveDialogCopy(
                title = "Fechar a sala?",
                message = "Os convidados conectados serão desconectados e esta sala deixará de existir.",
                confirm = "Fechar sala"
            )
        } else {
            LeaveDialogCopy(
                title = "Sair da sala?",
                message = "Você volta para o início e ainda pode entrar de novo enquanto a sala estiver na espera.",
                confirm = "Sair da sala"
            )
        }

        Phase.PLAYING -> if (isHost) {
            LeaveDialogCopy(
                title = "Encerrar a partida?",
                message = "Fechar a sala agora encerra a rodada para todos sem mostrar o resultado. Ninguém poderá voltar para esta sala.",
                confirm = "Fechar sala"
            )
        } else {
            LeaveDialogCopy(
                title = "Sair da partida?",
                message = "As respostas que você já escreveu continuam valendo para esta rodada, mas você não verá o resultado. O anfitrião será avisado.",
                confirm = "Sair da partida"
            )
        }

        Phase.VETO -> if (isHost) {
            LeaveDialogCopy(
                title = "Fechar a sala?",
                message = "Os vetos e o placar desta rodada serão perdidos, e os convidados serão desconectados.",
                confirm = "Fechar sala"
            )
        } else {
            LeaveDialogCopy(
                title = "Sair da sala?",
                message = "Seu veto não será enviado e você não verá o resultado desta rodada. O anfitrião será avisado.",
                confirm = "Sair da sala"
            )
        }

        Phase.RESULTS -> if (isHost) {
            LeaveDialogCopy(
                title = "Fechar a sala?",
                message = "O placar desta partida será perdido e os convidados serão desconectados.",
                confirm = "Fechar sala"
            )
        } else {
            LeaveDialogCopy(
                title = "Sair da sala?",
                message = "Você não verá as próximas rodadas nem o ranking final desta partida.",
                confirm = "Sair da sala"
            )
        }

        Phase.FINAL -> if (isHost) {
            LeaveDialogCopy(
                title = "Fechar a sala e sair?",
                message = "O ranking final será perdido e os convidados serão desconectados.",
                confirm = "Fechar sala"
            )
        } else {
            LeaveDialogCopy(
                title = "Sair da sala?",
                message = "Você volta para o início. A sala continua aberta para os outros jogadores.",
                confirm = "Sair da sala"
            )
        }

        else -> LeaveDialogCopy(
            title = "Sair?",
            message = "Você volta para o início.",
            confirm = "Sair"
        )
    }
}

private tailrec fun Context.findActivity(): Activity? = when (this) {
    is Activity -> this
    is ContextWrapper -> baseContext.findActivity()
    else -> null
}
