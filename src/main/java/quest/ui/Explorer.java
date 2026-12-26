package quest.ui;

import static quest.ui.Ui.*;

import javafx.scene.Node;
import javafx.scene.control.*;
import javafx.scene.layout.*;

import quest.dsa.*;

import java.util.*;

final class Explorer {
    private static final String[] NAMES = {"Hash table", "Linked queue", "Max heap", "AVL tree"};
    private static final String[][] ACTIONS = {
        {"Insert", "Search", "Delete"},
        {"Enqueue", "Dequeue"},
        {"Insert", "Extract max"},
        {"Insert", "Search", "In-order"}
    };
    private static final String[] COST = {
        "O(1) expected · O(n) worst",
        "O(1) both ends",
        "O(log n) updates",
        "O(log n) updates · O(n) traversal"
    };

    private record Frame(String title, Plot drawing) {}

    private final List<Frame> frames = new ArrayList<>();
    private final Set<Integer> path = new LinkedHashSet<>();
    private final VBox body = new VBox(14);
    private final StackPane display = new StackPane();
    private final TextField input = new TextField("36");
    private final Playback playback = new Playback();
    private final Label action = label("", "cyan"), result = label("", "muted");
    private Index<Integer> table;
    private Line<Integer> queue;
    private MaxHeap<Integer> heap;
    private Avl<Integer> tree;
    private int tab;

    Explorer() {
        input.setPrefWidth(85);
        input.setId("key");
        input.setAccessibleText("Integer key 1 to 999");
        input.setOnAction(e -> operate(ACTIONS[tab][0]));
        reset();
    }

    private void reset() {
        table = new Index<>(11);
        queue = new Line<>();
        heap = new MaxHeap<>(15, Integer::compare);
        tree = new Avl<>();
        for (int v : new int[] {12, 24, 7, 41, 65, 18, 49}) {
            table.put("" + v, v);
            queue.enqueue(v);
            heap.insert(v);
            tree.insert(v);
        }
        table.traceTo(this::capture);
        queue.traceTo(this::capture);
        heap.traceTo(this::capture);
        tree.traceTo(this::capture);
        input.setText("36");
    }

    Node view() {
        playback.clear();
        frames.clear();
        path.clear();
        var tabs = row();
        for (int i = 0; i < NAMES.length; i++) {
            int index = i;
            tabs.getChildren()
                    .add(
                            button(
                                    NAMES[i],
                                    i == tab ? "primary" : "quiet",
                                    () -> {
                                        tab = index;
                                        view();
                                    }));
        }
        tabs.getChildren()
                .addAll(
                        spring(),
                        button(
                                "Restore examples",
                                "secondary",
                                () -> {
                                    reset();
                                    view();
                                }));
        var controls = row(label("Key", "muted"), input);
        for (String op : ACTIONS[tab])
            controls.getChildren().add(button(op, "secondary", () -> operate(op)));
        controls.getChildren().addAll(spring(), label(COST[tab], "muted"));
        action.setText("Ready");
        result.setText("Choose an operation to record its steps");
        display.getChildren().setAll(draw(-1));
        body.getChildren()
                .setAll(
                        tabs,
                        panel(controls, row(action, spring(), result), display),
                        label(
                                "Isolated examples   /   integer keys 1–999   /   graph traversal"
                                        + " in Network Visualiser",
                                "muted"));
        return body;
    }

    private void operate(String op) {
        playback.clear();
        frames.clear();
        path.clear();
        String outcome;
        try {
            outcome =
                    switch (op) {
                        case "Dequeue" ->
                                queue.size() == 0
                                        ? "Queue empty"
                                        : "Head removed   " + queue.dequeue();
                        case "Extract max" ->
                                heap.size() == 0 ? "Heap empty" : "Maximum   " + heap.extract();
                        case "In-order" -> {
                            var values = new ArrayList<Integer>();
                            tree.visit(
                                    v -> {
                                        values.add(v);
                                        capture("Visit", v);
                                    });
                            yield values.toString();
                        }
                        default -> update(op, Integer.parseInt(input.getText().strip()));
                    };
        } catch (NumberFormatException ex) {
            outcome = "Enter an integer from 1 to 999";
        } catch (IllegalArgumentException | IllegalStateException ex) {
            outcome = ex.getMessage();
        }
        result.setText(outcome);
        capture(op + " complete", -1);
        if (!body.getChildren().contains(playback)) body.getChildren().set(2, playback);
        playback.start(
                frames.size(),
                i -> {
                    var frame = frames.get(i);
                    action.setText(frame.title);
                    display.getChildren().setAll(frame.drawing);
                    reveal(frame.drawing);
                });
    }

    private String update(String op, int value) {
        if (value < 1 || value > 999)
            throw new IllegalArgumentException("Enter an integer from 1 to 999");
        String key = "" + value;
        switch (op) {
            case "Delete" -> {
                return key + (table.remove(key) ? " removed" : " absent");
            }
            case "Search" -> {
                return key
                        + ((tab == 0 ? table.get(key) : tree.find(value)) == null
                                ? " absent"
                                : " found");
            }
            case "Enqueue" -> {
                if (queue.size() == 10) throw new IllegalStateException("Display limit 10");
                queue.enqueue(value);
            }
            default -> {
                if (tab == 0) table.put(key, value);
                if (tab == 2) heap.insert(value);
                if (tab == 3) {
                    if (tree.size() == 15) throw new IllegalStateException("Display limit 15");
                    int before = tree.rotations();
                    tree.insert(value);
                    return "Inserted "
                            + value
                            + "   /   "
                            + (tree.rotations() - before)
                            + " rotations";
                }
            }
        }
        return op + "   /   " + value;
    }

    // Freeze a small drawing at each synchronous event. Replay never calls a mutator.
    private void capture(String event, int focus) {
        if (focus >= 0) path.add(focus);
        frames.add(new Frame(event + (focus < 0 ? "" : "   ·   " + focus), draw(focus)));
    }

    private Plot draw(int focus) {
        var plot = new Plot(900, 368);
        int size;
        String detail =
                switch (tab) {
                    case 0 -> {
                        size = table.size();
                        yield slots(plot, focus);
                    }
                    case 1 -> {
                        size = queue.size();
                        yield links(plot, focus);
                    }
                    case 2 -> {
                        size = heap.size();
                        yield heap(plot, focus);
                    }
                    default -> {
                        var values = new ArrayList<Integer>();
                        tree.visit(values::add);
                        size = values.size();
                        tree(plot, tree.root(), values, 0, focus);
                        yield "Balance below each key    /    height "
                                + tree.root().height()
                                + "    /    rotations "
                                + tree.rotations();
                    }
                };
        if (size == 0) plot.text("Empty structure", 450, 160, MUTED);
        plot.text(size + " entries    /    " + detail, 450, 353, MUTED);
        return plot;
    }

    private javafx.scene.paint.Color colour(int key, int focus) {
        return key == focus ? AMBER : path.contains(key) ? CYAN : PURPLE;
    }

    private String slots(Plot p, int focus) {
        for (int i = 0; i < table.capacity(); i++) {
            int x = 50 + i * 80;
            p.text(String.format("%02d", i), x, 106, MUTED);
            String key = table.key(i);
            p.block(
                    key != null ? key : table.deleted(i) ? "×" : "–",
                    x,
                    162,
                    62,
                    66,
                    colour(i, focus));
            if (path.contains(i)) p.text("•", x, 220, CYAN);
        }
        return "Probes "
                + path
                + "    /    cumulative collisions "
                + table.collisions()
                + "    /    × tombstone";
    }

    private String links(Plot p, int focus) {
        int[] index = {0};
        queue.visit(
                v -> {
                    int i = index[0]++, x = 54 + 88 * i;
                    p.block(v.toString(), x, 165, 60, 52, colour(i, focus));
                    if (i > 0) p.text("→", x - 44, 164, MUTED);
                    if (i == 0) p.text("HEAD", x, 110, CYAN);
                    if (i == queue.size() - 1) p.text("TAIL", x, 220, CYAN);
                });
        if (focus == queue.size() && queue.size() > 0)
            p.block("+", 54 + 88 * focus, 165, 60, 52, AMBER);
        return "First in, first out    /    display limit 10";
    }

    private String heap(Plot p, int focus) {
        for (int i = 1; i < heap.size(); i++) {
            int parent = (i - 1) / 2;
            p.line(heapX(parent), heapY(parent), heapX(i), heapY(i), GRID.brighter());
        }
        for (int i = 0; i < heap.size(); i++) {
            p.node(heap.at(i).toString(), heapX(i), heapY(i), colour(i, focus));
            p.text("[" + i + "]", heapX(i), heapY(i) + 33, MUTED);
        }
        return "Array indices below priorities    /    root " + Objects.toString(heap.peek(), "—");
    }

    private int level(int i) {
        return 31 - Integer.numberOfLeadingZeros(i + 1);
    }

    private double heapX(int i) {
        int first = 1 << level(i);
        return (i + 1.5 - first) * 900 / first;
    }

    private int heapY(int i) {
        return 35 + 86 * level(i);
    }

    private void tree(Plot p, Avl.Node<Integer> node, List<Integer> values, int depth, int focus) {
        double step = 900.0 / values.size();
        double x = (values.indexOf(node.value()) + .5) * step, y = 26 + 54 * depth;
        for (var child : Arrays.asList(node.left(), node.right()))
            if (child != null) {
                var end = (values.indexOf(child.value()) + .5) * step;
                p.line(x, y, end, y + 54, GRID.brighter());
                tree(p, child, values, depth + 1, focus);
            }
        p.node(node.value().toString(), x, y, colour(node.value(), focus));
        p.text("" + node.balance(), x, y + 31, MUTED);
    }
}
