package ModelPackage;

/**
 * State pattern (GoF): the step the current turn is in decides which player action is allowed and
 * which step comes next. {@link Game} is the context and holds the current state;
 * {@link GameManager} passes each action to it. An action that the current step does not allow is
 * rejected with an {@link IllegalStateException}, so the game can never roll twice, move without a
 * roll, or move on while a question or a setback target is still open (SRS FR-TRN-04, FR-QST-02,
 * FR-SUR-02).
 *
 * <p>The concrete states hold no data, so each exists once ({@code INSTANCE}). The rule logic
 * (dice, board, questions, surprises) stays in {@link GameManager}; the states own the order of the
 * steps. {@link TurnStatus} remains the read-only name of the state for the View and Controller.</p>
 *
 * <p>Owner: Roni &middot; first needed in iteration 2.</p>
 */
public abstract class TurnState {

    TurnState() {
    }

    /**
     * @return the name of this step, as shown to the View and Controller
     */
    public abstract TurnStatus getStatus();

    /**
     * Rolls the dice for the current player.
     *
     * @return the roll that was made
     * @throws IllegalStateException if this step does not wait for a roll
     */
    DiceRoll rollDice(GameManager manager, Game game) {
        throw reject("roll the dice");
    }

    /**
     * Executes one of the legal moves of the current roll.
     *
     * @throws IllegalStateException if this step does not wait for a move
     */
    void executeMove(GameManager manager, Game game, Move move) {
        throw reject("move a piece");
    }

    /**
     * Applies the answer to the pending question.
     *
     * @return true if the answer was correct
     * @throws IllegalStateException if this step does not wait for an answer
     */
    boolean answerQuestion(GameManager manager, Game game, int answerIndex) {
        throw reject("answer a question");
    }

    /**
     * Applies the opponent setback to the chosen piece.
     *
     * @throws IllegalStateException if this step does not wait for a setback target
     */
    void chooseSurpriseTarget(GameManager manager, Game game, Piece target) {
        throw reject("choose a setback target");
    }

    /**
     * @param status the name of a step
     * @return the state object of that step
     */
    static TurnState of(TurnStatus status) {
        return switch (status) {
            case AWAITING_ROLL -> AwaitingRollState.INSTANCE;
            case AWAITING_MOVE -> AwaitingMoveState.INSTANCE;
            case AWAITING_ANSWER -> AwaitingAnswerState.INSTANCE;
            case AWAITING_TARGET -> AwaitingTargetState.INSTANCE;
            case RESOLVING -> ResolvingState.INSTANCE;
        };
    }

    @Override
    public String toString() {
        return getStatus().name();
    }

    private IllegalStateException reject(String action) {
        return new IllegalStateException("Turn is " + getStatus() + ": cannot " + action + " now");
    }
}
