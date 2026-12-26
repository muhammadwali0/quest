# Architecture

QUEST runs as one desktop process. There is no persistent state. Closing it
discards the ledger. The fixed transaction generator, classifier training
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
| quest.quantum | State vector, diagonal cost, parameter search and readout |
| quest.benchmark | Isolated workloads, timings and console entry point |
| quest.ui | JavaFX lifecycle, session, navigation, interaction and plots |

The core has no dependency on JavaFX. The tests can run without a display.

```mermaid
classDiagram
    class Quest
    class Session
    class Ledger {
        +submit(Transfer)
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
        +weight(int) int
        +batch(int) List
    }
    class Schedulers {
        +greedy(Graph) Result
        +exact(Graph) Result
    }
    Quest *-- Session
    Quest *-- Command
    Quest *-- Network
    Quest *-- Explorer
    Quest *-- QuantumLab
    Quest *-- BenchmarkLab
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
    BenchmarkLab ..> Benchmarks
```

## Transaction lifecycle

```mermaid
stateDiagram-v2
    [*] --> Incoming : reserve new ID
    Incoming --> Pending : validate and score
    Incoming --> Rejected : invalid account, amount or capacity
    Pending --> Pending : deferred and still valid
    Pending --> Settled : validated independent batch
    Pending --> Rejected : balance invalidated by earlier settlement
    Settled --> [*]
    Rejected --> [*]
```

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
    Q[Incoming FIFO] --> V[Review and score]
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

An integer mask belongs to a particular ordered snapshot. Reordering,
adding or removing pending entries makes the old proposal stale. Settlement
compares the pending records, rebuilds locks, rejects unknown bits, conflicts
and empty batches, then checks every selected balance before the first
write. Disjoint accounts make each check sufficient for the whole commit.
The same mask indexes a prefix of the full graph when the lab uses fewer
qubits than pending requests. Remaining transfers are rechecked afterwards.

## Ownership and responsiveness

The JavaFX thread owns the interactive ledger. Training occurs in
`Application.init`. Worker tasks receive immutable snapshots or create their
own ledgers. They never settle money. JavaFX publishes progress and result
callbacks on the application thread. The user can cancel long searches
and benchmark series. These operations check interruption between units
of work. No blocking wait occurs in an event handler.

The structure explorer mutates isolated instances of the same classes.
This keeps demonstrations of deletion and extraction independent of the
financial state. The network and quantum views use the session's actual
pending graph. A previous batch shows the graph before settlement.

## Boundaries

This is an experimental, single-writer, in-memory system with bounded
problem sizes. It provides no durable journal, transaction recovery,
concurrent account locking, external connectivity or production risk model.
Atomicity here covers synchronous validation failures in the running process.
