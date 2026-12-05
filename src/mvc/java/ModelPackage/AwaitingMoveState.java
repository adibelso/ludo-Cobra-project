package ModelPackage;

/**
 * Turn step that waits for the current player to choose one of the legal moves of the roll
 * (SRS FR-TRN-04). The move and the square it reaches are then resolved.
 *
 * <p>State pattern, see {@link TurnState}. Owner: Roni &middot; first needed in iteration 2.</p>
 */
final class AwaitingMoveState extends TurnState {
    static final AwaitingMoveState INSTANCE = new AwaitingMoveState();

    private AwaitingMoveState() {
    }

    @Override
    public TurnStatus getStatus() {
        return TurnStatus.AWAITING_MOVE;
    }

    @Override
    void executeMove(GameManager manager, Game game, Move move) {
        game.setTurnState(ResolvingState.INSTANCE);
        manager.resolveMove(game, move);
    }
}
