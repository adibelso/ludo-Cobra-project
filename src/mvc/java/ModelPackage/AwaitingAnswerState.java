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

    private AwaitingAnswerState() {
    }

    @Override
    public TurnStatus getStatus() {
        return TurnStatus.AWAITING_ANSWER;
    }

    @Override
    boolean answerQuestion(GameManager manager, Game game, int answerIndex) {
        manager.checkAnswerIndex(answerIndex);
        game.setTurnState(ResolvingState.INSTANCE);
        return manager.resolveAnswer(game, answerIndex);
    }
}
