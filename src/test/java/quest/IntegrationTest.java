package quest;

import static org.junit.jupiter.api.Assertions.*;

import org.junit.jupiter.api.Test;

import quest.finance.*;
import quest.model.Transfer;
import quest.optimisation.*;
import quest.quantum.*;
import quest.statistics.RiskModel;

import java.util.*;

class IntegrationTest {
    @Test
    void ledgerUnderLoad() {
        var ledger = Workload.ledger(new RiskModel(27));
        var workload = new Workload(51);
        Set<Long> settled = new HashSet<>();
        for (int cycle = 0; cycle < 100; cycle++) {
            workload.generate(10).forEach(ledger::submit);
            while (ledger.process() != null) {}
            Graph snapshot = ledger.graph();
            while (snapshot.size() > 0) {
                var batch = ledger.settle(snapshot, Schedulers.greedy(snapshot).mask());
                Set<String> locked = new HashSet<>();
                for (var t : batch.settled()) {
                    assertTrue(settled.add(t.id()));
                    assertTrue(locked.add(t.from()));
                    assertTrue(locked.add(t.to()));
                }
                long sum = 0;
                for (int i = 0; i < Workload.ACCOUNTS; i++) {
                    long balance = ledger.balance(Workload.name(i));
                    assertTrue(balance >= 0);
                    sum += balance;
                }
                assertEquals(6000000L, sum);
                snapshot = ledger.graph();
            }
        }
        var history = ledger.history();
        assertEquals(1000, history.size());
        assertEquals(history.reversed().subList(0, 12), ledger.recentHistory(12));
        assertTrue(ledger.recentHistory(0).isEmpty());
        assertEquals(1000, ledger.recentHistory(2000).size());
        for (int i = 0; i < history.size(); i++) {
            var t = history.get(i);
            assertEquals(i + 1, t.id());
            assertEquals(
                    settled.contains(t.id()) ? Transfer.Status.SETTLED : Transfer.Status.REJECTED,
                    t.status());
        }
    }

    @Test
    void invalidOnlyShotCannotSettle() {
        var ledger = Workload.ledger(new RiskModel(27));
        new Workload(51).generate(8).forEach(ledger::submit);
        while (ledger.process() != null) {}
        var graph = ledger.graph();
        var simulation = new Qaoa(graph);
        for (int seed = 0; seed < 32; seed++) {
            var result = simulation.run(1, 1, seed, i -> {});
            if (result.invalid() == 0) continue;
            assertEquals(0, result.feasibility());
            assertTrue(result.candidate().isEmpty());
            int mask =
                    result.states().stream()
                            .filter(b -> b.count() == 1)
                            .findFirst()
                            .orElseThrow()
                            .mask();
            assertThrows(IllegalArgumentException.class, () -> ledger.settle(graph, mask));
            assertEquals(graph.vertices(), ledger.graph().vertices());
            assertTrue(ledger.history().isEmpty());
            return;
        }
        fail("Expected at least one conflicting readout");
    }

    @Test
    void maximumInstances() {
        var graph = new Graph(new Workload(91).generate(Graph.LIMIT));
        var exact = Schedulers.exact(graph);
        assertEquals(1 << 20, exact.examined());
        assertTrue(graph.independent(exact.mask()));
        assertTrue(exact.objective() >= Schedulers.greedy(graph).objective());
        var small = new Graph(graph.vertices().subList(0, 10));
        var result = new Qaoa(small).run(4, 8192, 91, i -> {});
        assertEquals(1024, result.states().size());
        assertEquals(8192, result.states().stream().mapToInt(Qaoa.Basis::count).sum());
    }

    @Test
    void diagonalMatchesDirectEdgeSum() {
        for (int seed = 0; seed < 10; seed++) {
            var graph = new Graph(new Workload(seed).generate(10));
            var cost = new Cost(graph);
            int optimum = Schedulers.exact(graph).objective();
            for (int mask = 0; mask <= graph.all(); mask++) {
                int score = 0;
                for (int i = 0; i < graph.size(); i++) {
                    if ((mask & (1 << i)) == 0) continue;
                    score += graph.vertex(i).priority();
                    for (int j = 0; j < i; j++) {
                        if ((mask & (1 << j)) != 0 && graph.vertex(i).conflicts(graph.vertex(j)))
                            score -= cost.penalty();
                    }
                }
                assertEquals(score, cost.score(mask));
                if (!graph.independent(mask)) assertTrue(score < optimum);
            }
        }
    }
}
