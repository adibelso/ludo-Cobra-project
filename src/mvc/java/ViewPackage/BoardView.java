package ViewPackage;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.function.Consumer;

import ModelPackage.ArrowSquare;
import ModelPackage.Board;
import ModelPackage.DifficultyConfig;
import ModelPackage.Game;
import ModelPackage.GameStatus;
import ModelPackage.HomeSquare;
import ModelPackage.Move;
import ModelPackage.Piece;
import ModelPackage.Player;
import ModelPackage.PlayerColor;
import ModelPackage.QuestionSquare;
import ModelPackage.SafeSquare;
import ModelPackage.Square;
import ModelPackage.StartSquare;
import ModelPackage.SurpriseSquare;
import ModelPackage.TurnStatus;
import javafx.animation.FadeTransition;
import javafx.geometry.Insets;
import javafx.scene.effect.DropShadow;
import javafx.scene.text.Text;
import javafx.util.Duration;
import javafx.scene.Cursor;
import javafx.scene.Group;
import javafx.scene.control.Label;
import javafx.scene.control.Tooltip;
import javafx.scene.input.KeyCode;
import javafx.scene.layout.Region;
import javafx.scene.layout.StackPane;
import javafx.scene.paint.Color;
import javafx.scene.shape.Circle;
import javafx.scene.shape.Polygon;
import javafx.scene.shape.Rectangle;
import javafx.scene.shape.StrokeType;
import javafx.scene.text.Font;
import javafx.scene.text.FontWeight;
import javafx.scene.transform.Scale;

/**
 * Scalable board presentation for all three difficulties.
 * Draws model coordinates and offers only the moves supplied by the controller.
 * Does not calculate legal moves, roll dice, or mutate the Model.
 */
public final class BoardView extends Region {
    private static final int GRID_SIZE = 15;
    private static final double CELL = 40;
    private static final double SIZE = GRID_SIZE * CELL;
    private int gridSize = GRID_SIZE;

    private final Region frame = new Region();
    private final Group drawing = new Group();
    private final Map<Move, Group> previews = new LinkedHashMap<>();
    private Group visiblePreview;
    private static final Color PINK = Color.web("#F08BCB");
    private final Group halos = new Group();
    private final FadeTransition pulse = new FadeTransition(Duration.millis(700), halos);
    private final Scale scale = new Scale(1, 1, 0, 0);
    private Consumer<Move> onMoveSelected = move -> { };

    /**
     * Identifies a piece in a square or castle.
     *
     * @param player owner of the piece
     * @param piece token being drawn
     * @param number one-based number within the owner’s set
     */
    private record PieceDisplay(Player player, Piece piece, int number) { }

    /** Prepares the scalable board drawing and interaction layer. */
    public BoardView() {
        halos.setMouseTransparent(true);
        pulse.setFromValue(.55);
        pulse.setToValue(1);
        pulse.setAutoReverse(true);
        pulse.setCycleCount(FadeTransition.INDEFINITE);
        sceneProperty().addListener((observable, previous, scene) -> {
            if (scene == null) pulse.stop();
            else if (!halos.getChildren().isEmpty()) pulse.playFromStart();
        });
        setMinSize(180, 180);
        setPrefSize(SIZE, SIZE);
        drawing.setManaged(false);
        drawing.getTransforms().add(scale);
        frame.setManaged(false);
        frame.setMouseTransparent(true);
        frame.getStyleClass().add("board-frame");
        getChildren().addAll(frame, drawing);
        setAccessibleText("Ludo game board");
    }

    /**
     * Registers the action for a legal piece choice.
     *
     * @param handler callback receiving the selected move
     */
    public void setOnMoveSelected(Consumer<Move> handler) {
        onMoveSelected = Objects.requireNonNull(handler);
    }

    /**
     * Redraws the game and enables selection only for pieces with legal moves.
     *
     * @param game game whose current state is being processed
     * @param legalMoves choices available for this roll
     */
    public void render(Game game, List<Move> legalMoves) {
        Objects.requireNonNull(game);
        Objects.requireNonNull(legalMoves);

        Board board = game.getBoard();
        List<Square> squares = board.getAllSquares();
        gridSize = squares.stream()
                .mapToInt(square -> Math.max(square.getRow(), square.getColumn()) + 1)
                .max().orElse(GRID_SIZE);

        visiblePreview = null;
        pulse.stop();
        halos.getChildren().clear();
        previews.clear();
        drawing.getChildren().clear();

        Rectangle background = rectangle(
                0, 0, gridSize * CELL, gridSize * CELL, "#170F26");
        background.setArcWidth(32);
        background.setArcHeight(32);
        drawing.getChildren().add(background);

        for (PlayerColor color : PlayerColor.values()) {
            Player owner = game.getPlayers().stream()
                    .filter(player -> player.getColor() == color).findFirst().orElse(null);
            drawCastle(color, owner);
        }
        drawCenter();

        List<Integer> tracks = DifficultyConfig.forDifficulty(game.getDifficulty()).getTrackLengths();
        for (Square square : squares) {
            drawSquare(square, tracks);
        }

        drawing.getChildren().add(halos);
        Map<Integer, List<PieceDisplay>> occupants = new LinkedHashMap<>();
        for (Player player : game.getPlayers()) {
            List<Piece> pieces = player.getPieces();
            for (int index = 0; index < pieces.size(); index++) {
                Piece piece = pieces.get(index);
                PieceDisplay item = new PieceDisplay(player, piece, index + 1);
                if (piece.isInCastle()) {
                    drawCastlePiece(item, game, legalMoves);
                } else {
                    Square square = piece.getCurrentSquare(board, player.getColor());
                    if (square != null) {
                        occupants.computeIfAbsent(square.getId(), key -> new ArrayList<>())
                                .add(item);
                    }
                }
            }
        }

        for (var entry : occupants.entrySet()) {
            drawOccupants(board.getSquare(entry.getKey()), entry.getValue(), game, legalMoves);
        }
        previews.keySet().stream().map(BoardView::destination).distinct()
                .forEach(target -> drawing.getChildren().add(destinationOutline(target)));
        if (!halos.getChildren().isEmpty() && getScene() != null) pulse.playFromStart();
        requestLayout();
    }



    /**
     * Draws the colour's starting area with fixed slots for returning pieces.
     *
     * @param color player colour identifying the route or castle
     * @param owner player occupying this castle, or null for an unused colour
     */
    private void drawCastle(PlayerColor color, Player owner) {
        double x = castleX(color);
        double y = castleY(color);
        Group castle = new Group();
        Rectangle outer = rectangle(x + 3, y + 3, 6 * CELL - 6, 6 * CELL - 6, hex(color));
        outer.setArcWidth(28);
        outer.setArcHeight(28);
        Rectangle inner = rectangle(x + .7 * CELL, y + .7 * CELL,
                4.6 * CELL, 4.6 * CELL, "#0E0818");
        inner.setArcWidth(24);
        inner.setArcHeight(24);
        castle.getChildren().addAll(outer, inner);
        for (int index = 0; index < 4; index++) {
            Circle slot = new Circle(
                    x + (index % 2 == 0 ? 2 : 4) * CELL,
                    y + (index < 2 ? 2 : 4) * CELL, 19);
            slot.setFill(Color.web(hex(color), .14));
            slot.setStroke(Color.web(hex(color), .55));
            if (owner != null && !owner.getPieces().get(index).isInCastle()) {
                slot.setStroke(Color.web(hex(color)));
                slot.setStrokeWidth(2);
                slot.getStrokeDashArray().setAll(5.0, 4.0);
            }
            castle.getChildren().add(slot);
        }
        castle.setOpacity(owner == null ? .35 : 1);
        drawing.getChildren().add(castle);
    }

    /**
     * Centres the finish label and limits its width.
     *
     * @param value value to display
     * @param x horizontal coordinate in pixels
     * @param y vertical coordinate in pixels
     * @param fontSize text size in pixels
     * @param maxWidth maximum caption width in pixels
     * @return centred caption fitted to the available width
     */
    private static Text caption(String value, double x, double y, double fontSize, double maxWidth) {
        Text label = new Text(value);
        label.setFont(Font.font("Fredoka", FontWeight.BOLD, fontSize));
        label.setFill(Color.WHITE);
        var bounds = label.getLayoutBounds();
        label.setScaleX(Math.min(1, maxWidth / bounds.getWidth()));
        label.relocate(x - bounds.getWidth() / 2, y - bounds.getHeight() / 2);
        label.setMouseTransparent(true);
        return label;
    }

    /** Draws the four coloured wedges and central finish marker. */
    private void drawCenter() {
        double center = gridSize * CELL / 2;
        double low = center - 1.5 * CELL;
        double high = center + 1.5 * CELL;

        triangle(PlayerColor.RED, low, low, low, high, center, center);
        triangle(PlayerColor.GREEN, low, low, high, low, center, center);
        triangle(PlayerColor.YELLOW, high, low, high, high, center, center);
        triangle(PlayerColor.BLUE, low, high, high, high, center, center);

        // Keep the badge inside the central cell between the four home destinations.
        Circle badge = new Circle(center, center, CELL / 2 - 2, Color.web("#0E0818"));
        badge.setStroke(PINK);
        badge.setStrokeWidth(2);
        drawing.getChildren().addAll(badge, caption("FINISH", center, center, 9, 31));
    }

    /**
     * Adds one coloured wedge to the centre of the board.
     *
     * @param color player colour identifying the route or castle
     * @param points alternating x and y coordinates of the vertices
     */
    private void triangle(PlayerColor color, double... points) {
        Polygon shape = new Polygon(points);
        shape.setFill(Color.web(hex(color), .7));
        shape.setStroke(Color.web("#170F26"));
        drawing.getChildren().add(shape);
    }

    /**
     * Renders a board cell with its type and direction or difficulty marker.
     *
     * @param square landing square
     * @param tracks shared ring lengths
     */
    private void drawSquare(Square square, List<Integer> tracks) {
        double x = square.getColumn() * CELL;
        double y = square.getRow() * CELL;
        String fill;
        String border = "#4A3864";
        String symbol = "";
        String textColor = "#F4ECFB";

        if (square instanceof StartSquare start) {
            fill = hex(start.getOwnerColor());
            symbol = "#";
            textColor = "#170F26";
        } else if (square instanceof SafeSquare) {
            fill = "#2D2149";
            symbol = "★";
            textColor = "#BC92F7";
        } else if (square instanceof HomeSquare home) {
            fill = switch (home.getOwnerColor()) {
                case RED -> "#4D1D28";
                case GREEN -> "#163D2A";
                case BLUE -> "#1B2C55";
                case YELLOW -> "#4A3812";
            };
            border = hex(home.getOwnerColor());
            symbol = home.isFinalSquare() ? "◆" : "";
            textColor = border;
        } else if (square instanceof QuestionSquare || square instanceof SurpriseSquare) {
            Group tile = square instanceof QuestionSquare question
                    ? SpecialSquareIcon.question(question.getQuestionLevel(), CELL - 2)
                    : SpecialSquareIcon.surprise(CELL - 2);
            tile.relocate(x + 1, y + 1);
            drawing.getChildren().add(tile);
            return;
        } else {
            fill = routeColor(square.getId(), tracks);
        }

        Rectangle tile = rectangle(x + 1, y + 1, CELL - 2, CELL - 2, fill);
        tile.setArcWidth(10);
        tile.setArcHeight(10);
        tile.setStroke(Color.web(border));
        tile.setStrokeType(StrokeType.INSIDE);
        tile.setStrokeWidth(square instanceof HomeSquare ? 1.5 : 1);
        drawing.getChildren().add(tile);
        if (square instanceof ArrowSquare arrow) {
            drawArrow(arrow.getOwnerColor(), x + CELL / 2, y + CELL / 2);
        } else if (!symbol.isEmpty()) {
            StackPane glyph = text(symbol, CELL, 23, textColor);
            glyph.relocate(x, y);
            glyph.setMouseTransparent(true);
            drawing.getChildren().add(glyph);
        }
    }

    /**
     * Positions one piece in its castle and connects any legal exit.
     *
     * @param item piece and owner to render
     * @param game game whose current state is being processed
     * @param moves legal choices available to the displayed pieces
     */
    private void drawCastlePiece(PieceDisplay item, Game game, List<Move> moves) {
        int slot = item.number() - 1;
        double x = castleX(item.player().getColor()) + (slot % 2 == 0 ? 2 : 4) * CELL;
        double y = castleY(item.player().getColor()) + (slot < 2 ? 2 : 4) * CELL;
        drawPiece(item, x, y, 17, game, moves);
    }

    /**
     * Arranges the pieces sharing a square within its available space.
     *
     * @param square landing square
     * @param items occupants of this square
     * @param game game whose current state is being processed
     * @param moves legal choices available to the displayed pieces
     */
    private void drawOccupants(Square square, List<PieceDisplay> items,
                               Game game, List<Move> moves) {
        double x = square.getColumn() * CELL;
        double y = square.getRow() * CELL;
        int columns = (int) Math.ceil(Math.sqrt(items.size()));
        int rows = (int) Math.ceil((double) items.size() / columns);
        double step = CELL / Math.max(columns, rows);
        double radius = items.size() == 1 ? 15 : step * .37;

        Map<PlayerColor, Integer> counts = new LinkedHashMap<>();
        for (PieceDisplay item : items) {
            counts.merge(item.player().getColor(), 1, Integer::sum);
        }
        // A visual border indicates a double block; the Model determines its rules.
        PlayerColor blockColor = counts.entrySet().stream()
                .filter(entry -> entry.getValue() >= 2)
                .map(Map.Entry::getKey).findFirst().orElse(null);
        if (blockColor != null) {
            Rectangle border = rectangle(x + 1, y + 1, CELL - 2, CELL - 2, "transparent");
            border.setArcWidth(12);
            border.setArcHeight(12);
            border.setStroke(Color.web(hex(blockColor)));
            border.setStrokeWidth(3);
            drawing.getChildren().add(border);
        }
        for (int index = 0; index < items.size(); index++) {
            double cx = x + (CELL - columns * step) / 2 + (index % columns + .5) * step;
            double cy = y + (CELL - rows * step) / 2 + (index / columns + .5) * step;
            drawPiece(items.get(index), cx, cy, radius, game, moves);
        }
    }

    /**
     * Draws a numbered piece and connects its legal move when selectable.
     *
     * @param item piece and owner to render
     * @param x horizontal coordinate in pixels
     * @param y vertical coordinate in pixels
     * @param radius piece radius in pixels
     * @param game game whose current state is being processed
     * @param moves legal choices available to the displayed pieces
     */
    private void drawPiece(PieceDisplay item, double x, double y, double radius,
                           Game game, List<Move> moves) {
        Move selectedMove = moves.stream()
                .filter(move -> move.getPiece() == item.piece()).findFirst().orElse(null);
        boolean selectable = selectedMove != null
                && game.getStatus() == GameStatus.ACTIVE
                && game.getTurnStatus() == TurnStatus.AWAITING_MOVE
                && game.getCurrentPlayer() == item.player();

        double size = radius * 2 + 8;
        StackPane token = new StackPane();
        token.setMinSize(size, size);
        token.setPrefSize(size, size);
        token.setMaxSize(size, size);
        token.resize(size, size);
        token.relocate(x - size / 2, y - size / 2);
        if (selectable) {
            Circle halo = new Circle(x, y, radius * 1.14, PINK);
            halo.setEffect(new DropShadow(radius * .55, PINK));
            halos.getChildren().add(halo);
        }
        Circle body = new Circle(radius, Color.web(hex(item.player().getColor())));
        body.setStroke(Color.WHITE);
        body.setStrokeWidth(2);
        Label label = new Label(item.player().getColor().name().substring(0, 1) + item.number());
        label.setFont(Font.font("System", FontWeight.BOLD, Math.max(7, radius * .75)));
        label.setTextFill(item.player().getColor() == PlayerColor.YELLOW
                ? Color.web("#271E31") : Color.WHITE);
        label.setMouseTransparent(true);
        token.getChildren().addAll(body, label);
        String description = item.player().getName() + ", piece " + item.number();
        token.setAccessibleText(description + (selectable ? ", can move" : ""));
        Tooltip.install(token, new Tooltip(description));
        token.setFocusTraversable(selectable);
        token.setCursor(selectable ? Cursor.HAND : Cursor.DEFAULT);
        if (selectable) {
            previews.put(selectedMove, movePreview(x, y, radius, selectedMove));
            token.setOnMouseClicked(event -> onMoveSelected.accept(selectedMove));
            token.setOnKeyPressed(event -> {
                if (event.getCode() == KeyCode.ENTER || event.getCode() == KeyCode.SPACE) {
                    event.consume();
                    onMoveSelected.accept(selectedMove);
                }
            });
        }
        token.setPadding(Insets.EMPTY);
        drawing.getChildren().add(token);
    }

    /**
     * Resolves the last square reached by a legal move.
     *
     * @param move move being resolved or displayed
     * @return last square visited by the move
     */
    private static Square destination(Move move) {
        return move.getPath().get(move.getPath().size() - 1);
    }

    /**
     * Marks a possible landing with a dashed border.
     *
     * @param target square to outline
     * @return dashed outline for a legal destination
     */
    private static Rectangle destinationOutline(Square target) {
        Rectangle outline = rectangle(target.getColumn() * CELL + 3, target.getRow() * CELL + 3,
                CELL - 6, CELL - 6, "transparent");
        outline.setStroke(PINK);
        outline.setStrokeWidth(2);
        outline.getStrokeDashArray().setAll(6.0, 4.0);
        outline.setArcWidth(10);
        outline.setArcHeight(10);
        outline.setMouseTransparent(true);
        return outline;
    }

    /**
     * Emphasize the matching piece and destination while the move card is active.
     *
     * @param x horizontal coordinate in pixels
     * @param y vertical coordinate in pixels
     * @param radius piece radius in pixels
     * @param move move being resolved or displayed
     * @return overlay connecting a selectable piece to its destination
     */
    private static Group movePreview(double x, double y, double radius, Move move) {
        Circle ring = new Circle(x, y, radius + 2, Color.TRANSPARENT);
        ring.setStroke(PINK);
        ring.setStrokeWidth(2);
        Rectangle highlight = destinationOutline(destination(move));
        highlight.getStrokeDashArray().clear();
        highlight.setStroke(Color.TRANSPARENT);
        highlight.setFill(Color.web("#F08BCB", .25));
        Group overlay = new Group(ring, highlight);
        overlay.setMouseTransparent(true);
        return overlay;
    }

    /**
     * Show only a move belonging to the current rendering.
     *
     * @param move move being resolved or displayed
     */
    void preview(Move move) {
        Group overlay = previews.get(move);
        if (overlay == null || overlay == visiblePreview) return;
        if (visiblePreview != null) drawing.getChildren().remove(visiblePreview);
        visiblePreview = overlay;
        drawing.getChildren().add(overlay);
    }

    /**
     * Ignore late exit events from an earlier card.
     *
     * @param move move being resolved or displayed
     */
    void clearPreview(Move move) {
        if (visiblePreview != null && visiblePreview == previews.get(move)) {
            drawing.getChildren().remove(visiblePreview);
            visiblePreview = null;
        }
    }

    /**
     * Creates a centred glyph whose requested colour takes precedence over label styles.
     *
     * @param value value to display
     * @param size side length in pixels
     * @param fontSize text size in pixels
     * @param fill interior colour
     * @return centred symbol in a square container
     */
    private static StackPane text(String value, double size, double fontSize, String fill) {
        Label label = new Label(value);
        // Inline colour takes precedence over the shared .label rule (FR-BRD-04).
        label.setStyle("-fx-text-fill: " + fill + ";");
        label.setFont(Font.font("System", FontWeight.BOLD, fontSize));
        StackPane box = new StackPane(label);
        box.setMinSize(size, size);
        box.setPrefSize(size, size);
        box.setMaxSize(size, size);
        box.resize(size, size);
        return box;
    }

    /**
     * Creates a board shape in the unscaled coordinate system.
     *
     * @param x horizontal coordinate in pixels
     * @param y vertical coordinate in pixels
     * @param width width in pixels
     * @param height available height in pixels
     * @param fill interior colour
     * @return filled rectangle at the given position
     */
    private static Rectangle rectangle(double x, double y, double width,
                                       double height, String fill) {
        Rectangle shape = new Rectangle(x, y, width, height);
        shape.setFill(Color.web(fill));
        return shape;
    }

    /**
     * Maps a player colour to the board palette shared by the screens.
     *
     * @param color player colour identifying the route or castle
     * @return hexadecimal display colour for this player
     */
    public static String hex(PlayerColor color) {
        return switch (color) {
            case RED -> "#EC4D5A";
            case GREEN -> "#2FB36A";
            case YELLOW -> "#F4B526";
            case BLUE -> "#4A82F0";
        };
    }

    /**
     * Locates the castle horizontally within the current board.
     *
     * @param color player colour identifying the route or castle
     * @return left edge of the castle in board coordinates
     */
    private double castleX(PlayerColor color) {
        return castleInset() + ((color == PlayerColor.GREEN || color == PlayerColor.YELLOW)
                ? 9 * CELL : 0);
    }

    /**
     * Locates the castle vertically within the current board.
     *
     * @param color player colour identifying the route or castle
     * @return upper edge of the castle in board coordinates
     */
    private double castleY(PlayerColor color) {
        return castleInset() + ((color == PlayerColor.BLUE || color == PlayerColor.YELLOW)
                ? 9 * CELL : 0);
    }

    /** {@return extra margin around the inner board in pixels} */
    private double castleInset() {
        return (gridSize - GRID_SIZE) * CELL / 2;
    }

    /**
     * Shared square IDs run consecutively from the inner track to the outer track.
     *
     * @param id square identifier
     * @param tracks shared ring lengths
     * @return background colour of the ring containing this square
     */
    private static String routeColor(int id, List<Integer> tracks) {
        for (int length : tracks) {
            if (id < length) {
                return switch (length) {
                    case 64 -> "#352552";
                    case 72 -> "#432245";
                    default -> "#2C2042";
                };
            }
            id -= length;
        }
        return "#2C2042";
    }

    /**
     * Rotate the same filled arrow around the centre of its model square.
     *
     * @param owner colour that uses this arrow to move inward
     * @param x horizontal coordinate in pixels
     * @param y vertical coordinate in pixels
     */
    private void drawArrow(PlayerColor owner, double x, double y) {
        Polygon arrow = new Polygon(-14, -4, 0, -4, 0, -12, 14, 0, 0, 12, 0, 4, -14, 4);
        arrow.setFill(Color.web(hex(owner)));
        arrow.setLayoutX(x);
        arrow.setLayoutY(y);
        arrow.setRotate(switch (owner) {
            case RED -> 0;
            case GREEN -> 90;
            case YELLOW -> 180;
            case BLUE -> -90;
        });
        arrow.setMouseTransparent(true);
        drawing.getChildren().add(arrow);
    }

    /** Fit the frame to the shorter dimension and scale all model coordinates together. */
    @Override
    protected void layoutChildren() {
        double width = Math.max(0, getWidth() - snappedLeftInset() - snappedRightInset());
        double height = Math.max(0, getHeight() - snappedTopInset() - snappedBottomInset());
        double side = Math.min(width, height);
        double x = snappedLeftInset() + (width - side) / 2;
        double y = snappedTopInset() + (height - side) / 2;
        frame.resizeRelocate(x, y, side, side);
        Insets insets = frame.getInsets();
        double inner = Math.max(0, side - insets.getLeft() - insets.getRight());
        double factor = inner / (gridSize * CELL);
        scale.setX(factor);
        scale.setY(factor);
        drawing.setLayoutX(x + insets.getLeft());
        drawing.setLayoutY(y + insets.getTop());
    }
}
