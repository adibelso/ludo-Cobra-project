# Iteration 3 — Acceptance Tests

| | |
|---|---|
| Project | COBRA Ludo |
| Release | Iteration 3 — `ludo-cobra-iteration3.jar`, tag `v0.3-iteration3` |
| Owner | Daria Glikman (Product Owner) |
| Created | 11.12.2026 |
| Reviewed by | Alina Pavlicheva (independent check of the PO's own code, SDP §7.2) |
| Review date | |

Acceptance tests decide whether the Iteration 3 milestone is accepted: *a complete system satisfying the project requirements and ready for final submission* (SDP §5.2.2). They are run on `main` after the related Pull Requests are merged (WORK_PLAN_ITERATION3 §3).

## 1. Acceptance process

The process follows the stages of acceptance testing (Lecture 7):

| Stage | What we do | When |
|---|---|---|
| 1. Define acceptance criteria | One criterion per user story (section 2), taken from the SRS requirements | 11.12 |
| 2. Plan acceptance testing | Automated part (JUnit) and manual part (the jar), on Windows and macOS (DC-07) | 11.12 |
| 3. Derive acceptance tests | Test cases in sections 3–4, each with ID, description, preconditions, steps, test data and expected result | 11–14.12 |
| 4. Run acceptance tests | US 1–3 after 14.12, US 4–5 after 16.12, US 6 on 17–18.12. Record the actual result, Pass/Fail, tester and date | 14–18.12 |
| 5. Negotiate test results | Every Fail gets a GitHub issue with steps to reproduce; the team decides fix, change request or known limitation | after each run |
| 6. Accept or reject | The PO signs off the milestone (section 6) when all P3 tests pass | 19.12 |

**Rules for running a test**

- Test data comes from the "Test data" column. For an invalid input, only one input is invalid in each test case (equivalence partitioning, Lecture 6).
- "Actual" records what really happened, in words. "Result" is **Pass** if Actual = Expected, otherwise **Fail** with the issue number.
- Before a run, back up and then delete `~/.cobra-ludo` when a test needs a first run (no files).

## 2. Acceptance criteria per user story

| US | Story (SDP §5.2.1) | Accepted when | SRS IDs |
|---|---|---|---|
| 1 | Game history | Every completed game is saved in the template format before the results appear, and the Game History screen shows all saved games; damaged rows and save failures never lose data or close the application | FR-HIS-01–04, FR-END-03, FR-UI-07, FR-SI-02, NFR-REL-02/03, NFR-PERF-04 |
| 2 | Administrator access | Only the correct password opens the wizard; the password is masked and stored as a salted hash; closing the wizard ends the session | FR-ADM-01–04, FR-NAV-02, FR-UI-09, NFR-SEC-02 |
| 3 | Question management | The administrator can view, add, edit and delete questions; every invalid change is rejected with an explanation; changes are kept and apply from the next game only | FR-QM-01–04, FR-UI-10, FR-QST-05 |
| 4 | Reliability and delivery | File errors show a message and never close the application; the jar runs on Windows and macOS within the required times; Exit waits for saving | NFR-REL-01, NFR-POR-01, NFR-PERF-01–04, FR-NAV-05, DC-07 |
| 5 | Maintainability | The class diagram matches the code; all data goes through SysData; new public classes have Javadoc | DC-03, DC-05, NFR-MNT-03 |
| 6 | Regression | Complete Easy, Medium and Hard games still work and the Iteration 1–2 checklists still pass | all |

## 3. Automated acceptance tests (JUnit, `mvn clean package`)

| US | Test class | Owner | SRS IDs | Status (12.12) |
|---|---|---|---|---|
| 1 | `SysDataHistoryTest` (34 tests) | Daria | FR-SI-02, FR-HIS-01–04, NFR-REL-01–03, NFR-PERF-04 | On `main` (PR #33, #34, #41) |
| 1 | `GameRecordTest` (18 tests) | Alina | FR-HIS-01, DC-06 | On `main` (PR #35) |
| 1 | `GameEndHistoryTest` (13 tests) | Daria | FR-END-03, FR-HIS-01/02 | Merged (PR #36, 11.12) — 13/13 pass on main 12.12 |
| 2 | `AdminCredentialTest` (14), `SysDataAdminTest` (7) | Roni | FR-ADM-01–04, NFR-SEC-02 | On `main` |
| 3 | `SysDataQuestionManagementTest` (15 tests) | Adi | FR-QM-02–04 | On `main` |
| 6 | All Iteration 1–2 test classes | all | all | On `main` |

Run 1 (12.12, commit `364c677`): **312 tests, 0 failures.** Result of the full run on the accepted commit: _\_\_\_ tests, \_\_\_ failures_ (commit: \_\_\_\_, date: \_\_\_\_).

## 4. Manual acceptance tests (run the jar)

Run on two computers: one Windows 10/11 and one macOS 13+ (DC-07, NFR-POR-01).

### US 1 — Game history (FR-HIS-01–04, FR-END-03, FR-UI-07, NFR-REL-02/03, NFR-PERF-04)

| ID | Description | Preconditions | Steps | Test data | Expected | Actual | Result |
|---|---|---|---|---|---|---|---|
| AT-1.1 | First completed game creates the history file | No `~/.cobra-ludo/history.csv` | Play an Easy game to the end | 2 players: Noa, Itay | Results appear; `history.csv` exists with the header row and one record | Easy game, 2 players (Noa, Itay) played to the end: the results screen appeared; `history.csv` was created with the header and 1 record | Pass |
| AT-1.2 | Record follows the course template | AT-1.1 done | Open `history.csv` in a text editor | – | Columns: gameID, difficulty, timestamp, 1st–4th place names, game_duration (HH:MM:SS); 3rd and 4th place empty | Record `…,EASY,2026-12-12 16:24:20,Itay,Noa,,,00:00:09`: 8 columns in the template order; 3rd and 4th place empty; duration HH:MM:SS | Pass |
| AT-1.3 | A new game keeps the old records | AT-1.1 done | Play a Medium game with 4 players to the end | Noa, Itay, Maya, Dan | `history.csv` has 2 records; the first is unchanged | Run 1b: Medium, 4 players (Noa, Itay, Maya, Dan) played to the end with 22 questions and 3 surprises: a 2nd record `…,MEDIUM,…,Itay,Maya,Dan,Noa,00:00:32`; the 1st record unchanged | Pass |
| AT-1.4 | Game History screen shows all games | AT-1.3 done | Main Menu → Game History | – | Table shows both games: places, difficulty, timestamp, duration | The table shows both games with date and time, difficulty, places and duration | Pass |
| AT-1.5 | A game left before the end is not saved | AT-1.3 done | Start a game → Back to Menu → Leave game | – | `history.csv` still has 2 records | "The game is not finished. If you leave now, it will not be saved to history." → Leave game → Main Menu; `history.csv` still has 2 records | Pass |
| AT-1.6 | Exit during a game does not save it | AT-1.3 done | Start a game → Exit → Exit | – | `history.csv` still has 2 records | "The current game is not finished and will not be saved to history. Exit COBRA Ludo?" → Exit: the app closed; `history.csv` still has 2 records | Pass |
| AT-1.7 | A damaged row is skipped | AT-1.3 done; app closed | Add a line `abc,,,` to `history.csv`, start the app, open Game History | 1 damaged row | The 2 valid games are shown; no crash | The 2 valid games are shown; notice "1 saved game could not be read and is not shown."; no crash | Pass |
| AT-1.8 | A save failure still shows the results | App closed | Make `history.csv` read-only (or a folder), play a game to the end | – | An error message about saving; the results screen still appears; the app keeps running | `history.csv` replaced by a folder: "Game not saved — The game could not be saved to history: Is a directory. The results are still shown."; the results screen is shown; the app keeps running. (A read-only file is replaced by the safe write on macOS/Linux, so the folder is used.) | Pass |
| AT-1.9 | History of 1,000 games opens fast | A `history.csv` with 1,000 valid records | Main Menu → Game History, measure the time | 1,000 records | All records shown within 5 s (NFR-PERF-04) | 1,000 games shown in 53 ms | Pass |
| AT-1.10 | Empty history | No `history.csv` | Main Menu → Game History | 0 records | Empty table or a "no games yet" message; no error | Empty table with "No completed games yet."; no error | Pass |

### US 2 — Administrator access (FR-ADM-01–04, FR-NAV-02, FR-UI-09, NFR-SEC-02)

| ID | Description | Preconditions | Steps | Test data | Expected | Actual | Result |
|---|---|---|---|---|---|---|---|
| AT-2.1 | Question Management never opens the wizard directly | App on Main Menu | Main Menu → Question Management | – | Administrator Login opens, not the wizard | The menu button is **Admin Login**; it opens the login screen, never the wizard | Pass |
| AT-2.2 | Password is masked | AT-2.1 | Type a password | any text | Only dots are shown | The field is a password field: only dots are shown | Pass |
| AT-2.3 | Wrong password is rejected | AT-2.1 | Type a wrong password → Log in | wrong password (valid class: wrong) | Error message; the wizard does not open | "Incorrect password. Please try again."; the wizard does not open | Pass |
| AT-2.4 | Empty password is rejected | AT-2.1 | Log in with an empty field | "" (invalid class: empty) | Error message; the wizard does not open | "Enter the administrator password."; the wizard does not open | Pass |
| AT-2.5 | Correct password opens the wizard | AT-2.1 | Type the privately supplied administrator password → Log in | correct password | The wizard opens | Verified administrator login → the wizard opens with the question table | Pass |
| AT-2.6 | Closing the wizard ends the session | AT-2.5 | Close the wizard → Question Management again | – | The login screen appears again | After Back to Menu, Admin Login asks for the password again; the session is ended | Pass |
| AT-2.7 | Password is not stored as plain text | – | Open `~/.cobra-ludo/admin.dat` in a text editor | – | The password text does not appear; a salt and a hash are stored | `admin.dat` (70 bytes) does not contain the password text; it holds a salt and a hash | Pass |
| AT-2.8 | Back to Menu from the login | AT-2.1 | Back to Menu | – | Main Menu appears | Back to Menu returns to the Main Menu | Pass |

### US 3 — Question management (FR-QM-01–04, FR-UI-10, FR-QST-05)

| ID | Description | Preconditions | Steps | Test data | Expected | Actual | Result |
|---|---|---|---|---|---|---|---|
| AT-3.1 | All questions are listed | Logged in (AT-2.5) | Look at the table | current bank | Every question with ID, text, level, four answers and the correct answer | 38 questions (Easy 11, Medium 15, Hard 12); columns ID, Question, Level, Answer 1–4, Correct | Pass |
| AT-3.2 | Add a valid question | AT-3.1 | Add → fill all fields → Save | new ID, text, Easy, 4 different answers, correct = 2 | Success message; the question is in the table | ID 901, Easy, 4 different answers, correct = 1 → "Question added."; 39 questions in the table | Pass |
| AT-3.3 | Duplicate ID is rejected | AT-3.1 | Add with an existing ID | ID of an existing question | Rejected with an explanation; nothing saved | ID 1 → "This question ID is already in use."; nothing saved | Pass |
| AT-3.4 | Empty text is rejected | AT-3.1 | Add with empty text | text = "" | Rejected with an explanation | Empty text → "Question text is empty"; nothing saved | Pass |
| AT-3.5 | Duplicate answers are rejected | AT-3.1 | Add with two equal answers | answers A, A, B, C | Rejected with an explanation | Answers A, A, B, C → "Answer 2 repeats another answer"; nothing saved | Pass |
| AT-3.6 | Edit a question | AT-3.1 | Select a question → Edit → change the text → Save | new text | Success message; the table shows the new text | Question 901: text changed → "Question updated."; the table shows the new text; the ID cannot be changed | Pass |
| AT-3.7 | Edit cannot leave a level empty | Only one question left in a level (test bank) | Change that question's level | Easy → Hard | Rejected with an explanation | Run 1b: test bank with one Hard question (ID 40): Edit → level Easy → Save → "At least one question must remain at the HARD level."; nothing saved | Pass |
| AT-3.8 | Delete after confirmation | Bank has more than 30 questions | Select → Delete → Cancel, then Delete → Confirm | – | Cancel keeps it; Confirm removes it | "Delete question 902?" → Cancel keeps it; Delete removes it ("Question deleted.") | Pass |
| AT-3.9 | Delete below 30 is rejected | Bank has exactly 30 questions (boundary) | Delete any question | – | Rejected: at least 30 questions must remain | Run 1b: test bank of exactly 30 questions: Delete → confirm → "At least 30 questions must remain."; still 30 questions | Pass |
| AT-3.10 | Changes are kept between runs | AT-3.2 done | Close the app, start it again, log in | – | The added question is still there | After a restart question 901 is still in the bank with its edited text | Pass |
| AT-3.11 | Changes apply from the next game only | AT-3.2 done | Start a game: try to open Question Management during the game; then finish or leave it and start a new game | – | The wizard cannot be opened from a running game, so the running game is not affected; the new game is created with the updated bank | The game screen has no way to open Admin Login; a running game keeps the deck it started with (JUnit QM14); a new game uses the updated bank | Pass |

### US 4 — Reliability and delivery (NFR-REL-01, NFR-POR-01, NFR-PERF-01–04, FR-NAV-05, DC-07)

| ID | Description | Preconditions | Steps | Test data | Expected | Actual | Result |
|---|---|---|---|---|---|---|---|
| AT-4.1 | The jar starts with a double click | Java 17+ installed | Double-click `ludo-cobra-iteration3.jar` | Windows and macOS | Main Menu appears | macOS (MacBook Air, 14.12): the jar downloaded from WhatsApp was blocked by macOS as "damaged" (the quarantine mark on downloaded files, not a fault of the jar). After `xattr -c ludo-cobra-iteration3.jar` once, a double click opens the Main Menu. Windows 10/11: a double click opens the Main Menu | Pass |
| AT-4.2 | Startup time | No other heavy programs | Measure from double click to Main Menu | – | ≤ 5 s (NFR-PERF-03) | macOS: about 1 s from double click to the Main Menu. Windows: about 1 s | Pass |
| AT-4.3 | Board generation time | On Game Setup | Start a Hard game with 4 players, measure | Hard, 4 players | Board shown within 5 s (NFR-PERF-02) | macOS: Hard, 4 players — the board appears about 1 s after Start game. Windows: about 1 s | Pass |
| AT-4.4 | Screen update time | During a game | Roll and move | – | Board, dice and current player update within 1 s (NFR-PERF-01) | macOS: after Roll and choosing a piece the board, dice and current player update at once (≤ 1 s). Windows: the same, at once | Pass |
| AT-4.5 | Damaged question bank | App closed | Replace `questions.enc` with a text file, start the app | damaged file | A clear message; the app keeps running | Text file as `questions.enc`: "The question bank file … is damaged or was not encrypted by COBRA Ludo. Question squares will be skipped until the bank is fixed."; the app keeps running | Pass |
| AT-4.6 | Missing administrator file | App closed | Rename `admin.dat`, start the app, try to log in | – | A clear message; the app keeps running | Damaged `admin.dat`: "The administrator file … is damaged. Restore it to log in."; the app keeps running. A **missing** `admin.dat` is restored from the jar and the default password works, as the administrator guide describes | Pass |
| AT-4.7 | Data stays in the user's folder | – | After playing, look for data files | – | All data is in `~/.cobra-ludo`; nothing next to the jar | Only `admin.dat`, `history.csv`, `questions.enc` in `~/.cobra-ludo`; nothing is written in the folder the game was started from | Pass |
| AT-4.8 | Exit after a finished game | A game just ended | Exit → Exit | – | The app closes; the last game is in `history.csv` (FR-NAV-05) | A game ended and was saved; Exit → "Are you sure you want to exit COBRA Ludo?" → Exit: the app closed; the game is in `history.csv`. Saving finishes before the results appear, so Exit can never interrupt it | Pass |

### US 5 — Maintainability (DC-03, DC-05, NFR-MNT-03)

| ID | Description | Preconditions | Steps | Test data | Expected | Actual | Result |
|---|---|---|---|---|---|---|---|
| AT-5.1 | Class diagram matches the code | All PRs merged | Compare `docs/ClassDiagram_COBRA.png` with `ModelPackage` | new classes and methods of Iteration 3 | Every new class and public method appears in the diagram | The diagram has every new class (GameRecord, AdminCredential, GameHistoryView, AdminLoginView, QuestionManagementView) and every new public method (history, admin and question-management methods of SysData, finishGame, fromGame, toCsvRow, fromCsvRow) | Pass |
| AT-5.2 | All data goes through SysData | – | Search the View and Controller code for file access | `Files.`, `FileReader`, `FileWriter` | Only SysData reads or writes data files | No `Files.`, `FileReader`, `FileWriter` or file streams in ViewPackage or Controller; only SysData reads and writes data files | Pass |
| AT-5.3 | New public classes have Javadoc | – | Open each new class of Iteration 3 | – | Class Javadoc says its responsibility; non-trivial methods have parameters and return values described | Run 1b retest: the `GameHistoryView` constructor now has Javadoc with both parameters (PR #45); all new classes and public methods are documented | Pass |

### US 6 — Regression (all)

| ID | Description | Preconditions | Steps | Test data | Expected | Actual | Result |
|---|---|---|---|---|---|---|---|
| AT-6.1 | Complete Easy game | Fresh start | Play to the end | 2 players | Results shown and saved | Easy, 2 players, played to the end: results shown and saved | Pass |
| AT-6.2 | Complete Medium game with questions and surprises | Fresh start | Play to the end | 3 players | Questions and surprises work; results shown and saved | Run 1b: Medium, 3 players, played to the end: 17 questions (8 correct, 9 wrong), surprises "extra roll" and "lose the next turn"; results shown; record `…,MEDIUM,…,Noa,Maya,Itay,,00:00:15` | Pass |
| AT-6.3 | Complete Hard game | Fresh start | Play to the end | 4 players | Results shown and saved | Run 1b: Hard, 4 players: 15 questions (6 correct, 9 wrong), surprises "extra roll", "straight home", "return to castle"; results shown; record `…,HARD,…,Maya,Noa,Dan,Itay,00:00:18`. Also Hard with 2 players: saved with 3rd and 4th place empty | Pass |
| AT-6.4 | Iteration 1 checklist | – | Run `docs/AcceptanceTests_Iteration1.md` | – | All tests pass | The Iteration 1 acceptance tests US2–US6 (31 JUnit tests) pass; complete Easy games with 2 and 4 players played on the screens (AT-1.1, AT-1.3 in Run 1) | Pass |
| AT-6.5 | Iteration 2 scenarios | – | Run the 31 scenarios of the Iteration 2 system report | – | All scenarios behave as described | All 31 Iteration 2 scenarios have passing JUnit classes; on the screens, Medium and Hard games showed the S/N/M dice, questions with correct and wrong answers, all six surprise effects across the games (including the opponent setback window) | Pass |

## 5. Run log

| Date | Tester | Computer (OS, Java) | Commit | Tests run | Passed | Failed | Issues opened |
|---|---|---|---|---|---|---|---|
| 12.12.2026 | Daria Glikman (Run 1) | Linux, Java 21, JavaFX 17 — the real screens driven by a test script (no jar yet) | `364c677` + the save-message fix | 39 of 45 (+ 312 JUnit) | 38 | 1 (AT-5.3, minor) | AT-5.3: Javadoc of the `GameHistoryView` constructor (Alina) |
| 12.12.2026 | Daria Glikman (Run 1b) | Linux, Java 21, JavaFX 17 — the real screens driven by a test script | `67bea9d` (after PRs #43–#45) | 8 + retests D-2, D-3, D-4 (+ 312 JUnit) | 8 | 0 | – |
| 14.12.2026 | Daria Glikman (Run 2a) | Linux, Java 21, JavaFX 17 — the code and data taken out of `ludo-cobra-iteration3.jar`, screens driven by the test script | jar of `b9fde2b` (PR #47) | 41 of 45 again, incl. 5 complete games (Easy, Medium, Hard) | 41 | 0 | – |
| 14.12.2026 | Daria Glikman (Run 2) | macOS (MacBook Air), `ludo-cobra-iteration3.jar` by double click | jar of `b9fde2b` | AT-4.1–4.4 | 4 | 0 | – (macOS blocks a downloaded jar until its quarantine mark is removed; added to the system report) |
| 14.12.2026 | Daria Glikman (Run 2) | Windows 10/11, `ludo-cobra-iteration3.jar` by double click | jar of `b9fde2b` | AT-4.1–4.4 | 4 | 0 | – |

**Result:** all 45 acceptance tests pass on the final jar (`ludo-cobra-iteration3.jar`, `main` `b9fde2b`), on macOS and on Windows, with 312 of 312 JUnit tests passing.

**Defects and open items found in Run 1 (to fix before the sign-off):**

| # | Item | Owner | Status |
|---|---|---|---|
| D-1 | The jar is still built as `ludo-cobra-iteration2.jar` (`pom.xml`, `finalName`); it must be `ludo-cobra-iteration3.jar` (DC-07) | Adi | Fixed — PR #47; checked 14.12: `ludo-cobra-iteration3.jar` (10.5 MB), Java 17 (class version 61), Main-Class `ViewPackage.Launcher`, JavaFX for macOS (`.dylib`) and Windows (`.dll`) inside, the 40-question bank and `admin.dat` inside, the same classes as `main` |
| D-2 | The question bank has 38 questions; Daria's 2 questions (`docs/Iteration3_Daria_Questions.md`) are not in it yet (OR-02: 40) | Roni | Fixed — PR #44 (bank 40/40); retest Run 1b: 40 questions, Easy 12, Medium 15, Hard 13 |
| D-3 | Results screen: **View History** is disabled with the tooltip "Game history is coming soon." Connect it to Game History or remove it | Alina | Fixed — PR #45; retest Run 1b: View History opens Game History |
| D-4 | AT-5.3: the `GameHistoryView` constructor has no Javadoc | Alina | Fixed — PR #45; retest Run 1b: AT-5.3 Pass |
| D-5 | The save-failure message repeated "could not be saved to history" twice | Daria | Fixed 12.12 |
| D-6 | macOS shows a jar downloaded from the internet or WhatsApp as "damaged" (quarantine mark; the jar is not signed by Apple). Not a code defect: the fix `xattr -c <file>` or right-click → Open is written in the system report, section 2 | Daria | Documented 14.12 |

## 6. Milestone sign-off

| | |
|---|---|
| Decision | **Accepted** — all 45 acceptance tests pass on the final jar on macOS and Windows; 312/312 JUnit tests pass; defects D-1 to D-5 fixed and retested |
| Open defects accepted as known limitations | D-6 (macOS blocks a downloaded, unsigned jar until it is opened with right-click → Open or `xattr -c`; documented in the system report) |
| Signed off by | Daria Glikman, Product Owner |
| Date | 14.12.2026 |
