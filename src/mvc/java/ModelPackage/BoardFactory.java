package ModelPackage;

import java.util.Objects;
import java.util.Random;

/**
 * Builds a playable board while preserving the public Iteration 1 factory API.
 * Delegates the board-generation algorithm to a Template Method implementation.
 */
public class BoardFactory {
    private final Random random;

    public BoardFactory() {
        this(new Random());
    }

    public BoardFactory(Random random) {
        this.random = Objects.requireNonNull(random, "random");
    }

    public Board createBoard(DifficultyConfig config) {
        Objects.requireNonNull(config, "config");
        BoardGenerator generator = switch (config.getDifficulty()) {
            case EASY -> new EasyBoardGenerator(random);
            case MEDIUM, HARD -> new MultiTrackBoardGenerator(random);
        };
        return generator.generate(config);
    }
}
