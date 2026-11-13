package ModelPackage;

/**
 * What the current turn is waiting for.
 *
 * <p>Owner: Daria &middot; first needed in iteration 1.
 * Generated from the class diagram (docs/ClassDiagram_COBRA.drawio); keep both in sync.</p>
 */
public enum TurnStatus {
    AWAITING_ROLL,
    AWAITING_MOVE,
    AWAITING_ANSWER,
    AWAITING_TARGET,
    RESOLVING
}
