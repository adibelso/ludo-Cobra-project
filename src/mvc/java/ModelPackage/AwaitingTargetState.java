package ModelPackage;

/**
 * Turn step that waits for the current player to choose the opponent piece of the opponent-setback
 * surprise (SRS FR-SUR-02). The setback is then resolved.
 *
 * <p>State pattern, see {@link TurnState}. Owner: Roni &middot; first needed in iteration 2.</p>
 */
final class AwaitingTargetState extends TurnState {
    static final AwaitingTargetState INSTANCE = new AwaitingTargetState();

    private AwaitingTargetState() {
    }

    @Override
    public TurnStatus getStatus() {
        return TurnStatus.AWAITING_TARGET;
    }

    @Override
    void chooseSurpriseTarget(GameManager manager, Game game, Piece target) {
        manager.checkSurpriseTarget(target);
        game.setTurnState(ResolvingState.INSTANCE);
        manager.resolveSurpriseTarget(game, target);
    }
}
