# COBRA Ludo administrator guide

This guide is for the administrator who maintains the question bank. Players do not need it; see the [user guide](UserGuide.md).

There is one predefined administrator account and no self-registration (FR-ADM-01). The password is:

```
CobraAdmin2026
```

Keep it confidential (SRS AS-05). Only a salted hash of it is stored on the computer, never the password itself (FR-ADM-03).

## Log in

1. On the Main Menu, choose **Admin Login**. Question Management never opens without the password (FR-NAV-02).
2. Type the password. It is shown as dots.
3. Press **Log in** or Enter.

| Message | Meaning | What to do |
|---|---|---|
| Enter the administrator password. | The field was empty. | Type the password. |
| Incorrect password. Please try again. | The password is wrong. Letter case matters. | Check Caps Lock and type it again. |
| The administrator file … is damaged. Restore it to log in. | `admin.dat` in the data folder was changed or corrupted. | See [Restore the default files](#restore-the-default-files). |
| The administrator file could not be read: … | The data folder cannot be read. | Check the folder permissions, then try again. |

**Back to Menu** returns to the Main Menu without logging in.

## Manage questions

After a successful login the Question Management screen shows every question: its ID, level, text, the four answers and the number of the correct answer (FR-QM-01).

### Add a question

1. Choose **Add**.
2. Fill in:
   - **ID**: a positive whole number that no other question uses.
   - **Question**: the question text.
   - **Level**: Easy, Medium or Hard. The level decides which question squares use the question: green, yellow or red.
   - **Answer 1–4**: four different, non-empty answers.
   - **Correct answer**: the number of the correct answer (1–4).
3. Choose **Save**. If something is wrong, the form stays open and explains the problem; fix it and save again.

The order of the answers does not matter: the game shows them in random order (FR-QST-01).

### Edit a question

Select a row, choose **Edit**, change the details and choose **Save**. The ID cannot be changed.

### Delete a question

Select a row, choose **Delete** and confirm. The bank keeps a minimum size, so a deletion can be refused.

### Rules every change must follow (FR-QM-02, FR-QM-03)

| Rule | Message when it is broken |
|---|---|
| The ID is a positive whole number | Enter a positive whole number for the ID. |
| The ID is not used by another question | This question ID is already in use. |
| The question text is not empty | Question text is empty |
| All four answers are filled in and different | Answer *n* is empty / Answer *n* repeats another answer |
| A correct answer is chosen | The correct answer must be one of answers 1–4 |
| At least 30 questions remain | At least 30 questions must remain. |
| Every level keeps at least one question | At least one question must remain at the *LEVEL* level. |

### When changes take effect

- Every accepted change is saved at once, encrypted, and a confirmation appears. If saving fails, an error explains why and the bank stays as it was (FR-QM-04).
- Changes apply from the **next** game. A game that is already running keeps its questions (FR-QST-05).

### Log out

Choose **Back to Menu** to close Question Management. This ends the administrator session: opening it again requires the password (FR-ADM-04). Exiting the application also ends the session.

## Where the data is stored

All files are in the folder `.cobra-ludo` in the user's home folder:

| File | Content |
|---|---|
| `questions.enc` | The question bank, encrypted (NFR-SEC-01). It cannot be read or edited with a text editor; use Question Management. |
| `admin.dat` | The salt and hash of the administrator password. |
| `history.csv` | The completed games shown in Game History. |

On the first run the default question bank and administrator file are copied there from the application.

- macOS: `/Users/<name>/.cobra-ludo/` (hidden; in Finder press Cmd+Shift+. to show it)
- Windows: `C:\Users\<name>\.cobra-ludo\`

### Restore the default files

Close the game and delete the damaged file from `.cobra-ludo`. The next time the game needs it, it copies the default again:

- Deleting `admin.dat` restores the default password above.
- Deleting `questions.enc` restores the default bank. **All questions added or changed in Question Management are lost.**

Do not delete `history.csv` unless you want to clear the game history.

## For developers: change the password

The default password is in `src/mvc/resources/data/admin.dat` as a salted hash. To change it, build the tests and run the tool from the project folder (on Windows use `;` instead of `:`):

```sh
mvn test-compile
java -cp target/classes:target/test-classes ModelPackage.AdminPasswordTool <new password> src/mvc/resources/data/admin.dat
```

Then update `DEFAULT_PASSWORD` in `SysDataAdminTest` and the password in this guide, and rebuild the jar. A computer that already ran the game keeps its own copy in `.cobra-ludo/admin.dat`; delete that copy to use the new password.
