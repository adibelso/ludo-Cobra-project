package ModelPackage;

/**
 * Turn step that waits for the current player to choose one of the legal moves of the roll
 * (SRS FR-TRN-04). The move and the square it reaches are then resolved.
 *
 * <p>State pattern, see {@link TurnState}. Owner: Roni &middot; first needed in iteration 2.</p>
 */
final class AwaitingMoveState extends TurnState {
    static final AwaitingMoveState INSTANCE = new AwaitingMoveState();

    /** Only the shared state instance is needed. */
    private AwaitingMoveState() {
    }

    /** {@return turn phase represented by this state} */
    @Override
    public TurnStatus getStatus() {
        return TurnStatus.AWAITING_MOVE;
    }

    /**
     * Applies the selected legal move and resolves the landing.
     *
     * @param manager coordinator for the game session
     * @param game game whose current state is being processed
     * @param move move being resolved or displayed
     */
    @Override
    void executeMove(GameManager manager, Game game, Move move) {
        game.setTurnState(ResolvingState.INSTANCE);
        manager.resolveMove(game, move);
    }
}
