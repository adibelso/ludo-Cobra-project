# COBRA Ludo

Desktop Ludo game for 2–4 players on one computer, with Software Engineering questions and
surprise squares (Medium and Hard boards, Iterations 2–3).
Software Engineering course project, University of Haifa — team **COBRA**.

Java 17 · JavaFX 17 · Maven · MVC (`ModelPackage`, `ViewPackage`, `Controller` packages) · JUnit 5

**Latest release:** [Iteration 1 (`v0.1-iteration1`)](https://github.com/adibelso/ludo-Cobra-project/releases/tag/v0.1-iteration1) — download `ludo-cobra-iteration1.jar` there.

## Run the game

**Runnable jar** (tested on Windows and macOS on Apple Silicon):

```
java -jar ludo-cobra-iteration1.jar
```

Requires Java 17 or later (`java -version`). You can also double-click the jar if `.jar`
files are opened with Java.

**From the source code** (any computer with JDK 17+ and Maven):

```
mvn clean javafx:run
```

## Build

```
mvn clean package
```

Compiles the code, runs all 99 JUnit tests and creates `target/ludo-cobra-iteration1.jar`
(one runnable jar that contains JavaFX).

## What Iteration 1 includes

- Main Menu, Game Rules, exit confirmation
- Game setup: 2–4 players, unique names and colours, difficulty selection
  (Easy is playable; Medium and Hard come in Iteration 2)
- Easy board: 52 squares, start, arrow, safe and home squares, colour home paths
- Steps die (1–6), extra roll on 6, third 6 in a row cancelled, castle exit on 6
- Legal-move highlighting, one move per roll, exact landing on the final home square
- Capture (opponents sent back to the castle), protected squares, double blocks
- Finishing ranks, end of game when one player is left, results screen with the time
- Game timer (mm:ss), leave-game confirmation (an unfinished game is not saved)
- Every screen fits the window down to 1024×600 (also on Windows with display scaling)

## Project structure

```
src/mvc/java/
  ModelPackage/ game state and rules (Game, GameManager, Board, BoardFactory, Dice, ...)
  ViewPackage/  JavaFX screens (MainApp, MainMenuView, GameSetupView, GameView, BoardView, ...)
  Controller/   connects screens and Model (AppNavigator, GameController, GameTimer)
src/mvc/resources/    styles, fonts, images
src/test/java/ModelPackage/   JUnit 5 tests, including acceptance tests US2–US6
docs/ClassDiagram_COBRA.drawio      class diagram of the whole system (keep in sync with the code)
docs/AcceptanceTests_Iteration1.md  acceptance tests: automated list and manual checklist
WORK_PLAN.md          iterations, tasks and owners
```

![Class diagram of the whole system](docs/ClassDiagram_COBRA.png)

Classes planned for Iterations 2–3 (questions, surprises, history, administrator) already
exist as stubs: they throw `UnsupportedOperationException` and are not used by the Easy game.

## Tests

`mvn test` runs 99 JUnit 5 tests in 18 classes: the game rules (board, dice, turns, movement,
capture, blocks, ranking, timer) and automated acceptance tests for user stories US2–US6.
The manual checklist for US1–US6 is in `docs/AcceptanceTests_Iteration1.md`.

## Team

| Member | Role |
|---|---|
| Roni Gurevich | Product Owner + developer |
| Daria Glikman | Scrum Master + developer |
| Adi Belso | Developer |
| Alina Pavlicheva | Developer |

Ownership per requirement: see `WORK_PLAN.md` §3.

## Git workflow

1. Each member works on a personal branch `dev/<name>`; nobody commits to `main`.
2. Before starting: Update from `main`.
3. Push and open a Pull Request to `main`; another member reviews it.
4. Nobody merges their own Pull Request.
5. When a class, field or method of the Model changes, update `docs/ClassDiagram_COBRA.drawio`
   in the same Pull Request.
