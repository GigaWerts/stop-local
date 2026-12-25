package com.gigawerts.stoplocal.ui.screens

import android.os.SystemClock
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.ime
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.systemBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Send
import androidx.compose.material.icons.rounded.SkipNext
import androidx.compose.material.icons.rounded.Timer
import androidx.compose.material.icons.rounded.Undo
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.gigawerts.stoplocal.game.AppUiState
import com.gigawerts.stoplocal.game.Scoring
import com.gigawerts.stoplocal.game.Theme
import com.gigawerts.stoplocal.ui.components.BigButton
import com.gigawerts.stoplocal.ui.components.BottomActionBar
import com.gigawerts.stoplocal.ui.components.Pill
import com.gigawerts.stoplocal.ui.components.ScreenBackground
import com.gigawerts.stoplocal.ui.components.SoftIconButton
import com.gigawerts.stoplocal.ui.theme.CardBorder
import com.gigawerts.stoplocal.ui.theme.Coral
import com.gigawerts.stoplocal.ui.theme.CoralDark
import com.gigawerts.stoplocal.ui.theme.CoralSoft
import com.gigawerts.stoplocal.ui.theme.CreamDeep
import com.gigawerts.stoplocal.ui.theme.Ink
import com.gigawerts.stoplocal.ui.theme.InkSoft
import com.gigawerts.stoplocal.ui.theme.SurfaceWhite
import com.gigawerts.stoplocal.ui.theme.Teal
import com.gigawerts.stoplocal.ui.theme.TealDark
import com.gigawerts.stoplocal.ui.theme.TealSoft
import com.gigawerts.stoplocal.ui.theme.Yellow
import com.gigawerts.stoplocal.ui.theme.YellowSoft
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import java.util.Locale
import kotlin.math.ceil

@Composable
fun GameScreen(
    state: AppUiState,
    onAnswerChange: (Int, String) -> Unit,
    onToggleSkip: (Int) -> Unit,
    onSubmit: () -> Unit,
    onRequestLeave: () -> Unit
) {
    val focusManager = LocalFocusManager.current
    val keyboard = LocalSoftwareKeyboardController.current
    val listState = rememberLazyListState()
    val scope = rememberCoroutineScope()
    val focusRequesters = remember(state.themeCount) { List(state.themeCount) { FocusRequester() } }
    var focusedIndex by remember { mutableIntStateOf(-1) }

    fun focusTheme(target: Int) {
        if (target !in state.themes.indices) return
        scope.launch {
            val visible = listState.layoutInfo.visibleItemsInfo.any { it.index == target }
            if (!visible) {
                listState.scrollToItem(target)
                delay(90)
            } else {
                delay(70)
            }
            runCatching { focusRequesters.getOrNull(target)?.requestFocus() }
        }
    }

    fun nextEditableAfter(index: Int): Int? =
        (index + 1 until state.themeCount).firstOrNull { !state.skipped.getOrElse(it) { false } }

    fun handleToggleSkip(index: Int) {
        val wasSkipped = state.skipped.getOrElse(index) { false }
        val wasFocused = focusedIndex == index
        onToggleSkip(index)
        if (wasSkipped) {
            focusedIndex = index
            focusTheme(index)
        } else if (wasFocused) {
            focusedIndex = -1
            val next = nextEditableAfter(index)
            if (next != null) focusTheme(next) else {
                focusManager.clearFocus()
                keyboard?.hide()
            }
        }
    }

    // Tick the countdown from the same monotonic clock used when the round started.
    var now by remember { mutableLongStateOf(SystemClock.elapsedRealtime()) }
    LaunchedEffect(state.roundNumber, state.roundStartedAtElapsed, state.durationMs) {
        while (true) {
            now = SystemClock.elapsedRealtime()
            delay(100)
        }
    }
    val remainingMs = (state.durationMs - (now - state.roundStartedAtElapsed)).coerceIn(0L, state.durationMs)
    val totalSeconds = ceil(remainingMs / 1000.0).toInt()
    val timeText = String.format(Locale.ROOT, "%02d:%02d", totalSeconds / 60, totalSeconds % 60)
    val timeFraction = if (state.durationMs > 0) (remainingMs.toFloat() / state.durationMs.toFloat()).coerceIn(0f, 1f) else 0f
    val urgentThreshold = (state.durationMs / 5).coerceIn(5_000L, 15_000L)
    val urgent = remainingMs <= urgentThreshold
    val imeVisible = WindowInsets.ime.getBottom(LocalDensity.current) > 0

    DisposableEffect(Unit) {
        onDispose { keyboard?.hide() }
    }

    ScreenBackground {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .systemBarsPadding()
                .imePadding()
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 18.dp)
            ) {
                Spacer(Modifier.height(6.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    SoftIconButton(
                        icon = Icons.Rounded.Close,
                        contentDescription = "Sair da partida",
                        onClick = onRequestLeave
                    )
                    Spacer(Modifier.width(10.dp))
                    Pill(
                        text = if (state.totalRounds > 0) {
                            "RODADA ${state.roundNumber} DE ${state.totalRounds}"
                        } else {
                            "RODADA ${state.roundNumber}"
                        },
                        background = Ink,
                        contentColor = Color.White,
                        fontSize = 11.sp
                    )
                    Spacer(Modifier.weight(1f))
                    Surface(
                        shape = CircleShape,
                        color = if (urgent) CoralSoft else SurfaceWhite,
                        border = BorderStroke(1.dp, if (urgent) Coral.copy(alpha = 0.45f) else CardBorder),
                        shadowElevation = 1.dp
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Timer,
                                contentDescription = null,
                                tint = if (urgent) CoralDark else Ink,
                                modifier = Modifier.size(17.dp)
                            )
                            Spacer(Modifier.width(5.dp))
                            Text(
                                text = timeText,
                                color = if (urgent) CoralDark else Ink,
                                fontFamily = FontFamily.Monospace,
                                fontSize = 15.sp,
                                fontWeight = FontWeight.Black
                            )
                        }
                    }
                }

                Spacer(Modifier.height(10.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Surface(
                        shape = RoundedCornerShape(20.dp),
                        color = Yellow,
                        shadowElevation = 2.dp
                    ) {
                        Box(modifier = Modifier.size(66.dp), contentAlignment = Alignment.Center) {
                            Text(
                                text = state.letter.ifBlank { "?" },
                                color = Ink,
                                fontFamily = FontFamily.SansSerif,
                                fontWeight = FontWeight.Black,
                                fontSize = 40.sp,
                                lineHeight = 42.sp
                            )
                        }
                    }
                    Spacer(Modifier.width(12.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Letra ${state.letter}",
                            color = Ink,
                            fontSize = 21.sp,
                            fontWeight = FontWeight.ExtraBold,
                            lineHeight = 25.sp
                        )
                        Spacer(Modifier.height(2.dp))
                        Text(
                            text = if (state.themeCount == 1) {
                                "Preencha o tema ou pule. O primeiro a enviar para a rodada!"
                            } else {
                                "Preencha os ${state.themeCount} temas ou pule. O primeiro a enviar para a rodada!"
                            },
                            color = InkSoft,
                            fontSize = 12.5.sp,
                            lineHeight = 17.sp
                        )
                    }
                }
                Spacer(Modifier.height(11.dp))
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(7.dp)
                        .clip(CircleShape)
                        .background(Ink.copy(alpha = 0.08f))
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth(timeFraction)
                            .fillMaxHeight()
                            .clip(CircleShape)
                            .background(if (urgent) Coral else Teal)
                    )
                }
            }

            LazyColumn(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth(),
                state = listState,
                contentPadding = PaddingValues(start = 18.dp, end = 18.dp, top = 12.dp, bottom = 14.dp),
                verticalArrangement = Arrangement.spacedBy(9.dp)
            ) {
                itemsIndexed(state.themes, key = { _, theme -> theme.id }) { index, theme ->
                    ThemeInputCard(
                        index = index,
                        theme = theme,
                        letter = state.letter,
                        value = state.answers.getOrElse(index) { "" },
                        skipped = state.skipped.getOrElse(index) { false },
                        isRepeated = state.selfDuplicateIndices.contains(index),
                        enabled = !state.submitted,
                        isLast = (index + 1 until state.themeCount).none { later ->
                            !state.skipped.getOrElse(later) { false }
                        },
                        focusRequester = focusRequesters.getOrElse(index) { FocusRequester() },
                        onValueChange = { onAnswerChange(index, it) },
                        onToggleSkip = { handleToggleSkip(index) },
                        onFocused = {
                            focusedIndex = index
                            scope.launch {
                                delay(240)
                                if (focusedIndex == index) {
                                    runCatching { listState.animateScrollToItem(index) }
                                }
                            }
                        },
                        onBlurred = {
                            if (focusedIndex == index) focusedIndex = -1
                        },
                        onNext = {
                            val next = nextEditableAfter(index)
                            if (next != null) {
                                focusTheme(next)
                            } else {
                                focusManager.clearFocus()
                                keyboard?.hide()
                            }
                        },
                        onDone = {
                            focusManager.clearFocus()
                            keyboard?.hide()
                        }
                    )
                }
            }

            BottomActionBar {
                if (!imeVisible) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        LegendDot(color = Teal, text = "Preenchidos ${state.filledCount}")
                        Spacer(Modifier.width(12.dp))
                        LegendDot(color = Yellow, text = "Pulados ${state.skippedCount}")
                        Spacer(Modifier.weight(1f))
                        Text(
                            text = "${state.handledCount}/${state.themeCount}",
                            color = Ink,
                            fontSize = 12.5.sp,
                            fontWeight = FontWeight.Black
                        )
                    }
                    Spacer(Modifier.height(8.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        repeat(state.themeCount) { index ->
                            val color = when {
                                state.skipped.getOrElse(index) { false } -> Yellow
                                state.answers.getOrElse(index) { "" }.isNotBlank() -> Teal
                                else -> Color(0xFFE7DBC9)
                            }
                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .height(6.dp)
                                    .clip(CircleShape)
                                    .background(color)
                            )
                        }
                    }
                    Spacer(Modifier.height(10.dp))
                } else {
                    Spacer(Modifier.height(2.dp))
                }

                if (state.submitted) {
                    Surface(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(16.dp),
                        color = TealSoft
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 11.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(20.dp),
                                color = TealDark,
                                strokeWidth = 2.4.dp
                            )
                            Spacer(Modifier.width(10.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "Respostas enviadas!",
                                    color = Ink,
                                    fontSize = 14.sp,
                                    fontWeight = FontWeight.Bold
                                )
                                Text(
                                    text = "Aguardando o STOP de alguém ou o fim do tempo…",
                                    color = InkSoft,
                                    fontSize = 11.5.sp,
                                    lineHeight = 16.sp
                                )
                            }
                        }
                    }
                } else {
                    BigButton(
                        text = when {
                            state.canSubmit -> "Enviar respostas e parar!"
                            state.pendingCount == 0 && state.hasSelfDuplicates -> "Corrija as palavras repetidas"
                            state.pendingCount == 1 -> "Falta 1 tema para enviar"
                            else -> "Faltam ${state.pendingCount} temas para enviar"
                        },
                        onClick = {
                            focusManager.clearFocus()
                            keyboard?.hide()
                            onSubmit()
                        },
                        modifier = Modifier.fillMaxWidth(),
                        enabled = state.canSubmit,
                        icon = if (state.canSubmit) Icons.Rounded.Send else null
                    )
                }
            }
        }
    }
}

@Composable
private fun LegendDot(color: Color, text: String) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Box(
            modifier = Modifier
                .size(8.dp)
                .clip(CircleShape)
                .background(color)
        )
        Spacer(Modifier.width(5.dp))
        Text(
            text = text,
            color = InkSoft,
            fontSize = 11.5.sp,
            fontWeight = FontWeight.SemiBold
        )
    }
}

@Composable
private fun ThemeInputCard(
    index: Int,
    theme: Theme,
    letter: String,
    value: String,
    skipped: Boolean,
    isRepeated: Boolean,
    enabled: Boolean,
    isLast: Boolean,
    focusRequester: FocusRequester,
    onValueChange: (String) -> Unit,
    onToggleSkip: () -> Unit,
    onFocused: () -> Unit,
    onBlurred: () -> Unit,
    onNext: () -> Unit,
    onDone: () -> Unit
) {
    val showLetterWarning = !skipped && value.isNotBlank() && !Scoring.matchesLetter(value, letter)
    val actionColor = if (enabled) CoralDark else InkSoft.copy(alpha = 0.4f)

    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(20.dp),
        color = if (skipped) Color(0xFFF0E8DB) else SurfaceWhite,
        border = BorderStroke(1.dp, if (skipped) Color.Transparent else CardBorder),
        shadowElevation = if (skipped) 0.dp else 1.dp
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 12.dp, end = 6.dp, top = 10.dp, bottom = 10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(36.dp)
                    .clip(CircleShape)
                    .background(if (skipped) Color(0xFFE5D9C7) else YellowSoft),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = theme.emoji,
                    fontSize = 17.sp,
                    modifier = Modifier.graphicsLayer { alpha = if (skipped) 0.6f else 1f }
                )
            }
            Spacer(Modifier.width(10.dp))
            Column(modifier = Modifier.weight(1f)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        text = "${index + 1}. ${theme.title}",
                        color = if (skipped) InkSoft else Ink,
                        fontSize = 13.5.sp,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f, fill = false)
                    )
                    if (skipped) {
                        Spacer(Modifier.width(6.dp))
                        Text(
                            text = "pulado",
                            color = InkSoft,
                            fontSize = 10.sp,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier
                                .clip(RoundedCornerShape(6.dp))
                                .background(Color(0xFFE3D6C3))
                                .padding(horizontal = 5.dp, vertical = 1.dp)
                        )
                    }
                }
                Spacer(Modifier.height(4.dp))
                if (skipped) {
                    Text(
                        text = "Sem resposta • 0 pontos",
                        color = InkSoft,
                        fontSize = 13.sp,
                        modifier = Modifier.padding(vertical = 8.dp)
                    )
                } else {
                    BasicTextField(
                        value = value,
                        onValueChange = onValueChange,
                        enabled = enabled,
                        singleLine = true,
                        textStyle = TextStyle(
                            fontFamily = FontFamily.SansSerif,
                            fontWeight = FontWeight.Bold,
                            fontSize = 17.sp,
                            color = if (enabled) Ink else InkSoft
                        ),
                        cursorBrush = SolidColor(Coral),
                        keyboardOptions = KeyboardOptions(
                            capitalization = KeyboardCapitalization.Words,
                            keyboardType = KeyboardType.Text,
                            imeAction = if (isLast) ImeAction.Done else ImeAction.Next
                        ),
                        keyboardActions = KeyboardActions(
                            onNext = { onNext() },
                            onDone = { onDone() }
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .focusRequester(focusRequester)
                            .onFocusChanged { focusState ->
                                if (focusState.isFocused) onFocused() else onBlurred()
                            },
                        decorationBox = { innerTextField ->
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(12.dp))
                                    .background(if (enabled) Color(0xFFFAF5ED) else Color(0xFFF1ECE4))
                                    .padding(horizontal = 11.dp, vertical = 9.dp)
                            ) {
                                if (value.isEmpty()) {
                                    Text(
                                        text = "Começa com $letter…",
                                        color = InkSoft.copy(alpha = 0.55f),
                                        fontSize = 14.5.sp,
                                        fontWeight = FontWeight.Normal,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                                innerTextField()
                            }
                        }
                    )
                    if (!skipped && isRepeated) {
                        Text(
                            text = "Você já usou esta palavra em outro tema",
                            color = CoralDark,
                            fontSize = 10.5.sp,
                            fontWeight = FontWeight.SemiBold,
                            modifier = Modifier.padding(start = 4.dp, top = 3.dp)
                        )
                    } else if (showLetterWarning) {
                        Text(
                            text = "A palavra precisa começar com $letter",
                            color = CoralDark,
                            fontSize = 10.5.sp,
                            fontWeight = FontWeight.SemiBold,
                            modifier = Modifier.padding(start = 4.dp, top = 3.dp)
                        )
                    }
                }
            }
            Spacer(Modifier.width(2.dp))
            if (!skipped) {
                TextButton(
                    onClick = onToggleSkip,
                    enabled = enabled,
                    contentPadding = PaddingValues(horizontal = 7.dp, vertical = 4.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.SkipNext,
                        contentDescription = null,
                        tint = actionColor,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(Modifier.width(1.dp))
                    Text(
                        text = "Pular",
                        color = actionColor,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold
                    )
                }
            } else {
                TextButton(
                    onClick = onToggleSkip,
                    enabled = enabled,
                    contentPadding = PaddingValues(horizontal = 7.dp, vertical = 4.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Undo,
                        contentDescription = null,
                        tint = if (enabled) TealDark else InkSoft.copy(alpha = 0.4f),
                        modifier = Modifier.size(17.dp)
                    )
                    Spacer(Modifier.width(1.dp))
                    Text(
                        text = "Desfazer",
                        color = if (enabled) TealDark else InkSoft.copy(alpha = 0.4f),
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold
                    )
                }
            }
        }
    }
}
