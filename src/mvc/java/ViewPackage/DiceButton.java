package ViewPackage;

import ModelPackage.DiceRoll;
import ModelPackage.DiceType;
import ModelPackage.DifficultyConfig;
import ModelPackage.Game;
import ModelPackage.RollType;
import javafx.geometry.Pos;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.layout.GridPane;
import javafx.scene.layout.HBox;
import javafx.scene.layout.StackPane;
import javafx.scene.layout.VBox;
import javafx.scene.shape.Circle;

/** One keyboard and pointer action for all dice in a roll. Only the model supplies results. */
final class DiceButton extends Button {
    private final StackPane steps = new StackPane();
    private final StackPane special = new StackPane();
    private final Label specialLabel = new Label();
    private final VBox specialColumn = column(special, specialLabel);
    private final Label instruction = new Label("Tap the dice to roll");
    private DiceType displayedType;

    DiceButton() {
        getStyleClass().add("dice-button");
        steps.getStyleClass().add("die-face");
        special.getStyleClass().addAll("die-face", "special-die");
        HBox faces = new HBox(12, column(steps, new Label("Regular die S")), specialColumn);
        faces.setAlignment(Pos.CENTER);
        instruction.getStyleClass().add("dice-instruction");
        instruction.visibleProperty().bind(disabledProperty().not());
        instruction.managedProperty().bind(instruction.visibleProperty());
        VBox graphic = new VBox(8, faces, instruction);
        graphic.setAlignment(Pos.CENTER);
        graphic.setMouseTransparent(true);
        setGraphic(graphic);
        setDisable(true);
    }

    private static VBox column(StackPane face, Label label) {
        label.getStyleClass().add("die-label");
        VBox column = new VBox(4, face, label);
        column.setAlignment(Pos.CENTER);
        return column;
    }

    /** Clear incompatible faces when a surprise changes the next die, keeping the last roll summary. */
    void prepare(Game game, boolean canRoll) {
        setDisable(!canRoll);
        DiceType next = typeFor(game, game.isSurpriseRollDue());
        if (displayedType == null || (canRoll && next != displayedType)) {
            configure(next);
            draw(steps, null);
            draw(special, null);
            setAccessibleText(next == DiceType.STEPS ? "Roll the steps die" : "Roll the dice");
        }
    }

    /** Use the completed roll's type even if the turn has already advanced. */
    void showResult(Game game, DiceRoll roll) {
        configure(typeFor(game, roll.getRollType() == RollType.SURPRISE_EXTRA));
        draw(steps, roll.getStepsResult());
        draw(special, roll.getSpecialResult());
    }

    private static DiceType typeFor(Game game, boolean bonus) {
        DifficultyConfig config = DifficultyConfig.forDifficulty(game.getDifficulty());
        if (bonus || config.usesDie(DiceType.ULTRABOOST)) return DiceType.ULTRABOOST;
        return config.usesDie(DiceType.BOOST) ? DiceType.BOOST : DiceType.STEPS;
    }

    private void configure(DiceType type) {
        displayedType = type;
        specialColumn.setVisible(type != DiceType.STEPS);
        specialColumn.setManaged(specialColumn.isVisible());
        specialLabel.setText(type == DiceType.BOOST ? "Boost N (1–3)" : "UltraBoost N (1–6)");
    }

    /** Keep every grid cell at 9px even when empty so opposite corners stay aligned. */
    private static void draw(StackPane face, Integer value) {
        if (value == null) {
            face.getChildren().setAll(new Label("–"));
            return;
        }
        GridPane grid = new GridPane();
        grid.setHgap(4);
        grid.setVgap(4);
        grid.setAlignment(Pos.CENTER);
        for (int index = 0; index < 9; index++) {
            boolean filled = switch (index) {
                case 0, 8 -> value >= 2;
                case 2, 6 -> value >= 4;
                case 3, 5 -> value == 6;
                case 4 -> value % 2 == 1;
                default -> false;
            };
            Circle pip = new Circle(4.5);
            pip.setVisible(filled);
            grid.add(pip, index % 3, index / 3);
        }
        face.getChildren().setAll(grid);
    }
}
