package ModelPackage;

import org.junit.jupiter.api.Test;

import java.util.HashSet;
import java.util.List;
import java.util.Random;
import java.util.Set;
import java.util.stream.Collectors;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Acceptance test US 3 (WORK_PLAN §3): board generation and display (Model part).
 * SRS: FR-BRD-01, FR-BRD-02, FR-BRD-03 (Easy, Table 2). FR-BRD-05 is in GameTimerAndLeaveTest;
 * FR-BRD-04 and FR-UI-03 are checked manually (docs/AcceptanceTests_Iteration1.md).
 */
class US3BoardAcceptanceTest {

    private static final int BOARDS = 50;

    private static Board easyBoard(long seed) {
        return new BoardFactory(new Random(seed))
                .createBoard(DifficultyConfig.forDifficulty(Difficulty.EASY));
    }

    private static long count(Board board, Class<? extends Square> type) {
        return board.getAllSquares().stream().filter(type::isInstance).count();
    }

    // ----- FR-BRD-01: Table 2, Easy column -----

    @Test
    void easyBoardMatchesTable2() {
        Board board = easyBoard(1);

        long shared = board.getAllSquares().stream().filter(s -> !(s instanceof HomeSquare)).count();
        assertEquals(52, shared, "squares on the shared track");
        assertEquals(4, count(board, SafeSquare.class), "safe squares");
        assertEquals(4, count(board, ArrowSquare.class), "arrow squares");
        assertEquals(4, count(board, StartSquare.class), "start squares");
        assertEquals(0, count(board, QuestionSquare.class), "question squares");
        assertEquals(0, count(board, SurpriseSquare.class), "surprise squares");
    }

    @Test
    void everyColourHasASixSquareHomePath() {
        Board board = easyBoard(1);
        for (PlayerColor color : PlayerColor.values()) {
            long home = board.getAllSquares().stream()
                    .filter(s -> s instanceof HomeSquare h && h.getOwnerColor() == color).count();
            assertEquals(6, home, color + " home path");
        }
    }

    // ----- FR-BRD-02: start and arrow squares at fixed positions -----

    @Test
    void startAndArrowSquaresAreTheSameOnEveryBoard() {
        Set<Integer> firstFixed = fixedSquareIds(easyBoard(1));
        for (long seed = 2; seed <= BOARDS; seed++) {
            assertEquals(firstFixed, fixedSquareIds(easyBoard(seed)), "seed " + seed);
        }
    }

    @Test
    void eachRouteStartsOnItsOwnStartSquareAndTurnsAtItsOwnArrow() {
        Board board = easyBoard(1);
        for (PlayerColor color : PlayerColor.values()) {
            List<Integer> route = board.getRoute(color);
            Square first = board.getSquareAt(color, 0);
            assertInstanceOf(StartSquare.class, first, color + " route start");
            assertEquals(color, ((StartSquare) first).getOwnerColor());

            int lastSharedIndex = route.size() - 1 - 6;
            Square arrow = board.getSquareAt(color, lastSharedIndex);
            assertInstanceOf(ArrowSquare.class, arrow, color + " square before the home path");
            assertEquals(color, ((ArrowSquare) arrow).getOwnerColor());
            assertTrue(board.isHomePath(color, lastSharedIndex + 1));
            assertInstanceOf(HomeSquare.class, board.getSquareAt(color, route.size() - 1));
        }
    }

    // ----- FR-BRD-03: random placement with exact counts -----

    @Test
    void everyGeneratedBoardHasExactlyTheTable2Counts() {
        for (long seed = 1; seed <= BOARDS; seed++) {
            Board board = easyBoard(seed);
            assertEquals(4, count(board, SafeSquare.class), "safe squares, seed " + seed);
            assertEquals(4, count(board, StartSquare.class), "start squares, seed " + seed);
            assertEquals(4, count(board, ArrowSquare.class), "arrow squares, seed " + seed);
            assertEquals(76, board.getAllSquares().size(), "52 shared + 4 × 6 home, seed " + seed);
        }
    }

    @Test
    void safeSquaresAreOnlyOnRegularSharedTrackPositions() {
        Set<Integer> fixed = fixedSquareIds(easyBoard(1));
        Set<Integer> homeIds = easyBoard(1).getAllSquares().stream()
                .filter(s -> s instanceof HomeSquare).map(Square::getId).collect(Collectors.toSet());
        for (long seed = 1; seed <= BOARDS; seed++) {
            for (int id : safeSquareIds(easyBoard(seed))) {
                assertFalse(fixed.contains(id), "safe square on a start/arrow square, seed " + seed);
                assertFalse(homeIds.contains(id), "safe square in a home column, seed " + seed);
            }
        }
    }

    @Test
    void safeSquarePositionsChangeBetweenGames() {
        Set<Set<Integer>> layouts = new HashSet<>();
        for (long seed = 1; seed <= BOARDS; seed++) {
            layouts.add(safeSquareIds(easyBoard(seed)));
        }
        assertTrue(layouts.size() > 1, "safe squares must be placed at random");
    }

    @Test
    void defaultFactoryAlsoProducesValidBoards() {
        for (int game = 0; game < 10; game++) {
            Board board = new BoardFactory().createBoard(DifficultyConfig.forDifficulty(Difficulty.EASY));
            assertEquals(4, count(board, SafeSquare.class));
        }
    }

    private static Set<Integer> fixedSquareIds(Board board) {
        return board.getAllSquares().stream()
                .filter(s -> s instanceof StartSquare || s instanceof ArrowSquare)
                .map(Square::getId).collect(Collectors.toSet());
    }

    private static Set<Integer> safeSquareIds(Board board) {
        return board.getAllSquares().stream()
                .filter(s -> s instanceof SafeSquare)
                .map(Square::getId).collect(Collectors.toSet());
    }
}
