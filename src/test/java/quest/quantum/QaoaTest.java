package quest.quantum;

import static org.junit.jupiter.api.Assertions.*;

import org.junit.jupiter.api.Test;

import quest.finance.Workload;
import quest.model.Transfer;
import quest.optimisation.*;

import java.time.Instant;
import java.util.*;
import java.util.concurrent.CancellationException;

class QaoaTest {
    private static final double EPS = 1e-10;

    Transfer tx(int i) {
        return new Transfer(i, "A", "B" + i, 100, Instant.EPOCH, i, 0, Transfer.Status.PENDING);
    }

    @Test
    void signsAndMixer() {
        var g = new Graph(List.of(tx(1), tx(2)));
        var cost = new Cost(g);
        assertEquals(3, cost.penalty());
        assertEquals(0, cost.score(3));
        assertEquals(2, cost.score(2));
        var s = new State(2, 1);
        cost.evolve(s, Math.PI / 2);
        assertEquals(-1, s.imaginary(1), EPS);
        assertEquals(1, cost.expectation(s), EPS);
        var single = new Qaoa(new Graph(List.of(tx(1))));
        var mixed = single.circuit(List.of(new Qaoa.Layer(Math.PI / 2, Math.PI / 4)));
        assertEquals(1, mixed.probability(1), EPS);
    }

    @Test
    void samplesAndExpectation() {
        var graph = new Graph(new Workload(42).generate(8));
        var q = new Qaoa(graph);
        var r = q.run(2, 1024, 41, i -> {});
        assertEquals(r.states(), q.run(2, 1024, 41, i -> {}).states());
        assertEquals(1024, r.states().stream().mapToInt(Qaoa.Basis::count).sum());
        assertEquals(1, r.states().stream().mapToDouble(Qaoa.Basis::probability).sum(), EPS);
        assertEquals(
                r.invalid(),
                r.states().stream()
                        .filter(b -> !graph.independent(b.mask()))
                        .mapToInt(Qaoa.Basis::count)
                        .sum());
        assertEquals(
                r.trace().getLast(),
                r.states().stream().mapToDouble(b -> b.probability() * b.cost()).sum(),
                EPS);
        for (int i = 1; i < Qaoa.TRIALS; i++) assertTrue(r.trace().get(i) >= r.trace().get(i - 1));
        int optimum = Schedulers.exact(graph).objective();
        assertEquals(optimum, r.states().stream().mapToInt(Qaoa.Basis::cost).max().orElseThrow());
        assertTrue(r.optimalMass(optimum) > 0);
        int mask = r.candidate().orElseThrow();
        assertTrue(graph.independent(mask));
        assertTrue(r.states().get(mask).count() > 0);
        assertTrue(graph.weight(mask) <= optimum);
    }

    @Test
    void boundsAndCancellation() {
        assertThrows(
                IllegalArgumentException.class,
                () -> new Qaoa(new Graph(new Workload(1).generate(11))));
        var q = new Qaoa(new Graph(List.of(tx(1))));
        assertThrows(IllegalArgumentException.class, () -> q.run(5, 12, 1, i -> {}));
        assertThrows(IllegalArgumentException.class, () -> q.run(1, 0, 1, i -> {}));
        try {
            assertThrows(
                    CancellationException.class,
                    () -> q.run(1, 10, 1, i -> Thread.currentThread().interrupt()));
        } finally {
            Thread.interrupted();
        }
    }
}
