package com.gigawerts.stoplocal.game

const val PROTOCOL_VERSION = 2
const val DEFAULT_PORT = 8989
const val DISCOVERY_PORT = 8988
const val MAX_PLAYERS = 8
const val MAX_ANSWER_LENGTH = 40
const val MAX_NAME_LENGTH = 16
const val ROUND_DURATION_MS = 90_000L
const val THEME_COUNT = 10

/** Host-selectable round durations. */
val ALLOWED_DURATIONS: List<Long> = listOf(30_000L, 45_000L, 60_000L, 90_000L, 120_000L, 180_000L)

/** Host-selectable match lengths. 0 means unlimited rounds. */
val ALLOWED_TOTAL_ROUNDS: List<Int> = listOf(0, 3, 5, 8)
const val MAX_TOTAL_ROUNDS = 20

/** Letters used for rounds. K, W and Y are left out because they are very hard in Portuguese. */
const val LETTER_POOL = "ABCDEFGHIJLMNOPQRSTUVXZ"

enum class Phase { HOME, JOIN, LOBBY, PLAYING, VETO, RESULTS, FINAL }
enum class Role { NONE, HOST, GUEST }

data class Theme(
    val id: String,
    val title: String,
    val emoji: String
)

/** The ten themes shown in every round, in this order. */
val THEMES: List<Theme> = listOf(
    Theme("name", "Nome de pessoa", "🧑"),
    Theme("city", "Cidade ou país", "🌍"),
    Theme("food", "Comida ou bebida", "🍕"),
    Theme("animal", "Animal", "🐾"),
    Theme("object", "Objeto", "🎒"),
    Theme("color", "Cor", "🎨"),
    Theme("screen", "Filme ou série", "🎬"),
    Theme("brand", "Marca", "🏷️"),
    Theme("job", "Profissão", "🛠️"),
    Theme("body", "Parte do corpo", "🖐️")
)

data class Player(
    val id: String,
    val name: String,
    val colorIndex: Int,
    val isHost: Boolean,
    val connected: Boolean = true,
    val score: Int = 0
)

data class RoundInfo(
    val roundNumber: Int,
    val letter: String,
    val durationMs: Long,
    val themes: List<Theme>
)

enum class AnswerStatus {
    UNIQUE,
    DUPLICATE,
    INVALID,
    BLANK,
    SKIPPED,
    /** The same player used this word in another theme of the same round. */
    SELF_DUPLICATE,
    /** An opponent vetoed this answer after the round ended. */
    VETOED
}

enum class RoundEndReason { STOP, TIME }

data class AnswerEntry(
    val playerId: String,
    val text: String,
    val status: AnswerStatus,
    val points: Int
)

/** Only answers that would currently score points can be vetoed. */
fun AnswerEntry.isVetoCandidate(): Boolean =
    status == AnswerStatus.UNIQUE || status == AnswerStatus.DUPLICATE

data class Veto(
    val byPlayerId: String,
    val targetPlayerId: String,
    val themeIndex: Int
)

/** A host-configurable room setup; 0 total rounds means the host ends the match manually. */
data class RoomSettings(
    val durationMs: Long = ROUND_DURATION_MS,
    val themeIds: List<String> = THEMES.map { it.id },
    val totalRounds: Int = 0
)

/** A veto picked locally by this player, before it is confirmed. */
data class VetoSelection(
    val targetPlayerId: String,
    val themeIndex: Int
)

data class ThemeBreakdown(
    val themeIndex: Int,
    val entries: List<AnswerEntry>
)

data class PlayerScore(
    val playerId: String,
    val name: String,
    val colorIndex: Int,
    val isHost: Boolean,
    val roundPoints: Int,
    val totalScore: Int
)

data class RoundResult(
    val roundNumber: Int,
    val letter: String,
    val reason: RoundEndReason,
    val stopperId: String?,
    val stopperName: String?,
    val themes: List<Theme>,
    val breakdown: List<ThemeBreakdown>,
    val scores: List<PlayerScore>,
    val vetoes: List<Veto> = emptyList()
)

data class Draft(
    val answers: List<String> = List(THEME_COUNT) { "" },
    val skipped: List<Boolean> = List(THEME_COUNT) { false }
)

data class DiscoveredRoom(
    val code: String,
    val hostName: String,
    val address: String,
    val port: Int,
    val playerCount: Int,
    val maxPlayers: Int,
    val lastSeen: Long = 0L
)

/** Competition ranking: ties share a rank and the next rank is skipped (1, 1, 3...). */
fun rankedPlayers(players: List<Player>): List<Pair<Int, Player>> {
    val sorted = players.sortedWith(
        compareByDescending<Player> { it.score }.thenBy { it.name.lowercase() }
    )
    val result = mutableListOf<Pair<Int, Player>>()
    var previousScore: Int? = null
    var previousRank = 0
    sorted.forEachIndexed { index, player ->
        val rank = if (previousScore == player.score) previousRank else index + 1
        result.add(rank to player)
        previousScore = player.score
        previousRank = rank
    }
    return result
}

fun sanitizePlayerName(raw: String): String =
    raw.replace(Regex("[\\p{Cntrl}]+"), " ")
        .replace(Regex("\\s+"), " ")
        .trim()
        .take(MAX_NAME_LENGTH)

fun sanitizeAnswer(raw: String): String =
    raw.replace(Regex("[\\p{Cntrl}]+"), " ")
        .trim()
        .take(MAX_ANSWER_LENGTH)

fun initialsFor(name: String): String {
    val words = name.trim().split(Regex("\\s+")).filter { it.isNotEmpty() }
    return when {
        words.isEmpty() -> "?"
        words.size == 1 -> words[0].take(2).uppercase()
        else -> (words[0].take(1) + words[1].take(1)).uppercase()
    }
}
