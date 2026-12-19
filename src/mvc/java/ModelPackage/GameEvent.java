package ModelPackage;

/** Describes a game change and identifies the affected piece when applicable.
 *
 * @param type change that triggered this notification
 * @param game session in which the change occurred
 * @param piece affected piece, or null for a game-wide event
 */
public record GameEvent(Type type, Game game, Piece piece) {

    /** Events that the controller can observe during a game. */
    public enum Type {
        DICE_ROLLED,
        PIECE_MOVED,
        PIECE_CAPTURED,
        TURN_CHANGED,
        GAME_FINISHED
    }
}