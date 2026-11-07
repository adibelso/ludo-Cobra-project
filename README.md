# COBRA Ludo

Desktop Ludo game with questions and surprises — Software Engineering course project (Java 17, JavaFX, Maven, MVC).

## Project structure

```
src/main/java/
  Model/        game state, rules, data access (SysData) — generated from the class diagram
  View/         JavaFX screens and dialogs — empty for now
  Controller/   connects the screens with the Model — empty for now
src/test/java/  JUnit tests (from Iteration 2)
docs/ClassDiagram_COBRA.drawio   the class diagram the Model code was generated from
```

Every class, field and method of the class diagram already exists as a stub.
Methods marked `// TODO: implement` are still empty; methods that return a value
throw `UnsupportedOperationException` until they are implemented.

## Build

1. Install JDK 17 or later and IntelliJ IDEA (Maven is built in).
2. Open the project folder in IntelliJ (it is detected as a Maven project) and let it download the dependencies.
3. Build: Maven panel → Lifecycle → `compile`.
4. Once a JavaFX entry point exists, set it in `pom.xml` (javafx-maven-plugin `mainClass`) and run with `javafx:run`.

## Who owns what

Owners for Iteration 1 follow the task split in the SDP. `TBD` = decide at the planning
meeting of Iteration 2 or 3. Change this table freely.

| File | First iteration | Owner |
|---|---|---|
| `Model/ArrowSquare.java` | 1 | Alina |
| `Model/Board.java` | 1 | Alina |
| `Model/BoardFactory.java` | 1 | Alina |
| `Model/DiceType.java` | 1 | Alina |
| `Model/Difficulty.java` | 1 | Alina |
| `Model/DifficultyConfig.java` | 1 | Alina |
| `Model/GameRecord.java` | 1 | Alina |
| `Model/GameSetting.java` | 1 | Alina |
| `Model/HomeSquare.java` | 1 | Alina |
| `Model/Move.java` | 1 | Alina |
| `Model/PlayerColor.java` | 1 | Alina |
| `Model/RegularSquare.java` | 1 | Alina |
| `Model/SafeSquare.java` | 1 | Alina |
| `Model/Square.java` | 1 | Alina |
| `Model/StartSquare.java` | 1 | Alina |
| `Model/Dice.java` | 1 | Daria |
| `Model/DiceRoll.java` | 1 | Daria |
| `Model/Game.java` | 1 | Daria |
| `Model/GameManager.java` | 1 | Daria |
| `Model/GameStatus.java` | 1 | Daria |
| `Model/Piece.java` | 1 | Daria |
| `Model/PieceStatus.java` | 1 | Daria |
| `Model/Player.java` | 1 | Daria |
| `Model/RollType.java` | 1 | Daria |
| `Model/TurnStatus.java` | 1 | Daria |
| `Model/QuestionSquare.java` | 2 | Alina |
| `Model/SurpriseSquare.java` | 2 | Alina |
| `Model/GameRulesConfig.java` | 2 | TBD |
| `Model/Question.java` | 2 | TBD |
| `Model/QuestionDeck.java` | 2 | TBD |
| `Model/SurpriseType.java` | 2 | TBD |
| `Model/AdminCredential.java` | 3 | TBD |
| `Model/SysData.java` | 3 | TBD |

## Git workflow

1. Never commit directly to `main`.
2. Before you start: `git checkout main` → `git pull`.
3. Create your branch: `git checkout -b <name>/<feature>` (e.g. `alina/board-factory`).
4. Commit small steps with clear messages (`Implement BoardFactory.createRoutes`).
5. `git push -u origin <branch>` and open a Pull Request on GitHub; another team member reviews and merges it.
6. Only change files you own; if you need a change in someone else's class, tell them or ask in the PR.

## Keep the diagram and the code in sync

When you add, rename or remove a class, field or method, update
`docs/ClassDiagram_COBRA.drawio` in the same Pull Request
(open it at https://app.diagrams.net or with the draw.io plugin in IntelliJ / VS Code).
The submitted class diagram must match the implementation.
