# COBRA Ludo — Iteration 3 Black-Box Tests

**Developer:** Adi Belso  
**Reference documents:** COBRA SRS (§3.2.12, pp. 15–16), `WORK_PLAN_ITERATION3.md` (§§2 and 4.1), `docs/AcceptanceTests_Iteration3.md` (US 3), and `docs/AdminGuide.md`

Each case uses equivalence partitioning and isolates one rejection rule.

## BB-ADI-01 — Reject a question with duplicate answers

**Developer:** Adi Belso  
**Requirement:** FR-QM-02  
**Original SRS wording**

> FR-QM-02 (P3) - The wizard shall allow adding and editing questions. Each question shall have a unique ID, non-empty text, a difficulty of Easy, Medium or Hard, four non-empty distinct answers and exactly one correct answer. Invalid changes, including edits leaving a difficulty level without questions, shall be rejected with an explanation.
>
> High priority: enables updates while preserving question validity and availability.

**Description:** Submit a new question with four nonblank answer fields, two of which contain the same text. Verify that the wizard explains the rejection and leaves the bank unchanged.

### Equivalence classes

| Input category | Valid class | Invalid classes |
|---|---|---|
| Question ID | Unused positive integer | Existing ID. Blank, non-integer or non-positive ID. |
| Question text | Nonblank | Blank or missing. |
| Difficulty | Easy, Medium or Hard | No difficulty selected. |
| Answers | Four nonblank, distinct answers | At least one missing or blank answer. Four nonblank answers with a duplicate. |
| Correct answer | One of positions 1–4 selected | No correct answer selected. |
| Difficulty coverage after an edit | Every difficulty retains a question | An edit leaves a difficulty empty. This class applies to edits. |

### Test case

| Item | Test case |
|---|---|
| Preconditions | Open Question Management as an authenticated administrator with a valid test bank containing IDs 1–31 and questions at all three difficulty levels. |
| Input | Select **Add**. Enter ID `32`, question text `Which technique groups inputs expected to behave alike?`, difficulty `Medium`, and answers `Equivalence partitioning`, `Equivalence partitioning`, `Code review`, and `Load testing`, in that order. Select answer number `1` as correct, then select **Save**. |
| Input classification | ID `32` is unused and positive. The question text is nonblank. `Medium` is an available difficulty. All four answer fields are nonblank, but positions 1 and 2 are duplicates. Correct-answer position `1` is within the allowed range. |
| Expected output | The wizard rejects the save and displays `Answer 2 repeats another answer`. The editor stays open. After cancelling the editor and reopening Question Management, ID `32` is absent and the bank still contains 31 questions. |

## BB-ADI-02 — Reject deletion of the last question at a difficulty

**Developer:** Adi Belso  
**Requirement:** FR-QM-03  
**Original SRS wording**

> FR-QM-03 (P3) - The wizard shall allow deleting a selected question after confirmation. Deletion shall be rejected with an explanation if it would leave fewer than 30 questions or any difficulty level without questions.
>
> High priority: prevents accidental deletion and preserves the required bank.

**Description:** Confirm deletion of the only Hard question from a 31-question bank. The proposed deletion would leave 30 questions, so the case isolates the requirement to retain at least one question per difficulty.

### Equivalence classes

| Input category | Valid class | Invalid classes |
|---|---|---|
| Question selected for deletion | Existing question selected | No question selected. The wizard disables **Delete** in this state. |
| Confirmation | Confirm submits the request | Cancel dismisses the request without deleting the question. |
| Total after deletion | At least 30 questions would remain | Fewer than 30 questions would remain. |
| Difficulty coverage after deletion | At least one question would remain at every difficulty | At least one difficulty would have no questions left. |

### Test case

| Item | Test case |
|---|---|
| Preconditions | Open Question Management as an authenticated administrator with a valid test bank containing 29 Easy questions (IDs 1–29), one Medium question (ID 30), and one Hard question (ID 31). |
| Input | Select ID `31` in the table, select **Delete**, then confirm with **Delete**. |
| Input classification | ID `31` is an existing selection. The projected total of 30 is valid. The projected count of zero Hard questions is invalid. Confirming the dialog submits the deletion request. |
| Expected output | The wizard rejects the deletion and displays `At least one question must remain at the HARD level.` After dismissing the message and reopening Question Management, ID `31` is still listed as Hard and the bank still contains 31 questions. |
