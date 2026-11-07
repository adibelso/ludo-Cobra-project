# COBRA Ludo — Iteration 1 Work Plan

Source: SDP §5.2.1 (Work Activities Iteration Plan) and §5.2.2 (Schedule Allocation).
Iteration 1: **02.11.2026 – 15.11.2026** — *Core Ludo Gameplay*.
Stack (SDP §1.1, §6.2): Java 17+, JavaFX, Maven, MVC, GitHub.

| Role | Member |
|---|---|
| Product Owner + Developer | Roni Gurevich |
| Scrum Master + Developer | Daria Glikman |
| Developer | Adi Belso |
| Developer | Alina Pavlicheva |

> §5.2.1 gives per-member tasks only for Iteration 1. Iterations 2 and 3 list user stories but no executors yet, so they are not split here.

---

## 1. Branching model

```
main                      ← always runnable; only updated via reviewed Pull Requests
 ├── dev/adi              ← Adi Belso        (View: JavaFX screens & rendering)
 ├── dev/alina            ← Alina Pavlicheva (Model/Controller: startup, validation, board model, castle/home/blocks)
 ├── dev/daria            ← Daria Glikman    (Model: players, turns, dice, track movement, capture, ranking)
 └── dev/roni             ← Roni Gurevich    (Navigation/confirmations, timer, acceptance tests)
```

Rules:
1. Nobody commits directly to `main`. Each member works only on their own `dev/<name>` branch.
2. Merge into `main` through a **Pull Request** with at least one reviewer (peer code review, SDP §6.2). PR title names the SRS IDs, e.g. `FR-TRN-01/02: turn order and dice`.
3. Pull `main` into your branch at least every other day, and always before opening a PR, to catch conflicts early.
4. Commit and push at least weekly (SRS constraint DC-04) — in practice, push every working day.
5. A PR may be merged only if `mvn clean package` succeeds and the app still launches.

### Each member: create your branch (one time)

```bash
git clone <shared-repo-url> && cd <repo-folder>
```

```bash
git checkout main && git pull
```

```bash
git checkout -b dev/<your-name> && git push -u origin dev/<your-name>
```

Replace `<your-name>` with `adi`, `alina`, `daria` or `roni`.

### Daily routine

```bash
git checkout dev/<your-name> && git pull
```

```bash
git merge origin/main
```

```bash
git add -A && git commit -m "FR-XXX-NN: short description" && git push
```

Then open a PR `dev/<your-name> → main` on GitHub when a task (or a coherent group of tasks) is done.

---

## 2. Before branching: shared skeleton (Day 0 — agree together)

SDP §5.2.1: *UI, model and controller activities can proceed concurrently after the shared interfaces and data structures are agreed upon.* So before anyone codes on their branch, one commit to `main` should contain:

- Maven project (`pom.xml` with pinned JavaFX + Java 17), runnable empty `Main` class.
- MVC package layout, e.g. `model/`, `view/`, `controller/`, `util/`.
- Agreed stub classes/interfaces (signatures only): `Game`, `Player`, `Piece`, `Board`, `Square`, `Dice`, `TurnManager`, `MoveResult`/legal-move list, `GameController`.

*Proposal (not in the SDP):* Alina pushes the skeleton, since she owns the entry point (FR-NAV-01) and the board model (FR-BRD-01/02); all four review it in a short meeting. Everyone branches **after** it is merged.

---

## 3. Task allocation per branch

### `dev/adi` — Adi Belso (View)

| US | SRS ID | Task |
|---|---|---|
| 1 | FR-UI-01, FR-NAV-01 | Create the JavaFX Main Menu screen and Game Rules screen |
| 2 | FR-UI-02, FR-SET-01–03 | Create the Game Setup screen (number of players, difficulty, names, colours) |
| 3 | FR-BRD-04, FR-UI-03, FR-UI-11 | JavaFX board rendering, square symbols, pieces and responsive layout |
| 4 | FR-UI-12, FR-TRN-04 | Enable piece selection according to the legal moves returned by the game logic |
| 5 | FR-UI-03, FR-UI-13 | Update the board after moves and display clear user messages |
| 6 | FR-END-04, FR-UI-06 | End-of-Game screen: rankings, game time, difficulty; New Game and Main Menu options |

### `dev/alina` — Alina Pavlicheva (Startup, validation, board model, special movement)

| US | SRS ID | Task |
|---|---|---|
| 1 | FR-NAV-01 | Application startup; connect the entry point to the Main Menu |
| 2 | FR-SET-01–03 | Validation of player count, difficulty, unique names and unique colours |
| 3 | FR-UI-03, FR-BRD-01, FR-BRD-02 | Board model, square representation and board coordinates |
| 4 | FR-TRN-03, FR-UI-03 | Movement-value calculation and display of dice results |
| 5 | FR-MOV-01, FR-MOV-02 | Castle exit and no-piece-on-board turn behavior |
| 5 | FR-MOV-05, FR-MOV-06 | Exact home entry and finished-piece behavior |
| 5 | FR-CAP-03–06, FR-CAP-09 | Double-block creation and legal movement around blocks |
| 6 | FR-END-03 | Stop gameplay and timer when the game completes (history saving → Iteration 3) |

### `dev/daria` — Daria Glikman (Game logic core)

| US | SRS ID | Task |
|---|---|---|
| 2 | FR-SET-04 | Create players, four pieces per player, initial timer and turn order |
| 3 | FR-BRD-01–03 | Generate the initial playable board and placement rules |
| 4 | FR-TRN-01, FR-TRN-02 | Turn-order management and dice-generation logic |
| 4 | FR-TRN-04–06 | Legal-turn completion, extra-roll rule, three-consecutive-sixes rule |
| 5 | FR-MOV-03, FR-MOV-04 | Movement along shared tracks, arrows and home paths |
| 5 | FR-CAP-01, FR-CAP-02 | Capture and protected-square rules |
| 6 | FR-END-01, FR-END-02 | Player completion detection and ranking logic |

### `dev/roni` — Roni Gurevich (Navigation, timer, acceptance)

| US | SRS ID | Task |
|---|---|---|
| 1 | FR-NAV-03–05 | Back-to-Menu navigation, active-game leave confirmation, Exit confirmation |
| 3 | FR-BRD-05 | Implement and display the global game timer |

Acceptance tests (run on `main` after the related PRs are merged; record results in GitHub):

| US | SRS IDs covered | Acceptance test |
|---|---|---|
| 1 | FR-UI-01, FR-NAV-01, FR-NAV-03–05 | Startup and navigation flow |
| 2 | FR-UI-02, FR-SET-01–04 | Valid and invalid game-setup scenarios |
| 3 | FR-UI-03, FR-BRD-01–05 | Board generation and display |
| 4 | FR-TRN-01–06 | Turn and dice behavior |
| 5 | FR-MOV-01–06, FR-CAP-01–06, FR-CAP-09 | Movement and capture scenarios |
| 6 | FR-END-01–04 | End-to-end completed game |

### Workload summary

| Member | Dev tasks | Acceptance tests |
|---|---|---|
| Adi | 6 | — |
| Alina | 8 | — |
| Daria | 7 | — |
| Roni | 2 | 6 |

---

## 4. Schedule and merge order (Iteration 1)

Dependencies decide the order: model/controller must exist before the view can call it, and acceptance tests run only on merged code.

| Window | Adi | Alina | Daria | Roni |
|---|---|---|---|---|
| **07–08.11** (Day 0) | Review skeleton | Push Maven/MVC skeleton + stubs | Review skeleton | Review skeleton |
| **08–10.11** (US 1–3) | Main Menu, Rules, Setup screens | Startup, setup validation, board model | Player/piece creation, board generation | Navigation & confirmations, timer |
| **10.11** | ▶ PRs for US 1–3 merged to `main` | | | Acceptance tests US 1–3 |
| **10–13.11** (US 4–5) | Board rendering, piece selection, board updates & messages | Movement value, castle exit, home entry, blocks | Turn order, dice, extra-roll/sixes, track movement, capture | Support / fix defects from US 1–3 tests |
| **13.11** | ▶ PRs for US 4–5 merged to `main` | | | Acceptance tests US 4–5 |
| **13–14.11** (US 6) | End-of-Game screen | Stop gameplay & timer at end | Completion detection & ranking | — |
| **14.11** | ▶ PRs for US 6 merged to `main` | | | End-to-end acceptance test |
| **15.11** | Fix blocking defects; test the build on ≥ 2 computers (DC-07); tag release `v0.1-iteration1` | | | Milestone sign-off (PO) |

Milestone (SDP §5.2.2): a runnable core Ludo game, demonstrated and accepted, not relying on unfinished components.

---

## 5. Conflict hotspots

- **Alina ↔ Daria, US 5 movement/capture.** Both edit movement rules. Keep separate classes (e.g. Daria: `TrackMovement`, `CaptureRules`; Alina: `CastleRules`, `HomeRules`, `BlockRules`) behind one `MoveValidator` interface agreed on Day 0. Merge Daria's track movement first; Alina then rebases block logic on top.
- **Adi ↔ Alina/Daria, US 4–5 UI.** Adi codes against the agreed interfaces (legal-move list, `MoveResult`). Until the real logic is merged, use a stub implementation on `dev/adi`.
- **Roni ↔ Adi, US 1 navigation.** Roni's confirmations hook into Adi's screens. Merge Adi's Main Menu PR first; Roni merges `main` into `dev/roni` before wiring the dialogs.
- **Timer.** Roni implements it (FR-BRD-05), Daria initializes it (FR-SET-04), Alina stops it (FR-END-03). Roni owns the `GameTimer` class; the others only call `start()`/`stop()`.

---

## 6. Iterations 2 and 3

§5.2.1 has no executor allocation for these yet. Before 16.11.2026, split them the same way: one table per branch, SRS IDs per task, and a merge order.

- **Iteration 2 (16.11–06.12):** difficulty board layouts and special dice, question squares (via SysData), surprise squares, interactions with captures/blocks, JUnit tests.
- **Iteration 3 (07.12–20.12):** game history, admin authentication and question management, error handling and portability, MVC and design patterns, system/regression/acceptance testing, packaging.
