package ModelPackage;

/** Describes a game change and identifies the affected piece when applicable. */
public record GameEvent(Type type, Game game, Piece piece) {

    public enum Type {
        DICE_ROLLED,
        PIECE_MOVED,
        PIECE_CAPTURED,
        TURN_CHANGED,
        GAME_FINISHED
    }
}