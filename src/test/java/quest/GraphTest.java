package quest;

import static org.junit.jupiter.api.Assertions.*;

import org.junit.jupiter.api.Test;

import quest.model.Transfer;
import quest.optimisation.Graph;

import java.time.Instant;
import java.util.*;

class GraphTest {
    static Transfer tx(int id, String from, String to, int priority) {
        return new Transfer(id, from, to, 10, Instant.EPOCH, priority, 0, Transfer.Status.PENDING);
    }

    @Test
    void traversalAndSets() {
        var g =
                new Graph(
                        List.of(
                                tx(1, "A", "B", 1),
                                tx(2, "C", "A", 2),
                                tx(3, "B", "D", 3),
                                tx(4, "E", "C", 4),
                                tx(5, "F", "G", 5)));
        assertEquals(List.of(0, 1, 2, 3), g.bfs(0));
        assertEquals(List.of(0, 1, 3, 2), g.dfs(0));
        assertEquals(List.of(4), g.bfs(4));
        assertFalse(g.adjacent(0, 0));
        assertTrue(g.adjacent(1, 0));
        assertFalse(g.independent(3));
        assertTrue(g.independent(6));
        assertEquals(5, g.weight(6));
        assertFalse(g.independent(32));
        assertFalse(g.independent(-1));
        assertThrows(IllegalArgumentException.class, () -> g.batch(3));
        assertEquals(2, g.batch(6).size());
    }

    @Test
    void replayUsesTheRealFrontierAndRecursivePath() {
        var g =
                new Graph(
                        List.of(
                                tx(1, "A", "B", 1),
                                tx(2, "B", "C", 1),
                                tx(3, "A", "D", 1),
                                tx(4, "C", "E", 1)));
        var steps = new ArrayList<List<Integer>>();
        assertEquals(g.bfs(0), g.bfs(0, steps::add));
        assertEquals(List.of(List.of(1, 2), List.of(2, 3), List.of(3), List.of()), steps);
        assertThrows(UnsupportedOperationException.class, () -> steps.getFirst().clear());
        steps.clear();
        assertEquals(g.dfs(0), g.dfs(0, steps::add));
        assertEquals(List.of(List.of(0), List.of(0, 1), List.of(0, 1, 3), List.of(0, 2)), steps);
        assertThrows(IndexOutOfBoundsException.class, () -> g.dfs(4, steps::add));
    }

    @Test
    void limits() {
        var t = tx(1, "A", "B", 1);
        assertThrows(IllegalArgumentException.class, () -> new Graph(List.of(t, t)));
        assertThrows(IllegalArgumentException.class, () -> new Graph(Collections.nCopies(21, t)));
        assertTrue(new Graph(List.of()).independent(0));
    }
}
