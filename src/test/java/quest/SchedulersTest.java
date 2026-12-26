package quest;

import static org.junit.jupiter.api.Assertions.*;

import static quest.GraphTest.tx;
import static quest.optimisation.Schedulers.*;

import org.junit.jupiter.api.Test;

import quest.finance.Workload;
import quest.optimisation.Graph;

import java.util.*;

class SchedulersTest {
    @Test
    void greedyTrap() {
        var g = new Graph(List.of(tx(1, "A", "B", 9), tx(2, "B", "C", 6), tx(3, "A", "D", 6)));
        var result = greedy(g);
        assertEquals(1, result.mask());
        assertEquals(2, result.conflicts());
        assertEquals(0.75, result.ratio(12));
        assertEquals(3, result.gap(12));
        assertEquals(6, exact(g).mask());
        assertEquals(12, exact(g).objective());
        assertEquals(8, exact(g).examined());
    }

    @Test
    void ties() {
        var g = new Graph(List.of(tx(7, "A", "B", 5), tx(2, "A", "D", 5)));
        assertEquals(2, greedy(g).mask());
        assertEquals(1, exact(g).mask());
        assertEquals(1, greedy(new Graph(List.of())).ratio(0));
    }

    @Test
    void generatedReference() {
        for (int seed = 0; seed < 40; seed++) {
            var g = new Graph(new Workload(seed).generate(9));
            var opt = exact(g);
            var approx = greedy(g);
            assertTrue(g.independent(approx.mask()));
            assertTrue(g.independent(opt.mask()));
            assertTrue(approx.ratio(opt.objective()) <= 1);
            int best = 0;
            for (int mask = 0; mask < 512; mask++) {
                var used = new HashSet<String>();
                int priority = 0;
                for (int i = 0; i < 9; i++)
                    if ((mask & (1 << i)) != 0) {
                        var t = g.vertex(i);
                        if (!used.add(t.from()) || !used.add(t.to())) {
                            priority = -1;
                            break;
                        }
                        priority += t.priority();
                    }
                best = Math.max(best, priority);
            }
            assertEquals(best, opt.objective());
        }
    }
}
