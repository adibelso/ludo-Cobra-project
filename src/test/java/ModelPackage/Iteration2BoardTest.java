package ModelPackage;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Random;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.*;

/** Iteration 2: FR-BRD-01/02/03, FR-MOV-03 and NFR-MNT-01. */
class Iteration2BoardTest {

    @Test
    void difficultyConfigurationsMatchSrs() {
        assertConfig(Difficulty.EASY, 1, 52, 4, 4, 0, 0, false, false);
        assertConfig(Difficulty.MEDIUM, 2, 116, 8, 8, 2, 2, true, false);
        assertConfig(Difficulty.HARD, 3, 188, 12, 12, 3, 3, false, true);
    }

    private void assertConfig(Difficulty difficulty, int tracks, int shared,
                              int safe, int arrows, int questionsPerLevel,
                              int surprises, boolean boost, boolean ultraBoost) {
        DifficultyConfig config = DifficultyConfig.forDifficulty(difficulty);
        assertEquals(difficulty, config.getDifficulty());
        assertEquals(tracks, config.getTrackCount());
        assertEquals(shared, config.getTotalTrackLength());
        assertEquals(6, config.getHomePathLength());
        assertEquals(safe, config.getSafeSquareCount());
        assertEquals(arrows, config.getArrowSquareCount());
        assertEquals(surprises, config.getSurpriseSquareCount());
        for (Difficulty level : Difficulty.values()) {
            assertEquals(questionsPerLevel, config.getQuestionCount(level));
        }
        assertTrue(config.usesDie(DiceType.STEPS));
        assertEquals(boost, config.usesDie(DiceType.BOOST));
        assertEquals(ultraBoost, config.usesDie(DiceType.ULTRABOOST));
    }

    @Test
    void mediumBoardHasExactCountsAndUniqueCoordinates() {
        assertBoardCounts(Difficulty.MEDIUM, 116, 8, 8, 2, 2, 17);
    }

    @Test
    void hardBoardHasExactCountsAndUniqueCoordinates() {
        assertBoardCounts(Difficulty.HARD, 188, 12, 12, 3, 3, 19);
    }

    private void assertBoardCounts(Difficulty difficulty, int shared, int safe,
                                   int arrows, int questionsPerLevel,
                                   int surprises, int gridSize) {
        Board board = createBoard(difficulty, 42);
        List<Square> squares = board.getAllSquares();
        assertEquals(shared + 24, squares.size());
        assertEquals(4L, count(squares, StartSquare.class));
        assertEquals((long) arrows, count(squares, ArrowSquare.class));
        assertEquals((long) safe, count(squares, SafeSquare.class));
        assertEquals((long) surprises, count(squares, SurpriseSquare.class));
        assertEquals(24L, count(squares, HomeSquare.class));
        assertEquals(3L * questionsPerLevel, count(squares, QuestionSquare.class));
        for (Difficulty level : Difficulty.values()) {
            assertEquals((long) questionsPerLevel, squares.stream()
                    .filter(s -> s instanceof QuestionSquare q && q.getQuestionLevel() == level)
                    .count());
        }
        Set<Integer> ids = new HashSet<>();
        Set<String> coordinates = new HashSet<>();
        for (Square square : squares) {
            assertTrue(ids.add(square.getId()), "Duplicate ID");
            assertTrue(coordinates.add(square.getRow() + ":" + square.getColumn()),
                    "Duplicate coordinates");
            assertTrue(square.getRow() >= 0 && square.getRow() < gridSize);
            assertTrue(square.getColumn() >= 0 && square.getColumn() < gridSize);
            if (square instanceof HomeSquare) {
                assertTrue(square.getId() >= shared);
            } else {
                assertTrue(square.getId() >= 0 && square.getId() < shared);
            }
        }
        for (PlayerColor color : PlayerColor.values()) {
            Square start = board.getSquareAt(color, 0);
            assertTrue(start instanceof StartSquare);
            assertEquals(color, ((StartSquare) start).getOwnerColor());
            int edge = gridSize - 1;
            int[][] corners = {{0, 0}, {0, edge}, {edge, edge}, {edge, 0}};
            assertEquals(corners[color.ordinal()][0], start.getRow());
            assertEquals(corners[color.ordinal()][1], start.getColumn());
            assertEquals(arrows / 4L, squares.stream()
                    .filter(s -> s instanceof ArrowSquare a && a.getOwnerColor() == color)
                    .count());
        }
    }

    @Test
    void mediumRoutesFollowBothTracksAndOwnHome() {
        assertRoutes(Difficulty.MEDIUM, new int[]{0, 52, 116});
    }

    @Test
    void hardRoutesFollowAllThreeTracksAndOwnHome() {
        assertRoutes(Difficulty.HARD, new int[]{0, 52, 116, 188});
    }

    private void assertRoutes(Difficulty difficulty, int[] boundaries) {
        Board board = createBoard(difficulty, 42);
        int trackCount = boundaries.length - 1;
        Set<Integer> reachable = new HashSet<>();
        for (PlayerColor color : PlayerColor.values()) {
            List<Integer> route = board.getRoute(color);
            Set<Integer> visited = new HashSet<>(route);
            assertEquals(route.size(), visited.size());
            // Each colour enters an inner track just after its arrow and completes a full circuit.
            for (int id = 0; id < boundaries[trackCount - 1]; id++) {
                assertTrue(visited.contains(id), difficulty + " " + color + " skips inner square " + id);
            }
            reachable.addAll(visited);
            assertTrue(board.getSquareAt(color, 0) instanceof StartSquare s
                    && s.getOwnerColor() == color);
            int homeStart = route.size() - 6;
            int currentTrack = trackCount - 1;
            int transitions = 0;
            for (int i = 0; i < route.size(); i++) {
                Square square = board.getSquareAt(color, i);
                assertNotNull(square);
                assertEquals(i >= homeStart, board.isHomePath(color, i));
                if (i >= homeStart) {
                    assertTrue(square instanceof HomeSquare);
                    HomeSquare home = (HomeSquare) square;
                    assertEquals(color, home.getOwnerColor());
                    assertEquals(i == route.size() - 1, home.isFinalSquare());
                } else {
                    assertEquals(currentTrack, trackOf(square.getId(), boundaries));
                    int nextTrack = trackOf(route.get(i + 1), boundaries);
                    boolean ownArrow = square instanceof ArrowSquare a && a.getOwnerColor() == color;
                    if (ownArrow) {
                        assertEquals(currentTrack - 1, nextTrack, "Own arrow must leave current track");
                        currentTrack--;
                        transitions++;
                    } else {
                        assertEquals(currentTrack, nextTrack, "Only own arrows may change tracks");
                        int offset = boundaries[currentTrack];
                        int length = boundaries[currentTrack + 1] - offset;
                        assertEquals(offset + (square.getId() - offset + 1) % length,
                                route.get(i + 1).intValue(), "Clockwise track order");
                    }
                }
                if (i + 1 < route.size()) {
                    Square next = board.getSquareAt(color, i + 1);
                                       int rowDistance = Math.abs(square.getRow() - next.getRow());
                    int columnDistance = Math.abs(square.getColumn() - next.getColumn());

                    boolean adjacent = rowDistance + columnDistance == 1;

                    boolean innerCorner = square.getId() < 52
                            && next.getId() < 52
                            && square.getId() % 13 == 4
                            && next.getId() == square.getId() + 1
                            && rowDistance == 1
                            && columnDistance == 1;

                    assertTrue(adjacent || innerCorner,
                            "Disconnected route for " + color + " at " + i);
                }
            }
            assertEquals(trackCount, transitions);
            assertEquals(-1, currentTrack);
            assertNull(board.getNextSquare(color, route.size() - 1));
        }
        // Outer routes start at different corners, so check their coverage across all colours.
        for (int id = boundaries[trackCount - 1]; id < boundaries[trackCount]; id++) {
            assertTrue(reachable.contains(id), difficulty + " outer square " + id + " is unreachable");
        }
    }

    // FR-MOV-03: landing on an arrow consumes a step. Only the following step can turn inward.
    @ParameterizedTest
    @EnumSource(PlayerColor.class)
    void crossingAnArrowMatchesStoppingOnItAndContinuing(PlayerColor color) {
        for (Difficulty difficulty : List.of(Difficulty.MEDIUM, Difficulty.HARD)) {
            Board board = createBoard(difficulty, 42);
            Game game = gameForMover(difficulty, board, color);
            Piece piece = game.getCurrentPlayer().getPieces().get(0);
            List<Integer> route = board.getRoute(color);
            int[] boundaries = difficulty == Difficulty.MEDIUM ? new int[]{0, 52, 116} : new int[]{0, 52, 116, 188};
            int track = boundaries.length - 2;
            for (int i = 1; i < route.size() - 1; i++) {
                if (!(board.getSquare(route.get(i)) instanceof ArrowSquare arrow)) {
                    continue;
                }
                String context = difficulty + " " + color + " at arrow " + arrow.getId();
                Square next = board.getSquare(route.get(i + 1));
                piece.moveTo(i - 1);
                Move crossing = onlyMove(game, board, 2);
                assertEquals(List.of(arrow, next), crossing.getPath(), context);
                board.applyMove(game, crossing);
                assertSame(next, piece.getCurrentSquare(board, color), context);

                piece.moveTo(i - 1);
                board.applyMove(game, onlyMove(game, board, 1));
                assertSame(arrow, piece.getCurrentSquare(board, color), context);
                board.applyMove(game, onlyMove(game, board, 1));
                assertSame(next, piece.getCurrentSquare(board, color), context);
                if (arrow.getOwnerColor() == color) {
                    track--;
                }
                assertEquals(track, trackOf(piece.getCurrentSquare(board, color).getId(), boundaries), context);
            }
            assertEquals(-1, track, "Each own arrow must lead inward, ending in the home column");
        }
    }

    @ParameterizedTest
    @EnumSource(PlayerColor.class)
    void successiveMovesPreserveEveryStepAcrossAllSharedTracks(PlayerColor color) {
        for (Difficulty difficulty : List.of(Difficulty.MEDIUM, Difficulty.HARD)) {
            Board board = createBoard(difficulty, 42);
            Game game = gameForMover(difficulty, board, color);
            Piece piece = game.getCurrentPlayer().getPieces().get(0);
            List<Integer> route = board.getRoute(color);
            int lastShared = route.size() - DifficultyConfig.forDifficulty(difficulty).getHomePathLength() - 1;
            piece.moveTo(0);

            // Four-step moves leave steps to spend on the next track after each inward turn.
            for (int from = 0; from < lastShared; from += 4) {
                int steps = Math.min(4, lastShared - from);
                String context = difficulty + " " + color + " from route index " + from;
                Move move = onlyMove(game, board, steps);
                assertFalse(move.isPartial(), context);
                assertEquals(route.subList(from + 1, from + steps + 1),
                        move.getPath().stream().map(Square::getId).toList(), context);
                board.applyMove(game, move);
                assertEquals(from + steps, piece.getPathIndex(), context);
            }
            assertFalse(board.isHomePath(color, piece.getPathIndex()));
            assertTrue(board.isHomePath(color, piece.getPathIndex() + 1));
        }
    }

    // FR-MOV-07, FR-CAP-07: a setback retraces the player's route across track boundaries.
    @ParameterizedTest
    @EnumSource(PlayerColor.class)
    void backwardMovementCrossesInwardArrowsAndRespectsOuterBlocks(PlayerColor color) {
        for (Difficulty difficulty : List.of(Difficulty.MEDIUM, Difficulty.HARD)) {
            Board board = createBoard(difficulty, 42);
            Game game = gameForMover(difficulty, board, color);
            Piece piece = game.getCurrentPlayer().getPieces().get(0);
            Player opponent = game.getPlayers().get(1);
            List<Integer> route = board.getRoute(color);
            for (int i : inwardArrowIndices(board, color, difficulty)) {
                Square arrow = board.getSquare(route.get(i));
                String context = difficulty + " " + color + " at arrow " + arrow.getId();
                piece.moveTo(i + 2);
                assertTrue(board.moveSpecial(game, piece, color, -3), context);
                assertEquals(i - 1, piece.getPathIndex(), context);

                // The same physical square has a different index on the opponent's route.
                placeBlock(board, opponent, route.get(i - 1));
                piece.moveTo(i + 2);
                assertTrue(board.moveSpecial(game, piece, color, -3), context);
                assertSame(arrow, piece.getCurrentSquare(board, color), context);
                assertFalse(board.moveSpecial(game, piece, color, -1), context);
                assertEquals(i, piece.getPathIndex(), context);
            }
        }
    }

    @ParameterizedTest
    @EnumSource(PlayerColor.class)
    void boostedMoveCrossesArrowButStopsBeforeAnInnerTrackBlock(PlayerColor color) {
        for (Difficulty difficulty : List.of(Difficulty.MEDIUM, Difficulty.HARD)) {
            Board board = createBoard(difficulty, 42);
            Game game = gameForMover(difficulty, board, color);
            Piece piece = game.getCurrentPlayer().getPieces().get(0);
            Player opponent = game.getPlayers().get(1);
            List<Integer> route = board.getRoute(color);
            // S = 3 reaches just inside the next track. Only the multiplier reaches the block.
            DiceRoll roll = new DiceRoll(3, difficulty == Difficulty.MEDIUM ? 3 : 6, RollType.NORMAL);
            int distance = difficulty == Difficulty.MEDIUM ? 6 : 15;
            for (int i : inwardArrowIndices(board, color, difficulty)) {
                Square arrow = board.getSquare(route.get(i));
                String context = difficulty + " " + color + " at arrow " + arrow.getId();
                int start = i - 2;
                int destination = start + distance;
                piece.moveTo(start);
                Move full = board.getLegalMoves(game, roll).get(0);
                assertFalse(full.isPartial(), context);
                assertEquals(destination, full.getDestinationIndex(), context);
                placeBlock(board, opponent, route.get(destination));

                List<Move> moves = board.getLegalMoves(game, roll);
                assertEquals(1, moves.size(), context);
                Move move = moves.get(0);
                assertTrue(move.isPartial(), context);
                assertEquals(route.subList(start + 1, destination),
                        move.getPath().stream().map(Square::getId).toList(), context);
                board.applyMove(game, move);
                assertEquals(destination - 1, piece.getPathIndex(), context);
            }
        }
    }

    private List<Integer> inwardArrowIndices(Board board, PlayerColor color, Difficulty difficulty) {
        List<Integer> indices = new ArrayList<>();
        List<Integer> route = board.getRoute(color);
        for (int i = 0; i < route.size(); i++) {
            if (board.getSquare(route.get(i)) instanceof ArrowSquare arrow
                    && arrow.getOwnerColor() == color && !board.isHomePath(color, i + 1)) {
                indices.add(i);
            }
        }
        assertEquals(DifficultyConfig.forDifficulty(difficulty).getTrackCount() - 1, indices.size());
        return indices;
    }

    private void placeBlock(Board board, Player opponent, int squareId) {
        int index = board.getRoute(opponent.getColor()).indexOf(squareId);
        assertTrue(index >= 0, "Opponent cannot reach square " + squareId);
        opponent.getPieces().get(0).moveTo(index);
        opponent.getPieces().get(1).moveTo(index);
    }

    private Game gameForMover(Difficulty difficulty, Board board, PlayerColor color) {
        PlayerColor other = color == PlayerColor.RED ? PlayerColor.GREEN : PlayerColor.RED;
        return new Game(DifficultyConfig.forDifficulty(difficulty), board,
                List.of(new Player("Mover", color), new Player("Opponent", other)));
    }

    private Move onlyMove(Game game, Board board, int steps) {
        List<Move> moves = board.getLegalMoves(game, new DiceRoll(steps, 2, RollType.NORMAL));
        assertEquals(1, moves.size());
        return moves.get(0);
    }

    private int trackOf(int id, int[] boundaries) {
        for (int i = 0; i < boundaries.length - 1; i++) {
            if (id >= boundaries[i] && id < boundaries[i + 1]) return i;
        }
        return -1; // home squares are after all shared tracks
    }

    @Test
    void randomSpecialPlacementPreservesFixedSquares() {
        for (Difficulty difficulty : List.of(Difficulty.MEDIUM, Difficulty.HARD)) {
            Board baseline = createBoard(difficulty, 0);
            Set<Set<Integer>> layouts = new HashSet<>();
            for (int seed = 0; seed < 10; seed++) {
                Board board = createBoard(difficulty, seed);
                Set<Integer> specialIds = new HashSet<>();
                for (Square square : board.getAllSquares()) {
                    Square fixed = baseline.getSquare(square.getId());
                    if (fixed instanceof StartSquare || fixed instanceof ArrowSquare
                            || fixed instanceof HomeSquare) {
                        assertEquals(fixed.getClass(), square.getClass());
                        assertEquals(fixed.getRow(), square.getRow());
                        assertEquals(fixed.getColumn(), square.getColumn());
                    }
                    if (square instanceof SafeSquare || square instanceof QuestionSquare
                            || square instanceof SurpriseSquare) {
                        assertTrue(specialIds.add(square.getId()));
                        assertFalse(fixed instanceof StartSquare || fixed instanceof ArrowSquare
                                || fixed instanceof HomeSquare);
                    }
                }
                assertEquals(difficulty == Difficulty.MEDIUM ? 16 : 24, specialIds.size());
                layouts.add(specialIds);
            }
            assertTrue(layouts.size() > 1, "Placement should vary across seeds");
        }
    }


    // ----- FR-MOV-05 -----

    @ParameterizedTest
    @EnumSource(value = Difficulty.class, names = {"MEDIUM", "HARD"})
    void boostedMovementRequiresExactHomeEntry(Difficulty difficulty) {
        DifficultyConfig config = DifficultyConfig.forDifficulty(difficulty);
        Board board = createBoard(difficulty, 42);

        Player red = new Player("Red", PlayerColor.RED);
        Player green = new Player("Green", PlayerColor.GREEN);
        Game game = new Game(config, board, List.of(red, green));

        Piece piece = red.getPieces().get(0);
        int finalIndex = board.getRoute(PlayerColor.RED).size() - 1;

        // Place the piece on the last shared-track square.
        piece.moveTo(finalIndex - config.getHomePathLength());

        // S = 4, N = 3, M = 8: overshoots home.
        assertTrue(board.getLegalMoves(game,
                new DiceRoll(4, 3, RollType.NORMAL)).isEmpty());

        // S = 3, N = 3, M = 6: reaches home exactly.
        List<Move> moves = board.getLegalMoves(game,
                new DiceRoll(3, 3, RollType.NORMAL));

        assertEquals(1, moves.size());
        assertSame(piece, moves.get(0).getPiece());
        assertEquals(finalIndex, moves.get(0).getDestinationIndex());

        board.applyMove(game, moves.get(0));

        assertTrue(piece.isFinished(board, PlayerColor.RED));
    }

    @ParameterizedTest
    @EnumSource(value = Difficulty.class, names = {"MEDIUM", "HARD"})
    void homeColumnRequiresExactStepsWithoutMultiplier(Difficulty difficulty) {
        DifficultyConfig config = DifficultyConfig.forDifficulty(difficulty);
        Board board = createBoard(difficulty, 42);

        Player red = new Player("Red", PlayerColor.RED);
        Player green = new Player("Green", PlayerColor.GREEN);
        Game game = new Game(config, board, List.of(red, green));

        Piece piece = red.getPieces().get(0);
        int finalIndex = board.getRoute(PlayerColor.RED).size() - 1;

        piece.moveTo(finalIndex - 2);

        // Three steps overshoot home, even when M = 0.
        assertTrue(board.getLegalMoves(game,
                new DiceRoll(3, 1, RollType.NORMAL)).isEmpty());

        // Two steps reach home exactly, regardless of M.
        List<Move> moves = board.getLegalMoves(game,
                new DiceRoll(2, 1, RollType.NORMAL));

        assertEquals(1, moves.size());
        assertEquals(finalIndex, moves.get(0).getDestinationIndex());

        board.applyMove(game, moves.get(0));

        assertTrue(piece.isFinished(board, PlayerColor.RED));
    }

    @ParameterizedTest
    @EnumSource(value = Difficulty.class, names = {"MEDIUM", "HARD"})
    void specialMovementRequiresExactHomeEntry(Difficulty difficulty) {
        DifficultyConfig config = DifficultyConfig.forDifficulty(difficulty);
        Board board = createBoard(difficulty, 42);

        Player red = new Player("Red", PlayerColor.RED);
        Player green = new Player("Green", PlayerColor.GREEN);
        Game game = new Game(config, board, List.of(red, green));

        Piece piece = red.getPieces().get(0);
        int finalIndex = board.getRoute(PlayerColor.RED).size() - 1;

        piece.moveTo(finalIndex - 2);

        // Special movement must not overshoot home.
        assertFalse(board.moveSpecial(game, piece, PlayerColor.RED, 3));
        assertEquals(finalIndex - 2, piece.getPathIndex());

        // Exact special movement reaches home.
        assertTrue(board.moveSpecial(game, piece, PlayerColor.RED, 2));
        assertTrue(piece.isFinished(board, PlayerColor.RED));
    }

    private long count(List<Square> squares, Class<? extends Square> type) {
        return squares.stream().filter(type::isInstance).count();
    }

    private Board createBoard(Difficulty difficulty, long seed) {
        return new BoardFactory(new Random(seed))
                .createBoard(DifficultyConfig.forDifficulty(difficulty));
    }
}
