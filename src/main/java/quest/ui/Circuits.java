package quest.ui;

import static quest.ui.Ui.*;

import javafx.scene.Cursor;
import javafx.scene.control.Tooltip;
import javafx.scene.paint.Color;
import javafx.scene.shape.*;

import quest.optimisation.Graph;
import quest.quantum.Qaoa;

import java.util.*;
import java.util.function.IntConsumer;

final class Circuits {
    private Circuits() {}

    static Plot wires(Graph graph, Qaoa.Result q) {
        int n = graph.size();
        var plot = new Plot(536, 34 * n + 20);
        for (int i = 0; i < n; i++) {
            int y = 26 + i * 34;
            plot.text("q" + i, 12, y, MUTED);
            plot.text("T" + graph.vertex(i).id(), 53, y, CYAN);
            plot.line(82, y, 520, y, GRID.brighter());
            plot.block("H", 100, y, 26, 23, CYAN);
            plot.block("M", 510, y, 26, 23, MUTED);
        }
        double width = 366.0 / q.layers().size();
        for (int layer = 0; layer < q.layers().size(); layer++) {
            double x = 123 + width * (layer + .25);
            var gate = plot.block("C" + (layer + 1), x, 26 + 17 * (n - 1), 38, 34 * n - 9, PURPLE);
            var angles = q.layers().get(layer);
            Tooltip.install(gate, new Tooltip("γ = " + angles.gamma()));
            for (int i = 0; i < n; i++) {
                var mixer = plot.block("RX", x + width * .5, 26 + i * 34, 36, 23, CYAN);
                Tooltip.install(mixer, new Tooltip("RX(" + 2 * angles.beta() + ")"));
            }
        }
        return plot;
    }

    static Plot trace(List<Double> trace) {
        var plot = new Plot(280, 144);
        double low = trace.getFirst(), high = trace.getLast();
        for (int i = 0; i <= 4; i++) plot.line(57, 12 + i * 26, 272, 12 + i * 26, GRID);
        plot.text(String.format(Locale.ROOT, "%.1f", low), 24, 116, MUTED);
        if (high > low) plot.text(String.format(Locale.ROOT, "%.1f", high), 24, 12, MUTED);
        var curve = new Polyline();
        curve.setStroke(PURPLE);
        curve.setStrokeWidth(2);
        for (int i = 0; i < trace.size(); i++) {
            double x = 57 + i * 215.0 / (trace.size() - 1);
            double y = 116 - 104 * (trace.get(i) - low) / Math.max(1e-12, high - low);
            curve.getPoints().addAll(x, y);
        }
        plot.getChildren().add(curve);
        plot.text("01", 60, 134, MUTED);
        plot.text("Angle trials", 165, 134, MUTED);
        plot.text("" + trace.size(), 266, 134, MUTED);
        return plot;
    }

    static Plot distribution(Qaoa.Result result, int n, IntConsumer select) {
        var top =
                result.states().stream()
                        .sorted(Comparator.comparingDouble(Qaoa.Basis::probability).reversed())
                        .limit(8)
                        .toList();
        var plot = new Plot(530, top.size() * 28 + 20);
        int index = 0;
        for (var state : top) {
            int y = 14 + 28 * index++;
            Color colour = state.feasible() ? CYAN : AMBER;
            plot.text(bits(state.mask(), n), 44, y, MUTED);
            plot.getChildren()
                    .addAll(
                            rect(105, y - 5, 275, 10, GRID),
                            rect(
                                    105,
                                    y - 5,
                                    275 * state.probability() / top.getFirst().probability(),
                                    10,
                                    colour));
            plot.text(pct(state.probability()), 424, y, colour);
            plot.text(state.count() + "×", 500, y, MUTED);
            var target = rect(0, y - 13, 530, 26, Color.TRANSPARENT);
            target.setCursor(Cursor.HAND);
            target.setOnMouseEntered(e -> target.setFill(Color.rgb(255, 255, 255, .05)));
            target.setOnMouseExited(e -> target.setFill(Color.TRANSPARENT));
            target.setOnMouseClicked(e -> select.accept(state.mask()));
            plot.getChildren().add(target);
        }
        return plot;
    }
}
