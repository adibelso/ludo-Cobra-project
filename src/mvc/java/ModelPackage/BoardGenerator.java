package ModelPackage;

import java.util.ArrayList;
import java.util.Collections;
import java.util.EnumMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Random;
import java.util.Set;

/**
 * Template Method: the sequence of board generation is fixed, while concrete
 * generators define the geometry and routes of their layouts.
 */
abstract class BoardGenerator {
    private final Random random;

    /**
     * Provides the random source for placing special squares.
     *
     * @param random random source used for board generation
     */
    BoardGenerator(Random random) {
        this.random = random;
    }

    /**
     * Places random squares after the fixed routes are built and checks the resulting board.
     *
     * @param config dimensions and rules for the selected difficulty
     * @return board with validated routes and special squares
     */
    final Board generate(DifficultyConfig config) {
        Map<Integer, Square> squares = createFixedSquares(config);
        Board board = new Board(config, squares, createRoutes(config, squares));
        placeRandomSquares(board, config);
        validateBoard(board, config);
        return board;
    }

    /**
     * Builds the fixed geometry before random selection of special squares.
     *
     * @param config dimensions and rules for the selected difficulty
     * @return board geometry keyed by square ID before random placement
     */
    protected abstract Map<Integer, Square> createFixedSquares(DifficultyConfig config);

    /**
     * Traces the path from each start to its own final home square.
     *
     * @param config dimensions and rules for the selected difficulty
     * @param squares fixed cells indexed by square ID
     * @return ordered square IDs for each player colour
     */
    protected abstract Map<PlayerColor, List<Integer>> createRoutes(
            DifficultyConfig config, Map<Integer, Square> squares);

    /**
     * FR-BRD-03: sample without replacement from regular shared-track squares.
     *
     * @param board generated board to populate or verify
     * @param config dimensions and rules for the selected difficulty
     */
    private void placeRandomSquares(Board board, DifficultyConfig config) {
        List<Square> candidates = new ArrayList<>();
        for (Square square : board.getAllSquares()) {
            if (square instanceof RegularSquare && square.getId() < config.getTotalTrackLength()) {
                candidates.add(square);
            }
        }
        int required = config.getSafeSquareCount() + config.getSurpriseSquareCount();
        for (Difficulty level : Difficulty.values()) {
            required += config.getQuestionCount(level);
        }
        if (candidates.size() < required) {
            throw new IllegalStateException("Not enough regular squares for special squares");
        }
        Collections.shuffle(candidates, random);
        int next = 0;
        for (int i = 0; i < config.getSafeSquareCount(); i++) {
            Square s = candidates.get(next++);
            board.replaceSquare(new SafeSquare(s.getId(), s.getRow(), s.getColumn()));
        }
        for (Difficulty level : Difficulty.values()) {
            for (int i = 0; i < config.getQuestionCount(level); i++) {
                Square s = candidates.get(next++);
                board.replaceSquare(new QuestionSquare(s.getId(), s.getRow(), s.getColumn(), level));
            }
        }
        for (int i = 0; i < config.getSurpriseSquareCount(); i++) {
            Square s = candidates.get(next++);
            board.replaceSquare(new SurpriseSquare(s.getId(), s.getRow(), s.getColumn()));
        }
    }

    /**
     * Check exact counts, unique coordinates, and structurally valid routes.
     *
     * @param board generated board to populate or verify
     * @param config dimensions and rules for the selected difficulty
     */
    private void validateBoard(Board board, DifficultyConfig config) {
        int start = 0, arrow = 0, safe = 0, home = 0, surprise = 0, track = 0;
        Map<Difficulty, Integer> questions = new EnumMap<>(Difficulty.class);
        Set<Long> coordinates = new HashSet<>();
        for (Square square : board.getAllSquares()) {
            long key = ((long) square.getRow() << 32) | (square.getColumn() & 0xffffffffL);
            if (!coordinates.add(key)) {
                throw new IllegalStateException("Duplicate board coordinates");
            }
            if (square instanceof HomeSquare) {
                home++;
                continue;
            }
            track++;
            if (square instanceof StartSquare) start++;
            else if (square instanceof ArrowSquare) arrow++;
            else if (square instanceof SafeSquare) safe++;
            else if (square instanceof SurpriseSquare) surprise++;
            else if (square instanceof QuestionSquare q) questions.merge(q.getQuestionLevel(), 1, Integer::sum);
        }
        boolean valid = track == config.getTotalTrackLength()
                && home == PlayerColor.values().length * config.getHomePathLength()
                && start == PlayerColor.values().length
                && arrow == config.getArrowSquareCount()
                && safe == config.getSafeSquareCount()
                && surprise == config.getSurpriseSquareCount();
        for (Difficulty level : Difficulty.values()) {
            valid &= questions.getOrDefault(level, 0) == config.getQuestionCount(level);
        }
        for (PlayerColor color : PlayerColor.values()) {
            List<Integer> route = board.getRoute(color);
            if (route.isEmpty() || new HashSet<>(route).size() != route.size()) {
                valid = false;
                continue;
            }
            int homeStart = route.size() - config.getHomePathLength();
            if (homeStart < 1) {
                valid = false;
                continue;
            }
            if (!(board.getSquareAt(color, 0) instanceof StartSquare s) || s.getOwnerColor() != color) {
                valid = false;
            }
            int ownArrows = 0;
            for (int i = 0; i < route.size(); i++) {
                Square square = board.getSquareAt(color, i);
                if (square == null) { valid = false; continue; }
                if (i < homeStart) {
                    if (square instanceof HomeSquare) valid = false;
                    if (square instanceof ArrowSquare a && a.getOwnerColor() == color) ownArrows++;
                } else if (!(square instanceof HomeSquare h) || h.getOwnerColor() != color
                        || h.isFinalSquare() != (i == route.size() - 1)) {
                    valid = false;
                }
            }
            valid &= ownArrows == config.getTrackCount();
        }
        if (!valid) {
            throw new IllegalStateException("Generated board does not match " + config.getDifficulty() + " configuration");
        }
    }
}
