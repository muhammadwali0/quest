package quest;

import static org.junit.jupiter.api.Assertions.*;

import org.junit.jupiter.api.Test;

import quest.benchmark.Benchmarks;

import java.util.*;

class BenchmarksTest {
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
