package com.gigawerts.stoplocal.net

import android.content.Context
import android.util.Log
import com.gigawerts.stoplocal.game.DEFAULT_PORT
import com.gigawerts.stoplocal.game.DISCOVERY_PORT
import com.gigawerts.stoplocal.game.Draft
import com.gigawerts.stoplocal.game.LETTER_POOL
import com.gigawerts.stoplocal.game.MAX_PLAYERS
import com.gigawerts.stoplocal.game.PROTOCOL_VERSION
import com.gigawerts.stoplocal.game.Phase
import com.gigawerts.stoplocal.game.Player
import com.gigawerts.stoplocal.game.ROUND_DURATION_MS
import com.gigawerts.stoplocal.game.RoundEndReason
import com.gigawerts.stoplocal.game.RoundInfo
import com.gigawerts.stoplocal.game.RoundResult
import com.gigawerts.stoplocal.game.Scoring
import com.gigawerts.stoplocal.game.THEMES
import com.gigawerts.stoplocal.game.THEME_COUNT
import com.gigawerts.stoplocal.game.sanitizeAnswer
import com.gigawerts.stoplocal.game.sanitizePlayerName
import org.json.JSONObject
import java.io.BufferedReader
import java.io.BufferedWriter
import java.io.IOException
import java.io.InputStreamReader
import java.io.OutputStreamWriter
import java.net.DatagramPacket
import java.net.DatagramSocket
import java.net.InetSocketAddress
import java.net.ServerSocket
import java.net.Socket
import java.net.SocketException
import java.net.SocketTimeoutException
import java.util.UUID
import java.util.concurrent.Executors
import java.util.concurrent.RejectedExecutionException
import java.util.concurrent.ScheduledExecutorService
import java.util.concurrent.ScheduledFuture
import java.util.concurrent.TimeUnit
import kotlin.random.Random

/**
 * Hosts exactly one room at a time.
 *
 * A single engine thread owns all room state and processes host actions and client messages in
 * order, so drafts, submissions and the round timer never race each other. Socket readers only
 * parse lines and post work to that engine. Player ids are "host" for the local host and random
 * UUIDs for guests.
 */
class RoomServer(
    context: Context,
    val roomCode: String,
    private val hostName: String,
    private val listener: Listener
) {
    interface Listener {
        fun onLobby(players: List<Player>, roomCode: String)
        fun onRoundStarted(info: RoundInfo)
        fun onRoundEnded(result: RoundResult)
        fun onFinal(ranking: List<Player>)
        fun onNotice(message: String)
    }

    private data class RoomAdvertisement(
        val joinable: Boolean,
        val code: String,
        val hostName: String,
        val playerCount: Int,
        val port: Int
    )

    private val appContext = context.applicationContext
    private val engine: ScheduledExecutorService = Executors.newSingleThreadScheduledExecutor { runnable ->
        Thread(runnable, "stop-room-engine").apply { isDaemon = true }
    }

    @Volatile
    private var closed = false

    @Volatile
    private var advertisement = RoomAdvertisement(
        joinable = true,
        code = roomCode,
        hostName = hostName,
        playerCount = 1,
        port = DEFAULT_PORT
    )

    private var serverSocket: ServerSocket? = null
    private var discoverySocket: DatagramSocket? = null
    private var acceptThread: Thread? = null
    private var discoveryThread: Thread? = null

    // ---- Engine-thread-only state ----
    private val players = mutableListOf(
        Player(id = HOST_ID, name = hostName, colorIndex = 0, isHost = true, connected = true, score = 0)
    )
    private val connections = LinkedHashMap<String, ClientConnection>()
    private val drafts = mutableMapOf<String, Draft>()
    private val submitted = mutableSetOf<String>()
    private var phase = Phase.LOBBY
    private var roundNumber = 0
    private var currentRound: RoundInfo? = null
    private var timer: ScheduledFuture<*>? = null
    private val unusedLetters = mutableListOf<Char>()
    private var lastLetter: Char? = null
    private val random = Random(System.nanoTime())

    /** Binds TCP 8989 and starts the accept/discovery threads. Throws if the TCP port is busy. */
    fun start() {
        try {
            val socket = ServerSocket()
            socket.reuseAddress = true
            socket.bind(InetSocketAddress(DEFAULT_PORT))
            serverSocket = socket
            acceptThread = Thread({ acceptLoop(socket) }, "stop-room-accept").apply {
                isDaemon = true
                start()
            }
            discoveryThread = Thread({ discoveryLoop() }, "stop-room-discovery").apply {
                isDaemon = true
                start()
            }
        } catch (e: Exception) {
            closed = true
            runCatching { serverSocket?.close() }
            engine.shutdownNow()
            throw e
        }
    }

    // ---- Public host actions (safe to call from any thread) ----

    fun updateHostDraft(answers: List<String>, skipped: List<Boolean>) {
        post {
            if (phase == Phase.PLAYING && HOST_ID !in submitted) {
                drafts[HOST_ID] = makeDraft(answers, skipped)
            }
        }
    }

    fun submitHostAnswers(answers: List<String>, skipped: List<Boolean>) {
        post {
            if (phase == Phase.PLAYING && HOST_ID !in submitted) {
                drafts[HOST_ID] = makeDraft(answers, skipped)
                submitted.add(HOST_ID)
                finishRound(RoundEndReason.STOP, HOST_ID)
            }
        }
    }

    /** Host action: starts the first round from the lobby or the next round from the results. */
    fun nextRound() {
        post { if (phase == Phase.LOBBY || phase == Phase.RESULTS) startRound() }
    }

    fun endGame() {
        post {
            if (phase == Phase.RESULTS) {
                phase = Phase.FINAL
                timer?.cancel(false)
                timer = null
                broadcastFinal()
            }
        }
    }

    fun playAgain() {
        post {
            if (phase == Phase.FINAL) {
                for (index in players.indices) {
                    players[index] = players[index].copy(score = 0)
                }
                roundNumber = 0
                currentRound = null
                drafts.clear()
                submitted.clear()
                unusedLetters.clear()
                lastLetter = null
                phase = Phase.LOBBY
                broadcastRoom()
                updateAdvertisement()
                listener.onLobby(players.toList(), roomCode)
            }
        }
    }

    /** Closes the room, tells every guest why, and releases all sockets. */
    fun close(reason: String = "O anfitrião encerrou a sala.") {
        if (closed) return
        try {
            engine.execute {
                if (!closed) {
                    shutdownInternal(reason, notifyClients = true)
                }
            }
            engine.shutdown()
        } catch (_: RejectedExecutionException) {
        }
    }

    // ---- Engine plumbing ----

    private fun post(block: () -> Unit) {
        if (closed) return
        try {
            engine.execute {
                if (!closed) block()
            }
        } catch (_: RejectedExecutionException) {
        }
    }

    private fun shutdownInternal(reason: String?, notifyClients: Boolean) {
        closed = true
        timer?.cancel(false)
        timer = null
        if (notifyClients) {
            val message = Protocol.roomClosedMessage(reason ?: "Sala encerrada.")
            connections.values.forEach { it.send(message) }
        }
        connections.values.forEach { it.closeSocket() }
        connections.clear()
        runCatching { serverSocket?.close() }
        runCatching { discoverySocket?.close() }
    }

    private fun updateAdvertisement() {
        advertisement = RoomAdvertisement(
            joinable = phase == Phase.LOBBY,
            code = roomCode,
            hostName = hostName,
            playerCount = players.count { it.connected },
            port = DEFAULT_PORT
        )
    }

    // ---- TCP accept + connection readers ----

    private fun acceptLoop(socket: ServerSocket) {
        while (!closed) {
            val clientSocket: Socket = try {
                socket.accept()
            } catch (_: IOException) {
                break
            }
            runCatching {
                clientSocket.tcpNoDelay = true
                clientSocket.keepAlive = true
            }
            ClientConnection(clientSocket).startReader()
        }
    }

    private inner class ClientConnection(private val socket: Socket) {
        private val writer = BufferedWriter(OutputStreamWriter(socket.getOutputStream(), Charsets.UTF_8))
        private val writeLock = Any()

        @Volatile
        var playerId: String? = null

        @Volatile
        private var connectionClosed = false

        fun send(message: JSONObject): Boolean {
            val sent = synchronized(writeLock) {
                if (connectionClosed) {
                    false
                } else {
                    try {
                        writer.write(message.toString())
                        writer.newLine()
                        writer.flush()
                        true
                    } catch (_: Exception) {
                        false
                    }
                }
            }
            if (!sent) closeSocket()
            return sent
        }

        fun startReader() {
            Thread({
                try {
                    val reader = BufferedReader(InputStreamReader(socket.getInputStream(), Charsets.UTF_8))
                    while (!closed && !connectionClosed) {
                        val line = reader.readLine() ?: break
                        val json = runCatching { JSONObject(line) }.getOrNull() ?: continue
                        post { handleMessage(this, json) }
                    }
                } catch (_: Exception) {
                    // Connection dropped; cleanup happens below.
                } finally {
                    closeSocket()
                    post { handleDisconnect(this) }
                }
            }, "stop-room-client").apply {
                isDaemon = true
                start()
            }
        }

        fun closeSocket() {
            connectionClosed = true
            runCatching { socket.close() }
        }
    }

    private fun reject(connection: ClientConnection, message: String) {
        connection.send(Protocol.errorMessage(message, fatal = true))
        connection.closeSocket()
    }

    // ---- UDP LAN discovery responder ----

    private fun discoveryLoop() {
        val lock = LanUtils.acquireMulticastLock(appContext, "stop-local-host-discovery")
        var udp: DatagramSocket? = null
        try {
            val socket = DatagramSocket(null)
            socket.reuseAddress = true
            socket.broadcast = true
            socket.soTimeout = 500
            socket.bind(InetSocketAddress(DISCOVERY_PORT))
            discoverySocket = socket
            udp = socket
            val buffer = ByteArray(2048)
            while (!closed) {
                val packet = DatagramPacket(buffer, buffer.size)
                try {
                    socket.receive(packet)
                } catch (_: SocketTimeoutException) {
                    continue
                } catch (_: SocketException) {
                    break
                }
                val info = advertisement
                if (!info.joinable) continue
                val text = String(packet.data, packet.offset, packet.length, Charsets.UTF_8)
                val json = runCatching { JSONObject(text) }.getOrNull() ?: continue
                if (json.optString("type") != Protocol.TYPE_DISCOVER) continue
                if (json.optInt("protocol", -1) != PROTOCOL_VERSION) continue
                val response = Protocol.roomInfoMessage(
                    code = info.code,
                    hostName = info.hostName,
                    playerCount = info.playerCount,
                    maxPlayers = MAX_PLAYERS,
                    port = info.port
                ).toString().toByteArray(Charsets.UTF_8)
                runCatching { socket.send(DatagramPacket(response, response.size, packet.address, packet.port)) }
            }
        } catch (e: Exception) {
            if (!closed) {
                Log.w(TAG, "UDP discovery unavailable: ${e.message}")
                listener.onNotice("Não foi possível anunciar a sala automaticamente. Os convidados podem entrar pelo IP.")
            }
        } finally {
            runCatching { udp?.close() }
            LanUtils.releaseMulticastLock(lock)
        }
    }

    // ---- Client message handling (engine thread) ----

    private fun handleMessage(connection: ClientConnection, json: JSONObject) {
        val type = json.optString("type")
        if (type == Protocol.TYPE_JOIN) {
            handleJoin(connection, json)
            return
        }
        val playerId = connection.playerId ?: return
        if (connections[playerId] !== connection) return
        when (type) {
            Protocol.TYPE_DRAFT -> {
                if (phase == Phase.PLAYING && playerId !in submitted &&
                    players.any { it.id == playerId && it.connected }
                ) {
                    drafts[playerId] = parseDraft(json)
                }
            }
            Protocol.TYPE_SUBMIT -> {
                if (phase == Phase.PLAYING && playerId !in submitted &&
                    players.any { it.id == playerId && it.connected }
                ) {
                    drafts[playerId] = parseDraft(json)
                    submitted.add(playerId)
                    finishRound(RoundEndReason.STOP, playerId)
                }
            }
            Protocol.TYPE_LEAVE -> {
                connection.closeSocket()
                detach(connection, leftByChoice = true)
            }
        }
    }

    private fun handleJoin(connection: ClientConnection, json: JSONObject) {
        if (connection.playerId != null) return
        if (json.optInt("protocol", -1) != PROTOCOL_VERSION) {
            reject(connection, "Versão do app incompatível. Use a mesma versão nos dois celulares.")
            return
        }
        val code = json.optString("code").trim()
        if (code != roomCode) {
            reject(connection, "Código da sala incorreto. Confira os 4 dígitos na tela do anfitrião.")
            return
        }
        if (phase != Phase.LOBBY) {
            reject(
                connection,
                if (phase == Phase.PLAYING) "A partida já começou. Aguarde a próxima rodada."
                else "A sala não está aceitando novos jogadores agora."
            )
            return
        }
        val name = sanitizePlayerName(json.optString("name"))
        if (name.isEmpty()) {
            reject(connection, "Digite seu nome para entrar.")
            return
        }
        val rawId = json.optString("playerId").trim()
        val requestedId = rawId.takeIf { it != HOST_ID && it.matches(Regex("[A-Za-z0-9-]{6,64}")) }
        val existing = requestedId?.let { id -> players.firstOrNull { it.id == id } }

        if (existing == null) {
            if (players.count { it.connected } >= MAX_PLAYERS) {
                reject(connection, "A sala já está cheia (máximo de $MAX_PLAYERS jogadores).")
                return
            }
            if (players.any { it.connected && it.name.equals(name, ignoreCase = true) }) {
                reject(connection, "Já existe alguém com o nome \"$name\" na sala. Escolha outro nome.")
                return
            }
            val usedColors = players.filter { it.connected }.map { it.colorIndex }.toSet()
            val color = (0 until MAX_PLAYERS).firstOrNull { it !in usedColors } ?: 0
            val id = requestedId?.takeIf { candidate -> players.none { it.id == candidate } }
                ?: UUID.randomUUID().toString()
            players.add(Player(id = id, name = name, colorIndex = color, isHost = false, connected = true, score = 0))
            connection.playerId = id
            connections[id] = connection
        } else {
            if (players.any { it.id != existing.id && it.connected && it.name.equals(name, ignoreCase = true) }) {
                reject(connection, "Já existe alguém com o nome \"$name\" na sala. Escolha outro nome.")
                return
            }
            // Same guest app reconnecting: keep id, color and score, replace the old socket.
            connections.remove(existing.id)?.closeSocket()
            val index = players.indexOfFirst { it.id == existing.id }
            players[index] = existing.copy(name = name, connected = true)
            connection.playerId = existing.id
            connections[existing.id] = connection
        }

        val joinedId = connection.playerId ?: return
        connection.send(Protocol.welcomeMessage(joinedId, roomCode))
        broadcastRoom()
        updateAdvertisement()
        listener.onLobby(players.toList(), roomCode)
    }

    private fun handleDisconnect(connection: ClientConnection) {
        detach(connection, leftByChoice = false)
    }

    private fun detach(connection: ClientConnection, leftByChoice: Boolean) {
        val playerId = connection.playerId ?: return
        if (connections[playerId] !== connection) return
        connections.remove(playerId)
        val player = players.firstOrNull { it.id == playerId } ?: return

        when (phase) {
            Phase.LOBBY -> {
                players.removeAll { it.id == playerId }
                broadcastRoom()
                updateAdvertisement()
                listener.onLobby(players.toList(), roomCode)
                if (!leftByChoice) listener.onNotice("${player.name} saiu da sala.")
            }
            Phase.PLAYING -> {
                val index = players.indexOfFirst { it.id == playerId }
                if (index >= 0) players[index] = player.copy(connected = false)
                listener.onNotice(
                    if (leftByChoice) "${player.name} saiu da partida. As respostas atuais valem."
                    else "${player.name} perdeu a conexão. As respostas atuais valem."
                )
            }
            Phase.RESULTS -> {
                // The result snapshot already contains this player's answers and scores.
                players.removeAll { it.id == playerId }
            }
            Phase.FINAL -> {
                players.removeAll { it.id == playerId }
                broadcastFinal()
            }
            else -> Unit
        }
    }

    private fun parseDraft(json: JSONObject): Draft = makeDraft(
        Protocol.parseAnswers(json),
        Protocol.parseSkipped(json)
    )

    private fun makeDraft(answers: List<String>, skipped: List<Boolean>): Draft {
        val safeSkipped = List(THEME_COUNT) { index -> skipped.getOrElse(index) { false } }
        val safeAnswers = List(THEME_COUNT) { index ->
            if (safeSkipped[index]) "" else sanitizeAnswer(answers.getOrElse(index) { "" })
        }
        return Draft(safeAnswers, safeSkipped)
    }

    // ---- Round lifecycle (engine thread) ----

    private fun startRound() {
        if (phase != Phase.LOBBY && phase != Phase.RESULTS) return
        players.removeAll { !it.connected }
        roundNumber += 1
        val letter = nextLetter()
        val info = RoundInfo(roundNumber, letter.toString(), ROUND_DURATION_MS, THEMES)
        currentRound = info
        drafts.clear()
        submitted.clear()
        players.forEach { drafts[it.id] = Draft() }
        phase = Phase.PLAYING
        timer?.cancel(false)
        timer = engine.schedule(
            { if (!closed) finishRound(RoundEndReason.TIME, null) },
            ROUND_DURATION_MS,
            TimeUnit.MILLISECONDS
        )
        broadcast(Protocol.roundStartedMessage(info))
        updateAdvertisement()
        listener.onRoundStarted(info)
    }

    private fun nextLetter(): Char {
        if (unusedLetters.isEmpty()) {
            val shuffled = LETTER_POOL.toList().shuffled(random).toMutableList()
            if (shuffled.size > 1 && shuffled.last() == lastLetter) {
                val lastIndex = shuffled.lastIndex
                val first = shuffled[0]
                shuffled[0] = shuffled[lastIndex]
                shuffled[lastIndex] = first
            }
            unusedLetters.addAll(shuffled)
        }
        val letter = unusedLetters.removeAt(unusedLetters.lastIndex)
        lastLetter = letter
        return letter
    }

    private fun finishRound(reason: RoundEndReason, stopperId: String?) {
        if (phase != Phase.PLAYING) return
        timer?.cancel(false)
        timer = null
        val info = currentRound ?: return
        val answers = players.associate { player ->
            player.id to (drafts[player.id]?.answers ?: List(THEME_COUNT) { "" })
        }
        val skipped = players.associate { player ->
            player.id to (drafts[player.id]?.skipped ?: List(THEME_COUNT) { false })
        }
        val result = Scoring.scoreRound(
            roundNumber = info.roundNumber,
            letter = info.letter,
            reason = reason,
            stopperId = stopperId,
            players = players.toList(),
            themes = info.themes,
            answersByPlayer = answers,
            skippedByPlayer = skipped
        )
        val scoreById = result.scores.associateBy { it.playerId }
        for (index in players.indices) {
            val updated = scoreById[players[index].id] ?: continue
            players[index] = players[index].copy(score = updated.totalScore)
        }
        // Guests who dropped mid-round still appear in this round's result, then leave the room.
        players.removeAll { !it.isHost && !it.connected }
        phase = Phase.RESULTS
        broadcast(Protocol.roundEndedMessage(result))
        updateAdvertisement()
        listener.onRoundEnded(result)
    }

    private fun finalRanking(): List<Player> =
        players.filter { it.connected }.sortedWith(
            compareByDescending<Player> { it.score }.thenBy { it.name.lowercase() }
        )

    private fun broadcastFinal() {
        val ranking = finalRanking()
        broadcast(Protocol.finalMessage(ranking))
        updateAdvertisement()
        listener.onFinal(ranking)
    }

    private fun broadcastRoom() {
        broadcast(Protocol.roomMessage(phase, roomCode, players.toList()))
    }

    private fun broadcast(message: JSONObject) {
        connections.values.toList().forEach { it.send(message) }
    }

    companion object {
        const val HOST_ID = "host"
        private const val TAG = "RoomServer"
    }
}
