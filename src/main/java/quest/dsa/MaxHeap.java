package quest.dsa;

import java.util.Comparator;
import java.util.Objects;
import java.util.function.BiConsumer;

public final class MaxHeap<T> {
    private BiConsumer<String, Integer> trace;

    public void traceTo(BiConsumer<String, Integer> listener) {
        trace = listener;
    }

    private void step(String action, int at) {
        if (trace != null) trace.accept(action, at);
    }

    private final Object[] items;
    private final Comparator<T> order;
    private int size;

    public MaxHeap(int capacity, Comparator<T> order) {
        items = new Object[capacity];
        this.order = Objects.requireNonNull(order);
    }

    public int size() {
        return size;
    }

    @SuppressWarnings("unchecked")
    public T at(int i) {
        return (T) items[Objects.checkIndex(i, size)];
    }

    public T peek() {
        return size == 0 ? null : at(0);
    }

    public void insert(T value) {
        Objects.requireNonNull(value);
        if (size == items.length) throw new IllegalStateException("Heap full");
        int i = size++;
        items[i] = value;
        step("Append leaf", i);
        while (i > 0) {
            int parent = (i - 1) / 2;
            if (trace != null) step("Compare " + value + " with parent " + at(parent), parent);
            if (order.compare(value, at(parent)) <= 0) break;
            items[i] = items[parent];
            i = parent;
            items[i] = value;
            step("Heapify up", i);
        }
    }

    public T extract() {
        if (size == 0) return null;
        T top = peek(), last = at(size - 1);
        step("Extract maximum", 0);
        items[--size] = null;
        if (size == 0) return top;
        int i = 0;
        items[i] = last;
        step("Move final leaf to root", i);
        while (i < size / 2) {
            int child = 2 * i + 1;
            if (trace != null && child + 1 < size)
                step("Compare children " + at(child) + " and " + at(child + 1), child);
            if (child + 1 < size && order.compare(at(child + 1), at(child)) > 0) child++;
            if (trace != null) step("Compare " + last + " with child " + at(child), child);
            if (order.compare(last, at(child)) >= 0) break;
            items[i] = items[child];
            i = child;
            items[i] = last;
            step("Heapify down", i);
        }
        return top;
    }
}
