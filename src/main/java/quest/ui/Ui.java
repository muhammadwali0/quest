package quest.ui;

import javafx.animation.FadeTransition;
import javafx.geometry.*;
import javafx.scene.*;
import javafx.scene.control.*;
import javafx.scene.layout.*;
import javafx.scene.paint.Color;
import javafx.scene.shape.*;
import javafx.util.Duration;

import quest.model.Transfer;

import java.util.*;
import java.util.function.IntConsumer;
import java.util.stream.Collectors;

final class Ui {
    static final Color CYAN = Color.web("#53dfd0"),
            PURPLE = Color.web("#ae9aff"),
            AMBER = Color.web("#f2ba68"),
            MUTED = Color.web("#91a4bb"),
            GRID = Color.web("#2b384a"),
            INK = Color.web("#101722");

    private Ui() {}

    static Rectangle rect(double x, double y, double w, double h, Color colour) {
        var box = new Rectangle(x, y, w, h);
        box.setFill(colour);
        return box;
    }

    static Label wrapped(String text) {
        var label = new Label(text);
        label.setWrapText(true);
        label.getStyleClass().add("mono");
        label.setMinWidth(0);
        return label;
    }

    static Label label(String text, String style) {
        var label = new Label(text);
        label.getStyleClass().add(style);
        label.setMinWidth(Region.USE_PREF_SIZE);
        return label;
    }

    static Button button(String text, String style, Runnable action) {
        var b = new Button(text);
        b.getStyleClass().add(style);
        b.setOnAction(e -> action.run());
        b.setMinWidth(Region.USE_PREF_SIZE);
        return b;
    }

    static <T extends Control> T hint(T control, String text) {
        control.setTooltip(new Tooltip(text));
        return control;
    }

    static HBox tabs(int selected, IntConsumer select, String... names) {
        var bar = row();
        for (int i = 0; i < names.length; i++) {
            int index = i;
            var tab =
                    button(
                            names[i],
                            i == selected ? "primary" : "quiet",
                            () -> select.accept(index));
            bar.getChildren().add(tab);
        }
        return bar;
    }

    static ComboBox<Integer> numbers(String name, int initial, Integer... values) {
        var choice = new ComboBox<Integer>();
        choice.setId(name);
        choice.setAccessibleText(name);
        choice.getItems().addAll(values);
        choice.setValue(initial);
        return choice;
    }

    static VBox noPending(Session session, String purpose, Runnable refresh) {
        int waiting = session.ledger.incoming().size();
        var next =
                button(
                        waiting == 0 ? "Generate transfers" : "Process queue",
                        "primary",
                        () -> {
                            if (waiting == 0) session.generate();
                            else session.process(waiting);
                            refresh.run();
                        });
        return panel(
                heading("No pending transfers", waiting + " incoming"),
                label(purpose, "muted"),
                next);
    }

    static Region spring() {
        Region r = new Region();
        HBox.setHgrow(r, Priority.ALWAYS);
        return r;
    }

    static HBox row(Node... nodes) {
        var box = new HBox(10, nodes);
        box.setAlignment(Pos.CENTER_LEFT);
        return box;
    }

    static VBox panel(Node... nodes) {
        var box = new VBox(13, nodes);
        box.getStyleClass().add("panel");
        return box;
    }

    static HBox columns(Region... children) {
        var box = new HBox(16, children);
        for (var child : children) {
            HBox.setHgrow(child, Priority.ALWAYS);
            child.setMaxWidth(Double.MAX_VALUE);
        }
        return box;
    }

    static HBox heading(String name, String detail) {
        return row(label(name, "heading"), spring(), label(detail, "muted"));
    }

    static String ids(List<Transfer> transfers) {
        return transfers.stream().map(t -> "T" + t.id()).collect(Collectors.joining("  "));
    }

    static String money(long cents) {
        return String.format(Locale.ROOT, "%,.2f", java.math.BigDecimal.valueOf(cents, 2));
    }

    static String pct(double value) {
        return String.format(Locale.ROOT, "%.1f%%", 100 * value);
    }

    static String bits(int mask, int n) {
        return Integer.toBinaryString((1 << n) | mask).substring(1);
    }

    static void reveal(Node node) {
        var fade = new FadeTransition(Duration.millis(180), node);
        fade.setFromValue(.55);
        fade.setToValue(1);
        fade.play();
    }

    static SVGPath path(String data, Color colour) {
        var shape = new SVGPath();
        shape.setContent(data);
        shape.setStroke(colour);
        shape.setFill(null);
        shape.setStrokeWidth(1.7);
        shape.setStrokeLineCap(StrokeLineCap.ROUND);
        shape.setStrokeLineJoin(StrokeLineJoin.ROUND);
        return shape;
    }

    static Group logo() {
        var outer = path("M17 2 L31 10 V26 L17 34 L3 26 V10 Z", CYAN);
        outer.setStrokeWidth(3);
        var inner = path("M17 10 L24 14 V22 L17 26 L10 22 V14 Z M18 19 L33 34", PURPLE);
        inner.setStrokeWidth(3);
        return new Group(outer, inner);
    }
}
