package quest;

import static org.junit.jupiter.api.Assertions.*;

import org.junit.jupiter.api.Test;

import quest.benchmark.Benchmarks;
import quest.finance.Workload;
import quest.optimisation.*;
import quest.quantum.Qaoa;

import java.util.*;

class BenchmarksTest {
    @Test
    void normalisedPopulationStatistics() {
        var times = Benchmarks.Stats.of(List.of(10., 2., 6.), 2);
        assertEquals(1, times.min());
        assertEquals(3, times.median());
        assertEquals(5, times.max());
        assertEquals(Math.sqrt(8.0 / 3), times.deviation(), 1e-12);
        assertEquals(2.5, Benchmarks.Stats.of(List.of(2., 3.), 1).median());
        assertEquals(0, Benchmarks.Stats.of(List.of(8.), 1).deviation());
        assertThrows(IllegalArgumentException.class, () -> Benchmarks.Stats.of(List.of(), 1));
    }

    @Test
    void compareDifferentSearchSeedsOnOneGraph() {
        var progress = new ArrayList<Integer>();
        var report = Benchmarks.report(1, 27, progress::add);
        assertEquals(12, progress.getLast());
        assertEquals(8, report.lookups().size());
        for (int size : List.of(4096, 16384))
            for (int load : List.of(50, 80))
                for (boolean hit : List.of(true, false)) {
                    var item =
                            report.lookups().stream()
                                    .filter(
                                            r ->
                                                    r.size() == size
                                                            && r.load() == load
                                                            && r.hits() == hit)
                                    .findFirst()
                                    .orElseThrow();
                    for (var stats : List.of(item.hash(), item.avl())) {
                        assertTrue(
                                stats.min() > 0
                                        && stats.min() <= stats.median()
                                        && stats.median() <= stats.max());
                        assertTrue(stats.deviation() >= 0);
                    }
                }
        var graph = new Graph(new Workload(27).generate(8));
        var measured = report.rows().get(2).quality();
        int optimum = Schedulers.exact(graph).objective();
        int invalid = 0;
        double mass = 0;
        var scores = new IntSummaryStatistics();
        for (long seed = 27; seed <= 29; seed++) {
            var result = new Qaoa(graph).run(2, 512, seed, i -> {});
            scores.accept(graph.weight(result.candidate().orElseThrow()));
            invalid += result.invalid();
            mass += result.optimalMass(optimum);
        }
        assertEquals(optimum, measured.optimum());
        assertEquals(3, measured.valid());
        assertEquals(scores.getAverage(), measured.mean());
        assertEquals(scores.getMax(), measured.best());
        assertEquals(scores.getAverage() / optimum, measured.ratio(), 1e-12);
        assertEquals(optimum - scores.getAverage(), measured.gap(), 1e-12);
        assertEquals(1 - invalid / (3. * 512), measured.feasible(), 1e-12);
        assertEquals(mass / 3, measured.optimalMass(), 1e-12);
    }

    @Test
    void cancellationPreventsFurtherMeasurements() {
        var progress = new ArrayList<Integer>();
        try {
            assertThrows(
                    java.util.concurrent.CancellationException.class,
                    () ->
                            Benchmarks.report(
                                    1,
                                    27,
                                    i -> {
                                        progress.add(i);
                                        Thread.currentThread().interrupt();
                                    }));
            assertEquals(List.of(1), progress);
        } finally {
            Thread.interrupted();
        }
    }

    @Test
    void measuredRows() {
        var progress = new ArrayList<Integer>();
        var rows = Benchmarks.run(1, 27, progress::add);
        assertEquals(List.of(1, 2, 3, 4), progress);
        assertEquals(16384, rows.getLast().vectorBytes());
        for (var row : rows) {
            assertTrue(row.greedyRatio() > 0 && row.greedyRatio() <= 1);
            assertTrue(
                    Double.isNaN(row.qaoaRatio()) || row.qaoaRatio() >= 0 && row.qaoaRatio() <= 1);
            assertTrue(row.transfersPerSecond() > 0);
            assertTrue(row.hashNs() >= 0 && row.avlNs() >= 0);
            assertTrue(row.qaoaNs() > 0);
        }
        assertThrows(IllegalArgumentException.class, () -> Benchmarks.run(2, 27, i -> {}));
    }
}
