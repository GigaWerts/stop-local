# Stop Local

A local-multiplayer **Stop / Adedonha** word game for Android. One phone hosts a room, friends join over the same Wi-Fi network or mobile hotspot, and every round races through a configurable set of themes with one letter and a countdown. The first player to submit all themes stops the round for everyone; then each player can veto one opponent word before the score is calculated.

No internet server, no account and no sign-up: the whole match travels directly between the phones on the local network. The app UI is in Brazilian Portuguese.

> **Status:** playable prototype `v0.2.0`. Protocol version `2` — all phones must use the same app version.

## Download the APK

[![Latest release](https://img.shields.io/badge/GitHub%20Releases-v0.2.0-FF5A5F)](https://github.com/GigaWerts/stop-local/releases/latest)

- **Release page:** https://github.com/GigaWerts/stop-local/releases/latest
- **Direct APK (v0.2.0):** https://github.com/GigaWerts/stop-local/releases/download/v0.2.0/stop-local-0.2.0.apk

The APK is attached to the GitHub Release (it is not committed to the repository). It requires Android 8.0 (API 26) or newer. Prototype builds are signed with the local debug keystore so they can be installed directly; see [Install and build](#install-and-build).

<p align="center">
  <img src="docs/screenshots/01-home.png" width="190" alt="Home screen">
  &nbsp;
  <img src="docs/screenshots/04-settings.png" width="190" alt="Host configuring round time, themes and match length">
  &nbsp;
  <img src="docs/screenshots/08-veto.png" width="190" alt="Veto phase with answer sheet and veto action">
  &nbsp;
  <img src="docs/screenshots/10-results.png" width="190" alt="Round results with vetoes applied">
</p>

## What is new in v0.2.0

- **Room settings (host, in the lobby):**
  - **Round time:** 30s, 45s, 60s, 90s (default), 120s or 180s.
  - **Themes:** toggle any of the 10 themes on or off (at least 1 must stay active; all 10 are on by default).
  - **Match length:** unlimited rounds (default) or a fixed match of 3, 5 or 8 rounds. In the fixed mode the last round replaces *Próxima rodada* with *Ver ranking final*. The third setting was added to cover the repeated “tempo” in the request; it is easy to change if another setting was intended.
  - Settings are editable while the room is in the lobby, are broadcast live to guests, and are kept when the host taps *Jogar novamente*.
- **No repeated word by the same player in a round:** if a player writes the same word (ignoring accents, case and punctuation) in two themes, both fields show *“Você já usou esta palavra em outro tema”* and submission is blocked until one of them is changed. The server enforces the same rule and rejects a repeated submission with a clear message. If the round ends by time or by an opponent's STOP while duplicates remain, all occurrences score **0**.
- **Veto phase after every round:** before scoring, all players see the provisional answer sheet and may veto **one opponent word** (or continue without vetoing). A vetoed answer scores **0** for its owner and the whole round is recalculated, so an opponent's repeated answer can become unique (+10). Each player confirms their choice; when everyone confirms, the result is shown automatically. The host can also tap *Concluir vetos agora* after confirming their own choice, so an absent guest cannot stall the game. Guests who disconnect simply forfeit their veto.
- **Results review improvements:** vetoed answers appear crossed out with *“Vetada por …”* and a *vetada* badge; self-repeated answers show *“Mesma palavra usada em outro tema”* and a *repetiu 2x* badge; the round header shows *1 VETO* / *N VETOS*.
- **Distribution:** signed release APK published on GitHub Releases.

## What is in this prototype

- **One room per host at a time**, with a 4-digit room code and up to **8 players**.
- **Local connection only**: TCP room server on port `8989` plus UDP LAN discovery on port `8988`. There is no external backend and no telemetry.
- **Two ways to join**: nearby rooms appear automatically on the same network, or a guest can type the host's IP and room code.
- **10 available themes**: name, city or country, food or drink, animal, object, color, movie or series, brand, job, and body part. The host chooses which ones are active for the match.
- **Write or skip**: every active theme has a text field and a one-tap *Pular* (skip) with *Desfazer* (undo). Players can also leave a theme blank.
- **STOP race**: the first player who fills or skips all active themes and submits ends the round immediately for everyone. Drafts are synced as players type, so answers already written by the other players up to that moment still count.
- **Configurable countdown** as a fallback if nobody stops the round.
- **Veto phase** with one opponent-word veto per player.
- **Automatic scoring**: unique valid answer = **10 pts**, repeated answer = **5 pts**, invalid / self-repeated / vetoed / blank / skipped = **0 pts**.
- **Round review**: scoreboard plus every player's answer per theme, with badges for valid, repeated, vetoed, self-repeated, invalid, blank and skipped answers.
- **Final ranking, play again, and room closing**: the host can play the next round (or see the final ranking at the end of a fixed match), play a fresh match with the same players and settings, or close the room. Guests can leave at any time and are warned when leaving mid-round or mid-veto.
- **Solo test mode**: a host alone can start a round to try the themes; the button is labelled *Jogar sozinho para testar*. The solo host still confirms the veto step (with no opponent words to veto).
- **Playful native UI**: Jetpack Compose, Material 3, custom stop-sign logo, warm cream/coral/yellow palette, avatar colors, and responsive layouts for small screens and keyboards.

<p align="center">
  <img src="docs/screenshots/03-lobby-guest.png" width="170" alt="Guest lobby showing the host settings">
  &nbsp;
  <img src="docs/screenshots/07-self-duplicate.png" width="170" alt="Repeated word blocked inside the round">
  &nbsp;
  <img src="docs/screenshots/09-veto-waiting.png" width="170" alt="Waiting for the other players to confirm their vetoes">
  &nbsp;
  <img src="docs/screenshots/11-final.png" width="170" alt="Final ranking of a three-round match">
</p>

Other screenshots: [join screen](docs/screenshots/02-join-room.png), [round with themes](docs/screenshots/05-game.png), [typing with keyboard](docs/screenshots/06-game-typing.png).

## How to play

1. Install the same APK version on every phone that will play (Android 8.0 / API 26 or newer).
2. Connect all phones to the **same Wi-Fi network**, or turn on the host phone's **mobile hotspot** and connect the guests to it.
3. On the host phone: type your name and tap **Criar uma sala**. Read the 4-digit code and local IP. Optionally tap **Editar** under *Configurações* to choose the round time, active themes and match length.
4. On the other phones: type a name and tap **Entrar em uma sala**. The room should appear under *Salas por perto*; if it does not, type the host IP and the 4-digit code under *Entrar pelo IP*.
5. The host taps **Começar rodada**. A letter is drawn (K, W and Y are left out because they are very hard in Portuguese) and all players receive the same active themes and the configured timer.
6. For each theme, type a word starting with the round letter or tap **Pular**. Pressing *Próximo* on the keyboard jumps to the next theme. **Do not use the same word in two themes of the same round** — the fields warn you and the submit button stays blocked until the repetition is fixed.
7. When all themes are filled or skipped (and no word is repeated by you), tap **Enviar respostas e parar!**. The first submission ends the round; if nobody submits, the timer ends it.
8. **Veto phase:** all answers are shown with their provisional status. Select at most one opponent word with **Vetar** and confirm, or tap **Continuar sem vetar**. The result is calculated as soon as everyone confirms. After confirming, the host can use **Concluir vetos agora** to finish with the vetoes already confirmed (guests who have not confirmed forfeit their veto).
9. On the results screen, the host taps **Próxima rodada** (or **Ver ranking final** after the last round of a fixed match, or **Encerrar** to stop early). On the final screen, **Jogar novamente** starts a new match in the same room with the same settings and zeroed scores.

### Scoring rules

- An answer is valid when it has **2 letters or more** and starts with the round letter.
- Accents, case and punctuation are ignored for validity and duplicate checks: `Água`, `agua` and `ÁGUA!` are treated as the same answer for letter **A**.
- **Same player, same round:** if a player uses the same word in two or more themes, every occurrence is invalid and scores **0**.
- **Opponent veto:** a vetoed answer scores **0**; it is removed from the duplicate count and the round is recalculated. Only answers that would otherwise score points (valid and not self-repeated) can be vetoed, and a player cannot veto their own answer.
- A remaining valid answer given by only one player scores **10 points**.
- A remaining valid answer given by two or more players scores **5 points** for each of them.
- Skipped, blank, one-letter or off-letter answers score **0 points**.
- Scores accumulate across rounds until the host ends the game or the configured number of rounds is reached; ties share the same rank.

## Install and build

The release APK is published on the [GitHub Releases page](https://github.com/GigaWerts/stop-local/releases/latest). To build it locally you need JDK 17 or newer and the Android SDK with API 34 and build-tools installed.

```bash
export JAVA_HOME=/usr/lib/jvm/java-21-openjdk-amd64   # any JDK 17+ works
echo "sdk.dir=$HOME/Android/Sdk" > local.properties

# Debug build
./gradlew testDebugUnitTest assembleDebug

# Release build (signed with the local debug keystore for prototype distribution)
./gradlew testDebugUnitTest assembleRelease
```

Outputs:

```text
app/build/outputs/apk/debug/app-debug.apk       # debug build
app/build/outputs/apk/release/app-release.apk   # release build (~10 MB)
```

Install on a USB-connected phone:

```bash
adb install -r app/build/outputs/apk/release/app-release.apk
```

The build uses Gradle 8.7 (wrapper included), Android Gradle Plugin 8.5.2, Kotlin 1.9.24, Jetpack Compose BOM 2024.06.00 and Material 3. `minSdk` is 26, `compileSdk`/`targetSdk` are 34, `versionCode` is 2 and `versionName` is `0.2.0`.

> **About the release signature:** the prototype release build reuses the local Android debug keystore so the GitHub Release asset is installable without shipping a private release key. This is acceptable for a hobby prototype; a production release should use its own protected keystore and Play App Signing.

## How it works

```text
Phone A (host)                                      Phone B/C (guests)
┌─────────────────────────────────────┐             ┌──────────────────────────────┐
│ GameController (main thread)        │             │ GameController (main thread) │
│   └── RoomServer                    │             │   └── RoomClient             │
│        ├── single-thread engine     │             │        ├── reader thread     │
│        ├── TCP server :8989 ◄───────┼── Wi-Fi ────┼──────── ordered writer      │
│        └── UDP discovery :8988 ◄────┼── LAN ──────┼──────── RoomDiscovery       │
│            (one room, max 8)        │             │            (UDP broadcast)   │
└─────────────────────────────────────┘             └──────────────────────────────┘
```

- **`net/RoomServer.kt`** — owns exactly one room. A single engine thread processes host actions and client messages in order, so drafts, submissions, vetoes, settings and the round timer never race. Each guest socket has a reader thread that only parses lines and posts work to the engine.
- **`net/RoomClient.kt`** — guest TCP client. The join handshake runs on the client thread; all later writes (drafts, submission, veto, leave) go through a dedicated ordered writer thread, which keeps the Android main thread free of network I/O.
- **`net/RoomDiscovery.kt`** — guest-side UDP broadcast scanner that builds the live list of nearby joinable rooms.
- **`net/Protocol.kt`** — newline-delimited JSON messages (`JOIN`, `DRAFT`, `SUBMIT`, `VETO`, `ROOM`, `ROUND_STARTED`, `VETO_STARTED`, `VETO_UPDATE`, `ROUND_ENDED`, `SUBMIT_REJECTED`, `FINAL`, `ROOM_CLOSED`, …). `ROOM` carries the host settings; `VETO_STARTED` carries the provisional answer sheet and the pending player ids.
- **`game/Scoring.kt`** — pure Kotlin scoring and normalization rules, independent of Android so they can be unit tested on the JVM. It handles self-duplicates, vetoes and cross-player duplicates.
- **`GameController.kt`** — application-scoped session state exposed as a `StateFlow`; serializes all UI state changes on the main thread and posts room/socket events back to it. Host settings and veto actions are validated again by the room engine.
- **`ui/`** — Compose screens for home, join, lobby (with settings), round, veto, results and final ranking, with shared components and the `StopTheme` design system.

### Round lifecycle

```text
LOBBY ──(host starts, settings applied)──▶ PLAYING ──(first valid SUBMIT or timer)──▶ VETO
  ▲                                                                                   │
  │                                                         (all confirm or host finalizes)
  │                                                                                   ▼
  └──(play again after FINAL)── FINAL ◀──(host ends / fixed rounds done)── RESULTS ◀──┘
```

- A `SUBMIT` containing a self-repeated word is rejected by the server (`SUBMIT_REJECTED`) and does not end the round.
- During `VETO`, the server keeps a provisional sheet built without vetoes. A veto may target only another player's provisional valid answer (`UNIQUE` or `DUPLICATE`); invalid targets get a non-fatal error. The final score is computed with `Scoring.scoreRound(..., vetoes = …)` when the veto phase closes.
- A guest who disconnects during `VETO` is removed from the pending list; if they had already confirmed a veto it still counts, and if they were the last pending player the result is finalized immediately.

### Protocol and ports

| Port | Protocol | Purpose |
| --- | --- | --- |
| `8989/TCP` | Newline-delimited JSON | Room server: join handshake, draft sync, submissions, vetoes, round/result broadcasts. |
| `8988/UDP` | `DISCOVER` / `ROOM_INFO` JSON | Guests broadcast `DISCOVER`; the host answers with room code, host name, player count and TCP port. |

The host binds TCP `8989` and UDP `8988` on all interfaces. Discovery is a convenience only: manual IP + code entry uses the same TCP server. If the network blocks broadcast or peer-to-peer traffic (some public Wi-Fi networks enable client isolation), use the host's mobile hotspot.

The app declares only normal network permissions (`INTERNET`, `ACCESS_NETWORK_STATE`, `ACCESS_WIFI_STATE`, `CHANGE_WIFI_MULTICAST_STATE`); there are no runtime permission prompts.

## Tested in this prototype

- **Unit tests:** 9 JVM tests cover accent/case handling, validity rules, unique/duplicate/invalid/blank/skipped scoring, round totals, missing drafts, self-duplicate words across themes, veto scoring and duplicate recalculation, single-theme rounds and tie ranking (`./gradlew testDebugUnitTest`).
- **Two-app end-to-end on Android 14 emulators (release APK):** host emulator + guest emulator connected through `adb forward tcp:8989 tcp:8989` and manual IP + code. Passed a full match with **120s / 4 active themes / 3 rounds**:
  - host edits settings and the guest receives the updated summary;
  - host tries to use the same word in two themes: fields warn and the button becomes *Corrija as palavras repetidas*; after fixing one field the submission unlocks;
  - host submits first, both enter the veto screen; host vetoes the guest's word, guest vetoes the host's word; after both confirm, results show *2 VETOS*, both vetoed answers crossed out with *Vetada por …*, and scores recalculated to 15 × 15;
  - round 2: guest stops the round, host vetoes one word and uses *Concluir vetos agora* while the guest is still pending; the guest's pending veto is forfeited and results show *1 VETO* (guest 45 pts, host 15 pts);
  - round 3 (last): host skips all themes and passes the veto; results show *Ver ranking final*; final ranking shows the champion with 3 rounds; *Jogar novamente* returns both to the lobby with 120s / 4 themes / 3 rounds preserved.
- **Configured timer:** a separate 30s round was left untouched until timeout; both apps moved to the veto screen with *TEMPO!*, the host passed the veto, and the result screen showed *TEMPO!* with +0 points.
- **Server-side protocol checks (Python client against the host emulator):** a guest `SUBMIT` repeating a word across themes was rejected with a non-fatal error and the round stayed in progress; a self-veto and a veto on a blank answer were refused; a valid non-veto confirmation and the host's confirmation closed the round and produced the expected scores.
- **Physical phone:** the v0.1.0 prototype was tested on a Samsung Galaxy A12 / SM-A127M on Android 14 over USB (room creation, lobby, typing, skipping, STOP, timer, invalid/duplicate badges, results, ranking, play again, closing the room). The v0.2.0 release APK was installed on the phone; the phone was PIN-locked during the update session, so the new features above were exercised on the two emulators instead.
- **LAN discovery:** the host's UDP responder was verified from another computer on the same network; the guest scanner uses the same reply format. Two physical phones discovering each other over Wi-Fi was not available in this test setup, so manual IP entry remains the fallback.

### Known limitations / next steps

- Validation is automatic and rule-based. There is no semantic check that “Recife” is really a city; a veto is a strategic/trust action that can remove any provisional-scoring opponent word, whether it looks valid or not.
- There is no timer inside the veto phase. It ends when all players confirm or when the host taps *Concluir vetos agora* after confirming their own choice.
- Each host can create one room at a time; there is no multi-room lobby or room list on the host.
- Reconnection after a drop is not implemented. A guest who drops during a round keeps their already-synced answers for that round and returns to the home screen; a guest who drops during the veto phase forfeits their pending veto.
- The room code is a convenience check, not strong authentication, and traffic is plain TCP on the local network. Play with people you trust on a network you control.
- Protocol version `2` is incompatible with the first prototype (`v0.1.0`); every phone must install the same release.
- The release APK is signed with the local debug keystore for prototype distribution (see [Install and build](#install-and-build)).
- Possible follow-ups: semantic voting instead of free vetoes, a veto timer, configurable letters, QR-code invites, sound and haptics, round history, and reconnect support.

## Project layout

```text
stop-local/
├── app/
│   ├── build.gradle.kts
│   └── src/
│       ├── main/java/com/gigawerts/stoplocal/
│       │   ├── GameController.kt        # session state, settings, veto orchestration
│       │   ├── MainActivity.kt
│       │   ├── StopApplication.kt
│       │   ├── game/                    # models, themes, pure scoring
│       │   ├── net/                     # protocol v2, server, client, discovery, LAN utils
│       │   └── ui/                      # Compose theme, components and screens
│       ├── main/res/                    # manifest resources, adaptive launcher icon
│       └── test/java/.../ScoringTest.kt # 9 JVM tests
├── docs/screenshots/                    # screenshots used in this README
├── gradle/wrapper/                      # Gradle 8.7 wrapper
├── build.gradle.kts
├── settings.gradle.kts
└── README.md
```

## Créditos

- Inspiração / obra original: o jogo de palavras tradicionalmente conhecido como **Stop** (ou Adedonha), de domínio público; nenhum código, arte ou material de terceiros foi copiado.
- Engine / bibliotecas: **Kotlin** (Apache 2.0, https://kotlinlang.org), **AndroidX / Jetpack Compose** (Apache 2.0, https://developer.android.com/jetpack/androidx), **Material Design 3 / Material Icons** (Apache 2.0, https://m3.material.io).
- Assets: arte, ícone adaptativo, formas e ilustrações foram desenhados no próprio projeto com Compose/Android Vector Drawables. Emojis são renderizados pela fonte de emojis do sistema Android.
- Marcas, personagens e demais propriedades intelectuais eventualmente citadas pertencem aos respectivos titulares; este projeto não possui vínculo nem endosso deles.

## Aviso de uso

Projeto de **uso pessoal, sem fins comerciais**. Não é destinado a venda, revenda ou distribuição comercial.

## Uso de IA

Parte deste projeto foi criada, revisada ou documentada com auxílio de ferramentas de IA, incluindo o **OpenCode**.
