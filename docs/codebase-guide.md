# Developer guide

Start with [the component diagram](architecture.md). All paths below are
relative to `src/main/java/quest`. A useful debugging path is
`Session.process → Ledger.process → RiskModel.probability`, followed by
`Ledger.graph → Schedulers.greedy → Ledger.settle`.

## Records, identity and ownership

**model/Transfer.java** is the immutable input, pending item and history
record. Its compact constructor checks non-null metadata, positive ID,
priority in 1–100 and finite probability in [0,1]. The ledger deliberately
checks financial validity later so an invalid amount can receive a rejection
reason. `with` copies the record with a new status and score. `touches` and
`conflicts` implement symmetric endpoint locks. `compareTo` orders by
Instant, then ID. Record equality includes all fields.
Ledger settlement separately requires the identity of the live graph.

**finance/Workload.java** owns a seeded Random and monotone sequence.
`next` picks one of twelve senders and an offset 1–11 modulo twelve for
a different receiver. It draws 100–100,000 minor units and priority 1–10.
Timestamp i is the epoch plus i seconds. `generate` advances the same
stream. Manual entries call the same `create` method, advancing the ID
and timestamp without consuming any random draws. `ledger` constructs
independent accounts with identical initial balances. Recreate the workload
with the same seed to replay the prefix.

**finance/Ledger.java** owns the mutable account objects. `open` inserts
an account. `submit` reserves the ID in an AVL tree before enqueueing.
`process` returns null for no work and preserves the next item if all 20
pending slots are occupied. A Review carries the resulting transfer and
any rejection reason. `error` centralises endpoint and balance checks.
`graph` caches an immutable pending snapshot. Opening an account, submitting,
reviewing or settling a transfer invalidates it. An identical list after reset
still belongs to another graph.
`settle` returns a Settlement with immutable lists of completed transfers
and newly rejected deferred requests. `history` reads all terminal records.
`recentHistory` limits work to the newest records.

### Walkthrough of a competing debit

A, B, C and D each have 100 minor units. Submit A→B for 90, A→C for 20
and D→C for 40. All pass review against the initial balances. Mask 011
shares A and fails before any debit. Mask 101 takes the first and third
items. Balances become 10, 190, 140 and 60. The remaining debit now
exceeds 10, so it enters history as rejected. Replaying 101 with the old
graph fails the snapshot check. The sum stays 400 throughout.

## Storage internals

Each structure has an optional `traceTo` listener. A BiConsumer receives
an operation description and the affected index or AVL key. It observes
synchronous algorithm steps, some between two updates. A listener must
only read state, return normally and avoid re-entering a mutator. The
explorer attaches listeners after creating its example data. The ledger
and benchmark instances have no active listeners.

**dsa/Index.java** maintains aligned key, value and tombstone arrays.
`home` computes a slot. The two `locate` overloads share the same bounded
probe, optionally notifying a visitor on every inspected slot. The result
is a matching index, an insertion point or −1 if no slot exists. `put`
rejects duplicates, `remove` clears references and leaves a tombstone,
and `get` returns null on miss. Java generic type erasure prevents creating
a V array directly. The cast from Object is confined to retrieval because
the only writer accepts V.

**dsa/Line.java** links private nodes. `enqueue` changes rear and sometimes
front. `dequeue` advances front and clears rear when size reaches zero.
`peek` leaves links intact. `visit` accepts a Consumer and visits in FIFO
order. A sequence enqueue(2), enqueue(1), dequeue(), peek() returns 2 and
then 1. The ledger and breadth-first graph traversal both use this queue.

**dsa/MaxHeap.java** uses an Object array, a comparator and a live size.
`at` bounds-checks access. During insertion and extraction the algorithm
places the moving key at each new position before emitting a step. This
keeps the occupied prefix readable during playback. Extraction clears the
vacated tail reference. Comparator order determines what
counts as a maximum. See [the heap example](algorithms.md).

**dsa/Avl.java** uses Comparable keys. A static nested Node exposes
read-only access to the key, children, height and balance. Recursive
`insert` returns the new subtree root, so a rotation at the overall root
also works. `find` follows one search path. `visit` walks left, node,
right. `largest` visits right first and stops after the requested count.
For a 30, 10, 20 insertion dry run see [rotations](algorithms.md#chronological-indexing).

## Scheduling

**optimisation/Graph.java** freezes the transfer order and builds one bit
row per vertex. `connect` is private to prevent later lock changes. For
A→B, B→C, D→E the rows are 010, 001, 000. Mask 011 fails because row
zero intersects bit one. Mask 101 is valid. `independent` and `weight`
locate each selected vertex using trailing-zero count, then clear it with
`mask &= mask - 1`. `batch` validates before decoding. `bfs` uses the
linked queue and `dfs` uses recursion bounded by graph size. Overloads
can pass an immutable frontier or call path to a Consumer. Trace collection
preserves the same visit order and never changes the graph.

**optimisation/Schedulers.java** returns a Result with mask, weight,
candidates examined, conflicts and elapsed nanoseconds. `greedy` queues
vertex indices in the custom heap. It accepts a vertex only when the
neighbour mask misses all accepted bits. `exact` checks every mask
including zero and periodically handles interruption. `ratio` and `gap`
take an externally computed optimum. The graph bounds also bound the
objective by 2,000. See [time and space costs](algorithms.md#costs).

## Statistical model

**statistics/RiskModel.java** builds 1,600 training samples from a seeded
stream. Each has amount a in 1–100,000 and activity f in 0–7, independently
uniform. A synthetic label is one when a + 5,500f + 6,000ε > 88,000 with
standard normal ε. The training data alone supply both population means
and standard deviations. `normalise` calculates z = (x − mean) / scale.

The logit is b + w₁z₁ + w₂z₂. `sigmoid` maps it to 1/(1+exp(−logit)).
For each of 250 full-batch iterations, accumulate (p−y)(1,z₁,z₂) and
subtract 0.35 times its mean from the three parameters. For an initially
zero parameter vector a positive example with z = (1,0) contributes
(−0.5,−0.5,0) to the gradient. The first two parameters increase after
that contribution is subtracted.

Only after fitting, generate 400 fresh test samples. A probability ≥ 0.5
is positive. Accuracy is (TP+TN)/400, precision TP/(TP+FP) and recall
TP/(TP+FN). Empty positive denominators give zero. Seed 27 yields TP 129,
FP 4, TN 261 and FN 6. The live activity feature counts matching senders
among the last seven successfully reviewed requests. This distribution
differs from the training generator. Metrics describe the artificial label
rule and cannot establish reliability on external data. Manual amounts
can exceed the training range. Interpret such predictions as extrapolation.

## Circuit execution

**quantum/State.java** owns all amplitude mutation. `bit` checks the wire,
`flip` implements both X and controlled X, and `phase` applies complex
multiplication. H and RX update pairs, Z negates selected components and
RZ applies opposite half angles. `normSquared` checks total mass.
`normalise` explicitly rescales. `sample` reads without collapsing.

**quantum/Circuit.java** stores the playground's basis index and ordered
Step records. A Step pairs a Gate enum with a target, a possible control
and a fixed angle. `append` checks bounds before inserting. `undo` removes
the newest step and `reset` preserves the basis while clearing the list.
`execute` builds one State, then each step dispatches directly to a gate
method. For GHZ the populated indices progress from {0} to {0,1}, {0,3},
then {0,7}. Runtime for g gates on n wires is O(g 2ⁿ), bounded by g ≤ 12
and n ≤ 4. Sampling a shot costs O(2ⁿ) in the worst case.

**quantum/Cost.java** precomputes all basis scores using a recurrence on
the lowest set bit. `penaltyFor` lets the inspector show the same penalty
without rebuilding the diagonal. `evolve` applies phase −γC(x) to each basis amplitude.
`expectation` weights scores by probabilities and checks dimensions.

**quantum/Qaoa.java** stores angles in Layer records. `circuit` prepares
uniform amplitudes and applies each cost and mixer. `run` searches 96
parameter sets, reports progress, rebuilds the winner, samples it and
returns Basis records for every state. OptionalInt distinguishes no
valid sample from the valid empty set. `optimalMass` sums over all tied
optima. See [conventions and worked examples](quantum-simulation.md).

## Desktop and measurement

**benchmark/Benchmarks.java** provides the console entry point. `run`
builds four small workloads and `report` adds the independent lookup matrix.
`time` collects elapsed times after two warm-ups. `Stats.of` converts totals
to per-unit times and calculates the median, extremes and population
deviation. `measure` includes complete solver calls on one immutable graph.
`quality` aggregates one deterministic result per search seed. `lookup`
checks exact hit counts and pools timings across three input seeds.
`process` creates an independent ledger per trial. A volatile checksum
consumes results outside the timed interval. The reference ArrayDeque
is confined to the comparison. See [measurement design](benchmarking.md).

**ui/Quest.java** is the JavaFX entry point. `init` constructs the session
before the stage appears. `start` creates the navigation rail and one
controller per page. `page` uses a Supplier to refresh a view when selected.
Ctrl+1 through Ctrl+5 invoke the navigation buttons. Below 1280 pixels the
rail shows icons with tooltips. The outer scroll pane keeps long reports
accessible. Leaving a page cancels the active worker.

**ui/Session.java** owns the interactive ledger, trained model, generator,
latest batch snapshot and operational metrics. `reset` restores seed 51.
`generate` adds up to eight transfers without exceeding the live limit.
`submit` checks the decimal grammar and priority, uses BigDecimal for exact
conversion and checks `room` before queueing. `counterexample` starts a fresh
ledger and submits the three manual example transfers. `process` measures
review time only. `settle` records the result and
preserves the graph for subsequent inspection.

**ui/Command.java** composes controls, metrics, stream, detail panel and
accounts. The visible ID-to-status map drives short transitions only for
new or changed rows. It is presentation state. Selecting a row changes
the inspected transfer. Monetary formatting never feeds the ledger.
`compose` opens a modal JavaFX dialog. Invalid input consumes the submit
event to leave the form open. Only the explicit preset replaces a session.

**ui/Explorer.java** constructs isolated data structures. `operate` calls
their actual operations and `view` reads slots, links, array indices or AVL
children. Tree x coordinates come from in-order ranks. The heap uses
complete-tree levels. The display caps the queue at ten entries and both
trees at fifteen for legibility. Each `capture` stores one drawing and label.
The string key `36` hashes to 1,635. Its home slot is 7. Slots 7, 8 and
9 hold 12, 24 and 49, then slot 10 accepts 36. Delete and reinsert 36 to
watch the tombstone checked and reused.

**ui/Playback.java** shares a Timeline controller between two views.
`start` accepts a frame count and an IntConsumer that renders a frame.
`seek` pauses before stepping or rewinding. A slider scales the 780 ms
interval. `clear` releases the renderer and stops the timeline. None of
these operations replays a write.

**ui/Network.java** chooses the current or previous graph. `controls`
runs solvers and traversals. `drawGraph` lays out vertices on an ellipse.
`inspector` derives account names from incident edges. `summary` decodes
the chosen mask and its complement. Only a live snapshot can settle.
`traverse` renders increasing prefixes of the graph's order. Each step
shows the current transfer and matching queue or recursive path.

**ui/QuantumLab.java** captures a prefix of the pending graph and run
parameters. `run` delegates the three solvers to a worker. `render` uses
their returned records. `inspection` accepts an exact-width binary string.
Changing the inspected basis never changes the settlement candidate.
An input listener clears obsolete comparisons. The submit handler checks
the original result and graph identity again before settling.

**ui/Playground.java** renders a Circuit, including input bits and stored
angles. `execute` resets the shot stream and counts. `sample` advances that
stream by 512 draws. `histogram` shows every amplitude and scales theoretical
and empirical bars to probability one. This editor operates independently
of the settlement optimisation mode.

**ui/Circuits.java** draws one wire per vertex, layer blocks and the
readout. Tooltips show actual angles. `trace` plots the running best
expectation. `distribution` sorts basis states by probability and scales
the largest bar to the available width. The numbers give absolute mass.

**ui/BenchmarkLab.java** configures repetitions and seed. `view` shows
the planned workload before a run, then builds timings and calls `rates`
and `ratios` using only computed rows. The Overview uses mean QAOA quality.
The statistic selector switches the Timings and Index study tables without
rerunning the benchmark. A missing candidate displays none.

**ui/Plot.java** is a bounded JavaFX pane for vector lines, text, blocks and
nodes. `frame` binds scale and height for wide layouts.

**ui/Ui.java** contains shared layout, exact monetary formatting,
bitstring rendering, fades, colour constants and the vector logo.
`src/main/resources/quest.css` styles the shell and interactive states.

**ui/Job.java** wraps a JavaFX Task. The worker receives a progress consumer.
Completion, failure and cancellation handlers run on the application thread.
Workers are daemon threads. Cancellation disconnects success and failure
handlers before interrupting the worker, then restores the controls. The
shell only permits one foreground job.

## Reproduction and maintenance

Run `mvn clean verify` for the JUnit suite. Test classes live under
`src/test/java/quest`. IntegrationTest covers 1,000 transfers, maximum sizes,
invalid-only readout and a direct edge-sum oracle. SessionTest locks down
the demonstration. ManualTransferTest covers identity and balance checks.
TraceTest checks intermediate events. CircuitTest checks amplitudes,
entanglement and edits. BenchmarksTest independently reconstructs the
three-seed metrics. DesktopSmoke is a separate executable that exercises
all five pages, checks label bounds, captures PNG files under
`target/screens` and exits.

The test uses an undecorated stage to exclude native borders from the
scene dimensions. The application uses the standard desktop window.
See the [Windows workflow](../.github/workflows/windows.yml) for the
PowerShell invocation. On Linux with a virtual display, prefix the
Java command below with `xvfb-run -a -s '-screen 0 2048x1200x24'`.

```bash
fx=$(printf '%s:' ~/.m2/repository/org/openjfx/javafx-{base,graphics,controls}/27.0.1/*-linux.jar)
java --module-path "${fx%:}" --add-modules javafx.controls \
  --enable-native-access=javafx.graphics \
  -cp target/classes:target/test-classes quest.ui.DesktopSmoke
```

When changing graph order, update mask decoding, circuit labels, settlement
checks and demonstration assertions together. For a new risk feature,
change both sample and live extraction and fit transforms on training data
only. For a new gate, test complex components as well as probabilities.
