package quest;

import static org.junit.jupiter.api.Assertions.*;

import static quest.model.Transfer.Status.*;

import org.junit.jupiter.api.*;

import quest.finance.*;
import quest.model.Transfer;
import quest.statistics.RiskModel;

import java.time.Instant;
import java.util.*;

class LedgerTest {
    static final RiskModel MODEL = new RiskModel(27);
    Ledger ledger = new Ledger(MODEL);

    @BeforeEach
    void accounts() {
        for (String name : List.of("A", "B", "C", "D")) ledger.open(name, 100);
    }

    Transfer submit(int id, String from, String to, long amount) {
        var tx = new Transfer(id, from, to, amount, Instant.EPOCH, 1, 0, INCOMING);
        ledger.submit(tx);
        return tx;
    }

    @Test
    void invalid() {
        ledger.open("Full", Long.MAX_VALUE);
        submit(1, "A", "missing", 1);
        submit(2, "B", "B", 1);
        submit(3, "A", "B", 0);
        submit(4, "A", "B", -1);
        submit(5, "A", "B", 101);
        submit(6, "A", "Full", 1);
        submit(7, "", "B", 1);
        for (int i = 0; i < 7; i++) {
            var review = ledger.process();
            assertEquals(REJECTED, review.transfer().status());
            assertFalse(review.reason().isBlank());
        }
        assertEquals(100, ledger.balance("A"));
        assertEquals(0, ledger.graph().size());
        assertThrows(IllegalArgumentException.class, () -> ledger.settle(ledger.graph(), 1));
        assertThrows(
                IllegalArgumentException.class, () -> ledger.submit(ledger.history().getFirst()));
    }

    @Test
    void atomicSettlement() {
        var tx = submit(3, "A", "B", 90);
        assertThrows(IllegalArgumentException.class, () -> ledger.submit(tx));
        submit(1, "A", "C", 20);
        submit(2, "D", "C", 40);
        while (ledger.process() != null) {}
        var graph = ledger.graph();
        assertThrows(IllegalArgumentException.class, () -> ledger.settle(graph, 3));
        assertThrows(IllegalArgumentException.class, () -> ledger.settle(graph, 0));
        assertTrue(ledger.history().isEmpty());
        assertEquals(100, ledger.balance("A"));
        var batch = ledger.settle(graph, 5);
        assertEquals(2, batch.settled().size());
        assertEquals("Insufficient balance", batch.rejected().getFirst().reason());
        assertEquals(10, ledger.balance("A"));
        assertEquals(190, ledger.balance("B"));
        assertEquals(140, ledger.balance("C"));
        assertEquals(60, ledger.balance("D"));
        assertEquals(List.of(1L, 2L, 3L), ledger.history().stream().map(Transfer::id).toList());
        assertEquals(REJECTED, ledger.history().getFirst().status());
        assertEquals(0, ledger.graph().size());
        assertThrows(IllegalArgumentException.class, () -> ledger.settle(graph, 5));
        assertThrows(IllegalArgumentException.class, () -> ledger.submit(tx));
    }

    @Test
    void queueBackpressure() {
        var workload = new Workload(31);
        var demo = Workload.ledger(MODEL);
        workload.generate(21).forEach(demo::submit);
        for (int i = 0; i < 20; i++) demo.process();
        assertThrows(IllegalStateException.class, demo::process);
        assertEquals(1, demo.incoming().size());
    }
}
