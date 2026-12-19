# COBRA Ludo player guide

Two to four players share one computer. To win, bring all four of your pieces
to the end of your home lane first.

## Open the game

With Java 17 or later installed, open a terminal in the folder containing the
delivered file and run `java -jar ludo-cobra-iteration3.jar`. For platform details
or a source build, see the [launch instructions](../README.md#run-the-iteration-3-jar).

## Start a game

1. Select **New Game** on the Main Menu. Choose 2, 3 or 4 players and a difficulty.
2. Give each player a different colour and a name of 1–15 characters. Names must be unique even when capitalisation differs.
3. Select **Start game**. The first player listed goes first. The timer starts when the board appears.

| Difficulty | Tracks | Dice | Special squares |
|---|---:|---|---|
| Easy | 1 | Steps only | No questions or surprises |
| Medium | 2 | Steps and Boost (1–3) | 6 questions and 2 surprises |
| Hard | 3 | Steps and UltraBoost (1–6) | 9 questions and 3 surprises |

## Take a turn

1. Check **Current Turn** and click the dice. The regular die gives **S** from 1 to 6. Wait for **Rolling...** to finish. The calculation beside the dice shows how far you can move.
2. Choose a highlighted piece on the board or its card under **Available Moves**, even if only one piece can move. The dashed pink outlines mark possible destinations. You must use one legal move if available, even if it breaks your own block.
3. Complete any question or surprise prompts. Read the message in the side panel for the outcome of the move, including captures.
4. If you have an extra roll, click the dice again. If no move or extra roll is available, the card keeps the rolling player's name and dice visible. Press **Next Player** to hand over the turn. Wait for the next name to appear before rolling.

Use the speaker button to mute or restore the dice sound. Expand **Board legend** to see the symbols for your difficulty. On a small window, scroll the side panel to reach the controls below the dice.

### How far can I move?

- **Castle.** A 6 on the steps die lets you place a piece on its start square unless an opponent blocks it. You can also choose another legal move.
- **Shared tracks.** Move clockwise by S on Easy. On Medium and Hard the second die gives **N**, and movement is **S × (N − 1)**. For example, S = 3 and N = 3 moves a piece 6 squares. N = 1 gives zero shared-track movement.
- **Arrows and home.** Your colour's arrow directs you inward. Keep using any remaining steps. A piece that starts its move in your home lane uses S alone. You need an exact count to finish unless a surprise sends the piece directly home.

### Extra rolls

A 6 earns another roll even if movement is zero or no move is available. The third
consecutive **normal** 6 cancels that roll and ends the turn. Earlier moves stand.
A surprise roll neither counts toward nor resets this sequence. Capturing or
finishing a piece earns no bonus by itself.

### Captures and blocks

Landing on an unprotected square with one opponent sends that piece back to its
castle. Start, safe, surprise and home squares are protected. Players may share
protected squares on shared tracks. Only your pieces can enter your home lane.

Two or more pieces of one colour on a shared square block opponents from landing
there or passing through. The owner may pass or land there. A piece already sharing
a protected square may leave. If a full move is available, choose one. Otherwise
you can stop just before a block if you can advance at least one square.

## Questions and surprises

The owner of the piece that lands on a question answers, even if another player
moved it. Choose one of four answers and press **Confirm**. There is no time limit. The question and opponent selection dialogs require confirmation.
The result shows the correct answer. Press **Continue** to resume. A capture on
the question square happens first and stays in effect even after a wrong answer.

| Question colour | Correct | Wrong |
|---|---|---|
| Green (Easy) | Forward 1 | Back 1 |
| Yellow (Medium) | Forward 2 | Back 2 |
| Red (Hard) | Forward 3 | Back 3 |

A surprise applies automatically. It can send the piece straight home or back to
the castle, move it back three squares, or trigger one of these effects.

- **Opponent setback.** Choose an opponent, select an eligible piece and press **Confirm**. If that opponent has no eligible pieces, choose another. If nobody qualifies, the effect is cancelled. The game rolls the steps die and moves the piece back half that value, rounded up.
- **Extra roll.** Roll the steps and UltraBoost dice, even on Medium. A 6 still earns another roll.
- **Lose next turn.** Any pending bonus from a 6 is cancelled and your next turn is skipped.

Special movement stops before an opponent's block. Direct Home ignores blocks.
Backward moves stop at the start square. Pieces in a home lane cannot move backward. Landing on another question or surprise
activates it immediately. Staying in place does not trigger the square again.

## Finish, leave or review a game

- Open **Rules** during play or **Game Rules** from the Main Menu.
- To leave early, choose **Back to Menu**, then **Leave game**. This discards the unfinished game. Choose **Keep playing** to resume.
- When all but one player have finished, the results show the final ranking and duration. Choose **New Game**, **Back to Menu** or **View History**.
- Open **Game History** from the Main Menu to see saved dates, difficulties, rankings and durations. If **Game not saved** appears, the results are still visible. Record them before leaving the screen.
- To close the application, choose **Exit** and confirm.

## Manage questions

Authorised administrators can select **Admin Login** on the Main Menu.
The [administrator guide](AdminGuide.md) explains how to add, edit, delete
and recover questions. Saved changes apply from the next game.
