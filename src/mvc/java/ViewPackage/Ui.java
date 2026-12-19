package ViewPackage;

import javafx.scene.Node;
import javafx.scene.control.*;
import javafx.scene.image.*;
import javafx.scene.layout.*;

/** Shared presentation helpers; no game rules or persistence. */
public final class Ui {
    /** This utility exposes only static operations. */
    private Ui() { }
    /**
     * Creates a wrapping text label for the application theme.
     *
     * @param text text to display
     * @param style CSS class to apply
     * @return wrapping label styled for the current screen
     */
    public static Label label(String text, String style) {
        Label label = new Label(text); label.getStyleClass().add(style);
        label.setWrapText(true); label.setMaxWidth(Double.MAX_VALUE); return label;
    }
    /**
     * Binds a styled button to its action.
     *
     * @param text text to display
     * @param style CSS class to apply
     * @param action callback invoked when the button is pressed
     * @return styled button connected to the callback
     */
    public static Button button(String text, String style, Runnable action) {
        Button button = new Button(text); button.getStyleClass().add(style);
        button.setOnAction(e -> action.run()); return button;
    }
    /**
     * Loads a bundled image while preserving its aspect ratio.
     *
     * @param resource classpath location of the bundled resource
     * @param width width in pixels
     * @return proportionally scaled image view
     */
    public static ImageView logo(String resource, double width) {
        ImageView image = new ImageView(new Image(Ui.class.getResourceAsStream(resource)));
        image.setFitWidth(width); image.setPreserveRatio(true); return image;
    }
    /**
     * Groups related controls in a vertically spaced panel.
     *
     * @param children controls in display order
     * @return vertically arranged controls with card styling
     */
    public static VBox card(Node... children) {
        VBox box = new VBox(14, children); box.getStyleClass().add("card"); box.setMaxHeight(Region.USE_PREF_SIZE); return box;
    }
    /**
     * Allows vertical scrolling as the available height changes.
     *
     * @param content node to scroll vertically
     * @return vertically scrollable container fitted to the available width
     */
    public static ScrollPane scroll(Node content) {
        ScrollPane scroll = new ScrollPane(content); scroll.setFitToWidth(true);
        scroll.setHbarPolicy(ScrollPane.ScrollBarPolicy.NEVER); return scroll;
    }
}
