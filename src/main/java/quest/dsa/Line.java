package quest.dsa;

import java.util.Objects;
import java.util.function.BiConsumer;
import java.util.function.Consumer;

public final class Line<T> {
    private BiConsumer<String, Integer> trace;

    public void traceTo(BiConsumer<String, Integer> listener) {
        trace = listener;
    }

    private void step(String action, int at) {
        if (trace != null) trace.accept(action, at);
    }

    private static final class Node<T> {
        final T value;
        Node<T> next;

        Node(T value) {
            this.value = Objects.requireNonNull(value);
        }
    }

    private Node<T> front, rear;
    private int size;

    public int size() {
        return size;
    }

    public T peek() {
        return front == null ? null : front.value;
    }

    public void enqueue(T value) {
        var node = new Node<>(value);
        if (trace != null) step("Create node " + value, size);
        if (rear == null) front = node;
        else rear.next = node;
        rear = node;
        size++;
        step(size == 1 ? "Set front and rear" : "Link node and move rear", size - 1);
    }

    public T dequeue() {
        if (front == null) return null;
        T value = front.value;
        step("Remove head", 0);
        front = front.next;
        if (front == null) rear = null;
        size--;
        step(size == 0 ? "Clear front and rear" : "Advance front", 0);
        return value;
    }

    public void visit(Consumer<T> action) {
        for (var node = front; node != null; node = node.next) action.accept(node.value);
    }
}
