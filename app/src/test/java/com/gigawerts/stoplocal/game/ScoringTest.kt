package com.gigawerts.stoplocal.game

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class ScoringTest {
    private val ana = Player("ana", "Ana", 0, isHost = true, score = 10)
    private val bia = Player("bia", "Bia", 1, isHost = false, score = 5)

    private val themes = listOf(
        Theme("name", "Nome", "x"),
        Theme("city", "Cidade", "x"),
        Theme("animal", "Animal", "x")
    )

    @Test
    fun letterAndValidityIgnoreAccentsCaseAndNeedTwoLetters() {
        assertTrue(Scoring.isValidForLetter("Água", "A"))
        assertTrue(Scoring.isValidForLetter("  água ", "a"))
        assertTrue(Scoring.isValidForLetter("ÇA", "C"))
        assertFalse(Scoring.isValidForLetter("A", "A"))
        assertFalse(Scoring.isValidForLetter("Casa", "R"))
        assertFalse(Scoring.isValidForLetter("   ", "A"))
        assertTrue(Scoring.matchesLetter("Á", "A"))
        assertFalse(Scoring.matchesLetter("Bola", "A"))
    }

    @Test
    fun uniqueDuplicateInvalidAndRoundTotals() {
        val result = Scoring.scoreRound(
            roundNumber = 1,
            letter = "C",
            reason = RoundEndReason.STOP,
            stopperId = ana.id,
            players = listOf(ana, bia),
            themes = themes,
            answersByPlayer = mapOf(
                ana.id to listOf("Carla", "Chile", "Cachorro"),
                bia.id to listOf("caio", "chile", "C")
            ),
            skippedByPlayer = emptyMap()
        )

        val theme0 = result.breakdown[0].entries.associateBy { it.playerId }
        assertEquals(AnswerStatus.UNIQUE, theme0.getValue(ana.id).status)
        assertEquals(10, theme0.getValue(ana.id).points)
        assertEquals(AnswerStatus.UNIQUE, theme0.getValue(bia.id).status)
        assertEquals(10, theme0.getValue(bia.id).points)

        val theme1 = result.breakdown[1].entries.associateBy { it.playerId }
        assertEquals(AnswerStatus.DUPLICATE, theme1.getValue(ana.id).status)
        assertEquals(AnswerStatus.DUPLICATE, theme1.getValue(bia.id).status)
        assertEquals(5, theme1.getValue(ana.id).points)
        assertEquals(5, theme1.getValue(bia.id).points)

        val theme2 = result.breakdown[2].entries.associateBy { it.playerId }
        assertEquals(AnswerStatus.UNIQUE, theme2.getValue(ana.id).status)
        assertEquals(10, theme2.getValue(ana.id).points)
        assertEquals(AnswerStatus.INVALID, theme2.getValue(bia.id).status)
        assertEquals("C", theme2.getValue(bia.id).text)
        assertEquals(0, theme2.getValue(bia.id).points)

        val scores = result.scores.associateBy { it.playerId }
        assertEquals(25, scores.getValue(ana.id).roundPoints)
        assertEquals(35, scores.getValue(ana.id).totalScore)
        assertEquals(15, scores.getValue(bia.id).roundPoints)
        assertEquals(20, scores.getValue(bia.id).totalScore)
        assertEquals("Ana", result.scores.first().name)
        assertEquals("Ana", result.stopperName)
        assertEquals(RoundEndReason.STOP, result.reason)
    }

    @Test
    fun skippedAndBlankAnswersScoreZero() {
        val result = Scoring.scoreRound(
            roundNumber = 2,
            letter = "A",
            reason = RoundEndReason.TIME,
            stopperId = null,
            players = listOf(ana),
            themes = themes,
            answersByPlayer = mapOf(ana.id to listOf("Água", "", "Casa")),
            skippedByPlayer = mapOf(ana.id to listOf(true, false, false))
        )
        val entries = result.breakdown.map { it.entries.single() }
        assertEquals(AnswerStatus.SKIPPED, entries[0].status)
        assertEquals("", entries[0].text)
        assertEquals(0, entries[0].points)
        assertEquals(AnswerStatus.BLANK, entries[1].status)
        assertEquals(0, entries[1].points)
        assertEquals(AnswerStatus.INVALID, entries[2].status)
        assertEquals("Casa", entries[2].text)
        assertEquals(0, entries[2].points)
        assertEquals(0, result.scores.single().roundPoints)
        assertNull(result.stopperId)
        assertNull(result.stopperName)
        assertEquals(RoundEndReason.TIME, result.reason)
    }

    @Test
    fun duplicateCheckIgnoresAccentsCaseAndPunctuation() {
        val result = Scoring.scoreRound(
            roundNumber = 1,
            letter = "A",
            reason = RoundEndReason.TIME,
            stopperId = null,
            players = listOf(ana, bia),
            themes = listOf(themes[0]),
            answersByPlayer = mapOf(
                ana.id to listOf("Água!"),
                bia.id to listOf("agua")
            ),
            skippedByPlayer = emptyMap()
        )
        val entries = result.breakdown.single().entries
        assertTrue(entries.all { it.status == AnswerStatus.DUPLICATE })
        assertTrue(entries.all { it.points == 5 })
    }

    @Test
    fun missingDraftArraysAreTreatedAsBlank() {
        val result = Scoring.scoreRound(
            roundNumber = 1,
            letter = "R",
            reason = RoundEndReason.TIME,
            stopperId = null,
            players = listOf(ana, bia),
            themes = themes,
            answersByPlayer = mapOf(ana.id to listOf("Rita", "Roma", "Rato")),
            skippedByPlayer = emptyMap()
        )
        val biaEntries = result.breakdown.map { theme ->
            theme.entries.first { it.playerId == bia.id }
        }
        assertTrue(biaEntries.all { it.status == AnswerStatus.BLANK })
        assertEquals(30, result.scores.first { it.playerId == ana.id }.roundPoints)
        assertEquals(0, result.scores.first { it.playerId == bia.id }.roundPoints)
    }

    @Test
    fun rankingSharesPlacesOnTies() {
        val players = listOf(
            Player("a", "Ana", 0, true, score = 30),
            Player("b", "Bia", 1, false, score = 30),
            Player("c", "Caio", 2, false, score = 20),
            Player("d", "Duda", 3, false, score = 10)
        )
        val ranks = rankedPlayers(players).map { (rank, player) -> rank to player.name }
        assertEquals(listOf(1 to "Ana", 1 to "Bia", 3 to "Caio", 4 to "Duda"), ranks)
    }
}
