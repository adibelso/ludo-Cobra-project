# COBRA Ludo — Bonus Feature Suggestions

The bonus is one extra feature that is **not** in the SRS, implemented on top of the complete Iteration 3 system.
This file lists candidates so the team can choose one (or two small ones). Nothing here is decided yet.

Ground rules for whichever feature we pick:
- It must not break any SRS requirement. If it changes gameplay, it is switched off by default or chosen in Game Setup, so the required game still works exactly as specified.
- It follows the same structure as the rest of the code: rules in the Model, screens in the View, the Controller connecting them, files only through SysData.
- It gets its own JUnit tests and a short section in the system report and user guide.
- It starts only after the Iteration 3 user stories are merged (after 16.12 in [WORK_PLAN_ITERATION3.md](WORK_PLAN_ITERATION3.md)), so it never delays required work.

---

## Summary

| # | Feature | Effort | Risk to existing rules | Demo value | Fits existing code |
|---|---|---|---|---|---|
| 1 | Learning summary at game end | Low | None | Medium | `QuestionDeck`, `ResultsView` |
| 2 | Player statistics screen | Low–Medium | None | Medium | `GameRecord`, `SysData`, history CSV |
| 3 | Move animations and sound effects | Low–Medium | None | High | Observer (`GameListener`, `GameEvent`) |
| 4 | Colour-blind and keyboard accessibility | Low–Medium | None | Medium | `BoardView`, `GameView` |
| 5 | Question import from CSV in the wizard | Low–Medium | None | Low–Medium | `SysData`, `QuestionManagementView` |
| 6 | "50:50" hint, once per player per game | Low | Low (optional rule) | Medium | `GameManager`, `QuestionDialog` |
| 7 | Computer opponent | High | Medium | Very high | Strategy pattern, `getLegalMoves()` |
| 8 | Save and resume an unfinished game | High | Medium | Medium | `SysData`, `Game` |

---

## 1. Learning summary at game end

**What:** the results screen gets a "What did we learn?" tab listing every question asked in the game: who answered, their answer, the correct answer, and whether it was right. Each player also gets a score (e.g. "Dana: 4/6 correct").

**Why:** the game is educational (SRS §1.2), but today a question disappears as soon as it is answered. This turns the game into a short revision session at the end.

**How:**
- Model: `Game` keeps a list of `AnsweredQuestion(player, question, chosenAnswer, correct)` filled in `GameManager.resolveAnswer`.
- View: a new section or tab in `ResultsView`.
- Nothing is saved to files, so SysData and the history template stay unchanged.

**Tests:** answers are recorded in order, per player; correct/wrong counts; Easy games (no questions) show an empty summary.

## 2. Player statistics screen

**What:** a "Statistics" screen from the Main Menu, built from `history.csv`: games played and won per player name, average finishing place, favourite difficulty, fastest win.

**Why:** the history table (FR-UI-07) shows raw rows only; statistics give players a reason to come back.

**How:**
- Model: a `PlayerStatistics` class that takes `List<GameRecord>` from `SysData.loadHistory()` and calculates the numbers. Names are compared ignoring case, like FR-SET-03.
- View: `StatisticsView` with a table and Back to Menu.
- Optional: add a question-accuracy column to the history CSV. DC-06 allows adding fields at the end of the template, but this also means storing answers (feature 1).

**Tests:** statistics from a fixed list of records; ties; a player who never won; empty history.

## 3. Move animations and sound effects

**What:** pieces slide square by square instead of jumping; short sounds for rolling, moving, capture, question right/wrong and game end; a mute button on the game screen.

**Why:** listed as future scope in SRS §2.6 (sounds, animations), so it is clearly outside the requirements. It is also the most visible feature in a live demo.

**How:**
- The game already publishes `GameEvent`s (Observer pattern). A new `SoundPlayer implements GameListener` plays a JavaFX `AudioClip` for each event type, without touching game rules.
- Animation: `BoardView` moves the piece with a `TranslateTransition` along the squares of the path. Input stays disabled until the animation ends, so the Controller does not accept a second action mid-move.
- Sound files (short, free-licence `.wav`) are packed in the jar under `src/mvc/resources/sounds/`.

**Tests:** JUnit for `SoundPlayer` choosing the right sound for each event (with a fake player instead of real audio); manual check that animations do not exceed the 1-second update in NFR-PERF-01 for a normal move.

**Risk:** audio on some Windows machines; mute must be the fallback if a sound fails to load.

## 4. Colour-blind and keyboard accessibility

**What:**
- A colour-blind option: each player's pieces and arrows also get a shape (circle, square, triangle, diamond), so players don't depend on red/green.
- Keyboard play: Space rolls, number keys 1–4 choose a highlighted piece, Enter confirms in dialogs.
- A larger-text option.

**Why:** accessibility is future scope in SRS §2.6. Red and green players are hard to tell apart for about 8% of men.

**How:** a setting in Game Setup or on the Main Menu; `BoardView` draws the shape inside each piece; `GameView` registers key handlers that call the existing Controller methods (`rollDice`, `selectMove`).

**Tests:** key mapping calls the same Controller methods as the mouse; only legal pieces can be chosen by keyboard (FR-UI-12 still holds).

## 5. Question import from CSV in the wizard

**What:** an "Import from CSV" button in the Question Management Wizard. The administrator picks a CSV file; each row is validated with the same rules as adding a question (FR-QM-02); a report shows how many were added and why the others were rejected.

**Why:** the bank is maintained in Excel today, and typing 40 questions one by one in the wizard is slow.

**How:** `SysData.importQuestions(Path)` reuses the existing CSV parser and `Question.validate()`, and saves once at the end, encrypted. Only for a logged-in administrator (NFR-SEC-02).

**Tests:** valid file; duplicate IDs; bad rows mixed with good ones; empty file; not logged in.

## 6. "50:50" hint

**What:** once per game, each player may press "50:50" in the question dialog to remove two wrong answers.

**Why:** makes hard questions less frustrating and adds a small decision to the game.

**How:** `GameManager.useHint()` returns the two wrong answers to hide and marks the player's hint as used; `QuestionDialog` disables those two options. Chosen as an optional rule in Game Setup ("Allow hints"), off by default, so FR-QST-01–03 behave exactly as specified when it is off.

**Tests:** removes exactly two wrong answers and never the correct one; can't be used twice; not offered when the option is off.

**Risk:** it changes how questions are played, so it must be clearly optional.

## 7. Computer opponent

**What:** in Game Setup, any player can be set to "Computer". The computer rolls, chooses a move and answers questions on its own, with a short pause so people can follow.

**Why:** explicitly out of scope in SRS §1.2 ("computer-controlled opponents"), so it is clearly a new feature. It also lets one person play alone.

**How:**
- Model: `ComputerPlayer` with a `MoveChoiceStrategy` (Strategy pattern, like the dice). Two levels:
  - **Easy:** a random legal move.
  - **Smart:** prefer capture, then leaving the castle, then reaching home, then moving the piece in most danger.
- It answers questions correctly with a fixed probability per level, and picks a random target for the setback surprise.
- The rules engine is unchanged: the computer uses `getLegalMoves()`, `executeMove()`, `answerQuestion()` and `chooseSurpriseTarget()`, the same calls the Controller makes for a human.
- Controller: after each `TURN_CHANGED` event, if the current player is a computer, play its turn on a JavaFX `Timeline` delay.
- History: a "(CPU)" suffix after the name, so the CSV template stays unchanged.

**Tests:** the strategy always returns a legal move; the smart strategy prefers capture when one is available; a game with only computer players reaches the end.

**Risk:** touches the turn flow in `GameController`; needs careful testing with surprises (lost turns, extra rolls) and the three-sixes rule.

## 8. Save and resume an unfinished game

**What:** "Save and leave" on the game screen and "Continue saved game" on the Main Menu.

**Why:** out of scope in SRS §1.2 and §2.1.6.

**How:** SysData writes the full game state (board layout with its random squares, every piece, current player, turn state, pending rolls, question deck order, elapsed time) to `savegame.dat` and reads it back.

**Risk:**
- It is the largest change: every new field in `Game` must be saved and restored, or the game resumes in an inconsistent state.
- It also has to be worded carefully against FR-NAV-04, which says an unfinished game is not saved **to history**. A saved game must never appear in history until it is completed.

---

## Recommendation

- **Safest choice with good demo value:** 3 (animations and sound). It is visible and needs no rule changes, and it shows off the Observer pattern from Iteration 2.
- **Most educational:** 1 + 2 together (learning summary and statistics), both small and low-risk.
- **Most impressive:** 7 (computer opponent). Only choose it if Iteration 3 is merged on time, because it is the riskiest.
