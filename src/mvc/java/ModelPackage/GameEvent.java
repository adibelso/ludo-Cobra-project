package ModelPackage;

public record GameEvent(Type type, Game game, Piece piece) {

    public enum Type {
        DICE_ROLLED,
        PIECE_MOVED,
        PIECE_CAPTURED,
        TURN_CHANGED,
        GAME_FINISHED
    }
}