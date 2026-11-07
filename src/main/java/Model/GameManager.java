package Model;

import java.util.List;

/**
 * Facade over the game: starts games, rolls dice, legal moves, executes moves, questions, surprises, end of game.
 *
 * <p>Owner: Daria &middot; first needed in iteration 1.
 * Generated from the class diagram (docs/ClassDiagram_COBRA.drawio); keep both in sync.</p>
 */
public class GameManager {
    private Game activeGame;
    private List<Dice> dice;
    private Question pendingQuestion;
    private Piece pendingPiece;

    public Game getActiveGame() {
        // TODO: implement
        throw new UnsupportedOperationException("Not implemented yet");
    }

    public Question getPendingQuestion() {
        // TODO: implement
        throw new UnsupportedOperationException("Not implemented yet");
    }

    public List<Piece> getSurpriseTargets() {
        // TODO: implement
        throw new UnsupportedOperationException("Not implemented yet");
    }

    public Game startGame(GameSetting settings) {
        // TODO: implement
        throw new UnsupportedOperationException("Not implemented yet");
    }

    public DiceRoll rollDice() {
        // TODO: implement
        throw new UnsupportedOperationException("Not implemented yet");
    }

    public List<Move> getLegalMoves() {
        // TODO: implement
        throw new UnsupportedOperationException("Not implemented yet");
    }

    public void executeMove(Move move) {
        // TODO: implement
    }

    public boolean answerQuestion(int answerIndex) {
        // TODO: implement
        throw new UnsupportedOperationException("Not implemented yet");
    }

    public List<String> getDisplayedAnswers() {
        // TODO: implement
        throw new UnsupportedOperationException("Not implemented yet");
    }

    public void chooseSurpriseTarget(Piece target) {
        // TODO: implement
    }

    public void nextTurn() {
        // TODO: implement
    }

    public boolean checkGameEnd() {
        // TODO: implement
        throw new UnsupportedOperationException("Not implemented yet");
    }

    public GameRecord finishGame() {
        // TODO: implement
        throw new UnsupportedOperationException("Not implemented yet");
    }

    public void abandonGame() {
        // TODO: implement
    }

    private void handleLanding(Piece piece) {
        // TODO: implement
    }

    private void applySurprise(SurpriseType type, Piece piece) {
        // TODO: implement
    }

    private void resolveSpecialLanding(Piece piece) {
        // TODO: implement
    }
}
