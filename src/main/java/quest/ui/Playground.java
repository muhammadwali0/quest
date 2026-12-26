package quest.ui;

import static quest.ui.Ui.*;

import javafx.scene.Node;
import javafx.scene.control.*;
import javafx.scene.layout.*;
import javafx.scene.shape.Circle;

import quest.quantum.*;
import quest.quantum.Circuit.Gate;

import java.util.*;

final class Playground {
    private final VBox body = new VBox(12);
    private final Label status = label("", "amber");
    private final TextField angle = new TextField("1.570796");
    private Circuit circuit;
    private State state;
    private int target, control, shots;
    private int[] counts;
    private Random random;

    Playground() {
        angle.setPrefWidth(94);
        angle.setAccessibleText("Rotation in radians");
        angle.setTooltip(new Tooltip("RX and RZ use this angle in radians"));
        load(Circuit.example("Bell"));
    }

    private void load(Circuit next) {
        circuit = next;
        target = 0;
        control = next.wires() - 1;
        execute();
    }

    private void execute() {
        state = circuit.execute();
        counts = new int[state.size()];
        shots = 0;
        random = new Random(27);
        draw();
    }

    private void sample() {
        for (int i = 0; i < 512; i++) counts[state.sample(random)]++;
        shots += 512;
        draw();
    }

    private void append(Gate gate) {
        try {
            double radians =
                    gate == Gate.RX || gate == Gate.RZ ? Double.parseDouble(angle.getText()) : 0;
            if (!Double.isFinite(radians)) throw new NumberFormatException();
            circuit.append(gate, target, control, radians);
            state = null;
            draw();
        } catch (NumberFormatException e) {
            status.setText("Enter a finite angle in radians.");
        } catch (IllegalArgumentException | IllegalStateException e) {
            status.setText(e.getMessage());
        }
    }

    Node view() {
        return body;
    }

    private void draw() {
        int n = circuit.wires();
        var wires = tabs(n - 1, i -> load(new Circuit(i + 1, 0)), "1", "2", "3", "4");
        var setup = row(label("Wires", "muted"), wires);
        setup.getChildren().add(spring());
        for (String name : List.of("Superposition", "Bell", "Interference", "GHZ"))
            setup.getChildren().add(button(name, "secondary", () -> load(Circuit.example(name))));
        var destination =
                button(
                        "Target q" + target,
                        "secondary",
                        () -> {
                            target = (target + 1) % n;
                            draw();
                        });
        var source =
                button(
                        "Control q" + control,
                        "secondary",
                        () -> {
                            control = (control + 1) % n;
                            draw();
                        });
        destination.setDisable(n == 1);
        source.setDisable(n == 1);
        hint(destination, "Cycle the target wire for the next gate");
        hint(source, "Cycle the control wire for the next CNOT");
        var edit = row(destination, source, label("θ rad", "muted"), angle, spring());
        for (var gate : Gate.values()) {
            var add = button(gate.name(), "secondary", () -> append(gate));
            add.setDisable(gate == Gate.CNOT && n == 1);
            hint(
                    add,
                    switch (gate) {
                        case H -> "Hadamard";
                        case X, Z -> "Pauli-" + gate;
                        case CNOT -> "Controlled X from q" + control + " to q" + target;
                        case RX, RZ -> "Rotate around " + gate.name().charAt(1) + " by θ radians";
                    });
            edit.getChildren().add(add);
        }
        var undo =
                button(
                        "Undo",
                        "quiet",
                        () -> {
                            circuit.undo();
                            state = null;
                            draw();
                        });
        undo.setDisable(circuit.steps().isEmpty());
        var sample = button("Sample 512", "secondary", this::sample);
        sample.setDisable(state == null);
        hint(sample, "Accumulate 512 new shots from the prepared state");
        status.setText(state == null ? "Edits pending. Execute to update the state." : "");
        var actions =
                row(
                        button("Execute", "primary", this::execute),
                        sample,
                        undo,
                        button(
                                "Reset circuit",
                                "quiet",
                                () -> {
                                    circuit.reset();
                                    execute();
                                }),
                        spring(),
                        status);
        body.getChildren().setAll(setup, panel(edit, new StackPane(wires()), actions));
        body.getChildren()
                .add(
                        label(
                                "Click an input bit to flip it. Gates run left to right. q0 is the"
                                        + " rightmost bit. Sampling repeats preparation without"
                                        + " collapse.",
                                "muted"));
        if (state != null)
            body.getChildren()
                    .add(
                            panel(
                                    heading(
                                            "State vector",
                                            String.format(
                                                    Locale.ROOT,
                                                    "Σ |α|²  %.9f    /    %,d shots",
                                                    state.normSquared(),
                                                    shots)),
                                    new StackPane(histogram())));
    }

    private int y(int q) {
        return 24 + 42 * q;
    }

    private Plot wires() {
        var plot = new Plot(910, 42 * circuit.wires() + 6);
        for (int i = 0; i < circuit.wires(); i++) {
            int q = i;
            plot.text("q" + i, 14, y(i), target == i ? CYAN : MUTED);
            plot.line(84, y(i), 900, y(i), target == i ? CYAN : GRID.brighter());
            var bit =
                    button(
                            "|" + ((circuit.basis() >> i) & 1) + "⟩",
                            "quiet",
                            () -> {
                                circuit.flipInput(q);
                                execute();
                            });
            bit.setTooltip(new Tooltip("Flip initial bit q" + i + " and execute again"));
            bit.relocate(30, y(i) - 18);
            plot.getChildren().add(bit);
        }
        int x = 114;
        for (var step : circuit.steps()) {
            int y = y(step.target());
            if (step.gate() == Gate.CNOT) {
                plot.line(x, y(step.control()), x, y, PURPLE);
                plot.getChildren().add(new Circle(x, y(step.control()), 5, PURPLE));
            }
            var gate =
                    plot.block(
                            step.gate() == Gate.CNOT ? "⊕" : step.gate().name(),
                            x,
                            y,
                            44,
                            28,
                            step.gate() == Gate.H ? CYAN : PURPLE);
            String hint = step.gate() + " on q" + step.target();
            if (step.gate() == Gate.CNOT) hint += "   /   control q" + step.control();
            if (step.gate() == Gate.RX || step.gate() == Gate.RZ)
                hint += "   θ = " + step.radians() + " rad";
            gate.setCursor(javafx.scene.Cursor.HAND);
            gate.setOnMouseClicked(
                    e -> {
                        target = step.target();
                        draw();
                    });
            Tooltip.install(gate, new Tooltip(hint));
            x += 66;
        }
        return plot;
    }

    private Plot histogram() {
        var plot = new Plot(910, 32 + state.size() * 27);
        plot.text("Basis", 42, 10, MUTED);
        plot.text("Complex amplitude", 196, 10, MUTED);
        plot.text("Probability", 468, 10, CYAN);
        plot.text("Observed frequency", 754, 10, PURPLE);
        for (int i = 0; i < state.size(); i++) {
            int y = 39 + i * 27;
            plot.text(bits(i, circuit.wires()), 42, y, CYAN);
            plot.text(
                    String.format(Locale.ROOT, "% .5f %+.5fi", state.real(i), state.imaginary(i)),
                    196,
                    y,
                    MUTED);
            double p = state.probability(i);
            plot.getChildren()
                    .addAll(
                            rect(314, y - 5, 214, 10, GRID),
                            rect(314, y - 5, 214 * p, 10, CYAN),
                            rect(625, y - 5, 190, 10, GRID),
                            rect(625, y - 5, 190.0 * counts[i] / Math.max(1, shots), 10, PURPLE));
            plot.text(pct(p), 569, y, CYAN);
            plot.text(shots == 0 ? "—" : counts[i] + "×", 860, y, PURPLE);
        }
        return plot;
    }
}
