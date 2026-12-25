package com.gigawerts.stoplocal.net

import com.gigawerts.stoplocal.game.ALLOWED_DURATIONS
import com.gigawerts.stoplocal.game.AnswerEntry
import com.gigawerts.stoplocal.game.AnswerStatus
import com.gigawerts.stoplocal.game.MAX_TOTAL_ROUNDS
import com.gigawerts.stoplocal.game.PROTOCOL_VERSION
import com.gigawerts.stoplocal.game.Phase
import com.gigawerts.stoplocal.game.Player
import com.gigawerts.stoplocal.game.PlayerScore
import com.gigawerts.stoplocal.game.ROUND_DURATION_MS
import com.gigawerts.stoplocal.game.RoomSettings
import com.gigawerts.stoplocal.game.RoundEndReason
import com.gigawerts.stoplocal.game.RoundInfo
import com.gigawerts.stoplocal.game.RoundResult
import com.gigawerts.stoplocal.game.THEMES
import com.gigawerts.stoplocal.game.THEME_COUNT
import com.gigawerts.stoplocal.game.Theme
import com.gigawerts.stoplocal.game.ThemeBreakdown
import com.gigawerts.stoplocal.game.Veto
import org.json.JSONArray
import org.json.JSONObject

/** JSON messages exchanged over local TCP sockets and UDP discovery. One JSON object per line. */
object Protocol {
    const val TYPE_JOIN = "JOIN"
    const val TYPE_DRAFT = "DRAFT"
    const val TYPE_SUBMIT = "SUBMIT"
    const val TYPE_LEAVE = "LEAVE"
    const val TYPE_VETO = "VETO"
    const val TYPE_DISCOVER = "DISCOVER"
    const val TYPE_ROOM_INFO = "ROOM_INFO"
    const val TYPE_WELCOME = "WELCOME"
    const val TYPE_ROOM = "ROOM"
    const val TYPE_ROUND_STARTED = "ROUND_STARTED"
    const val TYPE_VETO_STARTED = "VETO_STARTED"
    const val TYPE_VETO_UPDATE = "VETO_UPDATE"
    const val TYPE_ROUND_ENDED = "ROUND_ENDED"
    const val TYPE_FINAL = "FINAL"
    const val TYPE_ERROR = "ERROR"
    const val TYPE_SUBMIT_REJECTED = "SUBMIT_REJECTED"
    const val TYPE_ROOM_CLOSED = "ROOM_CLOSED"

    // ---- Client -> server ----

    fun joinMessage(playerId: String, name: String, roomCode: String): JSONObject =
        JSONObject()
            .put("type", TYPE_JOIN)
            .put("protocol", PROTOCOL_VERSION)
            .put("playerId", playerId)
            .put("name", name)
            .put("code", roomCode)

    fun draftMessage(answers: List<String>, skipped: List<Boolean>): JSONObject =
        JSONObject()
            .put("type", TYPE_DRAFT)
            .put("answers", JSONArray(answers))
            .put("skipped", JSONArray(skipped))

    fun submitMessage(answers: List<String>, skipped: List<Boolean>): JSONObject =
        JSONObject()
            .put("type", TYPE_SUBMIT)
            .put("answers", JSONArray(answers))
            .put("skipped", JSONArray(skipped))

    /** A guest confirms its veto: both fields null means "continue without vetoing". */
    fun vetoMessage(targetPlayerId: String?, themeIndex: Int?): JSONObject =
        JSONObject()
            .put("type", TYPE_VETO)
            .put("targetPlayerId", targetPlayerId ?: JSONObject.NULL)
            .put("themeIndex", themeIndex ?: JSONObject.NULL)

    fun leaveMessage(): JSONObject = JSONObject().put("type", TYPE_LEAVE)

    fun discoverMessage(): JSONObject =
        JSONObject()
            .put("type", TYPE_DISCOVER)
            .put("protocol", PROTOCOL_VERSION)

    fun roomInfoMessage(
        code: String,
        hostName: String,
        playerCount: Int,
        maxPlayers: Int,
        port: Int
    ): JSONObject =
        JSONObject()
            .put("type", TYPE_ROOM_INFO)
            .put("protocol", PROTOCOL_VERSION)
            .put("code", code)
            .put("hostName", hostName)
            .put("players", playerCount)
            .put("maxPlayers", maxPlayers)
            .put("port", port)

    // ---- Server -> client ----

    fun welcomeMessage(playerId: String, roomCode: String): JSONObject =
        JSONObject()
            .put("type", TYPE_WELCOME)
            .put("protocol", PROTOCOL_VERSION)
            .put("playerId", playerId)
            .put("code", roomCode)

    fun roomMessage(
        phase: Phase,
        roomCode: String,
        players: List<Player>,
        settings: RoomSettings
    ): JSONObject =
        JSONObject()
            .put("type", TYPE_ROOM)
            .put("code", roomCode)
            .put("phase", phase.name)
            .put("players", playersToJson(players))
            .put("settings", settingsToJson(settings))

    fun roundStartedMessage(info: RoundInfo): JSONObject =
        JSONObject()
            .put("type", TYPE_ROUND_STARTED)
            .put("round", info.roundNumber)
            .put("letter", info.letter)
            .put("durationMs", info.durationMs)
            .put("themes", themesToJson(info.themes))

    /** Provisional, pre-veto answer sheet. Each player in [pending] still has to confirm a veto. */
    fun vetoStartedMessage(result: RoundResult, pending: List<String>): JSONObject =
        resultToJson(result, TYPE_VETO_STARTED)
            .put("pending", JSONArray(pending))

    fun vetoUpdateMessage(pending: List<String>): JSONObject =
        JSONObject()
            .put("type", TYPE_VETO_UPDATE)
            .put("pending", JSONArray(pending))

    fun roundEndedMessage(result: RoundResult): JSONObject =
        resultToJson(result, TYPE_ROUND_ENDED)

    fun finalMessage(ranking: List<Player>): JSONObject =
        JSONObject()
            .put("type", TYPE_FINAL)
            .put("ranking", playersToJson(ranking))

    fun errorMessage(message: String, fatal: Boolean = true): JSONObject =
        JSONObject()
            .put("type", TYPE_ERROR)
            .put("message", message)
            .put("fatal", fatal)

    fun submitRejectedMessage(message: String): JSONObject =
        JSONObject()
            .put("type", TYPE_SUBMIT_REJECTED)
            .put("message", message)

    fun roomClosedMessage(reason: String): JSONObject =
        JSONObject()
            .put("type", TYPE_ROOM_CLOSED)
            .put("reason", reason)

    // ---- Serialization helpers ----

    private fun settingsToJson(settings: RoomSettings): JSONObject =
        JSONObject()
            .put("durationMs", settings.durationMs)
            .put("themeIds", JSONArray(settings.themeIds))
            .put("totalRounds", settings.totalRounds)

    fun parseSettings(json: JSONObject): RoomSettings {
        val obj = json.optJSONObject("settings") ?: return RoomSettings()
        val rawDuration = obj.optLong("durationMs", ROUND_DURATION_MS)
        val duration = if (rawDuration in ALLOWED_DURATIONS) rawDuration else ROUND_DURATION_MS
        val validIds = THEMES.map { it.id }
        val themeIds = parseStringArray(obj.optJSONArray("themeIds"))
            .filter { it in validIds }
            .distinct()
            .let { if (it.isEmpty()) validIds else it }
        val totalRounds = obj.optInt("totalRounds", 0).coerceIn(0, MAX_TOTAL_ROUNDS)
        return RoomSettings(durationMs = duration, themeIds = themeIds, totalRounds = totalRounds)
    }

    fun parseStringArray(array: JSONArray?): List<String> {
        if (array == null) return emptyList()
        val result = mutableListOf<String>()
        for (i in 0 until array.length()) {
            if (!array.isNull(i)) {
                val value = array.optString(i, "")
                if (value.isNotEmpty()) result.add(value)
            }
        }
        return result
    }

    private fun playersToJson(players: List<Player>): JSONArray {
        val array = JSONArray()
        for (player in players) {
            array.put(
                JSONObject()
                    .put("id", player.id)
                    .put("name", player.name)
                    .put("colorIndex", player.colorIndex)
                    .put("isHost", player.isHost)
                    .put("connected", player.connected)
                    .put("score", player.score)
            )
        }
        return array
    }

    private fun themesToJson(themes: List<Theme>): JSONArray {
        val array = JSONArray()
        for (theme in themes) {
            array.put(
                JSONObject()
                    .put("id", theme.id)
                    .put("title", theme.title)
                    .put("emoji", theme.emoji)
            )
        }
        return array
    }

    private fun resultToJson(result: RoundResult, type: String): JSONObject {
        val breakdown = JSONArray()
        for (theme in result.breakdown) {
            val entries = JSONArray()
            for (entry in theme.entries) {
                entries.put(
                    JSONObject()
                        .put("playerId", entry.playerId)
                        .put("text", entry.text)
                        .put("status", entry.status.name)
                        .put("points", entry.points)
                )
            }
            breakdown.put(
                JSONObject()
                    .put("themeIndex", theme.themeIndex)
                    .put("entries", entries)
            )
        }
        val scores = JSONArray()
        for (score in result.scores) {
            scores.put(
                JSONObject()
                    .put("playerId", score.playerId)
                    .put("name", score.name)
                    .put("colorIndex", score.colorIndex)
                    .put("isHost", score.isHost)
                    .put("roundPoints", score.roundPoints)
                    .put("totalScore", score.totalScore)
            )
        }
        val vetoes = JSONArray()
        for (veto in result.vetoes) {
            vetoes.put(
                JSONObject()
                    .put("byPlayerId", veto.byPlayerId)
                    .put("targetPlayerId", veto.targetPlayerId)
                    .put("themeIndex", veto.themeIndex)
            )
        }
        return JSONObject()
            .put("type", type)
            .put("round", result.roundNumber)
            .put("letter", result.letter)
            .put("reason", result.reason.name)
            .put("stopperId", result.stopperId ?: JSONObject.NULL)
            .put("stopperName", result.stopperName ?: JSONObject.NULL)
            .put("themes", themesToJson(result.themes))
            .put("breakdown", breakdown)
            .put("scores", scores)
            .put("vetoes", vetoes)
    }

    fun parsePlayers(array: JSONArray?): List<Player> {
        if (array == null) return emptyList()
        val players = mutableListOf<Player>()
        for (i in 0 until array.length()) {
            val obj = array.optJSONObject(i) ?: continue
            val id = obj.optString("id")
            val name = obj.optString("name")
            if (id.isBlank() || name.isBlank()) continue
            players.add(
                Player(
                    id = id,
                    name = name,
                    colorIndex = obj.optInt("colorIndex", 0),
                    isHost = obj.optBoolean("isHost", false),
                    connected = obj.optBoolean("connected", true),
                    score = obj.optInt("score", 0)
                )
            )
        }
        return players
    }

    fun parseThemes(array: JSONArray?): List<Theme> {
        if (array == null) return emptyList()
        val themes = mutableListOf<Theme>()
        for (i in 0 until array.length()) {
            val obj = array.optJSONObject(i) ?: continue
            themes.add(
                Theme(
                    id = obj.optString("id"),
                    title = obj.optString("title"),
                    emoji = obj.optString("emoji")
                )
            )
        }
        return themes
    }

    fun parseRoundInfo(json: JSONObject): RoundInfo? {
        val round = json.optInt("round", 0)
        val letter = json.optString("letter").uppercase().take(1)
        val themes = parseThemes(json.optJSONArray("themes"))
        if (round <= 0 || letter.isBlank() || themes.isEmpty() || themes.size > THEME_COUNT) return null
        return RoundInfo(
            roundNumber = round,
            letter = letter,
            durationMs = json.optLong("durationMs", ROUND_DURATION_MS).coerceAtLeast(1_000L),
            themes = themes
        )
    }

    fun parseAnswers(json: JSONObject, count: Int): List<String> {
        val array = json.optJSONArray("answers") ?: return List(count) { "" }
        return List(count) { index ->
            if (index >= array.length() || array.isNull(index)) "" else array.optString(index, "")
        }
    }

    fun parseSkipped(json: JSONObject, count: Int): List<Boolean> {
        val array = json.optJSONArray("skipped") ?: return List(count) { false }
        return List(count) { index ->
            index < array.length() && array.optBoolean(index, false)
        }
    }

    fun parseRoundResult(json: JSONObject): RoundResult? {
        val round = json.optInt("round", 0)
        val letter = json.optString("letter").uppercase().take(1)
        val themes = parseThemes(json.optJSONArray("themes"))
        if (round <= 0 || letter.isBlank() || themes.isEmpty() || themes.size > THEME_COUNT) return null
        val reason = runCatching {
            RoundEndReason.valueOf(json.optString("reason", RoundEndReason.TIME.name))
        }.getOrDefault(RoundEndReason.TIME)
        val stopperId = if (json.isNull("stopperId")) null else json.optString("stopperId").takeIf { it.isNotBlank() }
        val stopperName = if (json.isNull("stopperName")) null else json.optString("stopperName").takeIf { it.isNotBlank() }

        val breakdownArray = json.optJSONArray("breakdown") ?: JSONArray()
        val breakdown = mutableListOf<ThemeBreakdown>()
        for (i in 0 until breakdownArray.length()) {
            val obj = breakdownArray.optJSONObject(i) ?: continue
            val themeIndex = obj.optInt("themeIndex", i)
            val entriesArray = obj.optJSONArray("entries") ?: JSONArray()
            val entries = mutableListOf<AnswerEntry>()
            for (j in 0 until entriesArray.length()) {
                val entryObj = entriesArray.optJSONObject(j) ?: continue
                val status = runCatching {
                    AnswerStatus.valueOf(entryObj.optString("status", AnswerStatus.BLANK.name))
                }.getOrDefault(AnswerStatus.BLANK)
                entries.add(
                    AnswerEntry(
                        playerId = entryObj.optString("playerId"),
                        text = entryObj.optString("text"),
                        status = status,
                        points = entryObj.optInt("points", 0)
                    )
                )
            }
            breakdown.add(ThemeBreakdown(themeIndex, entries))
        }
        if (breakdown.size != themes.size) return null

        val scoresArray = json.optJSONArray("scores") ?: JSONArray()
        val scores = mutableListOf<PlayerScore>()
        for (i in 0 until scoresArray.length()) {
            val obj = scoresArray.optJSONObject(i) ?: continue
            scores.add(
                PlayerScore(
                    playerId = obj.optString("playerId"),
                    name = obj.optString("name"),
                    colorIndex = obj.optInt("colorIndex", 0),
                    isHost = obj.optBoolean("isHost", false),
                    roundPoints = obj.optInt("roundPoints", 0),
                    totalScore = obj.optInt("totalScore", 0)
                )
            )
        }
        if (scores.isEmpty()) return null

        val vetoesArray = json.optJSONArray("vetoes") ?: JSONArray()
        val vetoes = mutableListOf<Veto>()
        for (i in 0 until vetoesArray.length()) {
            val obj = vetoesArray.optJSONObject(i) ?: continue
            val by = obj.optString("byPlayerId")
            val target = obj.optString("targetPlayerId")
            val themeIndex = obj.optInt("themeIndex", -1)
            if (by.isNotBlank() && target.isNotBlank() && themeIndex in themes.indices) {
                vetoes.add(Veto(byPlayerId = by, targetPlayerId = target, themeIndex = themeIndex))
            }
        }

        return RoundResult(
            roundNumber = round,
            letter = letter,
            reason = reason,
            stopperId = stopperId,
            stopperName = stopperName,
            themes = themes,
            breakdown = breakdown.sortedBy { it.themeIndex },
            scores = scores,
            vetoes = vetoes
        )
    }
}
