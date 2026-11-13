# Iteration 1 — Acceptance Tests

Owner: Roni Gurevich (Product Owner). Run on `main` after the related PRs are merged (WORK_PLAN §3).

## Automated (JUnit, `mvn test`)

| US | Test class | SRS IDs |
|---|---|---|
| 2 | `US2GameSetupAcceptanceTest` | FR-SET-01–04 |
| 3 | `US3BoardAcceptanceTest`, `GameTimerAndLeaveTest` | FR-BRD-01–03, FR-BRD-05 |
| 4 | `US4TurnAndDiceAcceptanceTest`, `ExtraRollTest`, `ThreeSixesTest`, `NoLegalMoveTurnTest` | FR-TRN-01–06 |
| 5 | `US5MovementAndCaptureAcceptanceTest`, `BoardTest`, `BoardEdgeCasesTest`, `MovementValueTest`, `CaptureTest` | FR-MOV-01–06, FR-CAP-01–06, FR-CAP-09 |
| 6 | `US6CompletedGameAcceptanceTest`, `FinishingRankTest`, `GameEndTest` | FR-END-01–03 |

## Manual (run the jar: `java -jar target/ludo-cobra-iteration1.jar`)

Fill in Result (Pass / Fail + issue link), tester and date. Run on at least two computers, one Windows and one macOS (DC-07).

### US 1 — Startup and navigation (FR-UI-01, FR-NAV-01, FR-NAV-03–05)

| # | Steps | Expected | Result |
|---|---|---|---|
| 1.1 | Launch the jar | Main Menu appears; the whole window, title bar included, is on screen | |
| 1.2 | Look at the Main Menu | New Game, Game History, Game Rules, Question Management (Admin Login) and Exit are shown | |
| 1.3 | New Game → Back to Menu | Returns to the Main Menu without a question | |
| 1.4 | Start a game → Back to Menu → Keep playing | Stays in the game; timer keeps running | |
| 1.5 | Back to Menu → Leave game | Main Menu appears; the game is not saved | |
| 1.6 | Main Menu → Exit → Cancel | App stays open | |
| 1.7 | Main Menu → Exit → Exit | App closes without an error | |
| 1.8 | During a game, close the window (✕) | Confirmation warns that the game will not be saved; Exit closes the app | |
| 1.9 | Game Rules | Rules dialog opens fully on screen and closes with Close | |

### US 2 — Game setup screen (FR-UI-02, FR-SET-01–03)

| # | Steps | Expected | Result |
|---|---|---|---|
| 2.1 | Open New Game | 2 players and Easy are selected by default | |
| 2.2 | Choose 3, then 4 players | A row per player appears | |
| 2.3 | Open a colour list | Colours taken by other players are not offered | |
| 2.4 | Clear a name → Start game | Error under the name; game does not start | |
| 2.5 | Type "Dana" and "dana" → Start game | Duplicate-name error; game does not start | |
| 2.6 | Type 16 characters in a name | Only 15 are accepted | |

### US 3 — Board display (FR-UI-03, FR-BRD-04, FR-BRD-05, FR-UI-11)

| # | Steps | Expected | Result |
|---|---|---|---|
| 3.1 | Start an Easy game | Board, pieces, current player, dice, timer and difficulty are visible | |
| 3.2 | Look at the squares | Start "#", safe "★", arrows "→" in their owner's colour | |
| 3.3 | Watch the timer | Starts at 00:00 when the board appears, +1 every second, mm:ss | |
| 3.4 | Resize the window, small and large | Board stays fully visible and scales | |
| 3.5 | Start two games | Safe squares are in different places | |

### US 4 — Turns and dice on screen (FR-TRN-01–06, FR-UI-12/13)

| # | Steps | Expected | Result |
|---|---|---|---|
| 4.1 | Roll 1–5 with all pieces in the castle | Message explains no move; next player's turn | |
| 4.2 | Roll a 6 | Only legal pieces are highlighted; after the move the same player rolls again | |
| 4.3 | Roll three 6s in a row | Third roll is cancelled with a message; turn passes | |

### US 5 — Movement and capture on screen (FR-MOV, FR-CAP)

| # | Steps | Expected | Result |
|---|---|---|---|
| 5.1 | Land on a lone opponent on a regular square | Opponent returns to its castle; message shown | |
| 5.2 | Land on an opponent on a ★ or start square | No capture | |
| 5.3 | Two own pieces on one square | Shown as a double block; opponents cannot pass | |
| 5.4 | Piece near home rolls too high | That piece is not selectable | |

### US 6 — End-to-end completed game (FR-END-01–04, FR-UI-06)

| # | Steps | Expected | Result |
|---|---|---|---|
| 6.1 | Play a 2-player game to the end | Results screen appears when one player is left | |
| 6.2 | Look at the results | Ranked names with colours, total game time, difficulty | |
| 6.3 | Press New Game / Main Menu | Opens the setup screen / Main Menu | |
