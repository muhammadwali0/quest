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
    private static final int SEEDS = 3;

    public record Stats(double median, double min, double max, double deviation) {
        public static Stats of(List<Double> timings, int units) {
            if (timings.isEmpty() || units <= 0)
                throw new IllegalArgumentException("Missing observations or units");
            double[] sorted = timings.stream().mapToDouble(t -> t / units).sorted().toArray();
            int n = sorted.length;
            double mean = Arrays.stream(sorted).average().orElseThrow();
            double variance = 0;
            for (double t : sorted) variance += (t - mean) * (t - mean);
            return new Stats(
                    (sorted[n / 2] + sorted[(n - 1) / 2]) / 2,
                    sorted[0],
                    sorted[n - 1],
                    Math.sqrt(variance / n));
        }
    }

    public record Quality(
            int optimum, int valid, double mean, double best, double feasible, double optimalMass) {
        public double ratio() {
            return mean / optimum;
        }

        public double gap() {
            return optimum - mean;
        }
    }

    public record Lookup(int size, int load, boolean hits, Stats hash, Stats avl) {}

    public record Report(List<Row> rows, List<Lookup> lookups) {}

    public record Row(
            int size,
            Stats hash,
            Stats avl,
            Stats array,
            Stats linked,
            Stats ledger,
            int qubits,
            Stats greedy,
            Stats exact,
            Stats qaoa,
            double greedyRatio,
            Quality quality) {
        public long vectorBytes() {
            return 16L << qubits;
        }

        public double transfersPerSecond() {
            return 1e9 / ledger.median;
        }

        public double hashNs() {
            return hash.median;
        }

        public double avlNs() {
            return avl.median;
        }

        public double arrayNs() {
            return array.median;
        }

        public double linkedNs() {
            return linked.median;
        }

        public long greedyNs() {
            return (long) greedy.median;
        }

        public long exactNs() {
            return (long) exact.median;
        }

        public long qaoaNs() {
            return (long) qaoa.median;
        }

        public double qaoaRatio() {
            return quality.ratio();
        }
    }

    private static volatile long checksum;

    private static void time(int repeats, LongSupplier operation, List<Double> samples) {
        for (int i = -2; i < repeats; i++) {
            if (Thread.currentThread().isInterrupted()) throw new CancellationException();
            long start = System.nanoTime();
            long value = operation.getAsLong();
            long elapsed = System.nanoTime() - start;
            checksum = value;
            if (i >= 0) samples.add((double) elapsed);
        }
    }

    private static Stats measure(int repeats, int units, LongSupplier operation) {
        var times = new ArrayList<Double>();
        time(repeats, operation, times);
        return Stats.of(times, units);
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
        var hash = measure(repeats, size, () -> search(keys, table::get));
        var avl = measure(repeats, size, () -> search(keys, tree::find));
        var array =
                measure(
                        repeats,
                        size,
                        () -> {
                            var queue = new ArrayDeque<Transfer>(size);
                            for (var t : workload) queue.addLast(t);
                            long sum = 0;
                            while (!queue.isEmpty()) sum += queue.removeFirst().id();
                            return sum;
                        });
        var linked =
                measure(
                        repeats,
                        size,
                        () -> {
                            var queue = new Line<Transfer>();
                            for (var t : workload) queue.enqueue(t);
                            long sum = 0;
                            while (queue.size() > 0) sum += queue.dequeue().id();
                            return sum;
                        });
        var ledger = measure(repeats, size, () -> process(workload, model));
        var graph = new Graph(workload.subList(0, q));
        var greedy = measure(repeats, 1, () -> Schedulers.greedy(graph).objective());
        var exact = measure(repeats, 1, () -> Schedulers.exact(graph).objective());
        int optimum = Schedulers.exact(graph).objective();
        var times = new ArrayList<Double>();
        var results = new Qaoa.Result[SEEDS];
        for (int i = 0; i < SEEDS; i++) {
            int index = i;
            time(
                    repeats,
                    () -> {
                        var result = new Qaoa(graph).run(2, 512, seed + index, step -> {});
                        results[index] = result;
                        return result.candidate().orElse(-1);
                    },
                    times);
        }
        return new Row(
                size,
                hash,
                avl,
                array,
                linked,
                ledger,
                q,
                greedy,
                exact,
                Stats.of(times, 1),
                Schedulers.greedy(graph).ratio(optimum),
                quality(graph, optimum, results));
    }

    private static Quality quality(Graph graph, int optimum, Qaoa.Result[] results) {
        var scores = new IntSummaryStatistics();
        double feasible = 0, mass = 0;
        for (var result : results) {
            result.candidate().ifPresent(mask -> scores.accept(graph.weight(mask)));
            feasible += result.feasibility();
            mass += result.optimalMass(optimum);
        }
        int valid = (int) scores.getCount();
        return new Quality(
                optimum,
                valid,
                valid == 0 ? Double.NaN : scores.getAverage(),
                valid == 0 ? Double.NaN : scores.getMax(),
                feasible / results.length,
                mass / results.length);
    }

    private static long search(String[] queries, Function<String, String> find) {
        long found = 0;
        for (String key : queries) if (find.apply(key) != null) found++;
        return found;
    }

    private static Lookup lookup(int size, int load, boolean hits, int repeats, long seed) {
        var hash = new ArrayList<Double>();
        var avl = new ArrayList<Double>();
        for (int i = 0; i < SEEDS; i++) {
            var random = new Random(seed + i);
            var table = new Index<String>(100 * size / load);
            var tree = new Avl<String>();
            var keys = new String[size];
            for (int k = 0; k < size; k++) {
                String key = Long.toHexString(random.nextLong()) + "/" + (2 * k);
                String miss = Long.toHexString(random.nextLong()) + "/" + (2 * k + 1);
                table.put(key, key);
                tree.insert(key);
                keys[k] = hits ? new String(key) : miss;
            }
            Collections.shuffle(Arrays.asList(keys), random);
            long expected = hits ? size : 0;
            if (search(keys, table::get) != expected || search(keys, tree::find) != expected)
                throw new IllegalStateException("Unexpected lookup count");
            time(repeats, () -> search(keys, table::get), hash);
            time(repeats, () -> search(keys, tree::find), avl);
        }
        return new Lookup(size, load, hits, Stats.of(hash, size), Stats.of(avl, size));
    }

    public static Report report(int repeats, long seed, IntConsumer progress) {
        var rows = run(repeats, seed, progress);
        var lookups = new ArrayList<Lookup>();
        for (int size : new int[] {4096, 16384})
            for (int load : new int[] {50, 80})
                for (boolean hits : new boolean[] {true, false}) {
                    lookups.add(lookup(size, load, hits, repeats, seed));
                    progress.accept(rows.size() + lookups.size());
                }
        return new Report(rows, List.copyOf(lookups));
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
        var data = report(5, 27, i -> {});
        data.rows.forEach(System.out::println);
        data.lookups.forEach(System.out::println);
    }
}
