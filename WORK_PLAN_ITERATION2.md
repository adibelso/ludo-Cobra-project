# COBRA Ludo — Iteration 2 Work Plan

Source: SDP §5.2.1 (Iteration 2 user stories), §5.2.2 (schedule), §5.3.4 (quality control), §6.1 (roles rotate between iterations).
Iteration 2: **16.11.2026 – 06.12.2026** — *Educational and Advanced Gameplay*.
Goal (SDP): extend the working game with all difficulty-dependent and educational gameplay features and introduce automated unit testing.
Milestone (SDP §5.2.2): a runnable extended game containing the educational and special features and unit tests.

| Role | Member |
|---|---|
| Product Owner + Developer | Adi Belso |
| Scrum Master + Developer | Alina Pavlicheva |
| Developer | Daria Glikman |
| Developer | Roni Gurevich |

The branching model, PR rules and daily routine stay as in [WORK_PLAN.md](WORK_PLAN.md) §1: `dev/<name>` branches, reviewed Pull Requests only, merge `main` into your branch before every PR, and `mvn clean package` must pass.

---

## 0. Carry-over from Iteration 1 (finish by 18.11)

| Task | Owner |
|---|---|
| Fill in the Result column of `docs/AcceptanceTests_Iteration1.md` (Windows + macOS) | Roni |
| Create and push tag `v0.1-iteration1` on the accepted `main` commit | Daria |
| Add a JUnit test for FR-CAP-05 (opponent already on a square when a block forms) | Alina |
| Rename the `table-cell` style class in `RulesView`/`cobra.css` (clashes with JavaFX, floods the log with warnings) | Adi |

---

## 1. Day 0 (16–18.11): agree the shared interfaces

As in Iteration 1, UI, model and data work can run in parallel only after the interfaces are agreed. Alina (SM) runs the meeting, Adi (PO) confirms priorities, and every change goes into `docs/ClassDiagram_COBRA.drawio` in the same PR.

Already in the class diagram, to be implemented as specified:
- `GameManager`: `getPendingQuestion()`, `getDisplayedAnswers()`, `answerQuestion(int)`, `getSurpriseTargets()`, `chooseSurpriseTarget(Piece)`; `TurnStatus.AWAITING_ANSWER` / `AWAITING_TARGET` / `RESOLVING`.
- `Board`: `moveSpecial(game, piece, color, steps)` (negative steps = backward), `sendDirectHome(game, piece, color)`.
- `DiceRoll`: `specialResult` = N; `RollType.SURPRISE_EXTRA`.
- `SysData` (Singleton): `getInstance()`, `loadQuestions()`, `getQuestions()`, `validateQuestionBank()`.
- `QuestionDeck`, `Question`, `GameRulesConfig` (question steps, surprise weights, `drawSurprise()`).

To decide on Day 0 (not yet in the diagram):
- How the View learns what just happened (surprise drawn, question skipped, setback cancelled). Proposal: `GameManager.getLastSurprise(): SurpriseType` plus `GameManager.pollNotice(): String` for FR-QST-06 and FR-SUR-02 notices.
- Where `questions.enc` lives (FR-SI-03, NFR-POR-01: no machine-specific paths). Proposal: an application data folder under the user's home, created on first run from a default bank packed in the jar.

---

## 2. Task allocation per branch

### `dev/alina` — Alina Pavlicheva (Scrum Master: Medium/Hard boards)

| US | SRS ID | Task |
|---|---|---|
| 1 | FR-BRD-01, NFR-MNT-01 | `DifficultyConfig.forDifficulty` for Medium (52 + 64, 8 safe, 8 arrows, 2/2/2 questions, 2 surprises, Boost) and Hard (52 + 64 + 72, 12 safe, 12 arrows, 3/3/3 questions, 3 surprises, UltraBoost); `usesDie` |
| 1 | FR-BRD-01, FR-BRD-02 | `BoardFactory`: multi-track layouts, square coordinates (row/column) and start squares in the corner next to each castle |
| 1 | FR-MOV-03 | Routes that switch to the next inner track at the player's own arrow, then into the home column |
| 1 | FR-BRD-03 | Random placement of safe, question (per level) and surprise squares with exact Table 2 counts |
| 4 | FR-MOV-05 | Exact home entry with inner tracks; special movement that would overshoot home leaves the piece in place |
| 5 | — | JUnit: board counts and placement for Medium/Hard, routes through inner tracks |
| SM | — | Run Day 0 and weekly check-ins; track review completion and defects in GitHub (SDP §5.3.4) |

### `dev/daria` — Daria Glikman (dice, special movement, surprises)

| US | SRS ID | Task |
|---|---|---|
| 1 | FR-TRN-02, FR-TRN-03 | Boost (1–3) and UltraBoost (1–6) dice; `DiceRoll` with N; M = S × (N − 1); Easy keeps M = S |
| 1 | FR-MOV-01, FR-TRN-05 | Castle exit ignores N (also when M = 0); a 6 still gives an extra roll when M = 0 |
| 3 | FR-SUR-01, NFR-MNT-01 | `GameRulesConfig`: surprise weights (10/10/10/30/30/10) and `drawSurprise()` |
| 3 | FR-SUR-01–04 | `GameManager.applySurprise`: direct home, opponent setback ⌈S/2⌉, return to castle, 3 back, lose next turn (cancels a pending 6), extra roll with steps + UltraBoost outside the three-sixes count |
| 4 | FR-MOV-07, FR-CAP-07 | `Board.moveSpecial`: backward movement stops on the start square and never in the home column; stops before an opponent block |
| 4 | FR-CAP-01 | Capture at the end of question and surprise movement |
| 4 | FR-QST-04, FR-SUR-01 | `resolveSpecialLanding`: landing on another question/surprise square triggers it in the same turn; no movement means no reactivation |
| 5 | — | JUnit: dice ranges and fairness (±10% over 6,000 rolls), every surprise effect, special movement and chained landings |

### `dev/roni` — Roni Gurevich (question bank, SysData, question flow)

| US | SRS ID | Task |
|---|---|---|
| 2 | DC-05, FR-SI-03, NFR-SEC-01 | `SysData` Singleton: read and decrypt `questions.enc` at startup (AES via `javax.crypto`); show an error instead of closing if the file is missing or invalid (NFR-REL-01) |
| 2 | OR-02, AS-04 | Default bank of ≥ 30 questions (≥ 10 per level) covering Agile, Scrum, MVC, Design Patterns, QA and software design. Each member writes 8; Roni validates and encrypts them |
| 2 | FR-QM-02 (rules only) | `Question`: getters, `isCorrect`, `getCorrectAnswer`, `validate()` (unique ID, text, level, four distinct answers, one correct) |
| 2 | FR-QST-05, FR-QST-06 | `QuestionDeck`: random question per level with no repeats until the level is used up, then reshuffle; bank changes apply from the next game; notice when a level has no questions |
| 2 | FR-QST-01–03, FR-CAP-08, NFR-SEC-03 | `GameManager.handleLanding` for question squares: capture first, then the question; answers in random order; `answerQuestion` applies Table 3 (±1/2/3 steps) through `Board.moveSpecial` |
| 2 | FR-UI-04 | `QuestionDialog` (new View class): question visible to all, select and confirm one answer, then show correct/incorrect and the correct answer; no time limit |
| 1 | FR-SET-02 | `AppNavigator`: remove the "Only Easy" notice once Medium/Hard boards are merged; load questions via `SysData` at startup |
| 5 | — | JUnit: question validation, deck order and reshuffle, encryption round trip, answer outcomes |

### `dev/adi` — Adi Belso (Product Owner: game screen, surprise dialog, acceptance)

| US | SRS ID | Task |
|---|---|---|
| 1 | FR-BRD-04, FR-UI-03, FR-UI-11 | `BoardView` for the Medium and Hard grids (from `Square` row/column); question squares "?" on green/yellow/red; surprise squares with a gift icon; board still fits without scrolling |
| 1 | FR-TRN-03, FR-UI-03 | Dice panel shows S, N and M in Medium and Hard |
| 3 | FR-UI-05, FR-SUR-02 | `SurpriseDialog` (new View class): show the effect; for the opponent setback, choose an opponent and then one of their movable pieces; allow another opponent if one has no eligible piece |
| 2–3 | FR-UI-13 | `GameController`: handle `AWAITING_ANSWER` and `AWAITING_TARGET`, open the dialogs, refresh the board and show plain-English messages |
| PO | — | Prioritise the backlog, accept each user story (section 3) and sign off the milestone |

---

## 3. Acceptance tests (Adi, Product Owner)

Run on `main` after the related PRs are merged. Each test has a JUnit part where possible and a manual part in `docs/AcceptanceTests_Iteration2.md`, recording expected and actual results (SDP §7.2). SDP §7.2 says another member must independently check the PO's own code, so Roni checks Adi's screens and dialogs.

| US | SRS IDs covered | Acceptance test |
|---|---|---|
| 1 | FR-BRD-01–04, FR-TRN-02/03, FR-MOV-03 | Medium and Hard boards, dice and inner-track movement |
| 2 | FR-QST-01–06, FR-UI-04, FR-CAP-08, NFR-SEC-01/03, OR-02 | Question squares: correct, wrong, capture first, empty level, encrypted bank |
| 3 | FR-SUR-01–04, FR-UI-05 | Each surprise effect, including setback target selection |
| 4 | FR-CAP-01, FR-CAP-07, FR-MOV-05, FR-MOV-07, FR-QST-04 | Interactions: special movement vs blocks, captures, home and chained squares |
| 5 | NFR-MNT-02 | `mvn clean package` runs all JUnit tests; every new rule has at least one test |
| — | Iteration 1 checklist | Regression: Easy game and navigation still behave as in Iteration 1 |

---

## 4. Schedule and merge order

| Window | Alina | Daria | Roni | Adi |
|---|---|---|---|---|
| **16–18.11** (Day 0) | Run planning; update class diagram | Agree dice/surprise interfaces | Agree SysData/question interfaces; carry-over checklist | Prioritise backlog; carry-over CSS fix |
| **18–25.11** (US 1) | Medium/Hard configs, layouts, routes | Boost/UltraBoost dice, M = S × (N − 1) | SysData, encryption, Question, question bank | Medium/Hard board rendering, S/N/M display |
| **25.11** | ▶ PRs for US 1 and the data layer merged | | | Acceptance test US 1 |
| **25.11–01.12** (US 2–3) | Random question/surprise placement | Surprise effects, `moveSpecial` | QuestionDeck, question flow, QuestionDialog | SurpriseDialog, controller states |
| **01.12** | ▶ PRs for US 2–3 merged | | | Acceptance tests US 2–3 |
| **01–04.12** (US 4–5) | Exact home entry with special movement | Captures and blocks in special movement, chained landings | Remove "Only Easy" notice; tests | Messages; fix defects |
| **04.12** | ▶ PRs for US 4–5 merged | | | Acceptance tests US 4–5 and regression |
| **05–06.12** | Fix blocking defects; run the jar on Windows and macOS (DC-07); tag `v0.2-iteration2`; iteration report | | | Milestone sign-off (PO) |

Merge order inside each window: Model before View (Alina's boards before Adi's rendering, Daria's `moveSpecial` before Roni's answer outcomes, Roni's and Daria's `GameManager` states before Adi's controller).

---

## 5. Reviews (SDP §5.3.4)

| Code | Reviewer | Control intensity |
|---|---|---|
| Alina: boards and routes | Daria | High: route errors can block games (R-02) |
| Daria: dice, surprises, special movement | Alina | High: interacting rules (R-01) |
| Roni: SysData, encryption, question flow | Daria | High: a missing or broken bank stops questions (R-05) |
| Roni: QuestionDialog | Adi | Moderate |
| Adi: BoardView, SurpriseDialog, controller | Roni | Moderate (independent check of the PO's code) |

---

## 6. Conflict hotspots

- **`GameManager` (Daria ↔ Roni).** Daria owns `applySurprise` and `resolveSpecialLanding`; Roni owns the question methods and the question branch of `handleLanding`. Daria pushes the `handleLanding` dispatch (question / surprise / none) first, then Roni fills in the question branch.
- **`Board` (Alina ↔ Daria).** Alina owns `BoardFactory` and the routes; Daria owns `moveSpecial` and `sendDirectHome`. Agree on route indices for inner tracks on Day 0.
- **Game screen (Adi ↔ Roni).** `QuestionDialog` and `SurpriseDialog` are separate classes; only Adi edits `GameView` and `GameController`.
- **`DifficultyConfig` (Alina ↔ Daria).** Alina adds the Medium/Hard values; Daria only reads dice types through `usesDie`.

---

## 7. Workload summary

| Member | Dev tasks | Other |
|---|---|---|
| Alina | 6 | Scrum Master, FR-CAP-05 test |
| Daria | 8 | Tag v0.1 |
| Roni | 8 | Iteration 1 checklist; collects the question bank |
| Adi | 4 | Product Owner: acceptance tests for US 1–5 and sign-off |
