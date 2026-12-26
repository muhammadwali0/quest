package quest.benchmark;

import quest.dsa.*;
import quest.finance.*;
import quest.model.Transfer;
import quest.optimisation.*;
import quest.quantum.*;
import quest.statistics.RiskModel;

import java.util.*;
import java.util.concurrent.CancellationException;
import java.util.function.*;

public final class Benchmarks {
    public record Row(
            int size,
            double hashNs,
            double avlNs,
            double arrayNs,
            double linkedNs,
            double transfersPerSecond,
            int qubits,
            long greedyNs,
            long exactNs,
            long qaoaNs,
            double greedyRatio,
            double qaoaRatio) {
        public long vectorBytes() {
            return 16L << qubits;
        }
    }

    private static volatile long checksum;

    private static long median(int repeats, LongSupplier operation) {
        long[] results = new long[repeats];
        for (int i = -2; i < repeats; i++) {
            if (Thread.currentThread().isInterrupted()) throw new CancellationException();
            long start = System.nanoTime();
            long value = operation.getAsLong();
            long elapsed = System.nanoTime() - start;
            checksum = value;
            if (i >= 0) results[i] = elapsed;
        }
        Arrays.sort(results);
        return results[repeats / 2];
    }

    public static List<Row> run(int repeats, long seed, IntConsumer progress) {
        if (repeats < 1 || repeats > 15 || repeats % 2 == 0)
            throw new IllegalArgumentException("Use odd repeats from 1 to 15");
        var model = new RiskModel(seed);
        var rows = new ArrayList<Row>();
        for (int q = 4; q <= 10; q += 2) {
            rows.add(measure(1 << q, q, repeats, seed, model));
            progress.accept(rows.size());
        }
        return List.copyOf(rows);
    }

    private static Row measure(int size, int q, int repeats, long seed, RiskModel model) {
        var workload = new Workload(seed).generate(size);
        String[] keys = new String[size];
        var table = new Index<String>(size * 2 + 1);
        var tree = new Avl<String>();
        for (int i = 0; i < size; i++) {
            keys[i] = "T" + workload.get(i).id();
            table.put(keys[i], keys[i]);
            tree.insert(keys[i]);
        }
        Collections.shuffle(Arrays.asList(keys), new Random(seed));
        double hash =
                median(
                                repeats,
                                () -> {
                                    long sum = 0;
                                    for (String key : keys) sum += table.get(key).length();
                                    return sum;
                                })
                        / (double) size;
        double avl =
                median(
                                repeats,
                                () -> {
                                    long sum = 0;
                                    for (String key : keys) sum += tree.find(key).length();
                                    return sum;
                                })
                        / (double) size;
        double array =
                median(
                                repeats,
                                () -> {
                                    var queue = new ArrayDeque<Transfer>(size);
                                    for (var t : workload) queue.addLast(t);
                                    long sum = 0;
                                    while (!queue.isEmpty()) sum += queue.removeFirst().id();
                                    return sum;
                                })
                        / (double) size;
        double linked =
                median(
                                repeats,
                                () -> {
                                    var queue = new Line<Transfer>();
                                    for (var t : workload) queue.enqueue(t);
                                    long sum = 0;
                                    while (queue.size() > 0) sum += queue.dequeue().id();
                                    return sum;
                                })
                        / (double) size;
        long ledgerNs = median(repeats, () -> process(workload, model));
        var graph = new Graph(workload.subList(0, q));
        long greedy = median(repeats, () -> Schedulers.greedy(graph).objective());
        long exact = median(repeats, () -> Schedulers.exact(graph).objective());
        int optimum = Schedulers.exact(graph).objective();
        var candidate = new int[1];
        long quantum =
                median(
                        repeats,
                        () -> {
                            var result = new Qaoa(graph).run(2, 512, seed, i -> {});
                            candidate[0] = result.candidate().orElse(-1);
                            return candidate[0];
                        });
        return new Row(
                size,
                hash,
                avl,
                array,
                linked,
                size * 1e9 / ledgerNs,
                q,
                greedy,
                exact,
                quantum,
                Schedulers.greedy(graph).ratio(optimum),
                candidate[0] < 0 ? Double.NaN : graph.weight(candidate[0]) / (double) optimum);
    }

    private static long process(List<Transfer> workload, RiskModel model) {
        var ledger = Workload.ledger(model);
        for (var t : workload) {
            ledger.submit(t);
            ledger.process();
            if (t.id() % 8 == 0) {
                Graph graph = ledger.graph();
                while (graph.size() > 0) {
                    ledger.settle(graph, Schedulers.greedy(graph).mask());
                    graph = ledger.graph();
                }
            }
        }
        return ledger.history().size();
    }

    public static void main(String[] args) {
        run(5, 27, i -> {}).forEach(System.out::println);
    }
}
