package com.gigawerts.stoplocal.game

/** Everything the Compose UI needs to render any screen. */
data class AppUiState(
    val phase: Phase = Phase.HOME,
    val role: Role = Role.NONE,
    val playerName: String = "",
    val busy: Boolean = false,
    val homeError: String? = null,

    // Join screen
    val manualAddress: String = "",
    val manualCode: String = "",
    val joinRooms: List<DiscoveredRoom> = emptyList(),
    val joinScanning: Boolean = false,
    val joinError: String? = null,
    val connecting: Boolean = false,

    // Room
    val myId: String = "",
    val roomCode: String = "",
    val hostAddresses: List<String> = emptyList(),
    val port: Int = DEFAULT_PORT,
    val players: List<Player> = emptyList(),
    val configuredDurationMs: Long = ROUND_DURATION_MS,
    val activeThemeIds: List<String> = THEMES.map { it.id },
    val totalRounds: Int = 0,

    // Current / last round
    val roundNumber: Int = 0,
    val letter: String = "",
    val themes: List<Theme> = THEMES,
    val durationMs: Long = ROUND_DURATION_MS,
    val roundStartedAtElapsed: Long = 0L,
    val answers: List<String> = List(THEME_COUNT) { "" },
    val skipped: List<Boolean> = List(THEME_COUNT) { false },
    val submitted: Boolean = false,
    val results: RoundResult? = null,
    val finalRanking: List<Player> = emptyList(),

    // Veto phase
    val vetoBase: RoundResult? = null,
    val vetoPendingIds: List<String> = emptyList(),
    val vetoConfirmed: Boolean = false,
    val vetoSelection: VetoSelection? = null
) {
    val isHost: Boolean get() = role == Role.HOST
    val themeCount: Int get() = themes.size

    /** Themes enabled by the host, always in the canonical order. */
    val activeThemes: List<Theme>
        get() = THEMES.filter { it.id in activeThemeIds }

    val handledCount: Int
        get() = themes.indices.count { index ->
            skipped.getOrElse(index) { false } || answers.getOrElse(index) { "" }.isNotBlank()
        }

    val filledCount: Int
        get() = themes.indices.count { index ->
            !skipped.getOrElse(index) { false } && answers.getOrElse(index) { "" }.isNotBlank()
        }

    val skippedCount: Int
        get() = themes.indices.count { index -> skipped.getOrElse(index) { false } }

    val pendingCount: Int get() = (themes.size - handledCount).coerceAtLeast(0)

    /** Themes where this player repeated the same word in another theme of the current round. */
    val selfDuplicateIndices: Set<Int>
        get() = if (phase == Phase.PLAYING && themes.isNotEmpty()) {
            Scoring.selfDuplicateIndices(answers, skipped, letter)
        } else {
            emptySet()
        }

    val hasSelfDuplicates: Boolean
        get() = phase == Phase.PLAYING && selfDuplicateIndices.isNotEmpty()

    val canSubmit: Boolean
        get() = phase == Phase.PLAYING && !submitted && themes.isNotEmpty() &&
            handledCount >= themes.size && selfDuplicateIndices.isEmpty()

    val isLastRound: Boolean
        get() = totalRounds > 0 && roundNumber >= totalRounds
}
