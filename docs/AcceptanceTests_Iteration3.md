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

| US | Test class | Owner | SRS IDs | Status (11.12) |
|---|---|---|---|---|
| 1 | `SysDataHistoryTest` (29 tests) | Daria | FR-SI-02, FR-HIS-01–04, NFR-REL-01–03, NFR-PERF-04 | On `main` (PR #33, #34) |
| 1 | `GameRecordTest` (18 tests) | Alina | FR-HIS-01, DC-06 | On `main` (PR #35) |
| 1 | `GameEndHistoryTest` (13 tests) | Daria | FR-END-03, FR-HIS-01/02 | Merged (PR #36, 11.12) — 13/13 pass on main 12.12 |
| 2 | `AdminCredentialTest` (14), `SysDataAdminTest` (7) | Roni | FR-ADM-01–04, NFR-SEC-02 | On `main` |
| 3 | `SysDataQuestionManagementTest` (15 tests) | Adi | FR-QM-02–04 | On `main` |
| 6 | All Iteration 1–2 test classes | all | all | On `main` |

Result of the full run on the accepted commit: _\_\_\_ tests, \_\_\_ failures_ (commit: \_\_\_\_, date: \_\_\_\_).

## 4. Manual acceptance tests (run the jar)

Run on two computers: one Windows 10/11 and one macOS 13+ (DC-07, NFR-POR-01).

### US 1 — Game history (FR-HIS-01–04, FR-END-03, FR-UI-07, NFR-REL-02/03, NFR-PERF-04)

| ID | Description | Preconditions | Steps | Test data | Expected | Actual | Result |
|---|---|---|---|---|---|---|---|
| AT-1.1 | First completed game creates the history file | No `~/.cobra-ludo/history.csv` | Play an Easy game to the end | 2 players: Noa, Itay | Results appear; `history.csv` exists with the header row and one record | | |
| AT-1.2 | Record follows the course template | AT-1.1 done | Open `history.csv` in a text editor | – | Columns: gameID, difficulty, timestamp, 1st–4th place names, game_duration (HH:MM:SS); 3rd and 4th place empty | | |
| AT-1.3 | A new game keeps the old records | AT-1.1 done | Play a Medium game with 4 players to the end | Noa, Itay, Maya, Dan | `history.csv` has 2 records; the first is unchanged | | |
| AT-1.4 | Game History screen shows all games | AT-1.3 done | Main Menu → Game History | – | Table shows both games: places, difficulty, timestamp, duration | | |
| AT-1.5 | A game left before the end is not saved | AT-1.3 done | Start a game → Back to Menu → Leave game | – | `history.csv` still has 2 records | | |
| AT-1.6 | Exit during a game does not save it | AT-1.3 done | Start a game → Exit → Exit | – | `history.csv` still has 2 records | | |
| AT-1.7 | A damaged row is skipped | AT-1.3 done; app closed | Add a line `abc,,,` to `history.csv`, start the app, open Game History | 1 damaged row | The 2 valid games are shown; no crash | | |
| AT-1.8 | A save failure still shows the results | App closed | Make `history.csv` read-only (or a folder), play a game to the end | – | An error message about saving; the results screen still appears; the app keeps running | | |
| AT-1.9 | History of 1,000 games opens fast | A `history.csv` with 1,000 valid records | Main Menu → Game History, measure the time | 1,000 records | All records shown within 5 s (NFR-PERF-04) | | |
| AT-1.10 | Empty history | No `history.csv` | Main Menu → Game History | 0 records | Empty table or a "no games yet" message; no error | | |

### US 2 — Administrator access (FR-ADM-01–04, FR-NAV-02, FR-UI-09, NFR-SEC-02)

| ID | Description | Preconditions | Steps | Test data | Expected | Actual | Result |
|---|---|---|---|---|---|---|---|
| AT-2.1 | Question Management never opens the wizard directly | App on Main Menu | Main Menu → Question Management | – | Administrator Login opens, not the wizard | | |
| AT-2.2 | Password is masked | AT-2.1 | Type a password | any text | Only dots are shown | | |
| AT-2.3 | Wrong password is rejected | AT-2.1 | Type a wrong password → Log in | wrong password (valid class: wrong) | Error message; the wizard does not open | | |
| AT-2.4 | Empty password is rejected | AT-2.1 | Log in with an empty field | "" (invalid class: empty) | Error message; the wizard does not open | | |
| AT-2.5 | Correct password opens the wizard | AT-2.1 | Type the predefined password (administrator guide) → Log in | correct password | The wizard opens | | |
| AT-2.6 | Closing the wizard ends the session | AT-2.5 | Close the wizard → Question Management again | – | The login screen appears again | | |
| AT-2.7 | Password is not stored as plain text | – | Open `~/.cobra-ludo/admin.dat` in a text editor | – | The password text does not appear; a salt and a hash are stored | | |
| AT-2.8 | Back to Menu from the login | AT-2.1 | Back to Menu | – | Main Menu appears | | |

### US 3 — Question management (FR-QM-01–04, FR-UI-10, FR-QST-05)

| ID | Description | Preconditions | Steps | Test data | Expected | Actual | Result |
|---|---|---|---|---|---|---|---|
| AT-3.1 | All questions are listed | Logged in (AT-2.5) | Look at the table | current bank | Every question with ID, text, level, four answers and the correct answer | | |
| AT-3.2 | Add a valid question | AT-3.1 | Add → fill all fields → Save | new ID, text, Easy, 4 different answers, correct = 2 | Success message; the question is in the table | | |
| AT-3.3 | Duplicate ID is rejected | AT-3.1 | Add with an existing ID | ID of an existing question | Rejected with an explanation; nothing saved | | |
| AT-3.4 | Empty text is rejected | AT-3.1 | Add with empty text | text = "" | Rejected with an explanation | | |
| AT-3.5 | Duplicate answers are rejected | AT-3.1 | Add with two equal answers | answers A, A, B, C | Rejected with an explanation | | |
| AT-3.6 | Edit a question | AT-3.1 | Select a question → Edit → change the text → Save | new text | Success message; the table shows the new text | | |
| AT-3.7 | Edit cannot leave a level empty | Only one question left in a level (test bank) | Change that question's level | Easy → Hard | Rejected with an explanation | | |
| AT-3.8 | Delete after confirmation | Bank has more than 30 questions | Select → Delete → Cancel, then Delete → Confirm | – | Cancel keeps it; Confirm removes it | | |
| AT-3.9 | Delete below 30 is rejected | Bank has exactly 30 questions (boundary) | Delete any question | – | Rejected: at least 30 questions must remain | | |
| AT-3.10 | Changes are kept between runs | AT-3.2 done | Close the app, start it again, log in | – | The added question is still there | | |
| AT-3.11 | Changes apply from the next game only | AT-3.2 done | Start a game: try to open Question Management during the game; then finish or leave it and start a new game | – | The wizard cannot be opened from a running game, so the running game is not affected; the new game is created with the updated bank | | |

### US 4 — Reliability and delivery (NFR-REL-01, NFR-POR-01, NFR-PERF-01–04, FR-NAV-05, DC-07)

| ID | Description | Preconditions | Steps | Test data | Expected | Actual | Result |
|---|---|---|---|---|---|---|---|
| AT-4.1 | The jar starts with a double click | Java 17+ installed | Double-click `ludo-cobra-iteration3.jar` | Windows and macOS | Main Menu appears | | |
| AT-4.2 | Startup time | No other heavy programs | Measure from double click to Main Menu | – | ≤ 5 s (NFR-PERF-03) | | |
| AT-4.3 | Board generation time | On Game Setup | Start a Hard game with 4 players, measure | Hard, 4 players | Board shown within 5 s (NFR-PERF-02) | | |
| AT-4.4 | Screen update time | During a game | Roll and move | – | Board, dice and current player update within 1 s (NFR-PERF-01) | | |
| AT-4.5 | Damaged question bank | App closed | Replace `questions.enc` with a text file, start the app | damaged file | A clear message; the app keeps running | | |
| AT-4.6 | Missing administrator file | App closed | Rename `admin.dat`, start the app, try to log in | – | A clear message; the app keeps running | | |
| AT-4.7 | Data stays in the user's folder | – | After playing, look for data files | – | All data is in `~/.cobra-ludo`; nothing next to the jar | | |
| AT-4.8 | Exit after a finished game | A game just ended | Exit → Exit | – | The app closes; the last game is in `history.csv` (FR-NAV-05) | | |

### US 5 — Maintainability (DC-03, DC-05, NFR-MNT-03)

| ID | Description | Preconditions | Steps | Test data | Expected | Actual | Result |
|---|---|---|---|---|---|---|---|
| AT-5.1 | Class diagram matches the code | All PRs merged | Compare `docs/ClassDiagram_COBRA.png` with `ModelPackage` | new classes and methods of Iteration 3 | Every new class and public method appears in the diagram | | |
| AT-5.2 | All data goes through SysData | – | Search the View and Controller code for file access | `Files.`, `FileReader`, `FileWriter` | Only SysData reads or writes data files | | |
| AT-5.3 | New public classes have Javadoc | – | Open each new class of Iteration 3 | – | Class Javadoc says its responsibility; non-trivial methods have parameters and return values described | | |

### US 6 — Regression (all)

| ID | Description | Preconditions | Steps | Test data | Expected | Actual | Result |
|---|---|---|---|---|---|---|---|
| AT-6.1 | Complete Easy game | Fresh start | Play to the end | 2 players | Results shown and saved | | |
| AT-6.2 | Complete Medium game with questions and surprises | Fresh start | Play to the end | 3 players | Questions and surprises work; results shown and saved | | |
| AT-6.3 | Complete Hard game | Fresh start | Play to the end | 4 players | Results shown and saved | | |
| AT-6.4 | Iteration 1 checklist | – | Run `docs/AcceptanceTests_Iteration1.md` | – | All tests pass | | |
| AT-6.5 | Iteration 2 scenarios | – | Run the 31 scenarios of the Iteration 2 system report | – | All scenarios behave as described | | |

## 5. Run log

| Date | Tester | Computer (OS, Java) | Commit | Tests run | Passed | Failed | Issues opened |
|---|---|---|---|---|---|---|---|
| | | | | | | | |

## 6. Milestone sign-off

| | |
|---|---|
| Decision | Accepted / Rejected |
| Open defects accepted as known limitations | |
| Signed off by | Daria Glikman, Product Owner |
| Date | |
