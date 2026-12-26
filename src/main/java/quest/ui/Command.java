package quest.ui;

import static quest.ui.Ui.*;

import javafx.animation.TranslateTransition;
import javafx.geometry.*;
import javafx.scene.Node;
import javafx.scene.control.*;
import javafx.scene.layout.*;
import javafx.scene.shape.*;
import javafx.util.Duration;

import quest.finance.Workload;
import quest.model.Transfer;
import quest.optimisation.*;

import java.util.*;

final class Command {
    private final Session session;
    private final VBox body = new VBox(16);
    private long selected = 1;
    private final Map<Long, Transfer.Status> visible = new HashMap<>();

    Command(Session session) {
        this.session = session;
    }

    private Button action(String text, String style, boolean disabled, Runnable run) {
        var button =
                button(
                        text,
                        style,
                        () -> {
                            run.run();
                            view();
                            reveal(body.getChildren().get(1));
                        });
        button.setDisable(disabled);
        return button;
    }

    Node view() {
        var graph = session.ledger.graph();
        var queue = session.ledger.incoming();
        var all = new ArrayList<>(graph.vertices());
        all.addAll(queue);
        all.addAll(session.ledger.recentHistory(12));
        var focus = all.stream().filter(t -> t.id() == selected).findFirst().orElse(all.getFirst());
        var detail = details(focus);
        var center = columns(stream(all, focus), detail);
        detail.setMaxWidth(400);
        body.getChildren()
                .setAll(
                        controls(graph, queue.size()),
                        metrics(graph, queue.size()),
                        center,
                        accounts());
        return body;
    }

    private HBox controls(Graph graph, int incoming) {
        return row(
                button("New transfer", "secondary", this::compose),
                action("+  Generate", "secondary", session.room() == 0, session::generate),
                action("Review one", "secondary", incoming == 0, () -> session.process(1)),
                action("Process queue", "primary", incoming == 0, () -> session.process(incoming)),
                action(
                        "Settle greedy",
                        "secondary",
                        graph.size() == 0,
                        () -> session.settle(graph, Schedulers.greedy(graph).mask())),
                spring(),
                action(
                        "Reset",
                        "quiet",
                        false,
                        () -> {
                            selected = 1;
                            visible.clear();
                            session.reset();
                        }));
    }

    private ComboBox<String> account(String title, int index) {
        var box = new ComboBox<String>();
        for (int i = 0; i < Workload.ACCOUNTS; i++) box.getItems().add(Workload.name(i));
        box.getSelectionModel().select(index);
        box.setMaxWidth(Double.MAX_VALUE);
        box.setAccessibleText(title);
        box.setId(title.toLowerCase(Locale.ROOT));
        return box;
    }

    private void compose() {
        var dialog = new Dialog<ButtonType>();
        dialog.initOwner(body.getScene().getWindow());
        dialog.setTitle("QUEST   /   New transfer");
        var pane = dialog.getDialogPane();
        pane.getStylesheets().addAll(body.getScene().getStylesheets());
        var from = account("Sender", 0);
        var to = account("Receiver", 1);
        var amount = new TextField("25.50");
        amount.setId("amount");
        amount.setAccessibleText("Amount in synthetic units");
        var priority = new TextField("5");
        priority.setId("priority");
        priority.setAccessibleText("Priority from 1 to 100");
        var fields =
                new VBox(
                        14,
                        columns(
                                new VBox(6, label("Sender", "muted"), from),
                                new VBox(6, label("Receiver", "muted"), to)),
                        columns(
                                new VBox(6, label("Amount", "muted"), amount),
                                new VBox(6, label("Priority   /   1–100", "muted"), priority)));
        var preset = new CheckBox("Replace session with greedy example");
        preset.setId("preset");
        fields.disableProperty().bind(preset.selectedProperty());
        var message = label("", "amber");
        Runnable balance =
                () ->
                        message.setText(
                                preset.isSelected()
                                        ? "Balances and history will reset"
                                        : "Available   "
                                                + money(session.ledger.balance(from.getValue())));
        balance.run();
        from.setOnAction(e -> balance.run());
        pane.setContent(
                panel(
                        heading("New transfer", "Synthetic units"),
                        fields,
                        new Separator(),
                        preset,
                        label(
                                "A priority 9 transfer blocks two compatible transfers of 6 each.",
                                "muted"),
                        message));
        var send = new ButtonType("Queue transfer", ButtonBar.ButtonData.OK_DONE);
        pane.getButtonTypes().addAll(ButtonType.CANCEL, send);
        var submit = (Button) pane.lookupButton(send);
        submit.getStyleClass().add("primary");
        preset.setOnAction(
                e -> {
                    submit.setText(preset.isSelected() ? "Start example" : "Queue transfer");
                    balance.run();
                });
        submit.addEventFilter(
                javafx.event.ActionEvent.ACTION,
                e -> {
                    try {
                        if (preset.isSelected()) {
                            session.counterexample();
                            visible.clear();
                            selected = 1;
                        } else
                            selected =
                                    session.submit(
                                            from.getValue(),
                                            to.getValue(),
                                            amount.getText().strip(),
                                            priority.getText().strip());
                        view();
                    } catch (IllegalArgumentException | IllegalStateException ex) {
                        e.consume();
                        message.setText(ex.getMessage());
                    }
                });
        dialog.show();
    }

    private HBox metrics(Graph graph, int incoming) {
        int terminal = session.ledger.terminalCount();
        long alerts = graph.vertices().stream().filter(t -> t.risk() >= .5).count();
        var metrics =
                columns(
                        metric("Incoming", incoming + "", "linked queue"),
                        metric("Pending", graph.size() + "", alerts + " flagged"),
                        metric("Settled batches", "" + session.batches, terminal + " terminal"),
                        metric(
                                "Review rate",
                                session.reviewRate == 0
                                        ? "—"
                                        : String.format(Locale.ROOT, "%,.0f", session.reviewRate),
                                "requests / s"),
                        metric(
                                "Mean latency",
                                session.latency == 0
                                        ? "—"
                                        : String.format(Locale.ROOT, "%.2f", session.latency),
                                "µs / review"));
        metrics.getStyleClass().add("metrics");
        return metrics;
    }

    private VBox stream(List<Transfer> all, Transfer focus) {
        var previous = Map.copyOf(visible);
        visible.clear();
        var table = new VBox(2);
        table.getChildren()
                .add(line("ID", "Route", "Amount", "Weight", "Risk", "Status", "eyebrow"));
        for (var t : all) {
            String status =
                    switch (t.status()) {
                        case INCOMING -> "Incoming";
                        case PENDING -> "Pending";
                        case REJECTED -> "Rejected";
                        case SETTLED -> "Settled";
                    };
            var entry =
                    line(
                            "T" + t.id(),
                            t.from() + "  →  " + t.to(),
                            money(t.cents()),
                            "" + t.priority(),
                            t.status() == Transfer.Status.INCOMING ? "—" : pct(t.risk()),
                            status,
                            t.risk() >= .5 ? "amber" : "mono");
            entry.getStyleClass().add(t == focus ? "picked" : "entry");
            entry.setFocusTraversable(true);
            Runnable choose =
                    () -> {
                        selected = t.id();
                        view();
                    };
            entry.setOnMouseClicked(e -> choose.run());
            entry.setOnKeyPressed(
                    e -> {
                        if (e.getCode() == javafx.scene.input.KeyCode.ENTER) choose.run();
                    });
            table.getChildren().add(entry);
            visible.put(t.id(), t.status());
            if (!previous.isEmpty() && previous.get(t.id()) != t.status()) {
                var move = new TranslateTransition(Duration.millis(230), entry);
                move.setFromX(-10);
                move.setToX(0);
                move.play();
                reveal(entry);
            }
        }
        var stream =
                panel(
                        row(
                                label("Transfer stream", "heading"),
                                spring(),
                                label(session.event, "cyan")),
                        table);
        stream.setPrefWidth(640);
        return stream;
    }

    private VBox details(Transfer focus) {
        var detail =
                panel(
                        heading("T" + focus.id(), focus.status().name()),
                        label(focus.from() + "   →   " + focus.to(), "heading"),
                        label(money(focus.cents()) + "   /   P" + focus.priority(), "cyan"),
                        label(
                                "Simulation time    +" + focus.time().getEpochSecond() + " s",
                                "muted"));
        var m = session.model.metrics();
        var model =
                panel(
                        heading("Anomaly model", "Synthetic"),
                        label("Experimental logistic regression", "muted"),
                        gauge("Accuracy", m.accuracy()),
                        gauge("Precision", m.precision()),
                        gauge("Recall", m.recall()),
                        label(
                                "TP " + m.tp() + "    FP " + m.fp() + "    TN " + m.tn() + "    FN "
                                        + m.fn(),
                                "mono"));
        var side = new VBox(16, detail, model);
        side.setPrefWidth(305);
        return side;
    }

    private HBox accounts() {
        var accounts = panel(heading("Account balances", "Synthetic units"));
        var grid = new TilePane(25, 13);
        grid.setPrefColumns(3);
        for (int i = 0; i < Workload.ACCOUNTS; i++) {
            String name = Workload.name(i);
            grid.getChildren()
                    .add(
                            row(
                                    label(name, "muted"),
                                    label(money(session.ledger.balance(name)), "mono")));
        }
        accounts.getChildren().add(grid);
        accounts.setPrefWidth(620);
        var log = panel(heading("Settlement log", "Recent"));
        log.setPrefWidth(310);
        if (session.log.isEmpty())
            log.getChildren().add(label("No settlement or rejection yet", "muted"));
        session.log.reversed().stream()
                .limit(6)
                .forEach(text -> log.getChildren().add(wrapped(text)));
        return columns(accounts, log);
    }

    private HBox line(
            String id,
            String route,
            String amount,
            String weight,
            String risk,
            String status,
            String style) {
        var row =
                row(
                        label(id, "muted"),
                        label(route, "mono"),
                        spring(),
                        label(amount, "mono"),
                        label(weight, "mono"),
                        label(risk, style),
                        label(status, style));
        int[] widths = {45, 163, 0, 84, 55, 62, 78};
        for (int i = 0; i < widths.length; i++)
            if (widths[i] > 0) ((Region) row.getChildren().get(i)).setPrefWidth(widths[i]);
        row.setPadding(new Insets(9, 10, 9, 10));
        return row;
    }

    private VBox metric(String title, String value, String unit) {
        var number = label(value, "number");
        if (title.equals("Pending")) number.setTextFill(CYAN);
        var box = new VBox(5, label(title, "muted"), number, label(unit, "muted"));
        box.setPrefWidth(160);
        return box;
    }

    private HBox gauge(String name, double value) {
        var bar = new StackPane(new Rectangle(100, 5, GRID), new Rectangle(100 * value, 5, CYAN));
        bar.setAlignment(Pos.CENTER_LEFT);
        return row(label(name, "muted"), spring(), bar, label(pct(value), "mono"));
    }
}
