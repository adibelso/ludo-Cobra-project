package Model;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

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

    /**
     * @return the running game, or null if no game was started
     */
    public Game getActiveGame() {
        return activeGame;
    }

    public Question getPendingQuestion() {
        // TODO: implement
        throw new UnsupportedOperationException("Not implemented yet");
    }

    public List<Piece> getSurpriseTargets() {
        // TODO: implement
        throw new UnsupportedOperationException("Not implemented yet");
    }

    /**
     * Starts a new game (FR-SET-04): builds the board for the chosen difficulty and creates the
     * players in the order they were entered, each with four pieces in the castle; Player 1 starts
     * and the elapsed time is 0.
     *
     * @param settings validated setup choices
     * @return the new active game
     * @throws IllegalArgumentException if the settings are missing or invalid
     */
    public Game startGame(GameSetting settings) {
        if (settings == null || !settings.validate()) {
            throw new IllegalArgumentException("Invalid game settings");
        }
        DifficultyConfig config = DifficultyConfig.forDifficulty(settings.getDifficulty());
        Board board = new BoardFactory().createBoard(config);
        List<Player> players = new ArrayList<>();
        for (Map.Entry<PlayerColor, String> entry : settings.getPlayerNamesByColor().entrySet()) {
            players.add(new Player(entry.getValue(), entry.getKey()));
        }
        activeGame = new Game(config, board, players);
        pendingQuestion = null;
        pendingPiece = null;
        return activeGame;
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
