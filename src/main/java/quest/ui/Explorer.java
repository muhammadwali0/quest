package quest.ui;

import static quest.ui.Ui.*;

import javafx.scene.Node;
import javafx.scene.control.*;
import javafx.scene.layout.*;

import quest.dsa.*;

import java.util.*;

final class Explorer {
    private final VBox body = new VBox(16);
    private final TextField input = new TextField("36");
    private final List<Integer> probes = new ArrayList<>();
    private Index<Integer> table;
    private Line<Integer> queue;
    private MaxHeap<Integer> heap;
    private Avl<Integer> tree;
    private int tab, highlight = -1;
    private String message;
    private static final String[] NAMES = {"Hash table", "Linked queue", "Max heap", "AVL tree"};

    Explorer() {
        input.setPrefWidth(90);
        input.setAccessibleText("Integer key from 1 to 999");
        reset();
    }

    private void reset() {
        table = new Index<>(11);
        queue = new Line<>();
        heap = new MaxHeap<>(15, Integer::compare);
        tree = new Avl<>();
        for (int v : new int[] {12, 24, 7, 41, 65, 18, 49}) {
            table.put(key(v), v);
            queue.enqueue(v);
            heap.insert(v);
            tree.insert(v);
        }
        trace(24);
        highlight = 24;
        message = "Initial keys loaded";
    }

    private String key(int v) {
        return Integer.toString(v);
    }

    private void trace(int v) {
        probes.clear();
        table.locate(key(v), probes::add);
    }

    private void operate(String operation) {
        try {
            if (operation.equals("Dequeue") || operation.equals("Extract max")) {
                Integer value = tab == 1 ? queue.dequeue() : heap.extract();
                message = value == null ? "Already empty" : operation + "   /   " + value;
                highlight =
                        tab == 1
                                ? Objects.requireNonNullElse(queue.peek(), -1)
                                : Objects.requireNonNullElse(heap.peek(), -1);
            } else if (operation.equals("In-order")) {
                var values = new ArrayList<Integer>();
                tree.visit(values::add);
                message = values.toString();
            } else {
                int value = Integer.parseInt(input.getText().strip());
                if (value < 1 || value > 999)
                    throw new IllegalArgumentException("Enter an integer from 1 to 999");
                highlight = value;
                message = operation + "   /   " + value;
                int rotations = tree.rotations();
                switch (tab) {
                    case 0 -> {
                        trace(value);
                        switch (operation) {
                            case "Insert" -> table.put(key(value), value);
                            case "Delete" ->
                                    message +=
                                            table.remove(key(value)) ? "   removed" : "   absent";
                            default ->
                                    message +=
                                            table.get(key(value)) == null
                                                    ? "   absent"
                                                    : "   found";
                        }
                    }
                    case 1 -> {
                        if (queue.size() == 10)
                            throw new IllegalStateException("Display limit reached");
                        queue.enqueue(value);
                    }
                    case 2 -> heap.insert(value);
                    case 3 -> {
                        if (operation.equals("Search"))
                            message += tree.find(value) == null ? "   absent" : "   found";
                        else {
                            if (tree.size() == 15)
                                throw new IllegalStateException("Display limit reached");
                            tree.insert(value);
                            message += "   /   rotations " + (tree.rotations() - rotations);
                        }
                    }
                }
            }
        } catch (NumberFormatException e) {
            message = "Enter an integer from 1 to 999";
        } catch (IllegalArgumentException | IllegalStateException e) {
            message = e.getMessage();
        }
        view();
    }

    Node view() {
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
                                        message = "Ready";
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
        String[][] operations = {
            {"Insert", "Search", "Delete"},
            {"Enqueue", "Dequeue"},
            {"Insert", "Extract max"},
            {"Insert", "Search", "In-order"}
        };
        for (String op : operations[tab])
            controls.getChildren().add(button(op, "secondary", () -> operate(op)));
        String[] complexity = {
            "O(1) expected   ·   O(n) worst",
            "O(1) at both ends",
            "O(log n) updates",
            "O(log n) insert & search   ·   O(n) traversal"
        };
        controls.getChildren().addAll(spring(), label(complexity[tab], "muted"));
        var plot = new Plot(900, 345);
        String detail;
        switch (tab) {
            case 0 -> {
                for (int i = 0; i < table.capacity(); i++) {
                    double x = 50 + i * 80;
                    plot.text(String.format("%02d", i), x, 107, MUTED);
                    String key = table.key(i);
                    plot.block(
                            key != null ? key : table.deleted(i) ? "×" : "–",
                            x,
                            162,
                            62,
                            66,
                            table.deleted(i)
                                    ? AMBER
                                    : probes.contains(i) ? CYAN : key == null ? GRID : PURPLE);
                    if (probes.contains(i)) plot.text("#" + (probes.indexOf(i) + 1), x, 225, CYAN);
                }
                detail =
                        "Probe order   "
                                + probes
                                + "     /     cumulative insertion collisions   "
                                + table.collisions()
                                + "     /     × tombstone";
            }
            case 1 -> {
                int[] i = {0};
                queue.visit(
                        v -> {
                            int index = i[0]++;
                            int x = 54 + 88 * index;
                            plot.block(
                                    v.toString(), x, 165, 60, 52, v == highlight ? CYAN : PURPLE);
                            if (index > 0) plot.text("→", x - 44, 164, MUTED);
                            if (index == 0) plot.text("HEAD", x, 110, CYAN);
                            if (index == queue.size() - 1) plot.text("TAIL", x, 220, CYAN);
                        });
                detail = "First in, first out    /    display limit 10";
            }
            case 2 -> {
                for (int i = 0; i < heap.size(); i++) {
                    if (i > 0)
                        plot.line(heapX((i - 1) / 2), heapY((i - 1) / 2), heapX(i), heapY(i), GRID);
                }
                for (int i = 0; i < heap.size(); i++) {
                    plot.node(
                            heap.at(i).toString(),
                            heapX(i),
                            heapY(i),
                            heap.at(i) == highlight ? CYAN : PURPLE);
                    plot.text("[" + i + "]", heapX(i), heapY(i) + 34, MUTED);
                }
                detail =
                        "Array index below each priority    /    maximum "
                                + Objects.toString(heap.peek(), "—");
            }
            default -> {
                var values = new ArrayList<Integer>();
                tree.visit(values::add);
                drawTree(plot, tree.root(), values, 0);
                detail =
                        "Balance factor below each key    /    rotations "
                                + tree.rotations()
                                + "    /    height "
                                + tree.root().height();
            }
        }
        int[] sizes = {table.size(), queue.size(), heap.size(), tree.size()};
        if (sizes[tab] == 0) plot.text("Empty structure", 450, 160, MUTED);
        body.getChildren()
                .setAll(
                        tabs,
                        panel(
                                controls,
                                heading(NAMES[tab], sizes[tab] + " entries"),
                                new StackPane(plot),
                                label(detail, "muted"),
                                label(message, "cyan")),
                        label(
                                "Isolated examples   /   integer keys 1–999   /   graph traversal"
                                        + " in Network Visualiser",
                                "muted"));
        reveal(plot);
        return body;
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

    private void drawTree(Plot plot, Avl.Node<Integer> node, List<Integer> values, int depth) {
        double step = 900.0 / values.size();
        double x = (values.indexOf(node.value()) + .5) * step, y = 28 + 68 * depth;
        for (var child : Arrays.asList(node.left(), node.right()))
            if (child != null) {
                double end = (values.indexOf(child.value()) + .5) * step;
                plot.line(x, y, end, y + 68, GRID);
                drawTree(plot, child, values, depth + 1);
            }
        plot.node(node.value().toString(), x, y, node.value() == highlight ? CYAN : PURPLE);
        plot.text("" + node.balance(), x, y + 33, MUTED);
    }
}
