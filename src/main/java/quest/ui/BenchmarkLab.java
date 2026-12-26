package quest.ui;

import static quest.ui.Ui.*;

import javafx.scene.Node;
import javafx.scene.control.*;
import javafx.scene.layout.*;

import quest.benchmark.Benchmarks;
import quest.benchmark.Benchmarks.Row;

import java.util.*;

final class BenchmarkLab {
    private final VBox body = new VBox(16);
    private final ComboBox<Integer> repeats = new ComboBox<>(), seed = new ComboBox<>();
    private List<Row> rows = List.of();
    private boolean busy;
    private int trials, runSeed;

    BenchmarkLab() {
        repeats.getItems().addAll(1, 3, 5, 7, 9, 15);
        repeats.setValue(5);
        seed.getItems().addAll(27, 51, 91, 2026);
        seed.setValue(27);
    }

    Node view() {
        if (busy) return body;
        var bar =
                row(
                        label("Measured runs", "muted"),
                        repeats,
                        label("Seed", "muted"),
                        seed,
                        spring(),
                        label("2 warm-ups per operation", "muted"));
        bar.getChildren()
                .add(
                        button(
                                "Run benchmark",
                                "primary",
                                () -> {
                                    busy = true;
                                    trials = repeats.getValue();
                                    runSeed = seed.getValue();
                                    rows = List.of();
                                    body.getChildren().setAll(bar);
                                    Job.start(
                                            bar,
                                            4,
                                            progress -> Benchmarks.run(trials, runSeed, progress),
                                            data -> {
                                                rows = data;
                                                busy = false;
                                                view();
                                            },
                                            () -> {
                                                busy = false;
                                                view();
                                            });
                                }));
        body.getChildren().setAll(bar);
        if (rows.isEmpty()) {
            body.getChildren()
                    .add(
                            panel(
                                    heading("Experiment matrix", "Median wall time"),
                                    label(
                                            "Each workload uses the same synthetic prefix for every"
                                                + " scheduler.",
                                            "muted"),
                                    line("Requests", "Qubits", "Masks", "State bytes"),
                                    line("16", "4", "16", "256"),
                                    line("64", "6", "64", "1,024"),
                                    line("256", "8", "256", "4,096"),
                                    line("1,024", "10", "1,024", "16,384")));
        } else {
            var performance =
                    panel(heading("Processing rate", "Requests / s"), new StackPane(rates()));
            var quality =
                    panel(heading("Approximation ratio", "Exact = 100%"), new StackPane(ratios()));
            performance.setPrefWidth(480);
            quality.setPrefWidth(480);
            var structures =
                    panel(
                            heading(
                                    "Lookup and FIFO",
                                    "Median ns   /   seed "
                                            + runSeed
                                            + "   /   "
                                            + trials
                                            + " runs"),
                            line(
                                    "Requests",
                                    "Hash lookup",
                                    "AVL lookup",
                                    "Array pair",
                                    "Linked pair"));
            var schedules =
                    panel(
                            heading("Optimisation", "Median µs   /   depth 2   /   512 shots"),
                            line("Qubits", "Greedy", "Exact", "QAOA", "Vector bytes"));
            for (var r : rows) {
                structures
                        .getChildren()
                        .add(
                                line(
                                        "" + r.size(),
                                        decimal(r.hashNs()),
                                        decimal(r.avlNs()),
                                        decimal(r.arrayNs()),
                                        decimal(r.linkedNs())));
                schedules
                        .getChildren()
                        .add(
                                line(
                                        "" + r.qubits(),
                                        decimal(r.greedyNs() / 1e3),
                                        decimal(r.exactNs() / 1e3),
                                        decimal(r.qaoaNs() / 1e3),
                                        "" + r.vectorBytes()));
            }
            body.getChildren().addAll(columns(performance, quality), structures, schedules);
        }
        body.getChildren()
                .addAll(
                        label(
                                "FIFO pair = enqueue + dequeue. Vector bytes count real and"
                                    + " imaginary arrays only.",
                                "muted"),
                        label(
                                "Local JVM timings include allocation and scheduling noise."
                                    + " Processing counts all requests, including rejections.",
                                "muted"));
        return body;
    }

    private String decimal(double value) {
        return String.format(Locale.ROOT, "%,.2f", value);
    }

    private HBox line(String... fields) {
        var box = row();
        for (String field : fields) {
            var value = label(field, "mono");
            value.setPrefWidth(180);
            HBox.setHgrow(value, Priority.ALWAYS);
            value.setMaxWidth(Double.MAX_VALUE);
            box.getChildren().add(value);
        }
        return box;
    }

    private Plot rates() {
        var plot = new Plot(425, 158);
        double max = rows.stream().mapToDouble(Row::transfersPerSecond).max().orElseThrow();
        int i = 0;
        for (var r : rows) {
            double height = 104 * r.transfersPerSecond() / max;
            int x = 56 + 104 * i++;
            plot.getChildren().add(rect(x - 24, 126 - height, 48, height, CYAN));
            plot.text(
                    String.format(Locale.ROOT, "%,.0f", r.transfersPerSecond()),
                    x,
                    112 - height,
                    CYAN);
            plot.text("n=" + r.size(), x, 146, MUTED);
        }
        return plot;
    }

    private Plot ratios() {
        var plot = new Plot(425, 158);
        int y = 14;
        for (var r : rows) {
            plot.text(r.qubits() + " q", 24, y + 5, MUTED);
            plot.getChildren().add(rect(60, y - 4, 210 * r.greedyRatio(), 7, CYAN));
            if (Double.isFinite(r.qaoaRatio()))
                plot.getChildren().add(rect(60, y + 8, 210 * r.qaoaRatio(), 7, PURPLE));
            plot.text(pct(r.greedyRatio()), 310, y + 5, CYAN);
            plot.text(
                    Double.isFinite(r.qaoaRatio()) ? pct(r.qaoaRatio()) : "none",
                    386,
                    y + 5,
                    PURPLE);
            y += 32;
        }
        plot.text("Greedy", 147, 148, CYAN);
        plot.text("QAOA", 251, 148, PURPLE);
        return plot;
    }
}
