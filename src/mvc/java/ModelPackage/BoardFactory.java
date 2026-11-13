package ModelPackage;

import java.util.ArrayList;
import java.util.Collections;
import java.util.EnumMap;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Random;

/**
 * Builds a board for a difficulty: fixed squares, routes and random special squares.
 *
 * <p>Easy layout (SRS FR-BRD-01/02, board figure): a square grid with one arm per colour.
 * Colours are laid out clockwise in {@link PlayerColor} order (RED top-left, GREEN top-right,
 * YELLOW bottom-right, BLUE bottom-left). Shared-track ids run clockwise from RED's start square;
 * home-column ids follow the shared track, colour by colour.</p>
 *
 * <p>Owner: Daria &middot; first needed in iteration 1.
 * Generated from the class diagram (docs/ClassDiagram_COBRA.drawio); keep both in sync.</p>
 */
public class BoardFactory {
    /** Lanes in each arm of the cross: outgoing track, home column, incoming track. */
    private static final int LANES_PER_ARM = 3;
    /** The arrow square of a colour lies this many shared-track steps before its start square. */
    private static final int ARROW_STEPS_BEFORE_START = 2;

    private final Random random;

    /**
     * Creates a factory that places random squares with a fresh random generator.
     */
    public BoardFactory() {
        this(new Random());
    }

    /**
     * Creates a factory with a given random generator (a seeded one makes boards reproducible in tests).
     *
     * @param random generator used for random square placement
     */
    public BoardFactory(Random random) {
        this.random = random;
    }

    /**
     * Builds a new playable board: fixed start/arrow/home squares, per-colour routes and
     * safe squares placed at random on regular shared-track squares (FR-BRD-01..03).
     *
     * @param config difficulty parameters
     * @return a validated board with exactly the configured square counts
     * @throws IllegalStateException if the generated board does not match the configuration
     */
    public Board createBoard(DifficultyConfig config) {
        Board board = new Board(config, createFixedSquares(config), createRoutes(config));
        placeRandomSquares(board, config);
        if (!validateBoard(board, config)) {
            throw new IllegalStateException("Generated board does not match " + config.getDifficulty() + " configuration");
        }
        return board;
    }

    private Map<Integer, Square> createFixedSquares(DifficultyConfig config) {
        checkSupportedLayout(config);
        int armLength = config.getHomePathLength();
        int gridSize = gridSize(config);
        int trackLength = config.getTotalTrackLength();
        int quarterLength = quarterLength(config);
        List<int[]> quarterCells = firstQuarterCells(armLength);
        Map<Integer, Square> squares = new HashMap<>();

        PlayerColor[] colors = PlayerColor.values();
        for (int colorIndex = 0; colorIndex < colors.length; colorIndex++) {
            // Shared track: the quarter that starts at this colour's start square.
            for (int offset = 0; offset < quarterLength; offset++) {
                int id = colorIndex * quarterLength + offset;
                int[] cell = rotate(quarterCells.get(offset), colorIndex, gridSize);
                squares.put(id, createTrackSquare(id, cell, colors, trackLength, quarterLength));
            }
            // Home column: row next to the start arm, from the arrow towards the centre.
            for (int step = 0; step < armLength; step++) {
                int id = homeSquareId(config, colors[colorIndex], step);
                int[] cell = rotate(new int[]{armLength + 1, step + 1}, colorIndex, gridSize);
                squares.put(id, new HomeSquare(id, cell[0], cell[1], colors[colorIndex], step == armLength - 1));
            }
        }
        return squares;
    }

    private Map<PlayerColor, List<Integer>> createRoutes(DifficultyConfig config) {
        checkSupportedLayout(config);
        int trackLength = config.getTotalTrackLength();
        int trackSteps = trackLength - ARROW_STEPS_BEFORE_START + 1;
        Map<PlayerColor, List<Integer>> routes = new EnumMap<>(PlayerColor.class);
        for (PlayerColor color : PlayerColor.values()) {
            List<Integer> route = new ArrayList<>();
            int start = startSquareId(config, color);
            for (int step = 0; step < trackSteps; step++) {
                route.add((start + step) % trackLength);
            }
            for (int step = 0; step < config.getHomePathLength(); step++) {
                route.add(homeSquareId(config, color, step));
            }
            routes.put(color, route);
        }
        return routes;
    }

    private void placeRandomSquares(Board board, DifficultyConfig config) {
        List<Square> candidates = new ArrayList<>();
        for (Square square : board.getAllSquares()) {
            if (square instanceof RegularSquare && square.getId() < config.getTotalTrackLength()) {
                candidates.add(square);
            }
        }
        if (candidates.size() < config.getSafeSquareCount()) {
            throw new IllegalStateException("Not enough regular squares for " + config.getSafeSquareCount() + " safe squares");
        }
        Collections.shuffle(candidates, random);
        for (Square chosen : candidates.subList(0, config.getSafeSquareCount())) {
            board.replaceSquare(new SafeSquare(chosen.getId(), chosen.getRow(), chosen.getColumn()));
        }
        // Question and surprise squares (Medium/Hard) are placed here in Iteration 2.
    }

    /** Checks that the board has exactly the configured number of squares of every kind. */
    private boolean validateBoard(Board board, DifficultyConfig config) {
        int colorCount = PlayerColor.values().length;
        int start = 0, arrow = 0, safe = 0, home = 0, question = 0, surprise = 0, track = 0;
        for (Square square : board.getAllSquares()) {
            if (square instanceof HomeSquare) {
                home++;
                continue;
            }
            track++;
            if (square instanceof StartSquare) start++;
            else if (square instanceof ArrowSquare) arrow++;
            else if (square instanceof SafeSquare) safe++;
            else if (square instanceof QuestionSquare) question++;
            else if (square instanceof SurpriseSquare) surprise++;
        }
        int expectedQuestions = 0;
        for (Difficulty level : Difficulty.values()) {
            expectedQuestions += config.getQuestionCount(level);
        }
        return track == config.getTotalTrackLength()
                && home == colorCount * config.getHomePathLength()
                && start == colorCount
                && arrow == config.getArrowSquareCount()
                && safe == config.getSafeSquareCount()
                && question == expectedQuestions
                && surprise == config.getSurpriseSquareCount();
    }

    /** Easy geometry only: one track that splits into equal quarters, one per colour. */
    private void checkSupportedLayout(DifficultyConfig config) {
        if (config.getTrackCount() != 1
                || config.getTotalTrackLength() != PlayerColor.values().length * quarterLength(config)) {
            throw new UnsupportedOperationException("Board layout for " + config.getDifficulty() + " is planned for Iteration 2");
        }
    }

    /** Shared-track squares from one colour's start square up to the next colour's start square. */
    private int quarterLength(DifficultyConfig config) {
        return 2 * config.getHomePathLength() + 1;
    }

    /** Side of the square grid: two arms plus the lanes of the centre. */
    private int gridSize(DifficultyConfig config) {
        return 2 * config.getHomePathLength() + LANES_PER_ARM;
    }

    /** Grid cells {row, column} of RED's quarter of the shared track, in walking order. */
    private List<int[]> firstQuarterCells(int armLength) {
        List<int[]> cells = new ArrayList<>();
        for (int column = 1; column < armLength; column++) {
            cells.add(new int[]{armLength, column});          // outgoing lane, left arm
        }
        for (int row = armLength - 1; row >= 0; row--) {
            cells.add(new int[]{row, armLength});             // up the top arm
        }
        cells.add(new int[]{0, armLength + 1});               // top end (next colour's arrow)
        cells.add(new int[]{0, armLength + 2});
        return cells;
    }

    /** Rotates a grid cell clockwise by a quarter turn, {@code turns} times. */
    private int[] rotate(int[] cell, int turns, int gridSize) {
        int row = cell[0];
        int column = cell[1];
        for (int turn = 0; turn < turns; turn++) {
            int newRow = column;
            column = gridSize - 1 - row;
            row = newRow;
        }
        return new int[]{row, column};
    }

    /** Creates the start, arrow or regular square for a shared-track id. */
    private Square createTrackSquare(int id, int[] cell, PlayerColor[] colors, int trackLength, int quarterLength) {
        for (int colorIndex = 0; colorIndex < colors.length; colorIndex++) {
            int start = colorIndex * quarterLength;
            if (id == start) {
                return new StartSquare(id, cell[0], cell[1], colors[colorIndex]);
            }
            if (id == Math.floorMod(start - ARROW_STEPS_BEFORE_START, trackLength)) {
                return new ArrowSquare(id, cell[0], cell[1], colors[colorIndex]);
            }
        }
        return new RegularSquare(id, cell[0], cell[1]);
    }

    /** Shared-track id of a colour's start square. */
    private int startSquareId(DifficultyConfig config, PlayerColor color) {
        return color.ordinal() * quarterLength(config);
    }

    /** Id of a colour's home-column square ({@code step} 0 = first, homePathLength-1 = final). */
    private int homeSquareId(DifficultyConfig config, PlayerColor color, int step) {
        return config.getTotalTrackLength() + color.ordinal() * config.getHomePathLength() + step;
    }
}
