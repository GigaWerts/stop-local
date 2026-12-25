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
    val finalRanking: List<Player> = emptyList()
) {
    val isHost: Boolean get() = role == Role.HOST
    val themeCount: Int get() = themes.size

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

    val canSubmit: Boolean
        get() = phase == Phase.PLAYING && !submitted && themes.isNotEmpty() && handledCount >= themes.size
}
