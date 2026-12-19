package ModelPackage;

import java.util.ArrayList;
import java.util.EnumMap;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Random;

/**
 * Medium and Hard share the same geometry: the original 15 x 15 cross
 * surrounded by one or two clockwise perimeter tracks.
 */
final class MultiTrackBoardGenerator extends BoardGenerator {
    private static final int INNER_TRACK_LENGTH = 52;
    private static final int INNER_GRID_SIZE = 15;
    // IDs are contiguous by track, from the innermost to the outermost.
    // The route index, not the square ID, represents a piece's progress.

    /**
     * Builds nested shared rings around the inner cross.
     *
     * @param random random source used for board generation
     */
    MultiTrackBoardGenerator(Random random) {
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
        int outerCount = config.getTrackCount() - 1;
        Map<Integer, Square> squares = new HashMap<>();
        Map<Integer, Square> inner = EasyBoardGenerator.createEasyFixedSquares(
                DifficultyConfig.forDifficulty(Difficulty.EASY));
        for (Square original : inner.values()) {
            int row = original.getRow() + outerCount;
            int column = original.getColumn() + outerCount;
            int id = original.getId();
            Square square;
            if (original instanceof HomeSquare h) {
                id = config.getTotalTrackLength() + id - INNER_TRACK_LENGTH;
                square = new HomeSquare(id, row, column, h.getOwnerColor(), h.isFinalSquare());
            } else if (original instanceof ArrowSquare a) {
                square = new ArrowSquare(id, row, column, a.getOwnerColor());
            } else {
                // Inner tracks do not contain start squares.
                square = new RegularSquare(id, row, column);
            }
            squares.put(id, square);
        }

        int offset = INNER_TRACK_LENGTH;
        for (int ring = 1; ring <= outerCount; ring++) {
            int inset = outerCount - ring;
            int size = INNER_GRID_SIZE + 2 * ring;
            List<int[]> cells = perimeter(inset, size);
            int quarter = size - 1;
            Map<Integer, PlayerColor> arrows = new HashMap<>();
            for (PlayerColor color : PlayerColor.values()) {
                // RED arrow sits on the left perimeter, one row above the next
                // inner RED arrow; rotate the same geometry for the other colours.
                int arrowIndex = Math.floorMod(color.ordinal() * quarter - 7, cells.size());
                arrows.put(arrowIndex, color);
            }
            for (int i = 0; i < cells.size(); i++) {
                int id = offset + i;
                int[] cell = cells.get(i);
                Square square;
                if (ring == outerCount && i % quarter == 0) {
                    square = new StartSquare(id, cell[0], cell[1], PlayerColor.values()[i / quarter]);
                } else if (arrows.containsKey(i)) {
                    square = new ArrowSquare(id, cell[0], cell[1], arrows.get(i));
                } else {
                    square = new RegularSquare(id, cell[0], cell[1]);
                }
                squares.put(id, square);
            }
            offset += cells.size();
        }
        if (offset != config.getTotalTrackLength()) {
            throw new IllegalStateException("Unexpected track length");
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
    protected Map<PlayerColor, List<Integer>> createRoutes(
            DifficultyConfig config, Map<Integer, Square> squares) {
        int trackCount = config.getTrackCount();
        int[] offsets = new int[trackCount];
        int[] lengths = new int[trackCount];
        lengths[0] = INNER_TRACK_LENGTH;
        for (int ring = 1; ring < trackCount; ring++) {
            offsets[ring] = offsets[ring - 1] + lengths[ring - 1];
            lengths[ring] = 4 * (INNER_GRID_SIZE + 2 * ring - 1);
        }
        Map<PlayerColor, List<Integer>> routes = new EnumMap<>(PlayerColor.class);
        for (PlayerColor color : PlayerColor.values()) {
            List<Integer> route = new ArrayList<>();
            int outer = trackCount - 1;
            int entry = offsets[outer] + color.ordinal() * lengths[outer] / 4;
            for (int ring = outer; ring >= 0; ring--) {
                int arrow = findArrow(squares, color, offsets[ring], lengths[ring]);
                int local = entry - offsets[ring];
                int steps = 0;
                while (true) {
                    int id = offsets[ring] + local;
                    route.add(id);
                    if (id == arrow) break;
                    local = (local + 1) % lengths[ring];
                    if (++steps >= lengths[ring]) throw new IllegalStateException("Arrow not reached");
                }
                if (ring > 0) {
                    int innerArrow = findArrow(squares, color, offsets[ring - 1], lengths[ring - 1]);
                    // The first cell after the inner arrow is adjacent to the
                    // outer arrow and is the entry point for a full inner circuit.
                    entry = offsets[ring - 1]
                            + (innerArrow - offsets[ring - 1] + 1) % lengths[ring - 1];
                    Square from = squares.get(arrow);
                    Square to = squares.get(entry);
                    if (Math.abs(from.getRow() - to.getRow())
                            + Math.abs(from.getColumn() - to.getColumn()) != 1) {
                        throw new IllegalStateException("Tracks do not connect for " + color);
                    }
                }
            }
            for (int step = 0; step < config.getHomePathLength(); step++) {
                route.add(config.getTotalTrackLength() + color.ordinal() * config.getHomePathLength() + step);
            }
            routes.put(color, route);
        }
        return routes;
    }

    /**
     * Searches only the specified ring for the inward transition.
     *
     * @param squares fixed cells indexed by square ID
     * @param color player colour identifying the route or castle
     * @param offset first square ID of this ring
     * @param length number of cells in the ring
     * @return ID of the player's inward arrow on this ring
     * @throws IllegalStateException if the ring is missing its arrow
     */
    private int findArrow(Map<Integer, Square> squares, PlayerColor color, int offset, int length) {
        for (int i = offset; i < offset + length; i++) {
            if (squares.get(i) instanceof ArrowSquare a && a.getOwnerColor() == color) return i;
        }
        throw new IllegalStateException("Missing arrow for " + color);
    }

    /**
     * Clockwise square perimeter, beginning at its top-left corner.
     *
     * @param inset distance from the grid edge in cells
     * @param size number of cells on a side
     * @return clockwise coordinates beginning in the top left corner
     */
    private List<int[]> perimeter(int inset, int size) {
        List<int[]> cells = new ArrayList<>();
        int end = inset + size - 1;
        for (int column = inset; column <= end; column++) cells.add(new int[]{inset, column});
        for (int row = inset + 1; row <= end; row++) cells.add(new int[]{row, end});
        for (int column = end - 1; column >= inset; column--) cells.add(new int[]{end, column});
        for (int row = end - 1; row > inset; row--) cells.add(new int[]{row, inset});
        return cells;
    }
}
