package quest.quantum;

import quest.optimisation.Graph;

import java.util.*;
import java.util.concurrent.CancellationException;
import java.util.function.IntConsumer;

public final class Qaoa {
    public static final int TRIALS = 96;

    public record Layer(double gamma, double beta) {}

    public record Basis(
            int mask,
            int cost,
            double real,
            double imaginary,
            double probability,
            int count,
            boolean feasible) {}

    public record Result(
            List<Layer> layers,
            List<Double> trace,
            List<Basis> states,
            OptionalInt candidate,
            int invalid,
            int shots,
            long nanos) {
        public double feasibility() {
            return 1 - invalid / (double) shots;
        }

        public double optimalMass(int optimum) {
            return states.stream()
                    .filter(b -> b.feasible && b.cost == optimum)
                    .mapToDouble(Basis::probability)
                    .sum();
        }
    }

    private final Graph graph;
    private final Cost cost;

    public Qaoa(Graph graph) {
        this.graph = graph;
        cost = new Cost(graph);
    }

    State circuit(List<Layer> layers) {
        var state = new State(graph.size(), 0);
        for (int q = 0; q < graph.size(); q++) state.h(q);
        for (var layer : layers) {
            cost.evolve(state, layer.gamma);
            for (int q = 0; q < graph.size(); q++) state.rx(q, 2 * layer.beta);
        }
        return state;
    }

    public Result run(int depth, int shots, long seed, IntConsumer progress) {
        if (depth < 1 || depth > 4 || shots < 1 || shots > 8192)
            throw new IllegalArgumentException("Expected depth 1–4 and 1–8192 shots");
        long start = System.nanoTime();
        var rng = new Random(seed);
        List<Layer> best = List.of();
        double maximum = Double.NEGATIVE_INFINITY;
        var trace = new ArrayList<Double>();
        for (int trial = 0; trial < TRIALS; trial++) {
            if (Thread.currentThread().isInterrupted()) throw new CancellationException();
            var proposed = new ArrayList<Layer>();
            for (int i = 0; i < depth; i++) {
                // Start at uniform, explore globally, then narrow the search around the best
                // angles.
                if (trial == 0) proposed.add(new Layer(0, 0));
                else if (trial < TRIALS / 2)
                    proposed.add(
                            new Layer(
                                    rng.nextDouble(-Math.PI, Math.PI), rng.nextDouble(0, Math.PI)));
                else {
                    double radius = (TRIALS - trial) / (double) TRIALS;
                    var layer = best.get(i);
                    proposed.add(
                            new Layer(
                                    Math.IEEEremainder(
                                            layer.gamma
                                                    + radius * rng.nextGaussian() / cost.penalty(),
                                            2 * Math.PI),
                                    Math.IEEEremainder(
                                            layer.beta + radius * rng.nextGaussian(), Math.PI)));
                }
            }
            double score = cost.expectation(circuit(proposed));
            if (score > maximum) {
                best = proposed;
                maximum = score;
            }
            trace.add(maximum);
            progress.accept(trial + 1);
        }
        State state = circuit(best);
        if (Math.abs(state.normSquared() - 1) > 1e-9) throw new IllegalStateException("Norm drift");
        int[] counts = new int[state.size()];
        int invalid = 0;
        OptionalInt candidate = OptionalInt.empty();
        for (int shot = 0; shot < shots; shot++) {
            if (Thread.currentThread().isInterrupted()) throw new CancellationException();
            int mask = state.sample(rng);
            counts[mask]++;
            if (!graph.independent(mask)) invalid++;
            else if (candidate.isEmpty() || cost.score(mask) > cost.score(candidate.getAsInt()))
                candidate = OptionalInt.of(mask);
        }
        var states = new ArrayList<Basis>();
        for (int i = 0; i < state.size(); i++)
            states.add(
                    new Basis(
                            i,
                            cost.score(i),
                            state.real(i),
                            state.imaginary(i),
                            state.probability(i),
                            counts[i],
                            graph.independent(i)));
        return new Result(
                List.copyOf(best),
                List.copyOf(trace),
                List.copyOf(states),
                candidate,
                invalid,
                shots,
                System.nanoTime() - start);
    }
}
