package quest.ui;

import static org.junit.jupiter.api.Assertions.*;

import org.junit.jupiter.api.Test;

import quest.optimisation.Schedulers;
import quest.statistics.RiskModel;

class SessionTest {
    @Test
    void repeatableDemo() {
        var session = new Session(new RiskModel(27));
        var first = session.ledger.incoming();
        session.process(8);
        var graph = session.ledger.graph();
        assertEquals(25, Schedulers.greedy(graph).objective());
        assertEquals(31, Schedulers.exact(graph).objective());
        assertEquals(1, graph.vertices().stream().filter(t -> t.risk() >= .5).count());
        session.settle(graph, Schedulers.exact(graph).mask());
        assertEquals(1, session.batches);
        assertFalse(session.ledger.history().isEmpty());
        session.reset();
        assertEquals(first, session.ledger.incoming());
        assertEquals(0, session.batches);
        assertEquals(0, session.reviewRate);
    }
}
