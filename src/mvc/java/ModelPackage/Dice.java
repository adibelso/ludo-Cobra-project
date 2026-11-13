package ModelPackage;

import java.util.Random;

/**
 * One die (steps, Boost or UltraBoost) that can be rolled.
 *
 * <p>Owner: Daria &middot; first needed in iteration 1.
 * Generated from the class diagram (docs/ClassDiagram_COBRA.drawio); keep both in sync.</p>
 */
public class Dice {
    private DiceType type;
    private int sides;
    private final Random random;

    /**
     * Creates a fair die with its own random source.
     *
     * @param type  kind of die
     * @param sides number of faces (faces are 1..sides)
     */
    public Dice(DiceType type, int sides) {
        this(type, sides, new Random());
    }

    /**
     * Creates a fair die that uses the given random source (allows deterministic tests).
     *
     * @param type   kind of die
     * @param sides  number of faces (faces are 1..sides)
     * @param random random source
     * @throws IllegalArgumentException if type or random is null, or sides &lt; 1
     */
    public Dice(DiceType type, int sides, Random random) {
        if (type == null || random == null || sides < 1) {
            throw new IllegalArgumentException("Invalid die definition");
        }
        this.type = type;
        this.sides = sides;
        this.random = random;
    }

    /**
     * Rolls the die (SRS FR-TRN-02): every face 1..sides is equally likely.
     *
     * @return the face rolled
     */
    public int roll() {
        return random.nextInt(sides) + 1;
    }

    /**
     * @return the kind of this die
     */
    public DiceType getType() {
        return type;
    }
}
