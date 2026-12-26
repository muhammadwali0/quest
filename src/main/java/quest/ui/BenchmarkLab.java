package quest.ui;

import static quest.ui.Ui.*;

import javafx.scene.Node;
import javafx.scene.control.*;
import javafx.scene.layout.*;

import quest.benchmark.Benchmarks;
import quest.benchmark.Benchmarks.*;

import java.util.*;

final class BenchmarkLab {
    private final VBox body = new VBox(16);
    private final ComboBox<Integer> repeats = new ComboBox<>(), seed = new ComboBox<>();
    private final ComboBox<String> statistic = new ComboBox<>();
    private List<Row> rows = List.of();
    private List<Lookup> lookups = List.of();
    private int trials, runSeed;
    private String page = "Overview";

    BenchmarkLab() {
        repeats.getItems().addAll(1, 3, 5, 7, 9, 15);
        repeats.setValue(5);
        repeats.setAccessibleText("Measured runs");
        seed.getItems().addAll(27, 51, 91, 2026);
        seed.setValue(27);
        seed.setAccessibleText("Base seed");
        statistic.getItems().addAll("Median", "Minimum", "Maximum", "Standard deviation");
        statistic.setValue("Median");
        statistic.setId("statistic");
        statistic.setAccessibleText("Timing statistic");
        statistic.setOnAction(e -> view());
    }

    Node view() {
        var bar =
                row(
                        label("Measured runs", "muted"),
                        repeats,
                        label("Base seed", "muted"),
                        seed,
                        spring(),
                        label("2 warm-ups per operation", "muted"));
        bar.getChildren().add(button("Run benchmark", "primary", () -> run(bar)));
        body.getChildren().setAll(bar);
        if (rows.isEmpty()) {
            var plan =
                    panel(
                            heading("Experiment matrix", "Local JVM wall time"),
                            line("Requests", "Qubits", "Masks", "Vector payload"));
            for (int q = 4; q <= 10; q += 2)
                plan.getChildren()
                        .add(line("" + (1 << q), "" + q, "" + (1 << q), (16L << q) + " bytes"));
            body.getChildren()
                    .addAll(
                            plan,
                            panel(
                                    heading("Independent lookup study", "Three consecutive seeds"),
                                    label(
                                            "4,096 and 16,384 keys   /   hits and misses   /   50%"
                                                + " and 80% hash load",
                                            "mono"),
                                    label(
                                            "Only the small graph prefixes above enter the"
                                                + " schedulers.",
                                            "muted")));
            return body;
        }
        var tabs = row();
        for (String name : List.of("Overview", "Timings", "Index study"))
            tabs.getChildren()
                    .add(
                            button(
                                    name,
                                    name.equals(page) ? "primary" : "quiet",
                                    () -> {
                                        page = name;
                                        view();
                                    }));
        tabs.getChildren()
                .addAll(
                        spring(),
                        label(
                                "Results   /   seed " + runSeed + "   /   " + trials + " runs",
                                "muted"));
        if (!page.equals("Overview")) tabs.getChildren().add(statistic);
        body.getChildren().add(tabs);
        switch (page) {
            case "Overview" -> overview();
            case "Timings" -> timings();
            default -> indices();
        }
        return body;
    }

    private void run(HBox bar) {
        int count = repeats.getValue(), base = seed.getValue();
        body.getChildren().setAll(bar);
        Job.start(
                bar,
                12,
                progress -> Benchmarks.report(count, base, progress),
                report -> {
                    trials = count;
                    runSeed = base;
                    rows = report.rows();
                    lookups = report.lookups();
                    page = "Overview";
                    view();
                },
                this::view);
    }

    private void overview() {
        var speed = panel(heading("Processing rate", "Requests / s"), new StackPane(rates()));
        var quality =
                panel(
                        heading("Approximation ratio", "Greedy   /   mean QAOA"),
                        new StackPane(ratios()));
        var scores =
                panel(
                        heading(
                                "Simulated QAOA",
                                "Seeds "
                                        + runSeed
                                        + "–"
                                        + (runSeed + 2)
                                        + "   /   depth 2   /   512 shots each"),
                        line(
                                "Qubits",
                                "Exact",
                                "Mean",
                                "Best",
                                "Ratio",
                                "Mean gap",
                                "Feasible",
                                "Opt. mass",
                                "Valid runs"));
        for (var r : rows) {
            var q = r.quality();
            scores.getChildren()
                    .add(
                            line(
                                    "" + r.qubits(),
                                    "" + q.optimum(),
                                    decimal(q.mean()),
                                    decimal(q.best()),
                                    q.valid() == 0 ? "—" : pct(q.ratio()),
                                    decimal(q.gap()),
                                    pct(q.feasible()),
                                    pct(q.optimalMass()),
                                    q.valid() + " / 3"));
        }
        body.getChildren()
                .addAll(
                        columns(speed, quality),
                        scores,
                        wrapped(
                                "Score statistics use runs with a feasible sample. Feasibility"
                                    + " counts shots. Optimal mass sums exact probabilities over"
                                    + " all optimal states, averaged across seeds."));
    }

    private String time(Stats stats, double units) {
        double value =
                switch (statistic.getValue()) {
                    case "Minimum" -> stats.min();
                    case "Maximum" -> stats.max();
                    case "Standard deviation" -> stats.deviation();
                    default -> stats.median();
                };
        return decimal(value / units);
    }

    private void timings() {
        var structures =
                panel(
                        heading("Lookup, FIFO and ledger", "ns per operation or queue pair"),
                        line(
                                "Requests",
                                "Hash hit",
                                "AVL hit",
                                "Array pair",
                                "Linked pair",
                                "Ledger"));
        var schedules =
                panel(
                        heading("Solver wall time", "µs per solve   /   common graph excluded"),
                        line("Qubits", "Greedy", "Exact", "QAOA", "Vector bytes"));
        for (var r : rows) {
            structures
                    .getChildren()
                    .add(
                            line(
                                    "" + r.size(),
                                    time(r.hash(), 1),
                                    time(r.avl(), 1),
                                    time(r.array(), 1),
                                    time(r.linked(), 1),
                                    time(r.ledger(), 1)));
            schedules
                    .getChildren()
                    .add(
                            line(
                                    "" + r.qubits(),
                                    time(r.greedy(), 1e3),
                                    time(r.exact(), 1e3),
                                    time(r.qaoa(), 1e3),
                                    "" + r.vectorBytes()));
        }
        body.getChildren()
                .addAll(
                        structures,
                        schedules,
                        wrapped(
                                "QAOA includes cost construction and pools three seeds. Vector"
                                    + " bytes estimate only amplitude payload. JVM memory use is"
                                    + " unmeasured."));
    }

    private void indices() {
        var study =
                panel(
                        heading(
                                "Lookup latency",
                                "ns per key   /   seeds " + runSeed + "–" + (runSeed + 2)),
                        line("Keys", "Load", "Query", "Hash", "AVL"));
        for (var r : lookups)
            study.getChildren()
                    .add(
                            line(
                                    "" + r.size(),
                                    r.load() + "%",
                                    r.hits() ? "Hit" : "Miss",
                                    time(r.hash(), 1),
                                    time(r.avl(), 1)));
        body.getChildren()
                .addAll(
                        study,
                        wrapped(
                                "Both indices receive the same shuffled queries. Load applies to"
                                    + " the hash table. Timings pool three seeds and exclude"
                                    + " construction. JVM warm-up, allocation and OS scheduling"
                                    + " affect the results."));
    }

    private String decimal(double value) {
        return Double.isFinite(value) ? String.format(Locale.ROOT, "%,.2f", value) : "—";
    }

    private HBox line(String... fields) {
        var box = row();
        for (String field : fields) {
            var value = label(field, "mono");
            value.setPrefWidth(880 / fields.length);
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
