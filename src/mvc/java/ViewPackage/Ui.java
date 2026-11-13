package ViewPackage;

import javafx.scene.Node;
import javafx.scene.control.*;
import javafx.scene.image.*;
import javafx.scene.layout.*;

/** Shared presentation helpers; no game rules or persistence. */
public final class Ui {
    private Ui() { }
    public static Label label(String text, String style) {
        Label label = new Label(text); label.getStyleClass().add(style);
        label.setWrapText(true); label.setMaxWidth(Double.MAX_VALUE); return label;
    }
    public static Button button(String text, String style, Runnable action) {
        Button button = new Button(text); button.getStyleClass().add(style);
        button.setOnAction(e -> action.run()); return button;
    }
    public static ImageView logo(String resource, double width) {
        ImageView image = new ImageView(new Image(Ui.class.getResourceAsStream(resource)));
        image.setFitWidth(width); image.setPreserveRatio(true); return image;
    }
    public static VBox card(Node... children) {
        VBox box = new VBox(14, children); box.getStyleClass().add("card"); box.setMaxHeight(Region.USE_PREF_SIZE); return box;
    }
    public static ScrollPane scroll(Node content) {
        ScrollPane scroll = new ScrollPane(content); scroll.setFitToWidth(true);
        scroll.setHbarPolicy(ScrollPane.ScrollBarPolicy.NEVER); return scroll;
    }
}
