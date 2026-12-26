package quest.ui;

import quest.finance.*;
import quest.optimisation.*;
import quest.statistics.RiskModel;

import java.math.BigDecimal;
import java.util.*;

final class Session {
    static final int SEED = 51;
    final RiskModel model;
    Ledger ledger;
    Workload workload;
    Graph previous;
    int lastMask, batches;
    String event;
    double latency;
    double reviewRate;
    final List<String> log = new ArrayList<>();

    Session(RiskModel model) {
        this.model = model;
        reset();
    }

    private void initialise() {
        ledger = Workload.ledger(model);
        workload = new Workload(SEED);
        previous = null;
        lastMask = batches = 0;
        reviewRate = 0;
        log.clear();
        latency = 0;
    }

    void reset() {
        initialise();
        generate();
    }

    void counterexample() {
        initialise();
        submit("AC-100", "AC-101", "10", "9");
        submit("AC-101", "AC-102", "10", "6");
        submit("AC-100", "AC-103", "10", "6");
        event = "Three transfers queued   /   greedy example";
    }

    int room() {
        return Graph.LIMIT - ledger.graph().size() - ledger.incoming().size();
    }

    long submit(String from, String to, String amount, String priority) {
        if (room() == 0)
            throw new IllegalStateException("Process and settle a batch to free space");
        if (!amount.matches("[0-9]{1,15}(\\.[0-9]{1,2})?"))
            throw new IllegalArgumentException("Enter an amount such as 25.50");
        if (!priority.matches("[1-9][0-9]?|100"))
            throw new IllegalArgumentException("Enter a whole priority between 1 and 100");
        long cents = new BigDecimal(amount).movePointRight(2).longValueExact();
        String error = ledger.error(from, to, cents);
        if (!error.isEmpty()) throw new IllegalArgumentException(error);
        var transfer = workload.create(from, to, cents, Integer.parseInt(priority));
        ledger.submit(transfer);
        event = "T" + transfer.id() + " queued for review";
        return transfer.id();
    }

    void generate() {
        int n = Math.min(8, room());
        workload.generate(n).forEach(ledger::submit);
        event = n + " synthetic transfers queued";
    }

    void process(int count) {
        long start = System.nanoTime();
        int done = 0, rejected = 0;
        while (done < count) {
            var review = ledger.process();
            if (review == null) break;
            if (!review.reason().isEmpty()) {
                rejected++;
                log.add("T" + review.transfer().id() + "  ·  " + review.reason());
            }
            done++;
        }
        if (done > 0) {
            latency = (System.nanoTime() - start) / 1000.0 / done;
            reviewRate = 1e6 / latency;
            event = done + " reviewed   /   " + rejected + " rejected";
        }
    }

    void settle(Graph graph, int mask) {
        var outcome = ledger.settle(graph, mask);
        var settled = outcome.settled();
        for (var review : outcome.rejected())
            log.add("T" + review.transfer().id() + "  ·  " + review.reason());
        previous = graph;
        lastMask = mask;
        batches++;
        event =
                "Batch "
                        + batches
                        + " settled   /   "
                        + settled.size()
                        + " transfers   /   "
                        + graph.weight(mask)
                        + " priority";
        log.add("B" + batches + "   " + Ui.ids(settled));
    }
}
