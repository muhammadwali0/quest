package quest.dsa;

import java.util.Objects;
import java.util.function.BiConsumer;

public final class Index<V> {
    private BiConsumer<String, Integer> trace;

    public void traceTo(BiConsumer<String, Integer> listener) {
        trace = listener;
    }

    private void step(String action, int at) {
        if (trace != null) trace.accept(action, at);
    }

    private final String[] keys;
    private final Object[] values;
    private final boolean[] deleted;
    private int size;
    private long collisions;

    public Index(int capacity) {
        if (capacity < 1) throw new IllegalArgumentException("Empty table");
        keys = new String[capacity];
        values = new Object[capacity];
        deleted = new boolean[capacity];
    }

    public int home(String key) {
        return Math.floorMod(key.hashCode(), keys.length);
    }

    public int size() {
        return size;
    }

    public int capacity() {
        return keys.length;
    }

    public long collisions() {
        return collisions;
    }

    public String key(int slot) {
        return keys[slot];
    }

    public boolean deleted(int slot) {
        return deleted[slot];
    }

    // A tombstone is reusable only after ruling out a duplicate further along the chain.
    public int locate(String key) {
        return locate(key, slot -> {});
    }

    public int locate(String key, java.util.function.IntConsumer visit) {
        int vacant = -1;
        int slot = home(key);
        if (trace != null)
            step("Hash " + key.hashCode() + " mod " + capacity() + " → " + slot, slot);
        for (int step = 0; step < capacity(); step++) {
            visit.accept(slot);
            if (trace != null)
                step(
                        keys[slot] == null
                                ? (deleted[slot] ? "Tombstone · keep probing" : "Empty slot")
                                : key.equals(keys[slot])
                                        ? "Key found"
                                        : "Collision with " + keys[slot],
                        slot);
            if (key.equals(keys[slot])) return slot;
            if (keys[slot] == null) {
                if (vacant < 0) vacant = slot;
                if (!deleted[slot]) break;
            }
            slot = (slot + 1) % capacity();
            if (slot == 0 && step + 1 < capacity()) step("Wrap to slot 0", slot);
        }
        step("Key absent", vacant);
        return vacant;
    }

    public void put(String key, V value) {
        Objects.requireNonNull(value);
        int slot = locate(key);
        if (slot < 0) throw new IllegalStateException("Table full");
        if (keys[slot] != null) throw new IllegalArgumentException("Duplicate key");
        collisions += Math.floorMod(slot - home(key), capacity());
        boolean reused = deleted[slot];
        keys[slot] = key;
        values[slot] = value;
        deleted[slot] = false;
        size++;
        step(reused ? "Reuse tombstone" : "Insert key", slot);
    }

    @SuppressWarnings("unchecked")
    public V get(String key) {
        int slot = locate(key);
        return slot < 0 ? null : (V) values[slot];
    }

    public boolean remove(String key) {
        int slot = locate(key);
        if (slot < 0 || keys[slot] == null) return false;
        deleted[slot] = true;
        keys[slot] = null;
        values[slot] = null;
        size--;
        step("Leave tombstone", slot);
        return true;
    }
}
