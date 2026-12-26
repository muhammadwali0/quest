package quest.optimisation;

import quest.dsa.MaxHeap;

import java.util.Comparator;
import java.util.concurrent.CancellationException;

public final class Schedulers {
    private Schedulers() {}

    public record Result(int mask, int objective, int examined, int conflicts, long nanos) {
        public int gap(int optimum) {
            return optimum - objective;
        }

        public double ratio(int optimum) {
            return optimum == 0 ? 1 : objective / (double) optimum;
        }
    }

    public static Result greedy(Graph graph) {
        long start = System.nanoTime();
        var order =
                Comparator.<Integer>comparingInt(i -> graph.vertex(i).priority())
                        .thenComparing(
                                Comparator.<Integer>comparingLong(i -> graph.vertex(i).id())
                                        .reversed());
        var heap = new MaxHeap<>(graph.size(), order);
        for (int i = 0; i < graph.size(); i++) heap.insert(i);
        int selected = 0, conflicts = 0;
        while (heap.size() > 0) {
            int i = heap.extract();
            int shared = Integer.bitCount(graph.neighbours(i) & selected);
            if (shared == 0) selected |= 1 << i;
            else conflicts += shared;
        }
        return new Result(
                selected,
                graph.weight(selected),
                graph.size(),
                conflicts,
                System.nanoTime() - start);
    }

    public static Result exact(Graph graph) {
        long start = System.nanoTime();
        int best = 0, weight = 0, invalid = 0;
        for (int mask = 0; mask <= graph.all(); mask++) {
            if ((mask & 4095) == 0 && Thread.currentThread().isInterrupted())
                throw new CancellationException();
            if (!graph.independent(mask)) {
                invalid++;
                continue;
            }
            int score = graph.weight(mask);
            if (score > weight) {
                best = mask;
                weight = score;
            }
        }
        return new Result(best, weight, graph.all() + 1, invalid, System.nanoTime() - start);
    }
}
