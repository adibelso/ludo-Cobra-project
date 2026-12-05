package ModelPackage;

/**
 * Turn step in which the Model applies a move, an answer or a setback and the squares it reaches.
 * No player action is accepted; the step ends in one of the waiting states.
 *
 * <p>State pattern, see {@link TurnState}. Owner: Roni &middot; first needed in iteration 2.</p>
 */
final class ResolvingState extends TurnState {
    static final ResolvingState INSTANCE = new ResolvingState();

    private ResolvingState() {
    }

    @Override
    public TurnStatus getStatus() {
        return TurnStatus.RESOLVING;
    }
}
