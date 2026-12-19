package ModelPackage;

import java.util.ArrayList;
import java.util.EnumMap;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Random;

/** The original Iteration 1 cross layout and routes, reused as the inner track. */
final class EasyBoardGenerator extends BoardGenerator {
    private static final int LANES_PER_ARM = 3;
    private static final int ARROW_STEPS_BEFORE_START = 2;

    /**
     * Builds the single cross-shaped route and its home lanes.
     *
     * @param random random source used for board generation
     */
    EasyBoardGenerator(Random random) {
        super(random);
    }

    /**
     * Builds the fixed geometry before random selection of special squares.
     *
     * @param config dimensions and rules for the selected difficulty
     * @return board geometry keyed by square ID before random placement
     */
    @Override
    protected Map<Integer, Square> createFixedSquares(DifficultyConfig config) {
        return createEasyFixedSquares(config);
    }

    /**
     * Builds the fixed track by rotating the first quarter around the board centre.
     *
     * @param config dimensions and rules for the selected difficulty
     * @return cells of the inner cross and home lanes keyed by ID
     */
    static Map<Integer, Square> createEasyFixedSquares(DifficultyConfig config) {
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

    /**
     * Traces the path from each start to its own final home square.
     *
     * @param config dimensions and rules for the selected difficulty
     * @param squares fixed cells indexed by square ID
     * @return ordered square IDs for each player colour
     */
    @Override
    protected Map<PlayerColor, List<Integer>> createRoutes(DifficultyConfig config,
                                                           Map<Integer, Square> squares) {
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

    /**
     * Easy geometry only: one track that splits into equal quarters, one per colour.
     *
     * @param config dimensions and rules for the selected difficulty
     */
    private static void checkSupportedLayout(DifficultyConfig config) {
        if (config.getTrackCount() != 1
                || config.getTotalTrackLength() != PlayerColor.values().length * quarterLength(config)) {
            throw new UnsupportedOperationException("Board layout for " + config.getDifficulty() + " is planned for Iteration 2");
        }
    }

    /**
     * Shared-track squares from one colour's start square up to the next colour's start square.
     *
     * @param config dimensions and rules for the selected difficulty
     * @return track length for one quarter of the cross
     */
    private static int quarterLength(DifficultyConfig config) {
        return 2 * config.getHomePathLength() + 1;
    }

    /**
     * Side of the square grid: two arms plus the lanes of the centre.
     *
     * @param config dimensions and rules for the selected difficulty
     * @return width of the square grid in cells
     */
    private static int gridSize(DifficultyConfig config) {
        return 2 * config.getHomePathLength() + LANES_PER_ARM;
    }

    /**
     * Grid cells {row, column} of RED's quarter of the shared track, in walking order.
     *
     * @param armLength number of cells along a board arm
     * @return coordinates in movement order for the first quarter
     */
    private static List<int[]> firstQuarterCells(int armLength) {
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

    /**
     * Rotates a grid cell clockwise by a quarter turn, {@code turns} times.
     *
     * @param cell unrotated row and column
     * @param turns number of quarter turns
     * @param gridSize side length of the grid in cells
     * @return rotated cell coordinates
     */
    private static int[] rotate(int[] cell, int turns, int gridSize) {
        int row = cell[0];
        int column = cell[1];
        for (int turn = 0; turn < turns; turn++) {
            int newRow = column;
            column = gridSize - 1 - row;
            row = newRow;
        }
        return new int[]{row, column};
    }

    /**
     * Creates the start, arrow or regular square for a shared-track id.
     *
     * @param id square identifier
     * @param cell unrotated row and column
     * @param colors colours in board order
     * @param trackLength number of shared cells on this track
     * @param quarterLength number of track squares per colour
     * @return start, arrow or regular cell at this position
     */
    private static Square createTrackSquare(int id, int[] cell, PlayerColor[] colors, int trackLength, int quarterLength) {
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

    /**
     * Shared-track id of a colour's start square.
     *
     * @param config dimensions and rules for the selected difficulty
     * @param color player colour identifying the route or castle
     * @return ID of the colour's entry square
     */
    private static int startSquareId(DifficultyConfig config, PlayerColor color) {
        return color.ordinal() * quarterLength(config);
    }

    /**
     * Id of a colour's home-column square ({@code step} 0 = first, homePathLength-1 = final).
     *
     * @param config dimensions and rules for the selected difficulty
     * @param color player colour identifying the route or castle
     * @param step position in the home lane
     * @return ID of the requested home cell
     */
    private static int homeSquareId(DifficultyConfig config, PlayerColor color, int step) {
        return config.getTotalTrackLength() + color.ordinal() * config.getHomePathLength() + step;
    }
}
