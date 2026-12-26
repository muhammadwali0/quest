# Architecture

QUEST runs as one desktop process. There is no persistent state. Closing it
discards the ledger. The seeded generator, classifier training
and experiment seeds support repeatable runs. A clock measures operations
but never determines a priority, a training label or a transfer timestamp.

## Components

| Package | Responsibility |
| --- | --- |
| quest.model | Immutable transfer snapshots and chronological comparison |
| quest.dsa | Fixed probing index, linked FIFO, binary heap and AVL index |
| quest.finance | Synthetic input, account ownership, validation, atomic settlement and terminal history |
| quest.statistics | Two-feature logistic regression and holdout evaluation |
| quest.optimisation | Graph snapshots and classical independent-set solvers |
| quest.quantum | State vector, circuit editing, diagonal cost, parameter search and readout |
| quest.benchmark | Lookup and scheduling studies, timing distributions and console entry point |
| quest.ui | JavaFX lifecycle, session, navigation, interaction and plots |

The core has no dependency on JavaFX. JUnit runs without a display.
The separate desktop test starts a real stage and requires a display.

```mermaid
classDiagram
    class Quest
    class Session
    class Ledger {
        +submit(Transfer)
        +error(String, String, long) String
        +process() Review
        +graph() Graph
        +settle(Graph, int) Settlement
    }
    class Transfer {
        +long id
        +long cents
        +Instant time
        +int priority
        +double risk
        +Status status
    }
    class Graph {
        +independent(int) boolean
        +bfs(int) List
        +dfs(int) List
        +weight(int) int
        +batch(int) List
    }
    class Schedulers {
        +greedy(Graph) Result
        +exact(Graph) Result
    }
    class Circuit {
        +flipInput(int)
        +append(Gate, int, int, double)
        +execute() State
        +undo()
        +reset()
    }
    class Playback {
        +start(int, IntConsumer)
        +clear()
    }
    Quest *-- Session
    Quest *-- Command
    Quest *-- Network
    Quest *-- Explorer
    Quest *-- QuantumLab
    Quest *-- BenchmarkLab
    Command --> Session
    Network --> Session
    QuantumLab --> Session
    Explorer *-- Playback
    Network *-- Playback
    Explorer ..> Index
    Explorer ..> Line
    Explorer ..> Avl
    Explorer ..> MaxHeap
    Session *-- Ledger
    Session *-- Workload
    Ledger *-- Index : accounts
    Ledger *-- Line : incoming
    Ledger *-- Avl : IDs and history
    Ledger --> RiskModel
    Ledger --> Graph : snapshots
    Graph o-- Transfer
    Schedulers ..> Graph
    Schedulers ..> MaxHeap
    Qaoa --> Graph
    Qaoa *-- Cost
    Qaoa ..> State
    QuantumLab ..> Qaoa
    QuantumLab *-- Playground
    Playground *-- Circuit
    Circuit ..> State
    BenchmarkLab ..> Benchmarks
    Benchmarks ..> Schedulers
    Benchmarks ..> Qaoa
    Network ..> Job
    QuantumLab ..> Job
    BenchmarkLab ..> Job
```

## Transaction lifecycle

```mermaid
stateDiagram-v2
    [*] --> Incoming : reserve new ID
    Incoming --> Pending : validate and score
    Incoming --> Rejected : failed account or balance checks
    Pending --> Pending : deferred and still valid
    Pending --> Settled : validated independent batch
    Pending --> Rejected : balance invalidated by earlier settlement
    Settled --> [*]
    Rejected --> [*]
```

The command form accepts existing accounts, a positive decimal with at most
two fractional digits and a priority from 1 to 100. It checks capacity,
converts to minor units exactly and calls the ledger's validation method
before requesting an ID. A form error leaves the session intact. Capacity
is backpressure. The desktop limits incoming plus pending to 20. A full
pending graph causes the core to leave the next incoming transfer queued.

A duplicate submission fails before queue insertion. A rejected request
consumes its ID and receives a history entry. Neither outcome moves money.
The account table is private. Balances and amounts are signed 64-bit minor
units. The demo opens twelve accounts with 500,000 minor units each.
Conservation applies to their sum of 6,000,000. Amounts displayed to two
decimal places are presentation values.

Each review checks account existence, distinct endpoints, positive amount,
sufficient debit funds and credit headroom. A bounded seven-sender window
supplies activity before appending the current sender. Risk is advisory.
It never changes a priority, a graph edge or the settlement decision.

## Optimisation pipeline

```mermaid
flowchart LR
    S[Seeded generator] --> I[Workload identity and timestamp]
    F[Checked manual input] --> I
    I --> Q[Incoming FIFO]
    Q --> V[Review and score]
    V --> P[Pending snapshots]
    P --> G[Shared-account graph]
    G --> H[Heap greedy]
    G --> E[Exhaustive search]
    G --> C[Diagonal cost]
    C --> A[QAOA and shots]
    H --> B[Candidate mask]
    E --> B
    A --> B
    B --> R[Rebuild graph and validate]
    R --> L[Debit and credit]
    L --> T[Chronological history]
    L --> P
```

An integer mask belongs to one ordered, immutable graph snapshot. The
ledger caches its graph and invalidates it after account creation, enqueue,
review and settlement. Reset creates a fresh ledger. Settlement requires
the exact live graph object, so identical values in a replay cannot
authorise a stale action. It rebuilds locks from pending records, rejects
unknown bits, conflicts and empty batches, then checks every selected
balance before the first write. Disjoint accounts make each check sufficient for the whole commit.
The same mask indexes a prefix of the full graph when the lab uses fewer
qubits than pending requests. Remaining transfers are rechecked afterwards.

## Ownership and responsiveness

The JavaFX thread owns the interactive ledger. Training occurs in
`Application.init`. Worker tasks receive immutable snapshots or create their
own ledgers. Settlement always runs on the owning thread. JavaFX publishes progress and result
callbacks on the application thread. The user can cancel long searches
and benchmark series. These operations check interruption between units
of work. No blocking wait occurs in an event handler.

Changing a laboratory input cancels any active search in that view and
clears the old comparison. Editing the prefix
changes the transfer mapping immediately. The completed result owns its
search seed, layers and shot count. The settlement button captures the
result and its original full snapshot. An old button has no authority
after replacement. Switching pages or modes detaches completion handlers
and interrupts the worker. The circuit playground has no ledger reference.

The structure explorer mutates isolated instances of the same classes.
This keeps demonstrations of deletion and extraction independent of the
financial state. The network and quantum views use the session's actual
pending graph. A previous batch shows the graph before settlement.

The explorer freezes a bounded drawing at each operation callback. Network
playback uses the traversal order with copies of the real queue or recursive
path. A JavaFX timeline chooses frames. Rewinding changes only the cursor.
Detaching the controls pauses playback and a new operation discards the old
recording. Restore examples starts again with the original four structures.

## Boundaries

This is an experimental, single-writer, in-memory system with bounded
problem sizes. It provides no durable journal, transaction recovery,
concurrent account locking, external connectivity or production risk model.
Atomicity here covers synchronous validation failures in the running process.
