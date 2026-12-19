package ModelPackage;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.Random;
import java.util.function.Consumer;
import java.util.function.Supplier;

/**
 * Facade over the game: starts games, rolls dice, legal moves, executes moves, questions, surprises, end of game.
 *
 * <p>Owner: Daria &middot; first needed in iteration 1.
 * Generated from the class diagram (docs/ClassDiagram_COBRA.drawio); keep both in sync.</p>
 */
public class GameManager {
        private static final System.Logger LOGGER =
            System.getLogger(GameManager.class.getName());

    private Game activeGame;
    private final Random random;
    private final GameRulesConfig rules;
    private DiceRollStrategy diceStrategy;
    private DiceRollStrategy surpriseDiceStrategy;
    /** Rolls the steps die for the opponent-setback surprise (SRS FR-SUR-02), through the Easy strategy. */
    private DiceRollStrategy setbackDiceStrategy;
    private final Supplier<List<Question>> questionBank;
    /** Random source of the question draw and the answer order. */
    private final Random questionRandom;
    private Question pendingQuestion;
    /** Display order of the pending question's answers: indices into {@link Question#getAnswers()}. */
    private List<Integer> answerOrder = List.of();
    private Piece pendingPiece;
    private List<Piece> surpriseTargets = List.of();
    private SurpriseType lastSurprise;
    private final ArrayDeque<SurpriseType> pendingSurprises = new ArrayDeque<>();
    private final List<String> notices = new ArrayList<>();
    private final List<GameListener> listeners = new ArrayList<>();
    private final List<GameEvent> pendingCaptureEvents = new ArrayList<>();
    /** Saves a completed game to history; SysData in the application, a stub in tests. */
    private final Consumer<GameRecord> historyWriter;
    /** The record of the active game once it was saved, so a finished game is saved only once. */
    private GameRecord savedRecord;

    /**
     * Creates a game manager whose dice use their own random source.
     */
    public GameManager() {
        this(new Random());
    }

    /**
     * Creates a game manager whose dice use the given random source (allows deterministic tests).
     * The dice themselves are chosen when a game starts, from its difficulty (Strategy pattern,
     * see {@link DiceRollStrategy}).
     *
     * @param random random source shared by the dice
     * @throws IllegalArgumentException if random is null
     */
    public GameManager(Random random) {
        this(random, new GameRulesConfig());
    }

    /**
     * Creates a game manager with given rule values (tests use it to choose the surprise drawn).
     *
     * @param random random source shared by the dice
     * @param rules  question steps, surprise weights and the surprise draw
     * @throws IllegalArgumentException if random or rules is null
     */
    GameManager(Random random, GameRulesConfig rules) {
        this(random, rules, () -> SysData.getInstance().getQuestions());
    }

    /**
     * Creates a game manager with given rule values and question bank (tests use it to avoid
     * reading the question file). The question draw and the answer order use their own random
     * source, so questions never change the sequence of the dice.
     *
     * @param random       random source shared by the dice
     * @param rules        question steps, surprise weights and the surprise draw
     * @param questionBank supplies the questions each new game starts with
     * @throws IllegalArgumentException if an argument is null
     */
    GameManager(Random random, GameRulesConfig rules, Supplier<List<Question>> questionBank) {
        this(random, rules, questionBank, record -> SysData.getInstance().appendGameRecord(record));
    }

    /**
     * Creates a game manager with a given history writer. Tests pass a stub instead of
     * {@code SysData.appendGameRecord}, so {@link #finishGame()} can be tested without files
     * (Practice 5: stubs).
     *
     * @param random        random source shared by the dice
     * @param rules         question steps, surprise weights and the surprise draw
     * @param questionBank  supplies the questions each new game starts with
     * @param historyWriter saves a completed game to history
     * @throws IllegalArgumentException if an argument is null
     */
    GameManager(Random random, GameRulesConfig rules, Supplier<List<Question>> questionBank,
                Consumer<GameRecord> historyWriter) {
        if (historyWriter == null) {
            throw new IllegalArgumentException("History writer is required");
        }
        this.historyWriter = historyWriter;
        if (random == null) {
            throw new IllegalArgumentException("Random source is required");
        }
        if (rules == null) {
            throw new IllegalArgumentException("Rule values are required");
        }
        if (questionBank == null) {
            throw new IllegalArgumentException("Question bank is required");
        }
        this.random = random;
        this.rules = rules;
        this.questionBank = questionBank;
        this.questionRandom = new Random();
    }

    /** {@return the running game, or null if no game was started} */
    public Game getActiveGame() {
        return activeGame;
    }

    /**
     * {@return the question the landing piece’s owner must answer (SRS FR-QST-01), or null if the turn is
     *         not waiting for an answer}
     */
    Question getPendingQuestion() {
        if (activeGame == null || activeGame.getTurnStatus() != TurnStatus.AWAITING_ANSWER) {
            return null;
        }
        return pendingQuestion;
    }

    /** A public preview of the current prompt without an answer key.
     *
     * @param text question shown to all players
     * @param level difficulty of the occupied question square
     */
    public record QuestionPrompt(String text, Difficulty level) { }

    /**
     * Exposes the prompt without the stored answer or its index.
     *
     * @return the prompt for the current landing
     * @throws IllegalStateException if the game is not waiting for an answer
     */
    public QuestionPrompt getQuestionPrompt() {
        Question pending = getPendingQuestion();
        if (pending == null) {
            throw new IllegalStateException("There is no question to answer.");
        }
        return new QuestionPrompt(pending.getText(), pending.getLevel());
    }

    /**
     * Feedback for a submitted choice, including the answer that can now be shown.
     *
     * @param correct whether the selected option matched the answer key
     * @param answer correct option from the original question
     */
    public record AnswerResult(boolean correct, String answer) { }

    /**
     * Grades a confirmed choice before revealing the answer to the controller.
     * Captures the original question because a move can trigger another one.
     *
     * @param answerIndex zero-based choice in the displayed order
     * @return the verdict and correct option for the question just resolved
     * @throws IllegalArgumentException if the index is outside the displayed choices
     * @throws IllegalStateException if no question is pending
     */
    public AnswerResult confirmAnswer(int answerIndex) {
        Question pending = getPendingQuestion();
        if (pending == null) {
            throw new IllegalStateException("There is no question to answer.");
        }
        boolean correct = answerQuestion(answerIndex);
        return new AnswerResult(correct, pending.getCorrectAnswer());
    }

    /**
     * A setback can trigger a question for someone other than the roller (FR-QST-02).
     * @return the owner of the landing piece, or null while no question is pending
     */
    public Player getQuestionPlayer() {
        return getPendingQuestion() == null ? null : activeGame.getOwner(pendingPiece);
    }

    /**
     * Opponent pieces the current player may choose for the opponent-setback surprise
     * (SRS FR-SUR-02): pieces on a shared track that can move back at least one square. Use
     * {@link Game#getOwner(Piece)} to group them by opponent.
     *
     * @return the pieces to choose from while the turn waits for a target; otherwise an empty list
     */
    public List<Piece> getSurpriseTargets() {
        if (activeGame == null || activeGame.getTurnStatus() != TurnStatus.AWAITING_TARGET) {
            return List.of();
        }
        return List.copyOf(surpriseTargets);
    }

    /** {@return the surprise drawn during the last roll or move, or null if none was drawn} */
    public SurpriseType getLastSurprise() {
        return lastSurprise;
    }

    /**
     * Returns the next surprise to present in activation order, or null if none remain.
     *
     * @return next queued effect, or null if the queue is empty
     */
    public SurpriseType pollSurprise() {
        return pendingSurprises.pollFirst();
    }

    /**
     * Returns and clears the notices of the last actions, in plain English, for the game screen
     * (for example the surprise that was applied, or a cancelled setback, SRS FR-SUR-02).
     *
     * @return the notices, oldest first; empty if there are none
     */
    public List<String> pollNotices() {
        List<String> polled = List.copyOf(notices);
        notices.clear();
        return polled;
    }

    /**
     * Starts a new game (FR-SET-04): builds the board for the chosen difficulty, chooses the dice of
     * that difficulty (FR-TRN-02) and creates the players in the order they were entered, each with
     * four pieces in the castle; Player 1 starts and the elapsed time is 0.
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
        // FR-QST-05: the deck copies the bank now, so bank changes apply from the next game.
        List<Question> bank = questionBank.get();
        activeGame.setQuestionDeck(new QuestionDeck(bank == null ? List.of() : bank, questionRandom));
        board.setCaptureListener((game, capturedPiece) ->
        pendingCaptureEvents.add(
                new GameEvent(GameEvent.Type.PIECE_CAPTURED, game, capturedPiece)));
        diceStrategy = selectDiceStrategy(config);
        surpriseDiceStrategy = new HardDiceRollStrategy(random);
        setbackDiceStrategy = new EasyDiceRollStrategy(random);
        clearTurnData();
        pendingCaptureEvents.clear();
        notices.clear();
        savedRecord = null;
        return activeGame;
    }

    /**
     * Rolls the dice of the game's difficulty for the current player (SRS FR-TRN-02 to FR-TRN-06):
     * S only in Easy, S and Boost in Medium, S and UltraBoost in Hard. The third S = 6 in a row is
     * cancelled and the turn passes. If no legal move exists the turn step ends at once (same
     * player rolls again after S = 6, also when M = 0, otherwise the turn passes); else the game
     * waits for the player's move. The extra roll of a surprise uses the steps and UltraBoost dice
     * in every difficulty and is not counted in the three-sixes sequence (SRS FR-SUR-03).
     *
     * <p>Publishes one {@link GameEvent.Type#DICE_ROLLED} event after the game processes
     * the roll, including when the roll is cancelled by the three-sixes rule.
     *
     * @return the roll that was made
     * @throws IllegalStateException if no game is active or the turn is not waiting for a roll
     */
    public DiceRoll rollDice() {
        Game game = requireActiveGame();
        // State pattern: only AwaitingRollState accepts a roll and chooses the next step.
        DiceRoll roll = game.getTurnState().rollDice(this, game);
        publishEvent(new GameEvent(GameEvent.Type.DICE_ROLLED, game, null));
        return roll;
    }

    /**
     * Returns the legal moves for the current roll (SRS FR-TRN-04): each uses the full movement
     * value with one piece; the move list itself is built by the board.
     *
     * @return legal moves, empty if there is no game or no current roll
     */
    public List<Move> getLegalMoves() {
        if (activeGame == null || activeGame.getCurrentRoll() == null) {
            return List.of();
        }
        return activeGame.getBoard().getLegalMoves(activeGame, activeGame.getCurrentRoll());
    }

    /**
     * Executes the chosen move and completes the turn step (SRS FR-TRN-04, FR-TRN-05, FR-MOV-03,
     * FR-CAP-01, FR-END-01, FR-END-02): exactly one move per roll, with capture handled by the board.
     * The square the piece lands on is then applied: a question or a surprise (SRS FR-QST-01,
     * FR-SUR-01), which may make the turn wait for an answer or a setback target.
     * If the player now has all pieces home they get the next finishing rank and the turn passes
     * (even after S = 6); if only one unfinished player remains the game is FINISHED. Otherwise the
     * same player rolls again only if S = 6. The timer is not stopped here.
     *
     * @param move a move from {@link #getLegalMoves()}
     * @throws IllegalArgumentException if move is null
     * @throws IllegalStateException    if no game is active or the turn is not waiting for a move
     */
    public void executeMove(Move move) {
        if (move == null) {
            throw new IllegalArgumentException("Move is required");
        }
        Game game = requireActiveGame();
        game.getTurnState().executeMove(this, game, move);
        publishPendingCaptureEvents();
        publishEvent(new GameEvent(GameEvent.Type.PIECE_MOVED, game, move.getPiece()));
    }

    /**
     * Applies the answer to the pending question (SRS FR-QST-02, FR-QST-03, Table 3): a correct
     * answer moves the piece forward and a wrong answer moves it back by the question level's steps
     * (Easy 1, Medium 2, Hard 3) with the special-movement rules. If the piece reaches another
     * question or surprise square it is activated in the same turn (SRS FR-QST-04); otherwise the
     * turn step is completed.
     *
     * <p>Publishes {@link GameEvent.Type#PIECE_MOVED} after the answer is applied.</p>
     *
     * @param answerIndex index of the chosen answer in {@link #getDisplayedAnswers()}
     * @return true if the answer was correct
     * @throws IllegalStateException    if no game is active or the turn is not waiting for an answer
     * @throws IllegalArgumentException if answerIndex is not one of the displayed answers
     */
    public boolean answerQuestion(int answerIndex) {
        Game game = requireActiveGame();
        Piece piece = pendingPiece;
        boolean correct = game.getTurnState().answerQuestion(this, game, answerIndex);
        publishPendingCaptureEvents();
        publishEvent(new GameEvent(GameEvent.Type.PIECE_MOVED, game, piece));
        return correct;
    }

    /**
     * Rejects any choice outside the current display order.
     *
     * @param answerIndex index in the shuffled list of answers
     * @throws IllegalArgumentException if answerIndex is not one of the displayed answers
     */
    void checkAnswerIndex(int answerIndex) {
        if (answerIndex < 0 || answerIndex >= answerOrder.size()) {
            throw new IllegalArgumentException("Choose one of the displayed answers");
        }
    }

    /**
     * Answer step of {@link AwaitingAnswerState}: moves the piece by the question level's steps and
     * continues with the square it reaches.
     *
     * @param game current game session
     * @param answerIndex index in the shuffled list of answers
     * @return true if the answer was correct
     */
    boolean resolveAnswer(Game game, int answerIndex) {
        Question question = pendingQuestion;
        Piece piece = pendingPiece;
        Player owner = game.getOwner(piece);
        boolean correct = question.isCorrect(answerOrder.get(answerIndex));
        int steps = rules.getQuestionSteps(question.getLevel());

        lastSurprise = null;
        pendingSurprises.clear();
        pendingQuestion = null;
        pendingPiece = null;
        answerOrder = List.of();

        int before = piece.getPathIndex();
        boolean moved = game.getBoard().moveSpecial(game, piece, owner.getColor(), correct ? steps : -steps);
        String pieceName = owner.getName() + "'s piece " + pieceNumber(owner, piece);
        String result = correct ? "Correct! " : "Wrong. The correct answer was: " + question.getCorrectAnswer() + ". ";
        notices.add(result + pieceName + movementOutcome(before, piece, correct));
        afterSpecialMove(piece, moved);
        return correct;
    }

    /**
     * Describe the actual route distance before a chained landing can move the piece again.
     *
     * @param before path index before the special move
     * @param piece piece affected by the action
     * @param forward whether the effect requested forward movement
     * @return message describing the distance actually travelled
     */
    private static String movementOutcome(int before, Piece piece, boolean forward) {
        int distance = Math.abs(piece.getPathIndex() - before);
        String direction = forward ? "forward" : "back";
        if (distance == 0) {
            return " cannot move " + direction + " and stays.";
        }
        return " moves " + direction + " " + distance + (distance == 1 ? " square." : " squares.");
    }

    /**
     * Answers of the pending question in the order they are shown (SRS FR-QST-02, NFR-SEC-03):
     * shuffled each time a question is asked, so the correct answer is not always in the same place.
     *
     * @return the four answers to display, or an empty list if the turn is not waiting for an answer
     */
    public List<String> getDisplayedAnswers() {
        if (getPendingQuestion() == null) {
            return List.of();
        }
        List<String> answers = new ArrayList<>();
        for (int index : answerOrder) {
            answers.add(pendingQuestion.getAnswers().get(index));
        }
        return List.copyOf(answers);
    }

    /**
     * Applies the opponent-setback surprise to the chosen piece (SRS FR-SUR-01, FR-SUR-02): the
     * steps die is rolled and the piece moves back &lceil;S / 2&rceil; squares (1&rarr;1, 3&rarr;2,
     * 5&rarr;3) with the special-movement rules. A successful move resolves any capture before
     * activating the landing square (SRS FR-QST-04).
     *
     * @param target one of {@link #getSurpriseTargets()}
     * @throws IllegalStateException    if no game is active or the turn is not waiting for a target
     * @throws IllegalArgumentException if target is not one of the offered pieces
     */
    public void chooseSurpriseTarget(Piece target) {
        Game game = requireActiveGame();
        game.getTurnState().chooseSurpriseTarget(this, game, target);
        publishPendingCaptureEvents();
    }

    /**
     * Rejects pieces that cannot receive the pending setback.
     *
     * @param target opponent piece selected for setback
     * @throws IllegalArgumentException if target is not one of the offered pieces
     */
    void checkSurpriseTarget(Piece target) {
        if (target == null || !surpriseTargets.contains(target)) {
            throw new IllegalArgumentException("Choose one of the offered opponent pieces");
        }
    }

    /**
     * Setback step of {@link AwaitingTargetState}: rolls the steps die, moves the chosen piece back
     * and resolves its landing if it moved.
     *
     * @param game current game session
     * @param target opponent piece selected for setback
     */
    void resolveSurpriseTarget(Game game, Piece target) {
        Player owner = game.getOwner(target);
        int steps = setbackDiceStrategy.roll(RollType.NORMAL).getStepsResult();
        int back = (steps + 1) / 2;
        int before = target.getPathIndex();
        boolean moved = game.getBoard().moveSpecial(game, target, owner.getColor(), -back);
        notices.add("Setback die: " + steps + ". " + owner.getName() + "'s piece " + pieceNumber(owner, target)
                + movementOutcome(before, target, false));
        surpriseTargets = List.of();
        pendingPiece = null;
        afterSpecialMove(target, moved);
    }

    /**
     * Ends the current roll's step (SRS FR-TRN-01, FR-TRN-05): the same player rolls again if
     * the roll was S = 6; otherwise the turn passes to the next unfinished player. A capture or
     * reaching home never grants an extra roll.
     *
     * @throws IllegalStateException if no game is active
     */
    
    public void nextTurn() {
        if (activeGame == null || activeGame.getStatus() != GameStatus.ACTIVE) {
            throw new IllegalStateException("No active game");
        }

        activeGame.endTurnStep();
    }

    /**
     * Checks whether the game has ended (SRS FR-END-02): only one unfinished player remained,
     * who has received the last rank.
     *
     * @return true if the active game is FINISHED; false if it is still running or no game exists
     */
    public boolean checkGameEnd() {
        return activeGame != null && activeGame.isFinished();
    }

    /**
     * FR-END-03, FR-HIS-01, FR-HIS-02: saves the finished game to history. Called once the game
     * has ended, after the timer has stopped and before the results are shown.
     *
     * <p>Only a FINISHED game is saved: a game that is still running or was left (ABANDONED) is
     * never recorded. Calling this method again for the same game returns the same record without
     * saving it a second time.</p>
     *
     * @return the record that was saved
     * @throws IllegalStateException if there is no finished game, or with a message for the user
     *                               if saving failed; the game and the earlier history are kept,
     *                               so the results can still be shown (FR-END-03, NFR-REL-03)
     */
    public GameRecord finishGame() {
        if (activeGame == null || !activeGame.isFinished()) {
            throw new IllegalStateException("Only a finished game can be saved to history.");
        }
        if (savedRecord != null) {
            return savedRecord;
        }
        GameRecord record = GameRecord.fromGame(activeGame);
        historyWriter.accept(record);
        savedRecord = record;
        return record;
    }

    /**
     * Leaves the active game after the player confirmed (SRS FR-NAV-04). The game is marked
     * ABANDONED and is no longer active, so it can never be saved to history.
     */
    public void abandonGame() {
        if (activeGame != null) {
            activeGame.abandon();
        }
        activeGame = null;
        savedRecord = null;
        clearTurnData();
        pendingCaptureEvents.clear();
        notices.clear();
    }

    /**
     * Checks that the session still accepts gameplay actions.
     *
     * @return currently active game
     * @throws IllegalStateException when no game is active
     */
    private Game requireActiveGame() {
        if (activeGame == null || activeGame.getStatus() != GameStatus.ACTIVE) {
            throw new IllegalStateException("No active game");
        }
        return activeGame;
    }

    /**
     * Roll step of {@link AwaitingRollState}: rolls the game's dice, or the steps and UltraBoost
     * dice if a surprise extra roll is due (SRS FR-SUR-03).
     *
     * @param game current game session
     * @return dice result for the current phase
     */
    DiceRoll drawRoll(Game game) {
        lastSurprise = null;
        pendingSurprises.clear();
        return game.takeSurpriseRoll()
                ? surpriseDiceStrategy.roll(RollType.SURPRISE_EXTRA)
                : diceStrategy.roll(RollType.NORMAL);
    }

    /**
     * Move step of {@link AwaitingMoveState}: applies the move on the board and then the square
     * the piece reached.
     *
     * @param game current game session
     * @param move legal move chosen for this roll
     */
    void resolveMove(Game game, Move move) {
        lastSurprise = null;
        pendingSurprises.clear();
        game.getBoard().applyMove(game, move);
        handleLanding(move.getPiece());
    }

    /** {@return the dice strategy of the running game, or null before the first game (used by tests)} */
    DiceRollStrategy getDiceStrategy() {
        return diceStrategy;
    }

    /**
     * Chooses the concrete dice strategy for a difficulty (SRS FR-TRN-02). The dice are read from
     * the configuration through {@link DifficultyConfig#usesDie(DiceType)}, so the dice of a level
     * are defined in one place (NFR-MNT-01).
     *
     * @param config configuration of the selected difficulty
     * @return dice strategy for the selected difficulty
     */
    private DiceRollStrategy selectDiceStrategy(DifficultyConfig config) {
        if (config.usesDie(DiceType.ULTRABOOST)) {
            return new HardDiceRollStrategy(random);
        }
        if (config.usesDie(DiceType.BOOST)) {
            return new MediumDiceRollStrategy(random);
        }
        return new EasyDiceRollStrategy(random);
    }

    /**
     * Applies the square a piece of the current player has just reached (SRS FR-QST-01,
     * FR-SUR-01, FR-CAP-08): capture has already happened on the board. A question square asks a
     * question, a surprise square applies a random surprise; any other square completes the step.
     *
     * @param piece piece affected by the action
     */
    private void handleLanding(Piece piece) {
        Game game = activeGame;
        Square square = piece.getCurrentSquare(game.getBoard(), game.getOwner(piece).getColor());
        if (square instanceof QuestionSquare questionSquare) {
            if (startQuestion(piece, questionSquare)) {
                return;
            }
        } else if (square instanceof SurpriseSquare) {
            applySurprise(rules.drawSurprise(), piece);
            return;
        }
        completeMoveStep(piece);
    }

    /**
     * Question branch of {@link #handleLanding} (SRS FR-QST-01, FR-QST-05, FR-QST-06): draws a
     * question of the square's level from the game's deck, shuffles the answer order and waits for
     * the answer ({@link #answerQuestion(int)}). If the level has no questions, a notice is added and
     * the turn step continues without a question.
     *
     * @param piece piece affected by the action
     * @param square question square reached by the piece
     * @return true if the turn now waits for an answer
     */
    private boolean startQuestion(Piece piece, QuestionSquare square) {
        Game game = activeGame;
        Difficulty level = square.getQuestionLevel();
        QuestionDeck deck = game.getQuestionDeck();
        if (deck == null || !deck.hasQuestions(level)) {
            notices.add("Question square: there are no " + level.name().toLowerCase()
                    + " questions in the bank, so the question is skipped.");
            return false;
        }
        pendingQuestion = deck.drawQuestion(level);
        pendingPiece = piece;
        List<Integer> order = new ArrayList<>();
        for (int index = 0; index < pendingQuestion.getAnswers().size(); index++) {
            order.add(index);
        }
        Collections.shuffle(order, questionRandom);
        answerOrder = List.copyOf(order);
        game.setTurnState(AwaitingAnswerState.INSTANCE);
        return true;
    }

    /**
     * Applies one surprise effect to the piece that landed on the surprise square (Table 4,
     * SRS FR-SUR-01 to FR-SUR-04), then completes the turn step, or waits for the player to
     * choose a setback target.
     *
     * @param type surprise drawn for this landing
     * @param piece piece affected by the action
     */
    private void applySurprise(SurpriseType type, Piece piece) {
        Game game = activeGame;
        Board board = game.getBoard();
        Player player = game.getCurrentPlayer();
        Player owner = game.getOwner(piece);
        PlayerColor color = owner.getColor();
        lastSurprise = type;
        pendingSurprises.addLast(type);
        String pieceName = owner.getName() + "'s piece " + pieceNumber(owner, piece);
        switch (type) {
            case DIRECT_HOME -> {
                notices.add("Surprise: " + pieceName + " goes straight home.");
                board.sendDirectHome(game, piece, color);
                completeMoveStep(piece);
            }
            case OPPONENT_BACK -> startOpponentSetback(piece, player);
            case RETURN_CASTLE -> {
                notices.add("Surprise: " + pieceName + " returns to the castle.");
                board.sendToCastle(piece);
                completeMoveStep(piece);
            }
            case BACK_THREE -> {
                int before = piece.getPathIndex();
                boolean moved = board.moveSpecial(game, piece, color, -GameRulesConfig.SURPRISE_BACK_STEPS);
                notices.add("Surprise: " + pieceName + movementOutcome(before, piece, false));
                afterSpecialMove(piece, moved);
            }
            case LOSE_NEXT_TURN -> {
                notices.add("Surprise: " + player.getName() + " loses the next turn.");
                player.markSkipNextTurn();
                game.cancelExtraRoll();
                completeMoveStep(piece);
            }
            case EXTRA_ROLL -> {
                notices.add("Surprise: " + player.getName() + " gets an extra roll with the steps and UltraBoost dice.");
                game.grantSurpriseRoll();
                completeMoveStep(piece);
            }
            default -> throw new IllegalStateException("Unknown surprise " + type);
        }
    }

    /**
     * Opponent setback (SRS FR-SUR-02): waits for the player to choose one of the opponent pieces
     * that can move back; if there is none the effect is cancelled with a notice.
     *
     * @param piece piece affected by the action
     * @param player player whose piece triggered the effect
     */
    private void startOpponentSetback(Piece piece, Player player) {
        Game game = activeGame;
        Board board = game.getBoard();
        List<Piece> targets = new ArrayList<>();
        for (Player opponent : game.getPlayers()) {
            if (opponent == player) {
                continue;
            }
            for (Piece candidate : opponent.getPieces()) {
                if (board.canMoveSpecial(game, candidate, opponent.getColor(), -1)) {
                    targets.add(candidate);
                }
            }
        }
        if (targets.isEmpty()) {
            notices.add("Surprise: an opponent piece should move back, but no opponent piece can. The surprise is cancelled.");
            completeMoveStep(piece);
            return;
        }
        notices.add("Surprise: " + player.getName() + " chooses an opponent piece to move back.");
        surpriseTargets = targets;
        pendingPiece = piece;
        game.setTurnState(AwaitingTargetState.INSTANCE);
    }

    /**
     * Continues after a question or surprise moved a piece (SRS FR-QST-04):
     * if it moved, the square it reached is activated in the same turn; if it did not move, its
     * current square is not activated again and the step completes.
     *
     * @param piece the piece that was moved
     * @param moved result of {@link Board#moveSpecial}
     */
    private void afterSpecialMove(Piece piece, boolean moved) {
        if (moved) {
            handleLanding(piece);
        } else {
            completeMoveStep(piece);
        }
    }

    /**
     * Ranks the moved piece's owner if all their pieces are home (FR-END-01, FR-END-02).
     * When an opponent finishes during a chain, the original player keeps any extra roll
     * unless the game has ended (FR-TRN-05).
     *
     * @param piece piece affected by the action
     */
    private void completeMoveStep(Piece piece) {
        Game game = activeGame;
        Player owner = game.getOwner(piece);
        if (owner.hasFinished(game.getBoard())) {
            game.completePlayer(owner);
            if (checkGameEnd()) {
                return;
            }
            if (owner == game.getCurrentPlayer()) {
                game.advanceToNextPlayer();
                return;
            }
        }
        nextTurn();
    }

    /** Clears the per-turn data of questions and surprises. */
    private void clearTurnData() {
        pendingQuestion = null;
        answerOrder = List.of();
        pendingPiece = null;
        surpriseTargets = List.of();
        lastSurprise = null;
        pendingSurprises.clear();
    }

    /**
     * Number (1 to 4) of a piece within its player, as shown on the board.
     *
     * @param player owner of the piece
     * @param piece piece affected by the action
     * @return one-based position of the piece among its owner's pieces
     */
    private static int pieceNumber(Player player, Piece piece) {
        return player.getPieces().indexOf(piece) + 1;
    }

        /**
     * Registers a listener to receive game events. Duplicate registrations
     * are ignored.
     *
     * @param listener the listener to register
     */
    public void addListener(GameListener listener) {
        if (listener != null && !listeners.contains(listener)) {
            listeners.add(listener);
        }
    }

    /**
     * Removes a listener from future game event notifications.
     *
     * @param listener the listener to remove
     */
    public void removeListener(GameListener listener) {
        listeners.remove(listener);
    }
    /**
     * Publishes queued capture events after the current game action has been resolved.
     */
    private void publishPendingCaptureEvents() {
        List<GameEvent> events = List.copyOf(pendingCaptureEvents);
        pendingCaptureEvents.clear();
        for (GameEvent event : events) {
            publishEvent(event);
        }
    }
    /**
     * Notifies registered listeners of a game event.
     * Logs listener failures so the game and other listeners can continue.
     *
     * @param event the event to publish
     */
    private void publishEvent(GameEvent event) {
        for (GameListener listener : List.copyOf(listeners)) {
            try {
                listener.onGameEvent(event);
            } catch (RuntimeException exception) {
                LOGGER.log(System.Logger.Level.WARNING,
                        "A game listener failed while handling " + event.type(), exception);
            }
        }
    }
}
