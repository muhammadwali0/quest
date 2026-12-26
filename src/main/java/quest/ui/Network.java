package quest.ui;

import static quest.ui.Ui.*;

import javafx.scene.Node;
import javafx.scene.control.*;
import javafx.scene.layout.*;
import javafx.scene.shape.Circle;

import quest.model.Transfer;
import quest.optimisation.*;

import java.util.*;

final class Network {
    private final Session session;
    private final VBox body = new VBox(16);
    private final Playback playback = new Playback();
    private final StackPane diagram = new StackPane();
    private final Label route = wrapped("");
    private Graph graph;
    private Schedulers.Result greedy, exact;
    private boolean previous;
    private int focus, mask;
    private String algorithm;
    private List<Integer> traversal = List.of();

    Network(Session session) {
        this.session = session;
        route.setPrefWidth(300);
    }

    Node view() {
        var live = session.ledger.graph();
        previous = live.size() == 0 && session.previous != null;
        return load();
    }

    private Node load() {
        var live = session.ledger.graph();
        if (live.size() == 0 && !previous) {
            var queue = session.ledger.incoming();
            body.getChildren()
                    .setAll(
                            panel(
                                    heading("Conflict graph", "No pending transfers"),
                                    label(
                                            "Process incoming transfers to inspect account locks.",
                                            "muted"),
                                    button(
                                            queue.isEmpty()
                                                    ? "Generate transfers"
                                                    : "Process queue",
                                            "primary",
                                            () -> {
                                                if (queue.isEmpty()) session.generate();
                                                else session.process(queue.size());
                                                load();
                                            })));
            return body;
        }
        graph = previous ? session.previous : live;
        greedy = Schedulers.greedy(graph);
        exact = null;
        focus = 0;
        mask = previous ? session.lastMask : greedy.mask();
        algorithm = previous ? "Settled" : "Greedy";
        draw();
        return body;
    }

    private HBox controls() {
        var bar = row();
        var items = bar.getChildren();
        if (previous) items.add(button("Live queue", "secondary", () -> switchGraph(false)));
        else {
            items.add(
                    button(
                            "Greedy",
                            algorithm.equals("Greedy") ? "primary" : "secondary",
                            () -> choose("Greedy", greedy)));
            items.add(
                    button(
                            "Exact",
                            algorithm.equals("Exact") ? "primary" : "secondary",
                            () -> solve(bar)));
            if (session.previous != null)
                items.add(button("Last batch", "quiet", () -> switchGraph(true)));
        }
        items.addAll(
                spring(),
                button("BFS", "secondary", () -> traverse(false)),
                button("DFS", "secondary", () -> traverse(true)));
        if (!previous)
            items.add(
                    button(
                            "Settle selection",
                            "primary",
                            () -> {
                                session.settle(graph, mask);
                                switchGraph(true);
                            }));
        return bar;
    }

    private void switchGraph(boolean past) {
        previous = past;
        load();
    }

    private void choose(String name, Schedulers.Result result) {
        mask = result.mask();
        algorithm = name;
        draw();
    }

    private void solve(HBox bar) {
        var snapshot = graph;
        playback.clear();
        playback.setDisable(true);
        diagram.setDisable(true);
        Job.start(
                bar,
                1,
                progress -> Schedulers.exact(snapshot),
                result -> {
                    if (snapshot != session.ledger.graph()) {
                        view();
                        return;
                    }
                    exact = result;
                    choose("Exact", result);
                },
                this::draw);
    }

    private String names(List<Integer> indices) {
        return indices.isEmpty() ? "—" : ids(indices.stream().map(graph::vertex).toList());
    }

    private void traverse(boolean depthFirst) {
        var states = new ArrayList<List<Integer>>();
        var order = depthFirst ? graph.dfs(focus, states::add) : graph.bfs(focus, states::add);
        if (!body.getChildren().contains(playback)) body.getChildren().add(1, playback);
        playback.start(
                order.size(),
                frame -> {
                    traversal = order.subList(0, frame + 1);
                    route.setText(
                            (depthFirst ? "DFS" : "BFS")
                                    + "    /    current T"
                                    + graph.vertex(order.get(frame)).id()
                                    + "\nVisited    "
                                    + names(traversal)
                                    + "\n"
                                    + (depthFirst ? "Call path" : "Queue")
                                    + "    "
                                    + names(states.get(frame)));
                    var plot = new Plot(550, 424);
                    drawGraph(plot);
                    diagram.getChildren().setAll(plot);
                });
    }

    private int drawGraph(Plot plot) {
        int edges = 0;
        for (int i = 0; i < graph.size(); i++)
            for (int j = 0; j < i; j++)
                if (graph.adjacent(i, j)) {
                    edges++;
                    plot.line(
                            x(i),
                            y(i),
                            x(j),
                            y(j),
                            i == focus || j == focus ? AMBER : GRID.brighter());
                }
        for (int i = 0; i < graph.size(); i++) {
            int index = i;
            var t = graph.vertex(i);
            boolean chosen = (mask & (1 << i)) != 0;
            var node =
                    button(
                            "T" + t.id(),
                            "vertex",
                            () -> {
                                focus = index;
                                traversal = List.of();
                                draw();
                            });
            node.setPrefSize(48, 48);
            node.setMinSize(48, 48);
            node.setMaxSize(48, 48);
            node.relocate(x(i) - 24, y(i) - 24);
            node.getStyleClass().add(chosen ? previous ? "completed" : "chosen" : "deferred");
            node.setTooltip(new Tooltip(t.from() + " → " + t.to() + "   /   P" + t.priority()));
            plot.getChildren().add(node);
            if (i == (traversal.isEmpty() ? focus : traversal.getLast())) {
                var ring = new Circle(x(i), y(i), 29, javafx.scene.paint.Color.TRANSPARENT);
                ring.setStroke(AMBER);
                ring.setMouseTransparent(true);
                plot.getChildren().add(ring);
            }
            if (t.risk() >= .5) plot.getChildren().add(new Circle(x(i) + 18, y(i) - 17, 5, AMBER));
            if (traversal.contains(i))
                plot.block(
                        "" + (1 + traversal.indexOf(i)),
                        x(i) * .77 + 63.25,
                        y(i) * .77 + 48.76,
                        22,
                        20,
                        CYAN);
        }
        return edges;
    }

    private VBox inspector() {
        var selected = graph.vertex(focus);
        var inspector =
                panel(
                        heading("T" + selected.id(), "Priority " + selected.priority()),
                        label(selected.from() + "   →   " + selected.to(), "heading"),
                        label(
                                money(selected.cents()) + "    /    risk " + pct(selected.risk()),
                                selected.risk() >= .5 ? "amber" : "mono"),
                        label("SHARED ACCOUNTS", "eyebrow"));
        var locks = new FlowPane(10, 7);
        for (int i = 0; i < graph.size(); i++)
            if (graph.adjacent(i, focus)) {
                var other = graph.vertex(i);
                String shared =
                        (other.touches(selected.from()) ? selected.from() : "")
                                + (other.touches(selected.to()) ? " " + selected.to() : "");
                locks.getChildren().add(label("T" + other.id() + " · " + shared, "amber"));
            }
        if (locks.getChildren().isEmpty()) locks.getChildren().add(label("No conflicts", "muted"));
        inspector.getChildren().add(locks);
        return inspector;
    }

    private VBox summary() {
        var summary =
                panel(
                        heading(algorithm, "Score " + graph.weight(mask)),
                        label("Selected   /   " + Integer.bitCount(mask), "cyan"),
                        wrapped(Ui.ids(graph.batch(mask))),
                        label(previous ? "Outside batch" : "Deferred", "muted"),
                        wrapped(idsOutside()),
                        label(
                                "Greedy "
                                        + greedy.objective()
                                        + "   /   "
                                        + greedy.conflicts()
                                        + " clashes avoided",
                                "muted"));
        if (exact != null)
            summary.getChildren()
                    .addAll(
                            label(
                                    "Exact "
                                            + exact.objective()
                                            + "   /   "
                                            + exact.examined()
                                            + " candidates",
                                    "muted"),
                            label("Greedy ratio " + pct(greedy.ratio(exact.objective())), "cyan"));
        return summary;
    }

    private void draw() {
        playback.clear();
        playback.setDisable(false);
        diagram.setDisable(false);
        traversal = List.of();
        var controls = controls();
        var plot = new Plot(550, 424);
        int edges = drawGraph(plot);
        diagram.getChildren().setAll(plot);
        var right = new VBox(16, route, inspector(), summary());
        right.setPrefWidth(340);
        var left =
                panel(
                        heading(
                                "Account locks",
                                graph.size() + " transfers   /   " + edges + " edges"),
                        diagram,
                        row(
                                label(
                                        previous ? "● Completed" : "● Selected",
                                        previous ? "violet" : "cyan"),
                                label(previous ? "○ Outside batch" : "○ Deferred", "muted"),
                                label("● Risk ≥ 50%   /   Incident edge", "amber")));
        left.setPrefWidth(610);
        route.setText("Select a transfer, then traverse its connected component.");
        body.getChildren().setAll(controls, columns(left, right));
        reveal(plot);
    }

    private String idsOutside() {
        var others = new ArrayList<Transfer>();
        for (int i = 0; i < graph.size(); i++)
            if ((mask & (1 << i)) == 0) others.add(graph.vertex(i));
        return others.isEmpty() ? "—" : ids(others);
    }

    private double angle(int i) {
        return 2 * Math.PI * i / graph.size() - Math.PI / 2;
    }

    private double x(int i) {
        return 275 + 231 * Math.cos(angle(i));
    }

    private double y(int i) {
        return 212 + 177 * Math.sin(angle(i));
    }
}
