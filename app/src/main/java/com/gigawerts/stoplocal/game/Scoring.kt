package com.gigawerts.stoplocal.game

import java.text.Normalizer
import java.util.Locale

/**
 * Pure round-scoring rules, kept free of Android imports so they can be unit tested on the JVM.
 *
 * Rules:
 * - skipped themes score 0;
 * - blank, one-letter or off-letter answers are invalid and score 0;
 * - valid answers that appear once score 10;
 * - valid answers shared by two or more players score 5 each.
 * Accents and case are ignored for letter and duplicate checks (Água == agua for letter A).
 */
object Scoring {
    const val POINTS_UNIQUE = 10
    const val POINTS_DUPLICATE = 5

    private val accents = Regex("\\p{M}+")
    private val spaces = Regex("\\s+")
    private val junk = Regex("[^\\p{L}\\p{N} ]+")

    fun normalize(value: String): String {
        val decomposed = Normalizer.normalize(value.trim(), Normalizer.Form.NFD)
        return decomposed
            .replace(accents, "")
            .lowercase(Locale.ROOT)
            .replace(spaces, " ")
            .trim()
    }

    /** Key used to detect repeated answers; punctuation is ignored as well. */
    fun duplicateKey(value: String): String = normalize(value).replace(junk, "").trim()

    fun matchesLetter(value: String, letter: String): Boolean {
        val normalized = normalize(value)
        return normalized.isNotEmpty() &&
            normalized.take(1).equals(letter.trim().lowercase(Locale.ROOT), ignoreCase = true)
    }

    fun isValidForLetter(value: String, letter: String): Boolean =
        normalize(value).length >= 2 && matchesLetter(value, letter)

    fun scoreRound(
        roundNumber: Int,
        letter: String,
        reason: RoundEndReason,
        stopperId: String?,
        players: List<Player>,
        themes: List<Theme>,
        answersByPlayer: Map<String, List<String>>,
        skippedByPlayer: Map<String, List<Boolean>>
    ): RoundResult {
        val count = themes.size
        val drafts: Map<String, Draft> = players.associate { player ->
            val answers = (answersByPlayer[player.id] ?: emptyList())
                .map { sanitizeAnswer(it) }
                .let { if (it.size >= count) it.take(count) else it + List(count - it.size) { "" } }
            val skipped = (skippedByPlayer[player.id] ?: emptyList())
                .let { if (it.size >= count) it.take(count) else it + List(count - it.size) { false } }
            player.id to Draft(answers, skipped)
        }

        val pointsByPlayer = players.associate { it.id to 0 }.toMutableMap()
        val breakdown = mutableListOf<ThemeBreakdown>()

        for (themeIndex in 0 until count) {
            // First pass: candidate keys for valid answers in this theme.
            val keys = mutableMapOf<String, String>()
            val validByPlayer = mutableMapOf<String, Boolean>()
            for (player in players) {
                val draft = drafts.getValue(player.id)
                val skipped = draft.skipped[themeIndex]
                val text = draft.answers[themeIndex]
                val valid = !skipped && isValidForLetter(text, letter)
                validByPlayer[player.id] = valid
                if (valid) keys[player.id] = duplicateKey(text)
            }
            val keyCounts = keys.values.groupingBy { it }.eachCount()

            val entries = players.map { player ->
                val draft = drafts.getValue(player.id)
                val skipped = draft.skipped[themeIndex]
                val text = draft.answers[themeIndex]
                val entry = when {
                    skipped -> AnswerEntry(player.id, "", AnswerStatus.SKIPPED, 0)
                    text.isBlank() -> AnswerEntry(player.id, "", AnswerStatus.BLANK, 0)
                    validByPlayer[player.id] != true -> AnswerEntry(player.id, text, AnswerStatus.INVALID, 0)
                    (keyCounts[keys[player.id]] ?: 0) > 1 ->
                        AnswerEntry(player.id, text, AnswerStatus.DUPLICATE, POINTS_DUPLICATE)
                    else -> AnswerEntry(player.id, text, AnswerStatus.UNIQUE, POINTS_UNIQUE)
                }
                pointsByPlayer[player.id] = (pointsByPlayer[player.id] ?: 0) + entry.points
                entry
            }
            breakdown.add(ThemeBreakdown(themeIndex, entries))
        }

        val scores = players.map { player ->
            val roundPoints = pointsByPlayer[player.id] ?: 0
            PlayerScore(
                playerId = player.id,
                name = player.name,
                colorIndex = player.colorIndex,
                isHost = player.isHost,
                roundPoints = roundPoints,
                totalScore = player.score + roundPoints
            )
        }.sortedWith(
            compareByDescending<PlayerScore> { it.totalScore }
                .thenBy { it.name.lowercase(Locale.ROOT) }
        )

        val stopperName = stopperId?.let { id -> players.firstOrNull { it.id == id }?.name }
        return RoundResult(
            roundNumber = roundNumber,
            letter = letter,
            reason = reason,
            stopperId = stopperId,
            stopperName = stopperName,
            themes = themes,
            breakdown = breakdown,
            scores = scores
        )
    }
}
