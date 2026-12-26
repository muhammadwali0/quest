package quest.dsa;

import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.function.BiConsumer;
import java.util.function.Consumer;

public final class Avl<T extends Comparable<T>> {
    private BiConsumer<String, T> trace;

    public void traceTo(BiConsumer<String, T> listener) {
        trace = listener;
    }

    private void step(String action, T at) {
        if (trace != null) trace.accept(action, at);
    }

    public static final class Node<T> {
        private final T value;
        private Node<T> left, right;
        private int height = 1;

        private Node(T value) {
            this.value = value;
        }

        public T value() {
            return value;
        }

        public Node<T> left() {
            return left;
        }

        public Node<T> right() {
            return right;
        }

        public int height() {
            return height;
        }

        private static int height(Node<?> n) {
            return n == null ? 0 : n.height;
        }

        public int balance() {
            return height(left) - height(right);
        }

        private void update() {
            height = 1 + Math.max(height(left), height(right));
        }

        private void visit(Consumer<T> action) {
            if (left != null) left.visit(action);
            action.accept(value);
            if (right != null) right.visit(action);
        }
    }

    private Node<T> root;
    private int size, rotations;

    public Node<T> root() {
        return root;
    }

    public int size() {
        return size;
    }

    public int rotations() {
        return rotations;
    }

    public void visit(Consumer<T> action) {
        if (root != null) root.visit(action);
    }

    public List<T> largest(int limit) {
        if (limit < 0) throw new IllegalArgumentException("Negative limit");
        var result = new ArrayList<T>(Math.min(limit, size));
        collect(root, limit, result);
        return List.copyOf(result);
    }

    private void collect(Node<T> node, int limit, List<T> result) {
        if (node == null || result.size() >= limit) return;
        collect(node.right, limit, result);
        if (result.size() < limit) result.add(node.value);
        collect(node.left, limit, result);
    }

    public T find(T value) {
        var node = root;
        while (node != null) {
            step("Compare key", node.value);
            int c = value.compareTo(node.value);
            if (c == 0) return node.value;
            node = c < 0 ? node.left : node.right;
        }
        return null;
    }

    public void insert(T value) {
        root = insert(root, Objects.requireNonNull(value));
        size++;
        step("Insertion complete", value);
    }

    private Node<T> insert(Node<T> node, T value) {
        if (node == null) {
            step("Create leaf", value);
            return new Node<>(value);
        }
        step("Compare key", node.value);
        int c = value.compareTo(node.value);
        if (c == 0) throw new IllegalArgumentException("Duplicate key");
        if (c < 0) node.left = insert(node.left, value);
        else node.right = insert(node.right, value);
        node.update();
        if (trace != null)
            step("Height " + node.height + " · balance " + node.balance(), node.value);
        if (node.balance() > 1) {
            if (node.left.balance() < 0) node.left = rotateLeft(node.left);
            return rotateRight(node);
        }
        if (node.balance() < -1) {
            if (node.right.balance() > 0) node.right = rotateRight(node.right);
            return rotateLeft(node);
        }
        return node;
    }

    private Node<T> rotateLeft(Node<T> node) {
        step("Rotate left", node.value);
        var pivot = node.right;
        node.right = pivot.left;
        pivot.left = node;
        node.update();
        pivot.update();
        rotations++;
        return pivot;
    }

    private Node<T> rotateRight(Node<T> node) {
        step("Rotate right", node.value);
        var pivot = node.left;
        node.left = pivot.right;
        pivot.right = node;
        node.update();
        pivot.update();
        rotations++;
        return pivot;
    }
}
