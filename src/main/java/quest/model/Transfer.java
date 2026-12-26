package quest.model;

import java.time.Instant;
import java.util.Objects;

public record Transfer(
        long id,
        String from,
        String to,
        long cents,
        Instant time,
        int priority,
        double risk,
        Status status)
        implements Comparable<Transfer> {
    public enum Status {
        INCOMING,
        PENDING,
        REJECTED,
        SETTLED
    }

    public Transfer {
        Objects.requireNonNull(from);
        Objects.requireNonNull(to);
        Objects.requireNonNull(time);
        Objects.requireNonNull(status);
        if (id < 1 || priority < 1 || priority > 100 || !(risk >= 0 && risk <= 1))
            throw new IllegalArgumentException("Invalid transfer metadata");
    }

    public Transfer with(Status next, double score) {
        return new Transfer(id, from, to, cents, time, priority, score, next);
    }

    public boolean touches(String account) {
        return from.equals(account) || to.equals(account);
    }

    public boolean conflicts(Transfer other) {
        return touches(other.from) || touches(other.to);
    }

    @Override
    public int compareTo(Transfer other) {
        int order = time.compareTo(other.time);
        return order == 0 ? Long.compare(id, other.id) : order;
    }
}
