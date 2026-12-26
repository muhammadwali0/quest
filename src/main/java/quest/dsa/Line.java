package quest.dsa;

import java.util.Objects;
import java.util.function.Consumer;

public final class Line<T> {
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
        if (rear == null) front = node;
        else rear.next = node;
        rear = node;
        size++;
    }

    public T dequeue() {
        if (front == null) return null;
        T value = front.value;
        front = front.next;
        if (front == null) rear = null;
        size--;
        return value;
    }

    public void visit(Consumer<T> action) {
        for (var node = front; node != null; node = node.next) action.accept(node.value);
    }
}
