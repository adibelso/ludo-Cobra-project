# COBRA Ludo — Iteration 3 White-Box Tests

**Developer:** Adi Belso  
**Source revision:** `5481e5d`  
**Source file:** `src/mvc/java/ModelPackage/SysData.java`

Both tests use branch coverage. The control-flow graphs (CFGs) show normal control flow within the method under test. Each helper call is represented as a single operation. The branch counts refer to the selected case and its method body.

## WB-ADI-01 — Reject a duplicate question ID

**Developer:** Adi Belso  
**Requirement:** FR-QM-02  
**Code under test:** `SysData.addQuestion(Question)`, lines 121–132

```java
public synchronized List<String> addQuestion(Question question) {
    List<String> errors = questionWriteErrors(question);
    if (!errors.isEmpty()) {
        return errors;
    }
    if (questionIndex(question.getId()) >= 0) {
        return List.of("This question ID is already in use.");
    }
    List<Question> candidate = new ArrayList<>(questions);
    candidate.add(question);
    return saveQuestionChange(candidate);
}
```

### Control-flow graph

```text
[A0] Entry
  |
  v
[A1] errors = questionWriteErrors(question)
  |
  v
<A2> !errors.isEmpty()?
  | True  --> [A3] Return errors ----------------------> [A7] Exit
  | False
  v
<A4> questionIndex(question.getId()) >= 0?
  | True  --> [A5] Return duplicate-ID error ----------> [A7] Exit
  | False
  v
[A6] Copy bank, add question, return saveQuestionChange(candidate)
  |
  v
[A7] Exit
```

| Item | Test case |
|---|---|
| Preconditions | An administrator is authenticated. The successfully loaded, encrypted test bank contains 31 valid questions with IDs 1–31. |
| Input | Call `addQuestion` with ID `1`, text `Question 1?`, difficulty `EASY`, answers `First`, `Second`, `Third`, `Fourth`, and correct-answer index `0` (First). |
| Expected output | The returned list contains exactly `This question ID is already in use.`. The in-memory bank still contains 31 questions, and `questions.enc` is byte-for-byte identical to its state before the call. |
| CFG path | A0 → A1 → A2 (False) → A4 (True) → A5 → A7 |
| Branches covered | A2 False (validation succeeds) and A4 True (ID found). The case covers 2 of 4 decision outcomes in this method. |
| JUnit evidence | `SysDataQuestionManagementTest.qm03RejectsDuplicateIdWithoutWriting` passed. |

## WB-ADI-02 — Reject deletion when exactly 30 questions remain

**Developer:** Adi Belso  
**Requirement:** FR-QM-03  
**Code under test:** `SysData.deleteQuestion(int)`, lines 150–165

```java
public synchronized List<String> deleteQuestion(int id) {
    List<String> errors = questionWriteErrors();
    if (!errors.isEmpty()) {
        return errors;
    }
    int index = questionIndex(id);
    if (index < 0) {
        return List.of("This question could not be found.");
    }
    if (questions.size() <= MIN_QUESTIONS) {
        return List.of("At least " + MIN_QUESTIONS + " questions must remain.");
    }
    List<Question> candidate = new ArrayList<>(questions);
    candidate.remove(index);
    return saveQuestionChange(candidate);
}
```

### Control-flow graph

```text
[D0] Entry
  |
  v
[D1] errors = questionWriteErrors()
  |
  v
<D2> !errors.isEmpty()?
  | True  --> [D3] Return errors ---------------------> [D10] Exit
  | False
  v
[D4] index = questionIndex(id)
  |
  v
<D5> index < 0?
  | True  --> [D6] Return question-not-found error ---> [D10] Exit
  | False
  v
<D7> questions.size() <= MIN_QUESTIONS?
  | True  --> [D8] Return minimum-size error ---------> [D10] Exit
  | False
  v
[D9] Copy bank, remove question, return saveQuestionChange(candidate)
  |
  v
[D10] Exit
```

| Item | Test case |
|---|---|
| Preconditions | An administrator is authenticated. The successfully loaded fixture contains IDs 1–29 at EASY, ID 30 at MEDIUM, and ID 31 at HARD. As setup, delete ID 1 successfully so the bank has exactly 30 questions. ID 2 remains and is one of several EASY questions. |
| Input | Call `deleteQuestion(2)`. |
| Expected output | The returned list contains exactly `At least 30 questions must remain.`. Reloading the encrypted bank still yields 30 questions. |
| CFG path | D0 → D1 → D2 (False) → D4 → D5 (False) → D7 (True) → D8 → D10 |
| Branches covered | D2 False (write checks pass), D5 False (ID found), and D7 True (bank is at the minimum). The case covers 3 of 6 decision outcomes in this method. The setup deletion is outside this path. |
| JUnit evidence | `SysDataQuestionManagementTest.qm10DeleteCannotLeaveTwentyNine` passed. |
