
# COBRA Ludo

Desktop Ludo game for 2–4 players on one computer, with Software Engineering questions,
three difficulty levels, special dice and surprise squares.

Software Engineering course project, University of Haifa — team **COBRA**.

Java 17 · JavaFX 17 · Maven · MVC · JUnit 5

**Latest release:** [Iteration 1 (`v0.1-iteration1`)](https://github.com/adibelso/ludo-Cobra-project/releases/tag/v0.1-iteration1)

**Current development:** Iteration 2 — Educational and Advanced Gameplay (in progress).

## Run the game

**Runnable jar** (Iteration 2; JavaFX for Windows and macOS on Apple Silicon is inside the jar):

```
java -jar ludo-cobra-iteration2.jar
```

Requires Java 17 or later (`java -version`). You can also double-click the jar if `.jar`
files are opened with Java.

**From the source code** (JDK 17+ and Maven):

```
mvn clean javafx:run
```

## Build

```
mvn clean package
```

Compiles the code, runs all JUnit tests and creates
`target/ludo-cobra-iteration2.jar`.

## Iteration 1 — Completed

- Main Menu, Game Rules and exit confirmation.
- Game setup: 2–4 players, unique names and colours, difficulty selection.
- Easy board with 52 shared-track squares and colour home paths.
- Steps die, extra roll on 6, three-sixes rule and castle exit.
- Legal-move highlighting and exact landing on the final home square.
- Capture, protected squares and double blocks.
- Finishing ranks and end-of-game screen.
- Game timer and leave-game confirmation.
- Responsive screens down to 1024×600.

## Iteration 2 — In Progress

### Implemented

- Medium and Hard board generation.
- Difficulty-dependent board configurations.
- Multi-track layouts and player routes.
- Random placement of safe, question and surprise squares.
- Boost and UltraBoost dice.
- Encrypted question bank using AES-GCM.
- Question validation and random question selection.
- Default bank of 32 educational questions.
- Special movement and capture rules.
- Six surprise effects in the Model.
- Additional automated unit tests.

### Pending Integration and Verification

- Medium and Hard board rendering.
- Special dice display.
- Question flow and question dialog.
- Surprise dialog and opponent-piece selection.
- Observer and State design patterns.
- Remaining movement edge cases and acceptance tests.
- Cross-platform verification of the Iteration 2 executable.

## Board Configurations

| Parameter | Easy | Medium | Hard |
|---|---:|---:|---:|
| Shared-track squares | 52 | 116 | 188 |
| Tracks | 1 | 2 | 3 |
| Home squares per colour | 6 | 6 | 6 |
| Safe squares | 4 | 8 | 12 |
| Arrow squares | 4 | 8 | 12 |
| Question squares | 0 | 6 | 9 |
| Surprise squares | 0 | 2 | 3 |
| Start squares | 4 | 4 | 4 |
| Dice | Steps | Steps + Boost | Steps + UltraBoost |

## Design Patterns

| Pattern | Purpose | Status |
|---|---|---|
| MVC | Separation of Model, View and Controller | Implemented |
| Singleton | Centralised data management through SysData | Implemented |
| Template Method | Shared board-generation algorithm for all difficulties | Implemented |
| Strategy | Difficulty-dependent dice rolling | Implemented |
| Observer | Automatic View updates following state changes | Planned |
| State | Management of turn states and transitions | Planned |

### Template Method

`BoardGenerator` defines the common board-generation algorithm.
`EasyBoardGenerator` and `MultiTrackBoardGenerator` implement
difficulty-dependent layouts and routes.

`BoardFactory` selects the appropriate generator.

### Strategy

`DiceRollStrategy` defines the dice-rolling behaviour.

The concrete strategies are:

- `EasyDiceRollStrategy`
- `MediumDiceRollStrategy`
- `HardDiceRollStrategy`

`GameManager` selects the appropriate strategy according to the
game difficulty.

## Project Structure

```
src/mvc/java/
  ModelPackage/       Game state, board generation and game rules
  ViewPackage/        JavaFX screens and visual components
  Controller/         Connects the Model and View

src/mvc/resources/    Styles, fonts, images and default question bank
src/test/java/        JUnit 5 tests

docs/
  ClassDiagram_COBRA.drawio
  ClassDiagram_COBRA.png
  AcceptanceTests_Iteration1.md
  iteration2_scrumReport_COBRA.xlsx

WORK_PLAN.md
WORK_PLAN_ITERATION2.md
```

## Class Diagram

![Class diagram of the whole system](docs/ClassDiagram_COBRA.png)

[Editable class diagram](docs/ClassDiagram_COBRA.drawio)

## Tests

Run the automated tests:

```
mvn test
```

Latest verified test results (29 November 2026):

- `mvn clean package`: BUILD SUCCESS.
- 180 tests passed.
- 0 failures, 0 errors, 0 skipped.
- Verified on Windows using Java 17.
- Tests cover board generation, dice strategies, movement,
  capture, blocking, question data and surprise effects.
- Iteration 1 regression tests are included.

Manual acceptance testing and cross-platform verification
for Iteration 2 are ongoing.

## Team — Iteration 2

| Member | Role |
|---|---|
| Adi Belso | Product Owner + Developer |
| Alina Pavlicheva | Scrum Master + Developer |
| Daria Glikman | Developer |
| Roni Gurevich | Developer |

## Project Documentation

- [Original Work Plan](WORK_PLAN.md)
- [Iteration 2 Work Plan](WORK_PLAN_ITERATION2.md)
- [Scrum Report](docs/iteration2_scrumReport_COBRA.xlsx)
- [Iteration 1 Acceptance Tests](docs/AcceptanceTests_Iteration1.md)

## Git Workflow

1. Each member works on a personal branch `dev/<name>`; nobody commits to `main`.
2. Before starting: update from `main`.
3. Push and open a Pull Request to `main`; another member reviews it.
4. Nobody merges their own Pull Request.
5. When a class, field or method of the Model changes, update
   `docs/ClassDiagram_COBRA.drawio` in the same Pull Request.
