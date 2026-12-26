package quest.optimisation;

import quest.dsa.Line;
import quest.model.Transfer;

import java.util.*;
import java.util.function.Consumer;

public final class Graph {
    public static final int LIMIT = 20;
    private final List<Transfer> vertices;
    private final int[] edges;

    public Graph(List<Transfer> transfers) {
        if (transfers.size() > LIMIT) throw new IllegalArgumentException("At most 20 transfers");
        vertices = List.copyOf(transfers);
        edges = new int[size()];
        for (int i = 0; i < size(); i++)
            for (int j = 0; j < i; j++) {
                if (vertex(i).id() == vertex(j).id())
                    throw new IllegalArgumentException("Duplicate transfer");
                if (vertex(i).conflicts(vertex(j))) connect(i, j);
            }
    }

    private void connect(int i, int j) {
        edges[i] |= 1 << j;
        edges[j] |= 1 << i;
    }

    public int size() {
        return vertices.size();
    }

    public List<Transfer> vertices() {
        return vertices;
    }

    public Transfer vertex(int i) {
        return vertices.get(i);
    }

    public int all() {
        return (1 << size()) - 1;
    }

    public int neighbours(int i) {
        return edges[i];
    }

    public boolean adjacent(int i, int j) {
        return (edges[i] & (1 << Objects.checkIndex(j, size()))) != 0;
    }

    public boolean independent(int mask) {
        if ((mask & ~all()) != 0) return false;
        while (mask != 0) {
            if ((edges[Integer.numberOfTrailingZeros(mask)] & mask) != 0) return false;
            mask &= mask - 1;
        }
        return true;
    }

    public List<Transfer> batch(int mask) {
        if (!independent(mask)) throw new IllegalArgumentException("Invalid batch");
        var selected = new ArrayList<Transfer>();
        for (int i = 0; i < size(); i++) if ((mask & (1 << i)) != 0) selected.add(vertex(i));
        return List.copyOf(selected);
    }

    public int weight(int mask) {
        if ((mask & ~all()) != 0) throw new IllegalArgumentException("Unknown vertex");
        int sum = 0;
        while (mask != 0) {
            sum += vertex(Integer.numberOfTrailingZeros(mask)).priority();
            mask &= mask - 1;
        }
        return sum;
    }

    public List<Integer> bfs(int start) {
        return bfs(start, null);
    }

    public List<Integer> bfs(int start, Consumer<List<Integer>> frontier) {
        var order = new ArrayList<Integer>();
        var queue = new Line<Integer>();
        int seen = 1 << Objects.checkIndex(start, size());
        queue.enqueue(start);
        while (queue.size() > 0) {
            int i = queue.dequeue();
            order.add(i);
            for (int j = 0; j < size(); j++)
                if (adjacent(i, j) && (seen & (1 << j)) == 0) {
                    queue.enqueue(j);
                    seen |= 1 << j;
                }
            if (frontier != null) {
                var pending = new ArrayList<Integer>();
                queue.visit(pending::add);
                frontier.accept(List.copyOf(pending));
            }
        }
        return order;
    }

    public List<Integer> dfs(int start) {
        return dfs(start, null);
    }

    public List<Integer> dfs(int start, Consumer<List<Integer>> stack) {
        var order = new ArrayList<Integer>();
        visit(
                Objects.checkIndex(start, size()),
                new boolean[size()],
                order,
                new ArrayList<>(),
                stack);
        return order;
    }

    private void visit(
            int i,
            boolean[] seen,
            List<Integer> order,
            List<Integer> path,
            Consumer<List<Integer>> stack) {
        seen[i] = true;
        order.add(i);
        path.add(i);
        if (stack != null) stack.accept(List.copyOf(path));
        for (int j = 0; j < size(); j++)
            if (adjacent(i, j) && !seen[j]) visit(j, seen, order, path, stack);
        path.removeLast();
    }
}
