# COBRA Ludo user guide

COBRA Ludo is a local desktop game for two to four players sharing one computer.
Use JDK 17 or later and Maven to run the source version. From the project folder, enter:

```sh
mvn clean javafx:run
```

## Start a game

1. Choose **New Game** from the Main Menu.
2. Select **Easy**, **Medium**, or **Hard**. Easy uses one shared track and the steps die. Medium and Hard add tracks, question squares, surprise squares and a second die.
3. Add two to four players with distinct names and colours. Start the game after resolving any messages shown in the setup form.

## Take a turn

1. Check the active player, then select **Roll**. A six on the steps die allows a piece to leave its castle and can earn another roll. A third consecutive six cancels that roll and passes the turn.
2. Select a highlighted piece. If you can choose between actions or targets, follow the on-screen prompts. A square with two opposing pieces blocks the route. Landing on an unprotected square occupied by a lone opponent sends that piece back to its castle.
3. On a question square, select and submit an answer. Correct and incorrect answers move the piece forward or backward according to the question's difficulty. On a surprise square, follow the effect shown by the game.
4. Use an exact roll to reach the last home square. The game displays the finishing order when all but one player have finished. Start another game or return to the Main Menu from the results screen.

Open **Game Rules** for the full difficulty table and movement rules. To stop an unfinished game, confirm **Leave Game**. The unfinished game is discarded.

## Manage questions

This screen requires the administrator password. Use **Admin Login** on the Main Menu to log in. The [administrator guide](AdminGuide.md) has the password, all validation rules and where the data is stored.

- The table shows IDs, difficulty, text, all four answers and the number of the correct answer.
- Use **Add** to enter a unique positive ID, the question, its difficulty and four distinct answers. Choose the correct answer by number and select **Save**.
- Select a row and choose **Edit** to change its details. The question keeps its ID.
- Select a row and choose **Delete**, then confirm. At least 30 questions and one question at each difficulty must remain.
- A success message appears when the change has been saved. If the application reports an error, correct the form and try again. Saved changes apply from the next game.
- **Back to Menu** ends the administrator session. Opening Question Management again requires the password.
