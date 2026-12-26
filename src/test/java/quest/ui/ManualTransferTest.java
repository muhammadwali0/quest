package quest.ui;

import static org.junit.jupiter.api.Assertions.*;

import org.junit.jupiter.api.Test;

import quest.finance.Workload;
import quest.model.Transfer;
import quest.optimisation.*;
import quest.statistics.RiskModel;

import java.util.List;

class ManualTransferTest {
    private static final RiskModel MODEL = new RiskModel(27);
    private final Session session = new Session(MODEL);
    private static final String A = "AC-100", B = "AC-101";

    @Test
    void submitReviewAndSettle() {
        long id = session.submit(A, B, "25.51", "100");
        assertEquals(9, id);
        var ledger = session.ledger;
        var last = ledger.incoming().getLast();
        assertEquals(Transfer.Status.INCOMING, last.status());
        assertEquals(2551, last.cents());
        assertEquals(id, last.time().getEpochSecond());
        assertThrows(IllegalArgumentException.class, () -> ledger.submit(last));
        assertEquals(9, ledger.incoming().size());
        session.process(9);
        var graph = ledger.graph();
        var manual = graph.vertex(8);
        assertEquals(Transfer.Status.PENDING, manual.status());
        int frequency =
                (int)
                        graph.vertices().subList(1, 8).stream()
                                .filter(t -> t.from().equals(A))
                                .count();
        assertEquals(MODEL.probability(2551, frequency), manual.risk());
        int mask = Schedulers.greedy(graph).mask();
        assertTrue((mask & 256) != 0);
        session.settle(graph, mask);
        assertEquals(500000 - 2551, ledger.balance(A));
        assertEquals(500000 + 2551, ledger.balance(B));
        assertTrue(ledger.history().contains(manual.with(Transfer.Status.SETTLED, manual.risk())));
        long total = 0;
        for (int i = 0; i < Workload.ACCOUNTS; i++) total += ledger.balance(Workload.name(i));
        assertEquals(6_000_000, total);
    }

    @Test
    void invalidInputDoesNotConsumeIdsOrChangeBalances() {
        var snapshot = session.ledger.graph();
        for (String amount :
                List.of("", "0", "-5", "1.111", "1e2", "NaN", "5000.01", "99999999999999999999"))
            assertThrows(IllegalArgumentException.class, () -> session.submit(A, B, amount, "1"));
        for (String priority : List.of("", "0", "-1", "1.5", "101", "999999999999"))
            assertThrows(
                    IllegalArgumentException.class, () -> session.submit(A, B, "20", priority));
        for (String to : List.of(A, "AC-999"))
            assertThrows(IllegalArgumentException.class, () -> session.submit(A, to, "20", "1"));
        assertSame(snapshot, session.ledger.graph());
        assertEquals(8, session.ledger.incoming().size());
        assertEquals(500000, session.ledger.balance(A));
        assertEquals(9, session.submit(A, B, "0.01", "1"));
    }

    @Test
    void deterministicWorkloadAndCapacity() {
        var original = new Workload(Session.SEED).generate(9);
        session.submit(B, A, "5000", "2");
        session.generate();
        var next = session.ledger.incoming().get(9);
        assertEquals(10, next.id());
        assertEquals(original.getLast().from(), next.from());
        assertEquals(original.getLast().to(), next.to());
        assertEquals(original.getLast().priority(), next.priority());
        assertEquals(original.getLast().cents(), next.cents());
        session.process(6);
        session.generate();
        assertEquals(0, session.room());
        assertThrows(IllegalStateException.class, () -> session.submit(A, B, "1", "5"));
        session.reset();
        assertEquals(original.subList(0, 8), session.ledger.incoming());
    }

    @Test
    void counterexampleIsAnOrdinaryQueuedWorkload() {
        var initial = session.ledger.incoming();
        session.counterexample();
        assertEquals(3, session.ledger.incoming().size());
        session.process(3);
        var graph = session.ledger.graph();
        assertEquals(9, Schedulers.greedy(graph).objective());
        assertEquals(12, Schedulers.exact(graph).objective());
        assertEquals(6, Schedulers.exact(graph).mask());
        session.reset();
        assertEquals(initial, session.ledger.incoming());
    }
}
