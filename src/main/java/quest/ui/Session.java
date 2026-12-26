package quest.ui;

import quest.finance.*;
import quest.optimisation.*;
import quest.statistics.RiskModel;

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

    void reset() {
        ledger = Workload.ledger(model);
        workload = new Workload(SEED);
        previous = null;
        lastMask = batches = 0;
        reviewRate = 0;
        log.clear();
        latency = 0;
        generate();
    }

    void generate() {
        int room = Graph.LIMIT - ledger.graph().size() - ledger.incoming().size();
        int n = Math.min(8, room);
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
