package ModelPackage;

import java.util.Objects;
import java.util.Random;

/**
 * Builds a playable board while preserving the public Iteration 1 factory API.
 * Delegates the board-generation algorithm to a Template Method implementation.
 */
public class BoardFactory {
    private final Random random;

    /** Uses a fresh random source for board layouts. */
    public BoardFactory() {
        this(new Random());
    }

    /**
     * Uses the supplied random source for reproducible layouts.
     *
     * @param random random source used for board generation
     */
    public BoardFactory(Random random) {
        this.random = Objects.requireNonNull(random, "random");
    }

    /**
     * Selects the generator for this difficulty and builds the playable layout.
     *
     * @param config dimensions and rules for the selected difficulty
     * @return fully populated board for the requested level
     */
    public Board createBoard(DifficultyConfig config) {
        Objects.requireNonNull(config, "config");
        BoardGenerator generator = switch (config.getDifficulty()) {
            case EASY -> new EasyBoardGenerator(random);
            case MEDIUM, HARD -> new MultiTrackBoardGenerator(random);
        };
        return generator.generate(config);
    }
}
