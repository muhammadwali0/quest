package quest.finance;

import static quest.model.Transfer.Status.*;

import quest.dsa.*;
import quest.model.Transfer;
import quest.optimisation.Graph;
import quest.statistics.RiskModel;

import java.util.*;

public final class Ledger {
    private static final class Account {
        long balance;

        Account(long balance) {
            this.balance = balance;
        }
    }

    private final Index<Account> accounts = new Index<>(31);
    private final Line<Transfer> incoming = new Line<>();
    private final Avl<Long> ids = new Avl<>();
    private final Avl<Transfer> history = new Avl<>();
    private final List<Transfer> pending = new ArrayList<>();
    private final RiskModel model;
    private final String[] recent = new String[7];
    private int cursor;
    private Graph snapshot;

    public Ledger(RiskModel model) {
        this.model = Objects.requireNonNull(model);
    }

    public void open(String name, long cents) {
        if (name.isBlank() || cents < 0) throw new IllegalArgumentException("Invalid account");
        accounts.put(name, new Account(cents));
        snapshot = null;
    }

    public long balance(String name) {
        var account = accounts.get(name);
        if (account == null) throw new IllegalArgumentException("Unknown account");
        return account.balance;
    }

    public List<Transfer> incoming() {
        var copy = new ArrayList<Transfer>();
        incoming.visit(copy::add);
        return List.copyOf(copy);
    }

    public List<Transfer> history() {
        var copy = new ArrayList<Transfer>();
        history.visit(copy::add);
        return List.copyOf(copy);
    }

    public int terminalCount() {
        return history.size();
    }

    public List<Transfer> recentHistory(int limit) {
        return history.largest(limit);
    }

    public Graph graph() {
        if (snapshot == null) snapshot = new Graph(pending);
        return snapshot;
    }

    public void submit(Transfer transfer) {
        if (transfer.status() != INCOMING)
            throw new IllegalArgumentException("Expected incoming transfer");
        if (ids.find(transfer.id()) != null)
            throw new IllegalArgumentException("Duplicate transfer ID");
        ids.insert(transfer.id());
        incoming.enqueue(transfer);
        snapshot = null;
    }

    private String error(Transfer t) {
        return error(t.from(), t.to(), t.cents());
    }

    public String error(String from, String to, long cents) {
        if (from == null || to == null) return "Select both accounts";
        var sender = accounts.get(from);
        var receiver = accounts.get(to);
        if (sender == null || receiver == null) return "Unknown account";
        if (sender == receiver) return "Choose two different accounts";
        if (cents <= 0) return "Enter a positive amount";
        if (sender.balance < cents) return "Insufficient balance";
        if (Long.MAX_VALUE - receiver.balance < cents) return "Receiver overflow";
        return "";
    }

    public record Review(Transfer transfer, String reason) {}

    public Review process() {
        if (incoming.peek() == null) return null;
        if (pending.size() == Graph.LIMIT)
            throw new IllegalStateException("Settle pending transfers first");
        var transfer = incoming.dequeue();
        snapshot = null;
        String reason = error(transfer);
        if (!reason.isEmpty()) {
            var rejected = transfer.with(REJECTED, 0);
            history.insert(rejected);
            return new Review(rejected, reason);
        }
        int frequency = 0;
        for (String name : recent) if (transfer.from().equals(name)) frequency++;
        recent[cursor] = transfer.from();
        cursor = (cursor + 1) % recent.length;
        var scored = transfer.with(PENDING, model.probability(transfer.cents(), frequency));
        pending.add(scored);
        return new Review(scored, "");
    }

    public record Settlement(List<Transfer> settled, List<Review> rejected) {}

    public Settlement settle(Graph snapshot, int mask) {
        if (snapshot == null || snapshot != this.snapshot)
            throw new IllegalArgumentException("Stale transaction snapshot");
        // Rebuild locks and validate all balances before changing any account.
        var selected = new Graph(pending).batch(mask);
        if (selected.isEmpty()) throw new IllegalArgumentException("Empty batch");
        for (var t : selected) {
            String reason = error(t);
            if (!reason.isEmpty()) throw new IllegalStateException(reason);
        }
        var settled = new ArrayList<Transfer>();
        for (var t : selected) {
            accounts.get(t.from()).balance -= t.cents();
            accounts.get(t.to()).balance += t.cents();
            var done = t.with(SETTLED, t.risk());
            history.insert(done);
            settled.add(done);
        }
        pending.removeAll(selected);
        this.snapshot = null;
        var rejected = new ArrayList<Review>();
        // A competing debit can invalidate a deferred request.
        for (var t : List.copyOf(pending)) {
            String reason = error(t);
            if (!reason.isEmpty()) {
                pending.remove(t);
                var refused = t.with(REJECTED, t.risk());
                history.insert(refused);
                rejected.add(new Review(refused, reason));
            }
        }
        return new Settlement(List.copyOf(settled), List.copyOf(rejected));
    }
}
