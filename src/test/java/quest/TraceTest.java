package quest;

import static org.junit.jupiter.api.Assertions.*;

import org.junit.jupiter.api.Test;

import quest.dsa.*;

import java.util.*;

class TraceTest {
    private final List<String> events = new ArrayList<>();

    private void record(String action, Integer key) {
        events.add(action + ":" + key);
    }

    @Test
    void probeWrapAndTombstone() {
        var table = new Index<Integer>(3);
        table.put("A", 1);
        table.put("D", 2);
        table.traceTo(this::record);
        assertEquals(2, table.get("D"));
        assertEquals(
                List.of(
                        "Hash 68 mod 3 → 2:2",
                        "Collision with A:2",
                        "Wrap to slot 0:0",
                        "Key found:0"),
                events);
        table.remove("A");
        table.put("G", 3);
        assertTrue(events.contains("Tombstone · keep probing:2"));
        assertEquals("Reuse tombstone:2", events.getLast());
        assertNull(table.get("J"));
        assertTrue(events.getLast().startsWith("Key absent"));
    }

    @Test
    void queueEnds() {
        var line = new Line<Integer>();
        line.traceTo(this::record);
        line.enqueue(3);
        line.enqueue(4);
        assertEquals(3, line.dequeue());
        assertEquals(4, line.dequeue());
        assertEquals(
                List.of(
                        "Create node 3:0",
                        "Set front and rear:0",
                        "Create node 4:1",
                        "Link node and move rear:1",
                        "Remove head:0",
                        "Advance front:0",
                        "Remove head:0",
                        "Clear front and rear:0"),
                events);
    }

    @Test
    void heapMoves() {
        var heap = new MaxHeap<Integer>(8, Integer::compare);
        for (int v : new int[] {3, 2, 1, 0}) heap.insert(v);
        heap.traceTo(this::record);
        heap.insert(8);
        assertEquals(2, events.stream().filter(s -> s.startsWith("Heapify up")).count());
        assertEquals(8, heap.extract());
        assertTrue(events.stream().anyMatch(s -> s.startsWith("Compare children")));
        assertTrue(events.stream().anyMatch(s -> s.startsWith("Heapify down")));
        for (int i = 3; i >= 0; i--) assertEquals(i, heap.extract());
    }

    @Test
    void doubleRotationAndSearch() {
        var tree = new Avl<Integer>();
        tree.traceTo(this::record);
        tree.insert(30);
        tree.insert(10);
        tree.insert(20);
        assertEquals(
                List.of("Rotate left:10", "Rotate right:30"),
                events.stream().filter(s -> s.startsWith("Rotate")).toList());
        assertTrue(events.contains("Height 3 · balance 2:30"));
        events.clear();
        assertNull(tree.find(18));
        assertEquals(List.of("Compare key:20", "Compare key:10"), events);
    }
}
