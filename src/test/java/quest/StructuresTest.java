package quest;

import static org.junit.jupiter.api.Assertions.*;

import org.junit.jupiter.api.Test;

import quest.dsa.*;

import java.util.*;

class StructuresTest {
    @Test
    void wrapAroundAndReuse() {
        var table = new Index<Integer>(3);
        table.put("A", 1);
        table.put("D", 2);
        table.put("G", 3);
        assertEquals(3, table.collisions());
        assertNull(table.get("J"));
        assertThrows(IllegalStateException.class, () -> table.put("J", 4));
        assertTrue(table.remove("A"));
        assertTrue(table.deleted(2));
        var visited = new ArrayList<Integer>();
        table.locate("G", visited::add);
        assertEquals(List.of(2, 0, 1), visited);
        assertEquals(3, table.get("G"));
        assertThrows(IllegalArgumentException.class, () -> table.put("G", 4));
        table.put("J", 4);
        assertFalse(table.deleted(2));
        assertFalse(table.remove("A"));
        assertEquals(3, table.size());
    }

    @Test
    void fifo() {
        var q = new Line<Integer>();
        for (int round = 0; round < 2; round++) {
            assertNull(q.dequeue());
            q.enqueue(2);
            q.enqueue(1);
            assertEquals(2, q.peek());
            assertEquals(2, q.dequeue());
            assertEquals(1, q.dequeue());
            assertNull(q.peek());
            assertEquals(0, q.size());
        }
    }

    @Test
    void heapOrdering() {
        var h = new MaxHeap<Integer>(500, Integer::compare);
        var numbers = new Random(12).ints(500, 0, 50).sorted().toArray();
        for (int n : numbers) h.insert(n);
        assertThrows(IllegalStateException.class, () -> h.insert(3));
        for (int i = 499; i >= 0; i--) assertEquals(numbers[i], h.extract());
        assertNull(h.extract());
    }

    @Test
    void rotations() {
        for (String sequence : List.of("123", "321", "132", "312")) {
            var tree = new Avl<Integer>();
            sequence.chars().map(c -> c - 48).forEach(tree::insert);
            assertEquals(2, tree.root().value());
            assertEquals(
                    sequence.startsWith("12") || sequence.startsWith("32") ? 1 : 2,
                    tree.rotations());
        }
    }

    @Test
    void balancedHistory() {
        var tree = new Avl<Integer>();
        var values = new Random(27).ints(1200).distinct().boxed().toList();
        values.forEach(tree::insert);
        verify(tree.root());
        assertEquals(values.getFirst(), tree.find(values.getFirst()));
        assertThrows(IllegalArgumentException.class, () -> tree.insert(values.getFirst()));
        var actual = new ArrayList<Integer>();
        tree.visit(actual::add);
        assertEquals(values.stream().sorted().toList(), actual);
    }

    int verify(Avl.Node<Integer> n) {
        if (n == null) return 0;
        int left = verify(n.left()), right = verify(n.right());
        assertTrue(Math.abs(left - right) <= 1);
        assertEquals(1 + Math.max(left, right), n.height());
        return n.height();
    }
}
