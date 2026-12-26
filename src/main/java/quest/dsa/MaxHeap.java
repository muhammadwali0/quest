package quest.dsa;

import java.util.Comparator;
import java.util.Objects;

public final class MaxHeap<T> {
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
        while (i > 0) {
            int parent = (i - 1) / 2;
            if (order.compare(value, at(parent)) <= 0) break;
            items[i] = items[parent];
            i = parent;
        }
        items[i] = value;
    }

    public T extract() {
        if (size == 0) return null;
        T top = peek(), last = at(size - 1);
        items[--size] = null;
        if (size == 0) return top;
        int i = 0;
        while (i < size / 2) {
            int child = 2 * i + 1;
            if (child + 1 < size && order.compare(at(child + 1), at(child)) > 0) child++;
            if (order.compare(last, at(child)) >= 0) break;
            items[i] = items[child];
            i = child;
        }
        items[i] = last;
        return top;
    }
}
