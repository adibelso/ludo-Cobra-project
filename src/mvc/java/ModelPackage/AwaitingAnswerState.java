package ModelPackage;

/**
 * Turn step that waits for the current player to answer the question of a question square
 * (SRS FR-QST-01 to FR-QST-03). Nothing else can happen until the answer is given; the answer's
 * movement is then resolved.
 *
 * <p>State pattern, see {@link TurnState}. Owner: Roni &middot; first needed in iteration 2.</p>
 */
final class AwaitingAnswerState extends TurnState {
    static final AwaitingAnswerState INSTANCE = new AwaitingAnswerState();

    /** Only the shared state instance is needed. */
    private AwaitingAnswerState() {
    }

    /** {@return turn phase represented by this state} */
    @Override
    public TurnStatus getStatus() {
        return TurnStatus.AWAITING_ANSWER;
    }

    /**
     * Validates the choice before applying the answer and resolving the landing.
     *
     * @param manager coordinator for the game session
     * @param game game whose current state is being processed
     * @param answerIndex zero-based choice in the displayed answer order
     * @return true if the selected option is correct
     */
    @Override
    boolean answerQuestion(GameManager manager, Game game, int answerIndex) {
        manager.checkAnswerIndex(answerIndex);
        game.setTurnState(ResolvingState.INSTANCE);
        return manager.resolveAnswer(game, answerIndex);
    }
}
