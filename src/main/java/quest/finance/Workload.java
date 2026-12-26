package quest.finance;

import quest.model.Transfer;
import quest.statistics.RiskModel;

import java.time.Instant;
import java.util.*;

public final class Workload {
    public static final int ACCOUNTS = 12;
    private final Random random;
    private long sequence;

    public Workload(long seed) {
        random = new Random(seed);
    }

    public static String name(int index) {
        return "AC-" + (100 + index);
    }

    public static Ledger ledger(RiskModel model) {
        var ledger = new Ledger(model);
        for (int i = 0; i < ACCOUNTS; i++) ledger.open(name(i), 500000);
        return ledger;
    }

    public Transfer next() {
        int from = random.nextInt(ACCOUNTS);
        int to = (from + random.nextInt(1, ACCOUNTS)) % ACCOUNTS;
        return create(name(from), name(to), random.nextInt(100, 100001), random.nextInt(1, 11));
    }

    public Transfer create(String from, String to, long cents, int priority) {
        return new Transfer(
                ++sequence,
                from,
                to,
                cents,
                Instant.EPOCH.plusSeconds(sequence),
                priority,
                0,
                Transfer.Status.INCOMING);
    }

    public List<Transfer> generate(int count) {
        var transfers = new ArrayList<Transfer>();
        for (int i = 0; i < count; i++) transfers.add(next());
        return List.copyOf(transfers);
    }
}
