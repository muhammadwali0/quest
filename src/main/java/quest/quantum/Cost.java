package quest.quantum;

import quest.model.Transfer;
import quest.optimisation.Graph;

public final class Cost {
    public static final int LIMIT = 10;
    private final int[] scores;
    private final int penalty;

    public Cost(Graph graph) {
        if (graph.size() < 1 || graph.size() > LIMIT)
            throw new IllegalArgumentException("QAOA requires 1–10 vertices");
        penalty = penaltyFor(graph);
        scores = new int[graph.all() + 1];
        for (int mask = 1; mask < scores.length; mask++) {
            int i = Integer.numberOfTrailingZeros(mask);
            int rest = mask & (mask - 1);
            int conflicts = Integer.bitCount(rest & graph.neighbours(i));
            scores[mask] = scores[rest] + graph.vertex(i).priority() - penalty * conflicts;
        }
    }

    public static int penaltyFor(Graph graph) {
        return 1 + graph.vertices().stream().mapToInt(Transfer::priority).max().orElseThrow();
    }

    public int penalty() {
        return penalty;
    }

    public int score(int basis) {
        return scores[basis];
    }

    public double expectation(State state) {
        if (state.size() != scores.length) throw new IllegalArgumentException("Dimension mismatch");
        double sum = 0;
        for (int i = 0; i < scores.length; i++) sum += scores[i] * state.probability(i);
        return sum;
    }

    public void evolve(State state, double gamma) {
        if (state.size() != scores.length
                || !Double.isFinite(gamma)
                || Math.abs(gamma) > 2 * Math.PI)
            throw new IllegalArgumentException("Invalid cost evolution");
        for (int i = 0; i < scores.length; i++) state.phase(i, -gamma * scores[i]);
    }
}
