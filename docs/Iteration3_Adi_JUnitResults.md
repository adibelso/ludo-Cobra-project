# COBRA Ludo — Iteration 3 JUnit Results

**Developer:** Adi Belso  
**Source revision:** `5481e5d`  
**Test class:** `src/test/java/ModelPackage/SysDataQuestionManagementTest.java`

**Run result:** 15 passed, 0 failed, 0 skipped. The focused run used JUnit Platform after a fresh compilation with `javac --release 17`. The Actual Value entries summarize the observations confirmed by the passing assertions.

| Test ID | Description | Expected Value | Actual Value | Result (Pass/Fail) | Developer |
|---|---|---|---|---|---|
| QM01 | Add a valid question with commas, quotes, and a line break | Empty error list, no plaintext question text in the stored data, 32 questions after reload, and exact text preserved. | Empty error list returned. Stored data did not contain the plaintext question text. Reload returned 32 questions with the exact text preserved. | Pass | Adi Belso |
| QM02 | Reject writes after administrator logout | Add, update, and delete each return `Log in as administrator to change the question bank.` The bank stays at 31 questions. | All three operations returned the login error. The bank still contained 31 questions. | Pass | Adi Belso |
| QM03 | Reject a duplicate question ID | Return `This question ID is already in use.` Preserve the file byte-for-byte and keep 31 questions in memory. | The duplicate-ID error was returned. File bytes matched the original and the in-memory count was 31. | Pass | Adi Belso |
| QM04 | Reject blank question text | Return `Question text is empty`. | Returned `Question text is empty`. | Pass | Adi Belso |
| QM05 | Reject a blank third answer | Return `Answer 3 is empty`. | Returned `Answer 3 is empty`. | Pass | Adi Belso |
| QM06 | Reject duplicate answers during an update | Return `Answer 3 repeats another answer` for answers that match after trimming and case normalization. | Returned `Answer 3 repeats another answer`. | Pass | Adi Belso |
| QM07 | Persist an update while retaining its ID | Empty error list. After reload, ID `1` has text `Updated text?`, difficulty `MEDIUM`, and correct answer `Third`. | Empty error list returned. Reload showed ID `1` with the expected text, difficulty, and correct answer. | Pass | Adi Belso |
| QM08 | Reject an update that would empty the Hard difficulty | Return `At least one question must remain at the HARD level.` The existing question remains `HARD`. | The Hard-level error was returned and the question remained `HARD`. | Pass | Adi Belso |
| QM09 | Allow deletion that leaves exactly 30 questions | Empty error list. After reload, the bank contains 30 questions and ID `1` is absent. | Empty error list returned. Reload returned 30 questions and no question with ID `1`. | Pass | Adi Belso |
| QM10 | Reject deletion that would leave 29 questions | Return `At least 30 questions must remain.` The reloaded bank contains 30 questions. | The minimum-size error was returned and reload returned 30 questions. | Pass | Adi Belso |
| QM11 | Reject deletion of the last Hard question | Return `At least one question must remain at the HARD level.` A reload still yields 31 questions. | The Hard-level error was returned and reload returned 31 questions. | Pass | Adi Belso |
| QM12 | Reject update and deletion of an unknown ID | Both operations on ID `100` return `This question could not be found.` | Both operations returned the question-not-found error. | Pass | Adi Belso |
| QM13 | Handle a write failure and clean up temporary files | Throw `IllegalStateException` with a message containing `could not be saved`. Preserve the original list instance and marker content `keep`. Leave no `.tmp` files. | The expected exception and message were observed. The original list instance and marker content were preserved. No `.tmp` files remained. | Pass | Adi Belso |
| QM14 | Keep the current question deck stable after an update | Empty error list. The existing deck draws `Question 31?`. A new deck draws `New hard question?`. | Empty error list returned. The existing deck drew `Question 31?` and the new deck drew `New hard question?`. | Pass | Adi Belso |
| QM15 | Prevent writes after a failed question-bank load | Loading damaged data throws `IllegalStateException`. The later add returns `Load the question bank successfully before making changes.` and the damaged bytes remain unchanged. | The load threw the expected exception. The add returned the expected load-first error and the damaged bytes matched the original. | Pass | Adi Belso |
