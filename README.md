
# COBRA Ludo

Desktop Ludo game for 2–4 players on one computer, with Software Engineering questions,
three difficulty levels, special dice and surprise squares.

Software Engineering course project, University of Haifa — team **COBRA**.

Java 17 · JavaFX 17 · Maven · MVC · JUnit 5

**Current development:** Iteration 3 — Complete System and Final Integration.

See the [user guide](docs/UserGuide.md) for setup, gameplay and Question Management.

## Build and run from source

Install a JDK (17 or later) and Maven. Run the following commands from the project
folder containing `pom.xml`.

```sh
java -version
mvn -version
mvn clean compile
mvn javafx:run
```

The first Maven run downloads the project dependencies. The administrator can open
**Admin Login** from the Main Menu to view or change the encrypted question
bank. The application keeps its local data under `~/.cobra-ludo/`.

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

## Iteration 2 — Educational and advanced gameplay

- Medium and Hard boards with multiple tracks, question squares and surprise squares.
- Boost and UltraBoost dice, question dialogs and surprise effects.
- Encrypted question bank and per-game question decks.
- Observer and State patterns for gameplay updates and turn transitions.

## Iteration 3 — Final integration

- Administrator login and Question Management with validation, encrypted saving and
  confirmation of accepted changes.
- Saved question changes apply to subsequent games.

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
| Observer | Automatic View updates following state changes | Implemented |
| State | Management of turn states and transitions | Implemented |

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

Run only the question-management test class with
`mvn -Dtest=SysDataQuestionManagementTest test`.

## Team — Iteration 3

| Member | Role |
|---|---|
| Daria Glikman | Product Owner + Developer |
| Roni Gurevich | Scrum Master + Developer |
| Adi Belso | Developer |
| Alina Pavlicheva | Developer |

## Project Documentation

- [Original Work Plan](WORK_PLAN.md)
- [Iteration 2 Work Plan](WORK_PLAN_ITERATION2.md)
- [Iteration 3 Work Plan](WORK_PLAN_ITERATION3.md)
- [User guide](docs/UserGuide.md)
- [Administrator guide](docs/AdminGuide.md)
- [Scrum Report](docs/iteration3_scrumReport_COBRA.xlsx)
- [Iteration 1 Acceptance Tests](docs/AcceptanceTests_Iteration1.md)
- [Iteration 3 Acceptance Tests](docs/AcceptanceTests_Iteration3.md)

## Git Workflow

1. Each member works on a personal branch `dev/<name>`; nobody commits to `main`.
2. Before starting: update from `main`.
3. Push and open a Pull Request to `main`; another member reviews it.
4. Nobody merges their own Pull Request.
5. Coordinate class diagram updates with the diagram owner listed in the current work plan.
