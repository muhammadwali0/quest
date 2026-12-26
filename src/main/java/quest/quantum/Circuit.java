package quest.quantum;

import java.util.*;

public final class Circuit {
    public enum Gate {
        H,
        X,
        Z,
        CNOT,
        RX,
        RZ
    }

    public record Step(Gate gate, int target, int control, double radians) {
        private void apply(State state) {
            switch (gate) {
                case H -> state.h(target);
                case X -> state.x(target);
                case Z -> state.z(target);
                case CNOT -> state.cnot(control, target);
                case RX -> state.rx(target, radians);
                case RZ -> state.rz(target, radians);
            }
        }
    }

    private final List<Step> steps = new ArrayList<>();
    private final int wires;
    private int basis;

    public Circuit(int wires, int basis) {
        if (wires < 1 || wires > 4 || basis < 0 || basis >= (1 << wires))
            throw new IllegalArgumentException("Invalid starting state");
        this.wires = wires;
        this.basis = basis;
    }

    public int wires() {
        return wires;
    }

    public int basis() {
        return basis;
    }

    public void flipInput(int wire) {
        basis ^= 1 << Objects.checkIndex(wire, wires);
    }

    public List<Step> steps() {
        return List.copyOf(steps);
    }

    public void append(Gate gate, int target, int control, double angle) {
        if (steps.size() == 12)
            throw new IllegalStateException("Twelve gates reached. Undo or reset.");
        var step = new Step(gate, target, control, angle);
        Objects.requireNonNull(gate);
        Objects.checkIndex(target, wires);
        if (!Double.isFinite(angle)) throw new IllegalArgumentException("Non-finite angle");
        if (gate == Gate.CNOT && Objects.checkIndex(control, wires) == target)
            throw new IllegalArgumentException("Choose different control and target wires.");
        steps.add(step);
    }

    public void undo() {
        if (!steps.isEmpty()) steps.removeLast();
    }

    public void reset() {
        steps.clear();
    }

    public State execute() {
        var state = new State(wires, basis);
        for (var step : steps) step.apply(state);
        return state;
    }

    public static Circuit example(String name) {
        int n =
                switch (name) {
                    case "Bell" -> 2;
                    case "GHZ" -> 3;
                    case "Interference", "Superposition" -> 1;
                    default -> throw new IllegalArgumentException("Unknown circuit");
                };
        var c = new Circuit(n, 0);
        c.append(Gate.H, 0, 0, 0);
        if (name.equals("Interference")) {
            c.append(Gate.Z, 0, 0, 0);
            c.append(Gate.H, 0, 0, 0);
        }
        for (int i = 1; i < n; i++) c.append(Gate.CNOT, i, i - 1, 0);
        return c;
    }
}
