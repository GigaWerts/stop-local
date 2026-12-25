package com.gigawerts.stoplocal.net

import com.gigawerts.stoplocal.game.AnswerEntry
import com.gigawerts.stoplocal.game.AnswerStatus
import com.gigawerts.stoplocal.game.Phase
import com.gigawerts.stoplocal.game.PROTOCOL_VERSION
import com.gigawerts.stoplocal.game.Player
import com.gigawerts.stoplocal.game.PlayerScore
import com.gigawerts.stoplocal.game.ROUND_DURATION_MS
import com.gigawerts.stoplocal.game.RoundEndReason
import com.gigawerts.stoplocal.game.RoundInfo
import com.gigawerts.stoplocal.game.RoundResult
import com.gigawerts.stoplocal.game.THEME_COUNT
import com.gigawerts.stoplocal.game.Theme
import com.gigawerts.stoplocal.game.ThemeBreakdown
import org.json.JSONArray
import org.json.JSONObject

/** JSON messages exchanged over local TCP sockets and UDP discovery. One JSON object per line. */
object Protocol {
    const val TYPE_JOIN = "JOIN"
    const val TYPE_DRAFT = "DRAFT"
    const val TYPE_SUBMIT = "SUBMIT"
    const val TYPE_LEAVE = "LEAVE"
    const val TYPE_DISCOVER = "DISCOVER"
    const val TYPE_ROOM_INFO = "ROOM_INFO"
    const val TYPE_WELCOME = "WELCOME"
    const val TYPE_ROOM = "ROOM"
    const val TYPE_ROUND_STARTED = "ROUND_STARTED"
    const val TYPE_ROUND_ENDED = "ROUND_ENDED"
    const val TYPE_FINAL = "FINAL"
    const val TYPE_ERROR = "ERROR"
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

    fun roomMessage(phase: Phase, roomCode: String, players: List<Player>): JSONObject =
        JSONObject()
            .put("type", TYPE_ROOM)
            .put("code", roomCode)
            .put("phase", phase.name)
            .put("players", playersToJson(players))

    fun roundStartedMessage(info: RoundInfo): JSONObject =
        JSONObject()
            .put("type", TYPE_ROUND_STARTED)
            .put("round", info.roundNumber)
            .put("letter", info.letter)
            .put("durationMs", info.durationMs)
            .put("themes", themesToJson(info.themes))

    fun roundEndedMessage(result: RoundResult): JSONObject {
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
        return JSONObject()
            .put("type", TYPE_ROUND_ENDED)
            .put("round", result.roundNumber)
            .put("letter", result.letter)
            .put("reason", result.reason.name)
            .put("stopperId", result.stopperId ?: JSONObject.NULL)
            .put("stopperName", result.stopperName ?: JSONObject.NULL)
            .put("themes", themesToJson(result.themes))
            .put("breakdown", breakdown)
            .put("scores", scores)
    }

    fun finalMessage(ranking: List<Player>): JSONObject =
        JSONObject()
            .put("type", TYPE_FINAL)
            .put("ranking", playersToJson(ranking))

    fun errorMessage(message: String, fatal: Boolean = true): JSONObject =
        JSONObject()
            .put("type", TYPE_ERROR)
            .put("message", message)
            .put("fatal", fatal)

    fun roomClosedMessage(reason: String): JSONObject =
        JSONObject()
            .put("type", TYPE_ROOM_CLOSED)
            .put("reason", reason)

    // ---- Serialization helpers ----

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
        if (round <= 0 || letter.isBlank() || themes.size != THEME_COUNT) return null
        return RoundInfo(
            roundNumber = round,
            letter = letter,
            durationMs = json.optLong("durationMs", ROUND_DURATION_MS).coerceAtLeast(1_000L),
            themes = themes
        )
    }

    fun parseAnswers(json: JSONObject): List<String> {
        val array = json.optJSONArray("answers") ?: return List(THEME_COUNT) { "" }
        return List(THEME_COUNT) { index ->
            if (array.isNull(index)) "" else array.optString(index, "")
        }
    }

    fun parseSkipped(json: JSONObject): List<Boolean> {
        val array = json.optJSONArray("skipped") ?: return List(THEME_COUNT) { false }
        return List(THEME_COUNT) { index -> array.optBoolean(index, false) }
    }

    fun parseRoundResult(json: JSONObject): RoundResult? {
        val round = json.optInt("round", 0)
        val letter = json.optString("letter").uppercase().take(1)
        val themes = parseThemes(json.optJSONArray("themes"))
        if (round <= 0 || letter.isBlank() || themes.size != THEME_COUNT) return null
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
        if (breakdown.size != THEME_COUNT) return null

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

        return RoundResult(
            roundNumber = round,
            letter = letter,
            reason = reason,
            stopperId = stopperId,
            stopperName = stopperName,
            themes = themes,
            breakdown = breakdown.sortedBy { it.themeIndex },
            scores = scores
        )
    }
}
