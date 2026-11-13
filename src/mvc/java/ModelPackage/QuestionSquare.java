package ModelPackage;

/**
 * Square that triggers a question of its level.
 *
 * <p>Owner: Alina &middot; first needed in iteration 2.
 * Generated from the class diagram (docs/ClassDiagram_COBRA.drawio); keep both in sync.</p>
 */
public class QuestionSquare extends Square {
    private Difficulty questionLevel;

    /**
     * Creates a question square.
     *
     * @param id            unique square id on the board
     * @param row           grid row
     * @param column        grid column
     * @param questionLevel difficulty of the questions drawn on this square
     */
    public QuestionSquare(int id, int row, int column, Difficulty questionLevel) {
        super(id, row, column);
        this.questionLevel = questionLevel;
    }

    public Difficulty getQuestionLevel() {
        // TODO: implement
        throw new UnsupportedOperationException("Not implemented yet");
    }

    /**
     * Capture protection of this square (SRS FR-CAP-02): question squares are not protected.
     *
     * @return false
     */
    @Override
    public boolean isProtected() {
        return false;
    }
}
