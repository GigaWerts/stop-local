# Stop Local

A local-multiplayer **Stop / Adedonha** word game for Android. One phone hosts a room, friends join over the same Wi-Fi network or mobile hotspot, and every round races through **10 themes** with one letter and a 90-second countdown. The first player to submit all themes stops the round for everyone.

No internet server, no account and no sign-up: the whole match travels directly between the phones on the local network. The app UI is in Brazilian Portuguese.

> **Status:** playable prototype (`v0.1.0`). The core match loop is complete and tested; expect changes as the game evolves.

<p align="center">
  <img src="docs/screenshots/01-home.png" width="190" alt="Home screen">
  &nbsp;
  <img src="docs/screenshots/04-game.png" width="190" alt="Round with ten themes">
  &nbsp;
  <img src="docs/screenshots/06-results.png" width="190" alt="Round results and answers">
  &nbsp;
  <img src="docs/screenshots/07-final.png" width="190" alt="Final ranking">
</p>

## What is in this prototype

- **One room per host at a time**, with a 4-digit room code and up to **8 players**.
- **Local connection only**: TCP room server on port `8989` plus UDP LAN discovery on port `8988`. There is no external backend and no telemetry.
- **Two ways to join**: nearby rooms appear automatically on the same network, or a guest can type the host's IP and room code.
- **10 themes per round**: name, city or country, food or drink, animal, object, color, movie or series, brand, job, and body part.
- **Write or skip**: every theme has a text field and a one-tap *Pular* (skip) action with *Desfazer* (undo). Players can also just leave a theme blank to skip it.
- **STOP race**: the first player who fills or skips all ten themes and submits ends the round immediately for everyone. Drafts are synced as players type, so answers written by the other players up to that moment still count.
- **90-second timer** as a fallback if nobody stops the round.
- **Automatic scoring**: unique valid answer = **10 pts**, repeated answer = **5 pts**, invalid / blank / skipped = **0 pts**.
- **Round review**: scoreboard plus every player's answer per theme, with clear badges for valid, repeated, invalid, blank and skipped answers.
- **Final ranking, play again, and room closing**: the host can play another round, end the game to show the podium, start a fresh match with the same players, or close the room. Guests can leave at any time and are warned when leaving mid-round.
- **Solo test mode**: a host alone can start a round to try the ten themes; the button is labelled *Jogar sozinho para testar*.
- **Playful native UI**: Jetpack Compose, Material 3, custom stop-sign logo, warm cream/coral/yellow palette, avatar colors, and responsive layouts for small screens and keyboards.

<p align="center">
  <img src="docs/screenshots/02-join-room.png" width="190" alt="Join screen with nearby rooms and manual IP entry">
  &nbsp;
  <img src="docs/screenshots/03-lobby-guest.png" width="190" alt="Guest lobby connected to the host">
  &nbsp;
  <img src="docs/screenshots/05-game-typing.png" width="190" alt="Typing answers with the keyboard open">
</p>

## How to play

1. Install the APK on every phone that will play (Android 8.0 / API 26 or newer).
2. Connect all phones to the **same Wi-Fi network**, or turn on the host phone's **mobile hotspot** and connect the guests to it.
3. On the host phone: type your name, tap **Criar uma sala**, and read the 4-digit code and the local IP shown on screen.
4. On the other phones: type a name, tap **Entrar em uma sala**. The room should appear under *Salas por perto*; if it does not, type the host IP and the 4-digit code under *Entrar pelo IP*.
5. The host taps **Começar rodada**. A letter is drawn (K, W and Y are left out because they are very hard in Portuguese) and all players receive the same ten themes and the 90-second timer.
6. For each theme, type a word starting with the round letter or tap **Pular**. Pressing *Próximo* on the keyboard jumps to the next theme.
7. When all ten themes are filled or skipped, tap **Enviar respostas e parar!**. The first submission ends the round for everyone and triggers the results screen. If nobody submits, the timer ends the round.
8. The host can tap **Próxima rodada**, **Encerrar** to show the final ranking, then **Jogar novamente** or **Fechar sala**.

### Scoring rules

- An answer is valid when it has **2 letters or more** and starts with the round letter.
- Accents, case and punctuation are ignored for validity and duplicate checks: `Água`, `agua` and `ÁGUA!` are treated as the same answer for letter **A**.
- A valid answer given by only one player scores **10 points**.
- A valid answer given by two or more players scores **5 points** for each of them.
- Skipped, blank, one-letter or off-letter answers score **0 points**.
- Scores accumulate across rounds until the host ends the game; ties share the same rank.

## Install and build

A ready-to-install debug APK is generated at:

```text
app/build/outputs/apk/debug/app-debug.apk
```

Install it on a USB-connected phone with:

```bash
adb install -r app/build/outputs/apk/debug/app-debug.apk
```

To build from source you need JDK 17 or newer and the Android SDK with API 34 and build-tools installed.

```bash
export JAVA_HOME=/usr/lib/jvm/java-21-openjdk-amd64   # any JDK 17+ works
echo "sdk.dir=$HOME/Android/Sdk" > local.properties
./gradlew testDebugUnitTest assembleDebug
```

The build uses Gradle 8.7 (wrapper included), Android Gradle Plugin 8.5.2, Kotlin 1.9.24, Jetpack Compose BOM 2024.06.00 and Material 3. `minSdk` is 26, `compileSdk`/`targetSdk` are 34.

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

- **`net/RoomServer.kt`** — owns exactly one room. A single engine thread processes host actions and client messages in order, so drafts, submissions and the round timer never race. Each guest socket has a reader thread that only parses lines and posts work to the engine.
- **`net/RoomClient.kt`** — guest TCP client. The join handshake runs on the client thread; all later writes (drafts, submission, leave) go through a dedicated ordered writer thread, which keeps the Android main thread free of network I/O.
- **`net/RoomDiscovery.kt`** — guest-side UDP broadcast scanner that builds the live list of nearby joinable rooms.
- **`net/Protocol.kt`** — newline-delimited JSON messages (`JOIN`, `DRAFT`, `SUBMIT`, `ROOM`, `ROUND_STARTED`, `ROUND_ENDED`, `FINAL`, `ROOM_CLOSED`, …).
- **`game/Scoring.kt`** — pure Kotlin scoring and normalization rules, independent of Android so they can be unit tested on the JVM.
- **`GameController.kt`** — application-scoped session state exposed as a `StateFlow`; serializes all UI state changes on the main thread and posts room/socket events back to it.
- **`ui/`** — Compose screens for home, join, lobby, round, results and final ranking, with shared components and the `StopTheme` design system.

### Protocol and ports

| Port | Protocol | Purpose |
| --- | --- | --- |
| `8989/TCP` | Newline-delimited JSON | Room server: join handshake, drafts, submissions, round and result broadcasts. |
| `8988/UDP` | `DISCOVER` / `ROOM_INFO` JSON | Guests broadcast `DISCOVER`; the host answers with room code, host name, player count and TCP port. |

The host binds TCP `8989` and UDP `8988` on all interfaces. Discovery is a convenience only: manual IP + code entry uses the same TCP server. If the network blocks broadcast or peer-to-peer traffic (some public Wi-Fi networks enable client isolation), use the host's mobile hotspot.

The app declares only normal network permissions (`INTERNET`, `ACCESS_NETWORK_STATE`, `ACCESS_WIFI_STATE`, `CHANGE_WIFI_MULTICAST_STATE`); there are no runtime permission prompts.

## Tested in this prototype

- **Unit tests**: 6 JVM tests cover accent/case handling, validity rules, unique/duplicate/invalid/blank/skipped scoring, round totals, missing drafts and tie ranking (`./gradlew testDebugUnitTest`).
- **Real phone (host)**: Samsung Galaxy A12 / SM-A127M on Android 14, connected over USB. Tested room creation, live lobby updates, round start, typing, skipping, submission, host-triggered STOP, timer expiry, invalid and duplicate badges, round results, final ranking, play again and closing the room.
- **Second real app instance (guest)**: Android 14 emulator connected as a guest through `adb forward tcp:8989 tcp:8989`, using manual IP + code entry. Tested joining, lobby, starting a round from the host, typing all themes, skipping a theme, guest-triggered STOP with the host's draft captured as a repeated answer, results on both screens, final ranking, play again, leaving with confirmation, and host closing the room.
- **LAN discovery**: the host's UDP responder was verified from another computer on the same network; the guest scanner uses the same reply format. Two physical phones discovering each other over Wi-Fi was not available in this test setup, so manual IP entry remains the fallback.

### Known limitations / next steps

- Validation is automatic and rule-based (starts with the letter, 2+ letters, not repeated). There is no voting or semantic check that "Recife" is really a city; a review/vote phase could be added next.
- Each host can create one room at a time; there is no multi-room lobby or room list on the host.
- Reconnection after a drop mid-round is not implemented. A guest who drops during a round keeps their already-synced answers for that round and returns to the home screen; the host is notified.
- The room code is a convenience check, not strong authentication, and traffic is plain TCP on the local network. Play with people you trust on a network you control.
- The project ships as a debug build; there is no signed release build or store packaging yet.
- Possible follow-ups: answer voting, configurable timer/themes, QR-code invites, sound and haptics, round history, rematch with the same room code, and a release build.

## Project layout

```text
stop-local/
├── app/
│   ├── build.gradle.kts
│   └── src/
│       ├── main/java/com/gigawerts/stoplocal/
│       │   ├── GameController.kt        # session state and orchestration
│       │   ├── MainActivity.kt
│       │   ├── StopApplication.kt
│       │   ├── game/                    # models, themes, pure scoring
│       │   ├── net/                     # protocol, server, client, discovery, LAN utils
│       │   └── ui/                      # Compose theme, components and screens
│       ├── main/res/                    # manifest resources, adaptive launcher icon
│       └── test/java/.../ScoringTest.kt
├── docs/screenshots/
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
