# COBRA Ludo — Iteration 3 Question Management Acceptance Results

**Run date:** 12 December 2026  
**Scope:** US 3 (AT-3.1 through AT-3.11), administrator session test AT-2.6, and five supplemental validation cases  
**References:** COBRA SRS §3.2.12 and [Iteration 3 acceptance tests](AcceptanceTests_Iteration3.md)  
**Environment:** macOS 15.6 on Apple Silicon, Temurin 21.0.13, JavaFX 17.0.10. The checked-out sources were freshly compiled with `javac --release 17`.

**Result:** 17 passed, 0 failed. The run covered all 11 US 3 cases plus six additional checks. These are automated GUI acceptance results. A temporary harness opened real JavaFX windows, populated controls, fired buttons, and inspected dialogs, messages, and table cells. The run covered application behavior at the JavaFX control level. It did not measure visual layout or physical mouse and keyboard interaction.

Both JavaFX processes used the same isolated temporary `user.home` and a synthetic encrypted bank. The fixture started with 31 questions: 29 Easy, one Medium, and one Hard. The test administrator credential was generated for the fixture. The second process reopened the same temporary bank to verify persistence across a JVM restart.

## US 3 acceptance cases

| Test ID | Action and test data | Expected result | Actual result | Result |
|---|---|---|---|---|
| AT-3.1 | Log in and inspect every row of the 31-question bank. | All rows show ID, text, difficulty, four answers, and the correct answer. | All eight column headers and all 248 cell values matched the fixture. | PASS |
| AT-3.2 | Add Easy question ID 32 with four different answers and select answer 2. | Success message and a new row. | The wizard displayed `Question added.` and listed ID 32 with correct answer 2. | PASS |
| AT-3.3 | Add a valid question using existing ID 1. | Explain the duplicate ID and reject the save. | The editor displayed `This question ID is already in use.` and stayed open. The row count and encrypted file were unchanged. | PASS |
| AT-3.4 | Add question ID 33 with blank question text. | Explain the missing text and reject the save. | The editor displayed `Question text is empty` and stayed open. The row count and encrypted file were unchanged. | PASS |
| AT-3.5 | Add question ID 33 with answers A, A, B, and C. | Explain the duplicate answer and reject the save. | The editor displayed `Answer 2 repeats another answer` and stayed open. The row count and encrypted file were unchanged. | PASS |
| AT-3.6 | Edit the text of ID 31. | Success message and updated text under the same ID. | The ID field was read-only. The wizard displayed `Question updated.` and ID 31 showed `Updated Hard fixture?`. | PASS |
| AT-3.7 | Change ID 31, the only Hard question, to Easy. | Explain that a level would become empty and reject the edit. | The editor displayed `At least one question must remain at the HARD level.` ID 31 remained Hard and the encrypted file was unchanged. | PASS |
| AT-3.8 | Select ID 1 in a 32-question bank. Cancel the first confirmation, then confirm a second attempt. | Cancel preserves the question. Confirm deletes it and shows success. | The confirmation named ID 1. Cancel left 32 rows and the file unchanged. Confirm removed ID 1, left 31 rows, and displayed `Question deleted.` | PASS |
| AT-3.9 | Delete ID 2 to reach 30 questions, then confirm deletion of ID 3. | The deletion from 31 to 30 succeeds. The deletion from 30 to 29 is rejected with an explanation. | ID 2 was deleted. The second confirmation was followed by `At least 30 questions must remain.` ID 3 remained listed, the count stayed at 30, and the encrypted file was unchanged by the rejected deletion. | PASS |
| AT-3.10 | Exit the first JVM, launch a second JVM against the same fixture directory, and log in. | Accepted additions, edits, and deletions persist. | The bank reopened with 30 rows. ID 32 retained its text and correct answer. ID 31 retained its updated text. IDs 1 and 2 were absent. | PASS |
| AT-3.11 | Start a game using the saved bank, inspect its screen and deck, then leave it through the UI. Add ID 33 through the wizard and start a second game. | The active game screen offers no route into the wizard. Saved changes are reflected in a new game's deck. | The first deck contained the previously saved ID 32. Its screen exposed no Admin Login or Add button or question table. Its deck still excluded ID 33 after the update. The next game's deck contained ID 33. | PASS |

## Session and supplemental validation

| Test ID | Action and test data | Expected result | Actual result | Result |
|---|---|---|---|---|
| AT-2.6 | Choose **Back to Menu** from the wizard, then reopen **Admin Login**. | The session ends and the password is required again. | The session became unauthenticated. The password field appeared and Add was unavailable until a fresh login succeeded. | PASS |
| EX-empty-id | Save an add form with a blank ID. | Explain that a valid ID is required. | The editor displayed `Enter a positive whole number for the ID.` The row count and encrypted file were unchanged. | PASS |
| EX-empty-answer | Save an add form with answer 3 blank. | Identify the blank answer and reject the save. | The editor displayed `Answer 3 is empty`. The row count and encrypted file were unchanged. | PASS |
| EX-empty-level | Save an add form without a difficulty selection. | Explain the missing difficulty and reject the save. | The editor displayed `Level is missing`. The row count and encrypted file were unchanged. | PASS |
| EX-empty-correct | Save an add form without selecting a correct answer. | Explain that a correct-answer position is required. | The editor displayed `The correct answer must be one of answers 1–4`. The row count and encrypted file were unchanged. | PASS |
| EX-last-level-delete | In a 32-question bank, confirm deletion of ID 31, the only Hard question. | Reject deletion because it would leave Hard empty even though 31 questions would remain. | The wizard displayed `At least one question must remain at the HARD level.` ID 31 remained in the table, the count stayed at 32, and the encrypted file was unchanged. | PASS |
