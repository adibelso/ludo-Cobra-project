# COBRA Ludo administrator guide

Use this guide to maintain the question bank. For installation and play, see the
[player guide](UserGuide.md). The game has one predefined administrator account
and no self-registration. Obtain the password privately from the project owner
and keep it confidential (AS-05). The application stores a salted hash in
`admin.dat` (FR-ADM-03).

## Log in

1. On the Main Menu, choose **Admin Login**. This opens the password form (FR-NAV-02).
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

After login, the Question Management table shows each question’s ID, level, text and four answers. The **Correct** column identifies the correct answer by number (FR-QM-01).

### Add a question

1. Choose **Add**.
2. Enter an unused positive whole number in **ID** and enter the **Question** text.
3. Choose a **Level**. Easy questions appear on green squares, Medium on yellow and Hard on red.
4. Fill in **Answer 1–4**. The four answers must differ even after removing surrounding spaces and ignoring capitalisation.
5. Select the number (1–4) of the correct answer in **Correct answer**. Use the order in the form. The game shuffles the choices for players.
6. Choose **Save**. If the form stays open, read the message, correct the entry and save again. **Cancel** discards unsaved changes.

### Edit a question

Select a row, choose **Edit**, change the details and choose **Save**. The ID stays fixed. If this is the last question at its level, add another at that level before changing it.

### Delete a question

Select a row, choose **Delete** and confirm. Choose **Cancel** to keep the question. Deletion must leave at least 30 questions overall and one at each level.

### Rules every change must follow (FR-QM-02, FR-QM-03)

| Rule | Message when it is broken |
|---|---|
| The ID is a positive whole number | Enter a positive whole number for the ID. / ID must be a positive number |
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

Choose **Back to Menu** to close Question Management. Opening it again requires the password (FR-ADM-04). Exiting the application also ends the session.

## Where the data is stored

Each operating system user has a separate `.cobra-ludo` folder in their home directory.

| File | Content |
|---|---|
| `questions.enc` | The question bank, encrypted (NFR-SEC-01). Use Question Management for edits. |
| `admin.dat` | The salt and hash of the administrator password. |
| `history.csv` | The completed games shown in Game History. |

At startup the application installs the bundled bank if `questions.enc` is absent.
This release includes 46 questions (14 Easy, 18 Medium and 14 Hard). An update
keeps the existing bank, so the number on an upgraded computer can differ.
The application installs `admin.dat` when it first needs to verify a password.
If the data folder is read-only, the application can use bundled defaults in
memory but cannot save changes. Check write access before editing.

- On macOS, open `/Users/<name>/.cobra-ludo/`. In Finder, press Command+Shift+period to show hidden folders.
- On Windows, open `%USERPROFILE%\.cobra-ludo` in File Explorer.

### Restore the default files

1. Close the game and back up the entire `.cobra-ludo` folder to a private location.
2. Move only the damaged file out of the data folder. Keep `history.csv` in place.
3. If you have a working backup, copy the corresponding file back under its original name. Otherwise, a missing `questions.enc` is restored from the JAR at startup and a missing `admin.dat` is restored at the next login attempt.
4. Reopen the game and verify the bank through **Admin Login**. If you restored the bundled credential, use the password supplied for that release.

**Restoring the bundled bank replaces local edits.** Keep the backup until you
have checked the questions. Do not replace a working bank just to install an update.

## Changing the bundled password during development

The developer utility creates a salted hash for future builds. Run `mvn test-compile`
from the project folder. In a private terminal, use the appropriate command with
the new password supplied in the environment variable `COBRA_ADMIN_PASSWORD`.
The utility receives the password as a command-line argument, which can be visible
to other processes. Use a trusted development machine.

**macOS (zsh)**

```sh
java -cp "target/classes:target/test-classes" ModelPackage.AdminPasswordTool "$COBRA_ADMIN_PASSWORD" src/mvc/resources/data/admin.dat
```

**Windows (PowerShell)**

```powershell
java -cp "target/classes;target/test-classes" ModelPackage.AdminPasswordTool "$env:COBRA_ADMIN_PASSWORD" src/mvc/resources/data/admin.dat
```

Review the credential assumptions in `SysDataAdminTest` before rebuilding.
Share the release password privately with the authorised administrator.
Existing installations retain their own credential file. To switch to the new
default, follow the backup and restore steps above for `admin.dat` only.
