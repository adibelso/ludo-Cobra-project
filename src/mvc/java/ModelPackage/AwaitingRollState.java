package ModelPackage;

/**
 * Turn step that waits for the current player to roll (SRS FR-TRN-02 to FR-TRN-06). After the roll
 * the turn waits for a move, or, if there is no legal move or the third 6 in a row was cancelled,
 * the turn step ends at once.
 *
 * <p>State pattern, see {@link TurnState}. Owner: Roni &middot; first needed in iteration 2.</p>
 */
final class AwaitingRollState extends TurnState {
    static final AwaitingRollState INSTANCE = new AwaitingRollState();

    /** Only the shared state instance is needed. */
    private AwaitingRollState() {
    }

    /** {@return turn phase represented by this state} */
    @Override
    public TurnStatus getStatus() {
        return TurnStatus.AWAITING_ROLL;
    }

    /**
     * Resolves a roll while input is allowed in the roll phase.
     *
     * @param manager coordinator for the game session
     * @param game game whose current state is being processed
     * @return dice values generated for this turn
     */
    @Override
    DiceRoll rollDice(GameManager manager, Game game) {
        DiceRoll roll = manager.drawRoll(game);
        if (game.registerRoll(roll)) {
            if (manager.getLegalMoves().isEmpty()) {
                manager.nextTurn();
            } else {
                game.setTurnState(AwaitingMoveState.INSTANCE);
            }
        }
        return roll;
    }
}
