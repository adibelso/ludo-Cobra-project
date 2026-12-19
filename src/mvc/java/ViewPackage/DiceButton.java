package ViewPackage;

import java.util.concurrent.ThreadLocalRandom;

import ModelPackage.DiceRoll;
import ModelPackage.DiceType;
import ModelPackage.DifficultyConfig;
import ModelPackage.Game;
import ModelPackage.RollType;
import javafx.animation.Animation;
import javafx.animation.KeyFrame;
import javafx.animation.KeyValue;
import javafx.animation.Timeline;
import javafx.geometry.Pos;
import javafx.scene.effect.DropShadow;
import javafx.scene.paint.Color;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.layout.GridPane;
import javafx.scene.layout.HBox;
import javafx.scene.layout.StackPane;
import javafx.scene.layout.VBox;
import javafx.scene.shape.Circle;
import javafx.util.Duration;

/** One keyboard and pointer action for all dice in a roll. Only the model supplies results. */
final class DiceButton extends Button {
    private final StackPane steps = new StackPane();
    private final StackPane special = new StackPane();
    private final Label specialLabel = new Label();
    private final VBox specialColumn = column(special, specialLabel);
    private final Label instruction = new Label("Tap the dice to roll");
    private DiceType displayedType;
    private static final int ROLL_MS = 1000;
    private final Timeline pulse = new Timeline();
    private final Timeline hoverMotion = new Timeline();
    private final Timeline shake = new Timeline();

    /** Creates the graphical roll control with its two die positions. */
    DiceButton() {
        getStyleClass().add("dice-button");
        steps.getStyleClass().add("die-face");
        special.getStyleClass().addAll("die-face", "special-die");
        HBox faces = new HBox(12, column(steps, new Label("Regular die S")), specialColumn);
        faces.setAlignment(Pos.CENTER);
        instruction.getStyleClass().add("dice-instruction");
        instruction.visibleProperty().bind(disabledProperty().not());
        instruction.managedProperty().bind(instruction.visibleProperty().or(shake.statusProperty().isEqualTo(Animation.Status.RUNNING)));
        VBox graphic = new VBox(8, faces, instruction);
        graphic.setAlignment(Pos.CENTER);
        graphic.setMouseTransparent(true);
        setGraphic(graphic);
        setDisable(true);
        DropShadow glow = new DropShadow(0, Color.web("#BC92F7", 0.6));
        glow.setSpread(0.5);
        pulse.getKeyFrames().addAll(
                new KeyFrame(Duration.ZERO, new KeyValue(glow.radiusProperty(), 0),
                        new KeyValue(glow.colorProperty(), glow.getColor())),
                new KeyFrame(Duration.millis(1800), new KeyValue(glow.radiusProperty(), 7),
                        new KeyValue(glow.colorProperty(), Color.web("#BC92F7", 0))));
        pulse.setCycleCount(Animation.INDEFINITE);
        disabledProperty().addListener((obs, wasDisabled, disabled) -> {
            if (disabled) {
                pulse.stop();
                setEffect(null);
                resetMotion();
            } else {
                setEffect(glow);
                pulse.playFromStart();
            }
        });
        hoverProperty().addListener((obs, old, over) -> {
            if (!isDisabled()) tilt(over);
        });
    }

    /**
     * Ease both dice toward the pointer pose or back to their resting positions.
     *
     * @param over whether the pointer is over the dice
     */
    private void tilt(boolean over) {
        hoverMotion.stop();
        hoverMotion.getKeyFrames().setAll(
                pose(steps, 150, 0, over ? -2 : 0, over ? -4 : 0),
                pose(special, 150, 0, over ? -2 : 0, over ? -4 : 0));
        hoverMotion.playFromStart();
    }

    /**
     * Defines one step of the graphical dice animation.
     *
     * @param die node to animate
     * @param ms keyframe time in milliseconds
     * @param x horizontal displacement in pixels
     * @param y vertical displacement in pixels
     * @param angle rotation in degrees
     * @return keyframe defining translation and rotation
     */
    private static KeyFrame pose(StackPane die, int ms, int x, int y, int angle) {
        return new KeyFrame(Duration.millis(ms), new KeyValue(die.translateXProperty(), x),
                new KeyValue(die.translateYProperty(), y), new KeyValue(die.rotateProperty(), angle));
    }

    /**
     * Repeat the prototype's five intervals, reversing the special die's keyframe order.
     *
     * @param die node to animate
     * @param cycleMs length of one animation cycle in milliseconds
     * @param reverse whether to play the motion in reverse order
     */
    private void addShake(StackPane die, int cycleMs, boolean reverse) {
        int[][] poses = {{0, 0, 0}, {-4, 2, -14}, {3, -3, 9}, {-2, -1, -6}, {4, 2, 15}};
        for (int ms = 0, frame = 0; ms < ROLL_MS; ms += cycleMs / 5, frame++) {
            int[] point = poses[Math.floorMod(reverse ? -frame : frame, poses.length)];
            shake.getKeyFrames().add(pose(die, ms, point[0], point[1], point[2]));
        }
        shake.getKeyFrames().add(pose(die, ROLL_MS, 0, 0, 0));
    }

    /**
     * One presentation clock drives the motion, temporary faces and final reveal.
     *
     * @param reveal callback that displays the real roll when animation ends
     */
    void animateRoll(Runnable reveal) {
        setDisable(true);
        addShake(steps, 140, false);
        if (specialColumn.isVisible()) addShake(special, 170, true);
        int previousSteps = 0;
        int previousSpecial = 0;
        for (int ms = 0; ms < ROLL_MS; ms += 90) {
            int visualSteps = nextFace(previousSteps, 6);
            int visualSpecial = nextFace(previousSpecial, displayedType == DiceType.BOOST ? 3 : 6);
            previousSteps = visualSteps;
            previousSpecial = visualSpecial;
            shake.getKeyFrames().add(new KeyFrame(Duration.millis(ms), event -> {
                draw(steps, visualSteps);
                if (specialColumn.isVisible()) draw(special, visualSpecial);
            }));
        }
        shake.setOnFinished(event -> {
            stopEffects();
            reveal.run();
        });
        shake.playFromStart();
    }

    /**
     * Pick a different temporary face without consuming the model's random sequence.
     *
     * @param previous last animation face, or zero for the first frame
     * @param sides number of possible die faces
     * @return animation face distinct from the last one when possible
     */
    private static int nextFace(int previous, int sides) {
        int face = ThreadLocalRandom.current().nextInt(1, previous == 0 ? sides + 1 : sides);
        return previous != 0 && face >= previous ? face + 1 : face;
    }

    /** Release the result callback even when navigation interrupts a roll. */
    void stopEffects() {
        setDisable(true);
        shake.stop();
        shake.setOnFinished(null);
        shake.getKeyFrames().clear();
        resetMotion();
    }

    /** Restores the dice to their resting positions and rotations. */
    private void resetMotion() {
        hoverMotion.stop();
        for (StackPane die : new StackPane[] {steps, special}) {
            die.setTranslateX(0);
            die.setTranslateY(0);
            die.setRotate(0);
        }
    }

    /**
     * Stacks a die above its caption.
     *
     * @param face die surface
     * @param label caption beneath the die
     * @return die and its caption in a vertical container
     */
    private static VBox column(StackPane face, Label label) {
        label.getStyleClass().add("die-label");
        VBox column = new VBox(4, face, label);
        column.setAlignment(Pos.CENTER);
        return column;
    }

    /** Force the next preparation to display the starting faces for the active difficulty. */
    void clearResult() {
        displayedType = null;
    }

    /**
     * Clear incompatible faces when a surprise changes the next die, keeping the last roll summary.
     *
     * @param game game whose current state is being processed
     * @param canRoll whether the current player can roll now
     */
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

    /**
     * Use the completed roll's type even if the turn has already advanced.
     *
     * @param game game whose current state is being processed
     * @param roll dice results for this action
     */
    void showResult(Game game, DiceRoll roll) {
        configure(typeFor(game, roll.getRollType() == RollType.SURPRISE_EXTRA));
        draw(steps, roll.getStepsResult());
        draw(special, roll.getSpecialResult());
    }

    /**
     * Selects the displayed die for normal or bonus rolls.
     *
     * @param game game whose current state is being processed
     * @param bonus whether the next roll comes from a surprise
     * @return die type used for the current game and roll
     */
    private static DiceType typeFor(Game game, boolean bonus) {
        DifficultyConfig config = DifficultyConfig.forDifficulty(game.getDifficulty());
        if (bonus || config.usesDie(DiceType.ULTRABOOST)) return DiceType.ULTRABOOST;
        return config.usesDie(DiceType.BOOST) ? DiceType.BOOST : DiceType.STEPS;
    }

    /**
     * Adapts the second die and captions to the current roll type.
     *
     * @param type die type required by the roll
     */
    private void configure(DiceType type) {
        displayedType = type;
        specialColumn.setVisible(type != DiceType.STEPS);
        specialColumn.setManaged(specialColumn.isVisible());
        specialLabel.setText(type == DiceType.BOOST ? "Boost N (1–3)" : "UltraBoost N (1–6)");
    }

    /**
     * Keep every grid cell at 9px even when empty so opposite corners stay aligned.
     *
     * @param face die surface
     * @param value number of pips, or null before a roll
     */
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
