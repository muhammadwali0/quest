package quest.ui;

import static quest.ui.Ui.*;

import javafx.beans.binding.Bindings;
import javafx.scene.layout.*;
import javafx.scene.paint.Color;
import javafx.scene.shape.*;
import javafx.scene.text.*;

final class Plot extends Pane {
    Plot(double width, double height) {
        setMinSize(width, height);
        setPrefSize(width, height);
        setMaxSize(width, height);
    }

    StackPane frame() {
        var frame = new StackPane(this);
        // Keep laptop geometry stable and reserve height for larger vector drawings.
        var zoom = Bindings.max(1, Bindings.min(1.3, frame.widthProperty().divide(1.15 * getPrefWidth())));
        scaleXProperty().bind(zoom);
        scaleYProperty().bind(zoom);
        frame.prefHeightProperty().bind(zoom.multiply(getPrefHeight()));
        frame.setMinHeight(USE_PREF_SIZE);
        return frame;
    }

    void line(double x, double y, double endX, double endY, Color colour) {
        var edge = new Line(x, y, endX, endY);
        edge.setStroke(colour);
        edge.setStrokeWidth(1.6);
        getChildren().add(edge);
    }

    void text(String value, double x, double y, Color colour) {
        var label = new Text(value);
        label.setFont(Font.font("Monospaced", 13));
        label.setFill(colour);
        label.setX(x - label.getLayoutBounds().getWidth() / 2);
        label.setY(y + 5);
        label.setMouseTransparent(true);
        getChildren().add(label);
    }

    Rectangle block(String value, double x, double y, double width, double height, Color colour) {
        var box = new Rectangle(x - width / 2, y - height / 2, width, height);
        box.setArcWidth(8);
        box.setArcHeight(8);
        box.setFill(INK.interpolate(colour, .1));
        box.setStroke(colour);
        getChildren().add(box);
        text(value, x, y, colour);
        return box;
    }

    void node(String value, double x, double y, Color colour) {
        var circle = new Circle(x, y, 21, INK.interpolate(colour, .14));
        circle.setStroke(colour);
        circle.setStrokeWidth(1.7);
        getChildren().add(circle);
        text(value, x, y, colour);
    }
}
