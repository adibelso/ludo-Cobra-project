package ViewPackage;

import ModelPackage.Difficulty;
import javafx.scene.Group;
import javafx.scene.paint.Color;
import javafx.scene.shape.StrokeLineCap;
import javafx.scene.shape.StrokeLineJoin;
import javafx.scene.shape.Rectangle;
import javafx.scene.shape.SVGPath;
import javafx.scene.shape.StrokeType;
import javafx.scene.text.Font;
import javafx.scene.text.FontWeight;
import javafx.scene.text.Text;
import javafx.scene.text.TextBoundsType;
import javafx.scene.transform.Scale;

/** Shared board and legend artwork in a 38-unit tile, scaled as a single vector. */
final class SpecialSquareIcon {
    private static final double SIDE = 38;

    /** This utility exposes only static operations. */
    private SpecialSquareIcon() { }

    /**
     * Draws a question tile with the appropriate palette.
     *
     * @param level difficulty determining the tile colours
     * @param size tile width and height in pixels
     * @return coloured question icon for the board or legend
     */
    static Group question(Difficulty level, double size) {
        return switch (level) {
            case EASY -> question(size, "#153D30", "#32B875", "#80F5B6");
            case MEDIUM -> question(size, "#493713", "#F5B928", "#FFDA73");
            case HARD -> question(size, "#481C29", "#EF5363", "#FF8999");
        };
    }

    /**
     * Draws a question tile with the appropriate palette.
     *
     * @param size tile width and height in pixels
     * @param fill interior colour
     * @param border outline colour
     * @param ink symbol colour
     * @return coloured question icon for the board or legend
     */
    private static Group question(double size, String fill, String border, String ink) {
        Group tile = tile(size, fill, border);
        Text mark = new Text("?");
        mark.setFont(Font.font("System", FontWeight.BOLD, 32));
        mark.setFill(Color.web(ink));
        mark.setBoundsType(TextBoundsType.VISUAL);
        var bounds = mark.getLayoutBounds();
        double scale = SIDE * .63 / bounds.getHeight();
        mark.setScaleX(scale);
        mark.setScaleY(scale);
        mark.relocate((SIDE - bounds.getWidth()) / 2, (SIDE - bounds.getHeight()) / 2);
        tile.getChildren().add(mark);
        return tile;
    }

    /**
     * Draws the gift symbol inside a surprise tile.
     *
     * @param size tile width and height in pixels
     * @return gift icon for a surprise square
     */
    static Group surprise(double size) {
        Group tile = tile(size, "#321D38", "#C875AB");
        SVGPath gift = new SVGPath();
        // One continuous-weight outline, with shared edges drawn only once.
        gift.setContent("M10 18 V28 Q10 30 12 30 H26 Q28 30 28 28 V18 Z "
                + "M8 18 V14 H30 V18 H8 Z "
                + "M19 14 C17 6 10 6 12 11 Q13 14 19 14 "
                + "C21 6 28 6 26 11 Q25 14 19 14 Z "
                + "M19 14 V30");
        gift.setFill(Color.web("#49243E"));
        gift.setStroke(Color.web("#F09ACA"));
        gift.getTransforms().add(new Scale(.95, .95, SIDE / 2, SIDE / 2));
        gift.setStrokeWidth(1.8);
        gift.setStrokeLineJoin(StrokeLineJoin.ROUND);
        gift.setStrokeLineCap(StrokeLineCap.ROUND);
        tile.getChildren().add(gift);
        return tile;
    }

    /**
     * Builds the shared background and border for a special square.
     *
     * @param size tile width and height in pixels
     * @param fill interior colour
     * @param border outline colour
     * @return background and outline shared by special icons
     */
    private static Group tile(double size, String fill, String border) {
        Rectangle base = rounded(0, 0, SIDE, SIDE, 10, fill);
        base.setStroke(Color.web(border));
        base.setStrokeType(StrokeType.INSIDE);
        base.setStrokeWidth(1.5);
        Group tile = new Group(base);
        tile.setMouseTransparent(true);
        tile.getTransforms().add(new Scale(size / SIDE, size / SIDE));
        return tile;
    }

    /**
     * Creates a rounded shape for the gift artwork.
     *
     * @param x horizontal coordinate in pixels
     * @param y vertical coordinate in pixels
     * @param w width in pixels
     * @param h height in pixels
     * @param arc corner diameter in pixels
     * @param fill interior colour
     * @return rectangle with rounded corners
     */
    private static Rectangle rounded(double x, double y, double w, double h, double arc, String fill) {
        Rectangle shape = new Rectangle(x, y, w, h);
        shape.setArcWidth(arc);
        shape.setArcHeight(arc);
        shape.setFill(Color.web(fill));
        return shape;
    }
}
