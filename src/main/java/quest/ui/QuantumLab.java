package quest.ui;

import static quest.ui.Ui.*;

import javafx.scene.Node;
import javafx.scene.control.*;
import javafx.scene.layout.*;

import quest.optimisation.*;
import quest.quantum.*;

import java.util.*;
import java.util.function.*;

final class QuantumLab {
    private final Playground playground = new Playground();
    private final VBox modes = new VBox(12);
    private boolean editing;

    Node page() {
        var tabs = row(mode("Settlement Optimisation", false), mode("Circuit Playground", true));
        modes.getChildren().setAll(tabs, editing ? playground.view() : view());
        return modes;
    }

    private Button mode(String title, boolean editor) {
        return button(
                title,
                editing == editor ? "primary" : "quiet",
                () -> {
                    Job.cancel();
                    editing = editor;
                    page();
                });
    }

    private record Comparison(
            Schedulers.Result greedy, Schedulers.Result exact, Qaoa.Result quantum) {}

    private final VBox body = new VBox(15);
    private final Session session;
    private final ComboBox<Integer> size = new ComboBox<>();
    private final ComboBox<Integer> depth = choice(2, 1, 2, 3, 4),
            shots = choice(512, 128, 512, 2048, 8192);
    private final ComboBox<Integer> seed = choice(27, 27, 51, 91, 2026);
    private Graph snapshot, problem;
    private Comparison result;
    private int inspected;
    private boolean updating;

    QuantumLab(Session session) {
        this.session = session;
        size.setId("qubits");
        depth.setId("depth");
        shots.setId("shots");
        seed.setId("seed");
        for (var input : List.of(size, depth, shots, seed))
            input.valueProperty()
                    .addListener(
                            (obs, old, value) -> {
                                if (!updating && value != null) {
                                    result = null;
                                    view();
                                }
                            });
    }

    private ComboBox<Integer> choice(int initial, Integer... values) {
        var box = new ComboBox<Integer>();
        box.getItems().addAll(values);
        box.setValue(initial);
        return box;
    }

    Node view() {
        var current = session.ledger.graph();
        if (snapshot != current) {
            updating = true;
            snapshot = current;
            result = null;
            size.getItems().clear();
            for (int n = 1; n <= Math.min(Cost.LIMIT, current.size()); n++) size.getItems().add(n);
            size.setValue(Math.min(current.size(), Cost.LIMIT));
            updating = false;
        }
        if (current.size() == 0) {
            var incoming = session.ledger.incoming();
            body.getChildren()
                    .setAll(
                            panel(
                                    heading("Quantum circuit simulator", "Local state vector"),
                                    label(
                                            "Use pending transfers as qubits. Each measured bit"
                                                    + " selects one transfer.",
                                            "muted"),
                                    button(
                                            incoming.isEmpty()
                                                    ? "Generate transfers"
                                                    : "Process queue",
                                            "primary",
                                            () -> {
                                                if (incoming.isEmpty()) session.generate();
                                                else session.process(incoming.size());
                                                view();
                                            })));
            return body;
        }
        problem = new Graph(snapshot.vertices().subList(0, size.getValue()));
        var controls =
                row(
                        label("Qubits", "muted"),
                        size,
                        label("Depth", "muted"),
                        depth,
                        label("Shots", "muted"),
                        shots,
                        label("Seed", "muted"),
                        seed,
                        spring());
        controls.getChildren().add(button("Run QAOA", "primary", () -> run(controls)));
        body.getChildren().setAll(controls);
        if (result != null) render();
        else {
            body.getChildren()
                    .add(
                            panel(
                                    heading("Circuit input", "First n pending transfers"),
                                    label(
                                            "The search evaluates 96 angle sets. Cost evolution"
                                                    + " uses shared-account penalties.",
                                            "muted"),
                                    mapping(problem)));
        }
        return body;
    }

    private Node mapping(Graph graph) {
        var inputs = new VBox(12);
        inputs.setId("mapping");
        for (int i = 0; i < graph.size(); i++) {
            var t = graph.vertex(i);
            inputs.getChildren()
                    .add(
                            row(
                                    label("q" + i, "violet"),
                                    label("T" + t.id(), "cyan"),
                                    label(t.from() + "  →  " + t.to(), "mono"),
                                    spring(),
                                    label(
                                            "priority "
                                                    + t.priority()
                                                    + "    /    degree "
                                                    + Integer.bitCount(graph.neighbours(i)),
                                            "muted")));
        }
        return inputs;
    }

    private int runSeed;

    private void run(HBox controls) {
        int p = depth.getValue(), count = shots.getValue();
        int randomSeed = seed.getValue();
        runSeed = randomSeed;
        var input = problem;
        result = null;
        body.getChildren().setAll(controls);
        Job.start(
                controls,
                Qaoa.TRIALS,
                progress ->
                        new Comparison(
                                Schedulers.greedy(input),
                                Schedulers.exact(input),
                                new Qaoa(input).run(p, count, randomSeed, progress)),
                comparison -> {
                    result = comparison;
                    inspected = result.quantum.candidate().orElse(0);
                    view();
                },
                () -> {
                    view();
                });
    }

    private void render() {
        var g = result.greedy;
        var q = result.quantum;
        var origin = snapshot;
        var executed = result;

        var e = result.exact;
        int n = problem.size();
        var circuit =
                panel(
                        heading(
                                "Executed circuit",
                                "n "
                                        + n
                                        + "   /   p "
                                        + q.layers().size()
                                        + "   /   seed "
                                        + runSeed),
                        new StackPane(Circuits.wires(problem, q)),
                        label(
                                "H   Hadamard      C   diagonal cost      RX   mixer      M  "
                                        + " readout",
                                "muted"));
        circuit.setPrefWidth(600);
        var search =
                panel(
                        heading(
                                "Best expectation",
                                String.format(Locale.ROOT, "%.3f", q.trace().getLast())),
                        new StackPane(Circuits.trace(q.trace())),
                        label("γ   cost       β   mixer      /   radians", "muted"));
        int layer = 0;
        for (var angles : q.layers())
            search.getChildren()
                    .add(
                            label(
                                    String.format(
                                            Locale.ROOT,
                                            "L%d    γ % .4f    β % .4f",
                                            ++layer,
                                            angles.gamma(),
                                            angles.beta()),
                                    "violet"));
        search.setPrefWidth(345);
        var distribution =
                panel(
                        heading(
                                "Basis probabilities",
                                "Top "
                                        + Math.min(8, q.states().size())
                                        + "   /   "
                                        + q.states().size()),
                        new StackPane(
                                Circuits.distribution(
                                        q,
                                        n,
                                        i -> {
                                            inspected = i;
                                            view();
                                        })));
        distribution
                .getChildren()
                .add(
                        row(
                                label("Feasible", "cyan"),
                                label("Conflict", "amber"),
                                spring(),
                                label("Scaled to peak   ·   × observed count", "muted")));
        distribution.setPrefWidth(610);
        var inspect = inspection(q, n);
        inspect.setPrefWidth(340);
        var compare =
                panel(
                        heading(
                                "Settlement comparison",
                                "Elapsed time   /   " + e.examined() + " exact candidates"),
                        score("Greedy", g.mask(), g.nanos()),
                        score("Exact", e.mask(), e.nanos()),
                        score("QAOA", q.candidate().orElse(-1), q.nanos()),
                        wrapped(
                                "QAOA   /   "
                                        + q.invalid()
                                        + " invalid of "
                                        + q.shots()
                                        + " shots    ·    feasible "
                                        + pct(q.feasibility())
                                        + "    ·    optimal probability "
                                        + pct(q.optimalMass(e.objective()))),
                        label(
                                "Greedy and exact return valid batches deterministically. All"
                                        + " circuit timings are for simulation.",
                                "muted"));
        if (q.candidate().orElse(0) > 0)
            compare.getChildren()
                    .add(
                            button(
                                    "Settle sampled batch",
                                    "primary",
                                    () -> {
                                        if (executed == result && origin == session.ledger.graph())
                                            session.settle(origin, q.candidate().getAsInt());
                                        view();
                                    }));
        body.getChildren()
                .addAll(columns(circuit, search), columns(distribution, inspect), compare);
    }

    private VBox inspection(Qaoa.Result q, int n) {
        var b = q.states().get(inspected);
        var field = new TextField(bits(inspected, n));
        field.setPrefWidth(120);
        field.setAccessibleText("Basis bitstring, q0 on right");
        var error = label("q0 is the rightmost bit", "muted");
        Runnable inspect =
                () -> {
                    if (field.getText().matches("[01]{" + n + "}")) {
                        inspected = Integer.parseInt(field.getText(), 2);
                        view();
                    } else error.setText("Enter " + n + " binary digits");
                };
        field.setOnAction(e -> inspect.run());
        return panel(
                heading("State inspector", b.feasible() ? "Feasible" : "Conflict"),
                row(field, button("Inspect", "secondary", inspect)),
                error,
                label(
                        String.format(Locale.ROOT, "α  %.5f %+.5fi", b.real(), b.imaginary()),
                        "violet"),
                label("P  " + pct(b.probability()) + "    /    " + b.count() + " shots", "cyan"),
                label(
                        "Cost  " + b.cost() + "    /    penalty " + new Cost(problem).penalty(),
                        "mono"),
                wrapped(
                        b.feasible()
                                ? b.mask() == 0 ? "Empty batch" : ids(problem.batch(b.mask()))
                                : "Invalid selection   /   account lock"));
    }

    private Node score(String name, int mask, long nanos) {
        var title = label(name, "heading");
        title.setPrefWidth(85);
        if (mask < 0) return row(title, label("No feasible sample", "amber"));
        int weight = problem.weight(mask), opt = result.exact.objective();
        return row(
                title,
                label(bits(mask, problem.size()), "violet"),
                label(ids(problem.batch(mask)), "mono"),
                spring(),
                label(
                        "Score "
                                + weight
                                + "    "
                                + pct(weight / (double) opt)
                                + "    gap "
                                + (opt - weight),
                        "cyan"),
                label(String.format(Locale.ROOT, "%10.3f ms", nanos / 1e6), "mono"));
    }
}
