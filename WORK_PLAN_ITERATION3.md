# COBRA Ludo — Iteration 3 Work Plan

Source: SDP §5.2.1 (Iteration 3 user stories), §5.2.2 (schedule), §5.3.4 (quality control), §6.1 (roles rotate between iterations), §7.2–7.3 (verification and documentation), and Exercise 6 (Iteration 3 deliverables).
Iteration 3: **07.12.2026 – 20.12.2026** — *Complete System and Final Integration*.
Goal (SDP): complete the entire required system, integrate persistence and administrator functionality, apply the required design patterns, and prepare a final verified release.
Milestone (SDP §5.2.2): a complete system satisfying the project requirements and ready for final submission.

| Role | Member |
|---|---|
| Product Owner + Developer | Daria Glikman |
| Scrum Master + Developer | Roni Gurevich |
| Developer | Adi Belso |
| Developer | Alina Pavlicheva |

Role rotation: Iteration 1 had Roni as Product Owner and Daria as Scrum Master; Iteration 2 had Adi and Alina. In Iteration 3, Roni and Daria take the role they have not held yet.

The branching model, PR rules and daily routine stay as in [WORK_PLAN.md](WORK_PLAN.md) §1: `dev/<name>` branches, reviewed Pull Requests only, merge `main` into your branch before every PR, and `mvn clean package` must pass.

---

## 0. What is left in the code

Iterations 1–2 are on `main` (tag `v0.2-iteration2`). These parts are still stubs that throw `UnsupportedOperationException`:

| Class | Missing |
|---|---|
| `GameRecord` | `fromGame`, `toCsvRow`, `fromCsvRow` |
| `AdminCredential` | `verifyPassword` (owner was TBD; now Roni) |
| `SysData` | `loadHistory`, `appendGameRecord`, `loginAdmin`, `logoutAdmin`, `isAdminAuthenticated`, `loadAdminCredential`, `addQuestion`, `updateQuestion`, `deleteQuestion` |
| `GameManager` | `finishGame` |
| `AppNavigator` | Game History and Question Management still show "available in a later version" |

Each developer gets one complete feature: Model, SysData part and screen. Each also writes the JUnit class for the code they built.

---

## 1. Day 0 (07–09.12): agree the shared interfaces

Roni (SM) runs the meeting, Daria (PO) confirms priorities, and every change goes into `docs/ClassDiagram_COBRA.drawio` in the same PR.

Already in the class diagram, to be implemented as specified:
- `GameRecord`: `gameId`, `difficulty`, `timestamp`, `rankedPlayerNames`, `durationSeconds`; `fromGame(Game)`, `toCsvRow()`, `fromCsvRow(String)`.
- `SysData`: `loadHistory(): List<GameRecord>`, `appendGameRecord(GameRecord)`, `loginAdmin(String): boolean`, `logoutAdmin()`, `isAdminAuthenticated()`, `addQuestion` / `updateQuestion` / `deleteQuestion` returning the list of validation errors (empty = accepted).
- `AdminCredential`: `salt`, `passwordHash`, `verifyPassword(String)`.
- `GameManager.finishGame(): GameRecord`.

To decide on Day 0:
- **History CSV columns.** Use the course template [4] unchanged: `gameID, difficulty, timestamp, 1st_place_name … 4th_place_name, game_duration` (HH:MM:SS). Fields may be added at the end only (DC-06).
- **Reporting save failures.** Proposal: `appendGameRecord` and the question write methods throw `IllegalStateException` with a plain-English message, as `saveQuestions()` already does; the Controller shows it with `Dialogs.notice`.
- **Default `admin.dat`.** Proposal: packed in the jar and copied into `~/.cobra-ludo/` on first run, the same way as the default question bank. The predefined password goes only in the administrator guide.
- **"Questions in a database" (Exercise 6).** Our SRS (FR-SI-03, NFR-SEC-01) stores the bank encrypted in `questions.enc` through SysData. Daria (PO) confirms with the lecturer that this counts; if not, it becomes a change request (SDP §5.3.1).

---

## 2. Task allocation per branch

### `dev/alina` — Alina Pavlicheva (history records and Game History screen)

| US | SRS ID | Task |
|---|---|---|
| 1 | FR-HIS-01, DC-06 | `GameRecord.fromGame`: places in finishing order, duration from the game timer, new timestamp |
| 1 | FR-HIS-01, DC-06 | `toCsvRow` / `fromCsvRow` in the template [4] format; unused places stay empty; fields with commas or quotes are escaped |
| 1 | FR-UI-07, FR-HIS-03, FR-NAV-03 | `GameHistoryView` (new View class): table of records (places, difficulty, timestamp, duration) with Back to Menu |
| 1 | FR-UI-01, NFR-PERF-04 | `AppNavigator.showGameHistory()`: connect the Main Menu button; show a notice if the history cannot be read |
| 5 | DC-03 | Update the class diagram (drawio and PNG) with the new classes and methods of all branches |
| 6 | — | JUnit: `GameRecordTest` (at least 10 tests) |

### `dev/daria` — Daria Glikman (Product Owner: history saving, game end, acceptance)

| US | SRS ID | Task |
|---|---|---|
| 1 | FR-SI-02, FR-HIS-02, FR-HIS-04 | `SysData.appendGameRecord`: create `history.csv` with the header if missing; append without losing existing records |
| 1 | NFR-REL-03 | Safe write: write to a temporary file, then replace `history.csv`, so a failed save never damages saved data |
| 1 | NFR-REL-02 | `SysData.loadHistory`: skip malformed rows and keep the valid ones |
| 1 | FR-END-03, FR-HIS-02 | `GameManager.finishGame()`: at game end, save the record before the results appear; on failure, show an error and still show the results; never save an abandoned game |
| 4 | FR-NAV-05 | Check that Exit closes only after the history save has finished |
| 6 | — | JUnit: `SysDataHistoryTest` (at least 10 tests) |
| PO | — | Prioritise the backlog, run the acceptance tests (section 3), write the system report and sign off the milestone |

### `dev/roni` — Roni Gurevich (Scrum Master: administrator access, reliability)

| US | SRS ID | Task |
|---|---|---|
| 2 | FR-ADM-01, FR-ADM-03, FR-SI-04 | `AdminCredential`: salted password hash (PBKDF2) and `verifyPassword`; one predefined account, no self-registration; default `admin.dat` |
| 2 | FR-ADM-02, FR-ADM-04, NFR-SEC-02 | `SysData.loginAdmin` / `logoutAdmin` / `isAdminAuthenticated`; the session ends when the wizard closes |
| 2 | FR-UI-09, FR-NAV-02 | `AdminLoginView` (new View class): masked password field, error after a failed attempt, Back to Menu; Question Management always opens it first |
| 4 | NFR-REL-01, FR-SI-03 | Every file read/write failure (questions, history, credentials) shows a clear message without closing the application |
| 4 | NFR-POR-01, DE-01 | Check that all data files stay under `~/.cobra-ludo/` with no machine-specific paths, and that resources load from inside the jar |
| 6 | OR-02, AS-04 | Collect the 8 new questions (2 per member), add them through the wizard, and update the default bank packed in the jar to 40 questions |
| 6 | — | JUnit: `AdminCredentialTest` (at least 10 tests) |
| SM | — | Run Day 0 and check-ins; track reviews and defects in GitHub (SDP §5.3.4); keep `mvn test` green before every merge; write the Iteration 3 Scrum report |

### `dev/adi` — Adi Belso (Question Management Wizard, final jar)

| US | SRS ID | Task |
|---|---|---|
| 3 | FR-QM-02, NFR-SEC-02 | `SysData.addQuestion` / `updateQuestion`: check that the administrator is logged in; reject duplicate IDs, empty text, missing or duplicate answers, or a level left without questions, with an explanation |
| 3 | FR-QM-03 | `SysData.deleteQuestion`: reject if fewer than 30 questions would remain or a level would be left empty |
| 3 | FR-QM-04, FR-QST-05 | Save accepted changes encrypted through SysData; confirm success or show an error; changes apply from the next game and do not affect a running one |
| 3 | FR-UI-10, FR-QM-01, FR-NAV-03 | `QuestionManagementView` (new View class): table of all questions (ID, text, level, four answers, correct answer), add/edit form, delete with confirmation; closing it logs the administrator out |
| 4 | DC-07, OR-01, NFR-PERF-01–03 | Build the final jar `ludo-cobra-iteration3` and run it on Windows and macOS, including startup and board-generation times |
| 5 | OR-03 | Update `README.md` (build and run) and write the user guide |
| 6 | — | JUnit: `SysDataQuestionManagementTest` (at least 10 tests) |

---

## 3. Acceptance tests (Daria, Product Owner)

Run on `main` after the related PRs are merged. Each test has a JUnit part where possible and a manual part in `docs/AcceptanceTests_Iteration3.md`, recording expected and actual results (SDP §7.2). SDP §7.2 says another member must independently check the PO's own code, so Alina checks Daria's history saving and game-end flow.

| US | SRS IDs covered | Acceptance test |
|---|---|---|
| 1 | FR-HIS-01–04, FR-END-03, FR-UI-07, NFR-REL-02/03 | Complete games are saved and shown; missing file is created; damaged row is skipped; save failure still shows results |
| 2 | FR-ADM-01–04, FR-NAV-02, FR-UI-09, NFR-SEC-02 | Correct and wrong password; wizard never opens directly; re-login needed after closing the wizard |
| 3 | FR-QM-01–04, FR-UI-10, FR-QST-05 | View, add, edit and delete; each rejection rule; changes appear in the next game only |
| 4 | NFR-REL-01, NFR-POR-01, NFR-PERF-01–04, FR-NAV-05, DC-07 | File errors do not crash the app; the jar runs on Windows and macOS within the required times |
| 5 | DC-03, DC-05, NFR-MNT-03 | Class diagram matches the code; new screens use SysData for all data; new public classes have Javadoc |
| 6 | All | Regression: a complete Easy, Medium and Hard game and the Iteration 1–2 checklists still pass |

---

## 4. Exercise 6 deliverables

### 4.1 Tests (Exercise 6 §2)

Each member designs 2 white-box and 2 black-box tests and writes one JUnit class with at least 10 tests. Pick code or requirements with at most 5 conditions or loops, as Exercise 6 recommends. Suggested targets (each member tests the code they built):

| Member | JUnit class (≥ 10 tests) | White-box (2) | Black-box (2) |
|---|---|---|---|
| Alina | `GameRecordTest` | `GameRecord.toCsvRow`, `GameRecord.fromCsvRow` | FR-HIS-01, FR-HIS-03 |
| Daria | `SysDataHistoryTest` | `SysData.loadHistory`, `GameManager.finishGame` | FR-HIS-04, FR-END-03 |
| Roni | `AdminCredentialTest` | `AdminCredential.verifyPassword`, `SysData.loginAdmin` | FR-ADM-02, FR-UI-09 |
| Adi | `SysDataQuestionManagementTest` | `SysData.deleteQuestion`, `SysData.addQuestion` | FR-QM-02, FR-QM-03 |

For each test, record what Exercise 6 asks for:
- **White-box:** Test ID, short description, the code under test, control-flow graph, coverage type (statement or branch) and the branches covered, one test case (input, expected output, path through the graph), developer name.
- **Black-box:** Test ID, short description, full requirement text, equivalence classes, one test case (input, expected output, class of each input value), developer name.
- **JUnit:** results table with Test ID, Description, Expected Value, Actual Value, Result (pass/fail), Developer.

Everything goes into `iteration3_tests_COBRA` (Word or PDF). Roni collects the sections; each member writes their own.

### 4.2 Question bank (Exercise 6 §5)

Grow the bank from 32 to 40: each member writes 2 original questions with four answers and one correct answer. Cover the course topics not yet in the bank: development methods, requirements, surveys, testing and maintenance (the current 32 cover architecture). Send them to Roni by 14.12.

### 4.3 Reports

| Document | Content | Owner |
|---|---|---|
| `iteration3_report_COBRA` | Continue the Iteration 1–2 report: how to run the system, inputs, expected results in different scenarios, what the player can do, how we tested | Daria |
| `iteration3_scrumReport_COBRA` | The same Scrum report file, continued with Iteration 3 | Roni |
| Administrator guide (OR-03) | Login, wizard actions, validation rules, predefined password | Roni |
| `README.md`, user guide (OR-03) | Build, run and play | Adi |

---

## 5. Schedule and merge order

| Window | Alina | Daria | Roni | Adi |
|---|---|---|---|---|
| **07–09.12** (Day 0) | Agree `GameRecord` and CSV format | Prioritise backlog; ask about "database" | Run planning; agree SysData and admin interfaces | Agree wizard validation rules |
| **09–14.12** (US 1–3) | `GameRecord`, `GameHistoryView` | `appendGameRecord`, `loadHistory`, `finishGame` | `AdminCredential`, login, `AdminLoginView` | Question add/edit/delete, `QuestionManagementView` |
| **14.12** | ▶ PRs for US 1–3 merged | Acceptance tests US 1–3 | 8 questions collected | |
| **14–16.12** (US 4–5) | Class diagram; JUnit class | Exit check; JUnit class | Error handling, paths; 40-question bank; JUnit class | JUnit class; README |
| **16.12** | ▶ PRs for US 4–5 merged | Acceptance tests US 4–5 | | |
| **17–18.12** (US 6) | White/black-box tests; fix defects | Regression and acceptance on two computers | White/black-box tests; fix defects | Jar on Windows and macOS; user guide |
| **19.12** | Review the report and tests file | System report; milestone sign-off | Scrum report; tests file; tag `v0.3-iteration3` | Final jar rebuilt from the tagged commit |
| **20.12, 23:59** | Submit: `iteration3_COBRA` (source code, jar, JUnit tests), `iteration3_scrumReport_COBRA`, `iteration3_report_COBRA`, `iteration3_tests_COBRA` | | | |

Merge order inside each window: Model before View (Alina's `GameRecord` before Daria's `appendGameRecord`, Roni's `SysData` login before Adi's write methods check it, every Model PR before its screen).

---

## 6. Reviews (SDP §5.3.4)

| Code | Reviewer | Control intensity |
|---|---|---|
| Alina: `GameRecord`, `GameHistoryView` | Daria | Moderate: wrong format breaks the required CSV template |
| Daria: history saving, `finishGame` | Alina | High: a failed save must not lose history (R-05); independent check of the PO's code |
| Roni: `AdminCredential`, login | Adi | High: protects the question bank (DC-08) |
| Adi: question add/edit/delete, wizard | Roni | High: invalid changes could leave a level without questions (R-05) |
| Final jar | Daria | High: a jar that does not run gets 0 (R-06) |

---

## 7. Conflict hotspots

- **`SysData` (Daria ↔ Roni ↔ Adi).** Daria owns the history methods, Roni the admin methods, Adi the question write methods. Roni pushes `isAdminAuthenticated` first, because Adi's write methods call it. Do not reformat other people's methods.
- **`AppNavigator` (Alina ↔ Roni ↔ Adi).** Alina adds `showGameHistory`; Roni adds the login screen and passes control to Adi's wizard after a successful login. Each adds only their own method and Main Menu callback.
- **Class diagram (everyone ↔ Alina).** Alina owns the drawio file this iteration; send her your new members instead of editing it in parallel.
- **Default question bank (Roni ↔ Adi).** Only Roni changes `src/mvc/resources/data/questions.enc`, after Adi's wizard is merged.

---

## 8. Workload summary

| Member | Dev tasks | Other |
|---|---|---|
| Alina | 5 | Class diagram; 2 white-box, 2 black-box, 1 JUnit class, 2 questions |
| Daria | 5 | Product Owner: acceptance tests, system report, sign-off; 2 + 2 tests, 1 JUnit class, 2 questions |
| Roni | 5 | Scrum Master: regression, Scrum report, tests file, admin guide, question bank; 2 + 2 tests, 1 JUnit class, 2 questions |
| Adi | 5 | Final jar, README and user guide; 2 + 2 tests, 1 JUnit class, 2 questions |
