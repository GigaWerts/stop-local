package com.gigawerts.stoplocal.game

import java.text.Normalizer
import java.util.Locale

/**
 * Pure round-scoring rules, kept free of Android imports so they can be unit tested on the JVM.
 *
 * Rules:
 * - skipped themes score 0;
 * - blank, one-letter or off-letter answers are invalid and score 0;
 * - a word used by the same player in two or more themes of the round is invalid in all of them (0);
 * - an answer vetoed by an opponent after the round scores 0;
 * - remaining valid answers that appear once score 10;
 * - remaining valid answers shared by two or more players score 5 each.
 * Accents, case and punctuation are ignored for letter, self-duplicate and opponent-duplicate checks
 * (Água == agua for letter A).
 */
object Scoring {
    const val POINTS_UNIQUE = 10
    const val POINTS_DUPLICATE = 5

    private val accents = Regex("\\p{M}+")
    private val spaces = Regex("\\s+")
    private val junk = Regex("[^\\p{L}\\p{N} ]+")

    private data class PendingEntry(
        val playerId: String,
        val text: String,
        val fixedStatus: AnswerStatus?,
        val key: String?
    )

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

    /**
     * Indices of themes where this player wrote the same word (ignoring accents, case and
     * punctuation) in more than one theme. Skipped and off-letter answers do not participate.
     */
    fun selfDuplicateIndices(
        answers: List<String>,
        skipped: List<Boolean>,
        letter: String
    ): Set<Int> {
        val groups = LinkedHashMap<String, MutableList<Int>>()
        for (index in answers.indices) {
            if (skipped.getOrElse(index) { false }) continue
            val text = sanitizeAnswer(answers[index])
            if (!isValidForLetter(text, letter)) continue
            val key = duplicateKey(text)
            if (key.isEmpty()) continue
            groups.getOrPut(key) { mutableListOf() }.add(index)
        }
        return groups.values.filter { it.size > 1 }.flatten().toSet()
    }

    fun scoreRound(
        roundNumber: Int,
        letter: String,
        reason: RoundEndReason,
        stopperId: String?,
        players: List<Player>,
        themes: List<Theme>,
        answersByPlayer: Map<String, List<String>>,
        skippedByPlayer: Map<String, List<Boolean>>,
        vetoes: List<Veto> = emptyList()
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

        val selfDuplicates: Map<String, Set<Int>> = players.associate { player ->
            val draft = drafts.getValue(player.id)
            player.id to selfDuplicateIndices(draft.answers, draft.skipped, letter)
        }
        val effectiveVetoes = vetoes.filter { it.byPlayerId != it.targetPlayerId }
        val vetoedTargets: Set<Pair<String, Int>> = effectiveVetoes
            .map { it.targetPlayerId to it.themeIndex }
            .toSet()

        val pointsByPlayer = players.associate { it.id to 0 }.toMutableMap()
        val breakdown = mutableListOf<ThemeBreakdown>()

        for (themeIndex in 0 until count) {
            val pending: List<PendingEntry> = players.map { player ->
                val draft = drafts.getValue(player.id)
                val skipped = draft.skipped[themeIndex]
                val text = draft.answers[themeIndex]
                when {
                    skipped -> PendingEntry(player.id, "", AnswerStatus.SKIPPED, null)
                    text.isBlank() -> PendingEntry(player.id, "", AnswerStatus.BLANK, null)
                    !isValidForLetter(text, letter) ->
                        PendingEntry(player.id, text, AnswerStatus.INVALID, null)
                    themeIndex in selfDuplicates.getValue(player.id) ->
                        PendingEntry(player.id, text, AnswerStatus.SELF_DUPLICATE, null)
                    (player.id to themeIndex) in vetoedTargets ->
                        PendingEntry(player.id, text, AnswerStatus.VETOED, null)
                    else -> PendingEntry(player.id, text, null, duplicateKey(text))
                }
            }
            val keyCounts = pending.mapNotNull { it.key }.groupingBy { it }.eachCount()

            val entries = pending.map { item ->
                val status: AnswerStatus
                val points: Int
                if (item.fixedStatus != null) {
                    status = item.fixedStatus
                    points = 0
                } else if ((keyCounts[item.key] ?: 0) > 1) {
                    status = AnswerStatus.DUPLICATE
                    points = POINTS_DUPLICATE
                } else {
                    status = AnswerStatus.UNIQUE
                    points = POINTS_UNIQUE
                }
                pointsByPlayer[item.playerId] = (pointsByPlayer[item.playerId] ?: 0) + points
                AnswerEntry(item.playerId, item.text, status, points)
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
            scores = scores,
            vetoes = effectiveVetoes
        )
    }
}
