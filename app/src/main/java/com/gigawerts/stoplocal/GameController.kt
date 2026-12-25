package com.gigawerts.stoplocal

import android.content.Context
import android.os.Handler
import android.os.Looper
import android.os.SystemClock
import android.util.Log
import com.gigawerts.stoplocal.game.AppUiState
import com.gigawerts.stoplocal.game.DEFAULT_PORT
import com.gigawerts.stoplocal.game.DiscoveredRoom
import com.gigawerts.stoplocal.game.MAX_ANSWER_LENGTH
import com.gigawerts.stoplocal.game.MAX_NAME_LENGTH
import com.gigawerts.stoplocal.game.Phase
import com.gigawerts.stoplocal.game.Player
import com.gigawerts.stoplocal.game.ROUND_DURATION_MS
import com.gigawerts.stoplocal.game.Role
import com.gigawerts.stoplocal.game.RoundInfo
import com.gigawerts.stoplocal.game.RoundResult
import com.gigawerts.stoplocal.game.THEMES
import com.gigawerts.stoplocal.game.THEME_COUNT
import com.gigawerts.stoplocal.game.sanitizePlayerName
import com.gigawerts.stoplocal.net.LanUtils
import com.gigawerts.stoplocal.net.Protocol
import com.gigawerts.stoplocal.net.RoomClient
import com.gigawerts.stoplocal.net.RoomDiscovery
import com.gigawerts.stoplocal.net.RoomServer
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import org.json.JSONObject
import java.net.ConnectException
import java.net.SocketTimeoutException
import java.util.UUID

/**
 * Single owner of the app session. Every state mutation is serialized on the main thread, while
 * sockets, discovery and the room engine run on their own background threads and post back here.
 */
class GameController(context: Context) {
    private val appContext = context.applicationContext
    private val prefs = appContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
    private val mainHandler = Handler(Looper.getMainLooper())
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    private val _state = MutableStateFlow(
        AppUiState(
            playerName = prefs.getString(KEY_NAME, "").orEmpty(),
            manualAddress = prefs.getString(KEY_LAST_HOST, "").orEmpty()
        )
    )
    val state: StateFlow<AppUiState> = _state.asStateFlow()

    private val _messages = MutableSharedFlow<String>(extraBufferCapacity = 12)
    val messages: SharedFlow<String> = _messages.asSharedFlow()

    private var server: RoomServer? = null
    private var client: RoomClient? = null
    private var discovery: RoomDiscovery? = null
    private var serverGeneration = 0
    private var clientGeneration = 0
    private var ipRefreshJob: Job? = null

    // ---- Thread helpers ----

    private fun onMain(block: () -> Unit) {
        if (Looper.myLooper() == Looper.getMainLooper()) block() else mainHandler.post(block)
    }

    private fun update(transform: (AppUiState) -> AppUiState) {
        _state.update(transform)
    }

    private fun notify(message: String) {
        _messages.tryEmit(message)
    }

    private fun saveName(name: String) {
        prefs.edit().putString(KEY_NAME, name).apply()
    }

    // ---- Home / name ----

    fun onNameChanged(raw: String) {
        val clean = raw.replace(CONTROL_CHARS, " ").take(MAX_NAME_LENGTH)
        update { it.copy(playerName = clean, homeError = null) }
    }

    // ---- Hosting ----

    fun createRoom() {
        val current = _state.value
        if (current.busy || current.phase != Phase.HOME) return
        val name = sanitizePlayerName(current.playerName)
        if (name.isEmpty()) {
            update { it.copy(homeError = "Digite seu nome para criar a sala.") }
            return
        }
        saveName(name)
        stopDiscovery()
        update { it.copy(busy = true, playerName = name, homeError = null) }
        val code = (1000..9999).random().toString()
        val generation = ++serverGeneration

        val listener = object : RoomServer.Listener {
            override fun onLobby(players: List<Player>, roomCode: String) {
                onMain { if (generation == serverGeneration) handleLobby(players, roomCode) }
            }

            override fun onRoundStarted(info: RoundInfo) {
                onMain { if (generation == serverGeneration) handleRoundStarted(info) }
            }

            override fun onRoundEnded(result: RoundResult) {
                onMain { if (generation == serverGeneration) handleRoundEnded(result) }
            }

            override fun onFinal(ranking: List<Player>) {
                onMain { if (generation == serverGeneration) handleFinal(ranking) }
            }

            override fun onNotice(message: String) {
                onMain { if (generation == serverGeneration) notify(message) }
            }
        }

        scope.launch {
            val newServer = RoomServer(appContext, code, name, listener)
            try {
                newServer.start()
                onMain {
                    if (generation != serverGeneration) {
                        newServer.close("Sala encerrada.")
                        return@onMain
                    }
                    server = newServer
                    val hostPlayer = Player(
                        id = RoomServer.HOST_ID,
                        name = name,
                        colorIndex = 0,
                        isHost = true,
                        connected = true,
                        score = 0
                    )
                    update { s ->
                        s.copy(
                            phase = Phase.LOBBY,
                            role = Role.HOST,
                            busy = false,
                            homeError = null,
                            myId = RoomServer.HOST_ID,
                            roomCode = code,
                            port = DEFAULT_PORT,
                            hostAddresses = LanUtils.localIpv4Addresses(),
                            players = if (s.players.isEmpty()) listOf(hostPlayer) else s.players,
                            roundNumber = 0,
                            letter = "",
                            themes = THEMES,
                            answers = List(THEME_COUNT) { "" },
                            skipped = List(THEME_COUNT) { false },
                            submitted = false,
                            results = null,
                            finalRanking = emptyList()
                        )
                    }
                    startIpRefresh()
                }
            } catch (_: Exception) {
                onMain {
                    if (generation == serverGeneration) {
                        serverGeneration += 1
                        update {
                            it.copy(
                                busy = false,
                                homeError = "Não foi possível abrir a sala. A porta $DEFAULT_PORT já está em uso neste celular? Feche a outra sala e tente de novo."
                            )
                        }
                    }
                }
            }
        }
    }

    private fun handleLobby(players: List<Player>, roomCode: String) {
        update { s ->
            if (s.phase == Phase.PLAYING) return@update s
            s.copy(
                phase = Phase.LOBBY,
                players = players,
                roomCode = roomCode,
                roundNumber = 0,
                letter = "",
                themes = THEMES,
                answers = List(THEME_COUNT) { "" },
                skipped = List(THEME_COUNT) { false },
                submitted = false,
                results = null,
                finalRanking = emptyList()
            )
        }
        if (_state.value.role == Role.HOST) startIpRefresh()
    }

    fun startRound() {
        val s = _state.value
        if (s.role == Role.HOST && s.phase == Phase.LOBBY) server?.nextRound()
    }

    fun nextRound() {
        val s = _state.value
        if (s.role == Role.HOST && s.phase == Phase.RESULTS) server?.nextRound()
    }

    fun endGame() {
        val s = _state.value
        if (s.role == Role.HOST && s.phase == Phase.RESULTS) server?.endGame()
    }

    fun playAgain() {
        val s = _state.value
        if (s.role == Role.HOST && s.phase == Phase.FINAL) server?.playAgain()
    }

    private fun startIpRefresh() {
        ipRefreshJob?.cancel()
        ipRefreshJob = scope.launch {
            while (isActive) {
                val addresses = LanUtils.localIpv4Addresses()
                onMain {
                    val s = _state.value
                    if (s.role == Role.HOST && s.phase == Phase.LOBBY && s.hostAddresses != addresses) {
                        update { it.copy(hostAddresses = addresses) }
                    }
                }
                delay(1_500)
            }
        }
    }

    private fun cancelIpRefresh() {
        ipRefreshJob?.cancel()
        ipRefreshJob = null
    }

    // ---- Joining ----

    fun openJoin() {
        val s = _state.value
        if (s.phase != Phase.HOME || s.busy) return
        if (sanitizePlayerName(s.playerName).isEmpty()) {
            update { it.copy(homeError = "Digite seu nome antes de entrar em uma sala.") }
            return
        }
        update { it.copy(phase = Phase.JOIN, connecting = false, joinError = null, joinRooms = emptyList(), joinScanning = true) }
        startDiscovery()
    }

    fun onManualAddressChanged(raw: String) {
        val clean = raw.replace(CONTROL_CHARS, "").replace(" ", "").take(40)
        update { it.copy(manualAddress = clean, joinError = null) }
    }

    fun onManualCodeChanged(raw: String) {
        val digits = raw.filter { it.isDigit() }.take(4)
        update { it.copy(manualCode = digits, joinError = null) }
    }

    fun refreshJoinScan() {
        val s = _state.value
        if (s.phase != Phase.JOIN || s.connecting) return
        stopDiscovery()
        update { it.copy(joinRooms = emptyList(), joinScanning = true, joinError = null) }
        startDiscovery()
    }

    private fun startDiscovery() {
        stopDiscovery()
        lateinit var created: RoomDiscovery
        created = RoomDiscovery(appContext, object : RoomDiscovery.Listener {
            override fun onRooms(rooms: List<DiscoveredRoom>) {
                onMain {
                    if (discovery === created && _state.value.phase == Phase.JOIN && !_state.value.connecting) {
                        update { it.copy(joinRooms = rooms, joinScanning = true) }
                    }
                }
            }
        })
        discovery = created
        created.start()
    }

    private fun stopDiscovery() {
        discovery?.stop()
        discovery = null
    }

    fun joinDiscoveredRoom(room: DiscoveredRoom) {
        connectToRoom(room.address, room.port, room.code)
    }

    fun joinManual() {
        val s = _state.value
        if (s.phase != Phase.JOIN || s.connecting) return
        if (sanitizePlayerName(s.playerName).isEmpty()) {
            update { it.copy(joinError = "Volte e digite seu nome antes de entrar em uma sala.") }
            return
        }
        val parsed = LanUtils.parseHostPort(s.manualAddress, DEFAULT_PORT)
        if (parsed == null) {
            update { it.copy(joinError = "Digite o IP do anfitrião. Ex.: 192.168.0.10") }
            return
        }
        if (!s.manualCode.matches(Regex("\\d{4}"))) {
            update { it.copy(joinError = "O código da sala tem 4 números.") }
            return
        }
        connectToRoom(parsed.first, parsed.second, s.manualCode)
    }

    private fun connectToRoom(host: String, port: Int, code: String) {
        val s = _state.value
        if (s.phase != Phase.JOIN || s.connecting) return
        val name = sanitizePlayerName(s.playerName)
        if (name.isEmpty()) {
            update { it.copy(joinError = "Volte e digite seu nome antes de entrar em uma sala.") }
            return
        }
        saveName(name)
        stopDiscovery()
        client?.close()
        val generation = ++clientGeneration
        val playerId = prefs.getString(KEY_PLAYER_ID, null)
            ?: UUID.randomUUID().toString().also { prefs.edit().putString(KEY_PLAYER_ID, it).apply() }
        prefs.edit().putString(KEY_LAST_HOST, if (port == DEFAULT_PORT) host else "$host:$port").apply()
        update { it.copy(connecting = true, joinError = null, joinScanning = false, playerName = name) }

        val newClient = RoomClient(
            host = host,
            port = port,
            roomCode = code,
            playerId = playerId,
            name = name,
            listener = object : RoomClient.Listener {
                override fun onMessage(message: JSONObject) {
                    onMain { if (generation == clientGeneration) handleClientMessage(message, host, port) }
                }

                override fun onDisconnected(error: Throwable?) {
                    onMain { if (generation == clientGeneration) handleClientDisconnected(host, port, error) }
                }
            }
        )
        client = newClient
        newClient.connect()
    }

    private fun handleClientMessage(message: JSONObject, host: String, port: Int) {
        when (message.optString("type")) {
            Protocol.TYPE_WELCOME -> {
                val myId = message.optString("playerId")
                val code = message.optString("code")
                if (myId.isBlank()) return
                update {
                    it.copy(
                        phase = Phase.LOBBY,
                        role = Role.GUEST,
                        connecting = false,
                        joinError = null,
                        joinScanning = false,
                        myId = myId,
                        roomCode = code,
                        hostAddresses = listOf(if (port == DEFAULT_PORT) host else "$host:$port"),
                        port = port
                    )
                }
            }

            Protocol.TYPE_ROOM -> {
                val players = Protocol.parsePlayers(message.optJSONArray("players"))
                val phaseName = message.optString("phase")
                val code = message.optString("code")
                update { state ->
                    when (phaseName) {
                        Phase.LOBBY.name -> {
                            if (state.phase == Phase.PLAYING) {
                                state
                            } else {
                                state.copy(
                                    phase = Phase.LOBBY,
                                    players = players,
                                    roomCode = code.ifBlank { state.roomCode },
                                    roundNumber = 0,
                                    letter = "",
                                    themes = THEMES,
                                    answers = List(THEME_COUNT) { "" },
                                    skipped = List(THEME_COUNT) { false },
                                    submitted = false,
                                    results = null,
                                    finalRanking = emptyList()
                                )
                            }
                        }
                        Phase.FINAL.name -> state.copy(players = players)
                        else -> state.copy(players = players)
                    }
                }
            }

            Protocol.TYPE_ROUND_STARTED -> {
                Protocol.parseRoundInfo(message)?.let { handleRoundStarted(it) }
            }

            Protocol.TYPE_ROUND_ENDED -> {
                Protocol.parseRoundResult(message)?.let { handleRoundEnded(it) }
            }

            Protocol.TYPE_FINAL -> {
                val ranking = Protocol.parsePlayers(message.optJSONArray("ranking"))
                if (ranking.isNotEmpty()) handleFinal(ranking)
            }

            Protocol.TYPE_ERROR -> {
                val text = message.optString("message").ifBlank { "Não foi possível entrar na sala." }
                val fatal = message.optBoolean("fatal", true)
                val current = _state.value
                if (current.connecting || current.phase == Phase.JOIN) {
                    finishClient()
                    update { it.copy(connecting = false, joinError = text, joinScanning = false) }
                    startDiscovery()
                } else if (fatal) {
                    finishClient()
                    resetToHome()
                    notify(text)
                } else {
                    notify(text)
                }
            }

            Protocol.TYPE_ROOM_CLOSED -> {
                val reason = message.optString("reason").ifBlank { "O anfitrião encerrou a sala." }
                finishClient()
                resetToHome()
                notify(reason)
            }
        }
    }

    private fun handleClientDisconnected(host: String, port: Int, error: Throwable?) {
        val current = _state.value
        val wasConnecting = current.connecting || current.phase == Phase.JOIN
        val wasPlaying = current.phase == Phase.PLAYING
        Log.w("StopLocal", "guest disconnected: phase=${current.phase} host=$host:$port error=$error")
        finishClient()
        if (wasConnecting) {
            update { it.copy(connecting = false, joinError = connectErrorMessage(host, port, error), joinScanning = false) }
            startDiscovery()
        } else {
            resetToHome()
            notify(
                if (wasPlaying) "Você perdeu a conexão com a sala. As respostas já enviadas podem valer para esta rodada."
                else "A conexão com a sala foi perdida."
            )
        }
    }

    private fun connectErrorMessage(host: String, port: Int, error: Throwable?): String = when (error) {
        is SocketTimeoutException ->
            "Tempo esgotado ao conectar em $host. Confira se o anfitrião está com a sala aberta e no mesmo Wi-Fi ou hotspot."
        is ConnectException ->
            "Não foi possível conectar em $host:$port. Confira o IP, o Wi-Fi e se a sala ainda está aberta."
        else ->
            "Não foi possível conectar em $host:$port. Confira o endereço e tente de novo."
    }

    private fun finishClient() {
        clientGeneration += 1
        client?.close()
        client = null
    }

    // ---- Leaving / closing ----

    fun leaveJoin() {
        if (_state.value.phase != Phase.JOIN) return
        finishClient()
        stopDiscovery()
        update { it.copy(phase = Phase.HOME, connecting = false, joinError = null, joinRooms = emptyList(), joinScanning = false) }
    }

    /** Leaves the current room (guest) or closes it for everyone (host). UI asks for confirmation first. */
    fun leaveRoom() {
        val s = _state.value
        when (s.role) {
            Role.HOST -> {
                serverGeneration += 1
                server?.close("O anfitrião encerrou a sala.")
                server = null
                cancelIpRefresh()
                resetToHome()
                notify("Sala encerrada.")
            }
            Role.GUEST -> {
                val wasPlaying = s.phase == Phase.PLAYING
                clientGeneration += 1
                val pending = client
                client = null
                pending?.sendLeaveAndClose()
                resetToHome()
                notify(if (wasPlaying) "Você saiu da partida." else "Você saiu da sala.")
            }
            Role.NONE -> resetToHome()
        }
    }

    private fun resetToHome() {
        update { s ->
            AppUiState(
                phase = Phase.HOME,
                role = Role.NONE,
                playerName = s.playerName,
                manualAddress = s.manualAddress,
                manualCode = s.manualCode
            )
        }
    }

    // ---- Shared round handlers (host callbacks and guest socket messages) ----

    private fun handleRoundStarted(info: RoundInfo) {
        cancelIpRefresh()
        update { s ->
            s.copy(
                phase = Phase.PLAYING,
                roundNumber = info.roundNumber,
                letter = info.letter,
                themes = info.themes,
                durationMs = info.durationMs,
                roundStartedAtElapsed = SystemClock.elapsedRealtime(),
                answers = List(info.themes.size) { "" },
                skipped = List(info.themes.size) { false },
                submitted = false,
                results = null,
                finalRanking = emptyList()
            )
        }
    }

    private fun handleRoundEnded(result: RoundResult) {
        update { s ->
            s.copy(
                phase = Phase.RESULTS,
                roundNumber = result.roundNumber,
                letter = result.letter,
                themes = result.themes,
                submitted = true,
                results = result,
                players = result.scores.map { score ->
                    Player(
                        id = score.playerId,
                        name = score.name,
                        colorIndex = score.colorIndex,
                        isHost = score.isHost,
                        connected = true,
                        score = score.totalScore
                    )
                }
            )
        }
    }

    private fun handleFinal(ranking: List<Player>) {
        if (ranking.isEmpty()) return
        update { it.copy(phase = Phase.FINAL, finalRanking = ranking, players = ranking) }
    }

    // ---- Local player draft / submission ----

    fun onAnswerChanged(index: Int, raw: String) {
        val s = _state.value
        if (s.phase != Phase.PLAYING || s.submitted) return
        if (index !in s.themes.indices || s.skipped.getOrElse(index) { false }) return
        val clean = raw.replace(CONTROL_CHARS, " ").take(MAX_ANSWER_LENGTH)
        if (clean == s.answers.getOrElse(index) { "" }) return
        val answers = s.answers.toMutableList().also { it[index] = clean }
        update { it.copy(answers = answers) }
        pushDraft(answers, s.skipped)
    }

    fun toggleSkip(index: Int) {
        val s = _state.value
        if (s.phase != Phase.PLAYING || s.submitted) return
        if (index !in s.themes.indices) return
        val skipped = s.skipped.toMutableList().also { it[index] = !it[index] }
        val answers = s.answers.toMutableList().also { if (skipped[index]) it[index] = "" }
        update { it.copy(skipped = skipped, answers = answers) }
        pushDraft(answers, skipped)
    }

    private fun pushDraft(answers: List<String>, skipped: List<Boolean>) {
        val s = _state.value
        if (s.role == Role.HOST) server?.updateHostDraft(answers, skipped) else client?.sendDraft(answers, skipped)
    }

    fun submitAnswers() {
        val s = _state.value
        if (s.phase != Phase.PLAYING || s.submitted || !s.canSubmit) return
        update { it.copy(submitted = true) }
        if (s.role == Role.HOST) {
            server?.submitHostAnswers(s.answers, s.skipped)
        } else {
            client?.sendSubmit(s.answers, s.skipped)
        }
    }

    companion object {
        private const val PREFS_NAME = "stop_local_prefs"
        private const val KEY_NAME = "player_name"
        private const val KEY_PLAYER_ID = "player_id"
        private const val KEY_LAST_HOST = "last_host"
        private val CONTROL_CHARS = Regex("[\\p{Cntrl}]+")
    }
}
