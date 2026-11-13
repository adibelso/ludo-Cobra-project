# COBRA Ludo

Desktop Ludo game for 2–4 players on one computer, with Software Engineering questions and
surprise squares (Medium and Hard boards, Iterations 2–3).
Software Engineering course project, University of Haifa — team **COBRA**.

Java 17 · JavaFX 17 · Maven · MVC (`Model`, `View`, `Controller` packages) · JUnit 5

## Run the game

**Runnable jar** (Windows and macOS on Apple Silicon):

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

Compiles the code, runs all JUnit tests and creates `target/ludo-cobra-iteration1.jar`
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

## Project structure

```
src/main/java/
  Model/        game state and rules (Game, GameManager, Board, BoardFactory, Dice, ...)
  View/         JavaFX screens (MainApp, MainMenuView, GameSetupView, GameView, BoardView, ...)
  Controller/   connects screens and Model (AppNavigator, GameController, GameTimer)
src/main/resources/   styles, fonts, images
src/test/java/        JUnit 5 tests of the Model
docs/ClassDiagram_COBRA.drawio   class diagram of the Model (keep in sync with the code)
WORK_PLAN.md          iterations, tasks and owners
```

Classes planned for Iterations 2–3 (questions, surprises, history, administrator) already
exist as stubs: they throw `UnsupportedOperationException` and are not used by the Easy game.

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
