<img src="assets/quest.svg" width="68" alt="QUEST hexagonal mark">

# QUEST

**Quantum-Enhanced Unified Engine for Settlement and Transactions**

[![Verify](https://github.com/muhammadwali0/quest/actions/workflows/ci.yml/badge.svg?branch=main)](https://github.com/muhammadwali0/quest/actions/workflows/ci.yml)

QUEST is a local JavaFX tool for experimenting with transaction scheduling.
It turns synthetic transfers into a conflict graph, compares three ways
to select a high-priority batch and rechecks every account lock before
moving simulated balances. No real accounts, money or network services
are involved.

In the default eight-transfer scenario, taking the highest priority first
scores 25. Exhaustive search finds a batch worth 31. The quantum laboratory
lets you inspect how a simulated circuit distributes probability across
all 256 masks, including configurations that cannot settle.

![Executed quantum circuit and probability inspection](assets/screens/quantum-wide.png)

## Run

For Linux x86-64, the [release archive](https://github.com/muhammadwali0/quest/releases/latest)
includes a Java 27 runtime. Follow the [launch instructions](docs/release.md).

Building or running from source requires **JDK 27** and Maven 3.9 or later.
Maven must itself run on Java 27. Set JAVA_HOME and PATH accordingly.
The build enforces the version, selects the matching JDK toolchain and
compiles with release 27. No preview options are required.

```sh
git clone https://github.com/muhammadwali0/quest.git
cd quest
mvn -v
mvn clean verify
mvn javafx:run
```

The first build and launch download dependencies and plugins including
JavaFX 27.0.1. A graphical desktop is required for launch. On Linux use
a GTK 3 desktop with an X11 display or XWayland. After caching dependencies,
use `mvn -o clean verify` and `mvn -o javafx:run`. The ordinary Maven jar
requires JavaFX on the module path.

For a quick start, click **Process queue**, open **Network Visualiser**
and choose **Exact**. In **Quantum Laboratory**, run QAOA with the
defaults before settling a batch. Follow the
[five-minute demonstration](docs/demonstration.md) for expected results.

## Workspace

| View | What to inspect |
| --- | --- |
| [Command Centre](assets/screens/command.png) | FIFO review, per-transfer probability, synthetic balances, latency, settlement and recent history |
| [Structure Explorer](assets/screens/explorer.png) | Probing and tombstones, queue links, heap indices and AVL rotations in isolated examples |
| [Network Visualiser](assets/screens/network.png) | Shared endpoints, component traversal, greedy and exact masks, previous settlement |
| [Quantum Laboratory](assets/screens/quantum.png) | Executed layers, angle search, complex amplitudes, sampled counts, feasibility and gaps |
| [Benchmark Laboratory](assets/screens/benchmark.png) | Seeded lookup, FIFO, ledger and solver measurements with separate warm-ups |

## Design

The ledger indexes accounts with linear probing, queues incoming transfers
in linked nodes and stores terminal records in chronological AVL order.
A logistic regression trained on synthetic data assigns an advisory score.
Each pair of transactions sharing an endpoint forms an edge. The heap
scheduler, exhaustive search and state-vector QAOA use the same vertex
order and masks. JavaFX workers isolate expensive experiments from
interactive settlement.

## Verification

`mvn clean verify` runs the headless JUnit suite. GitHub Actions also runs
a separate JavaFX smoke test on a virtual display. See the
[developer guide](docs/codebase-guide.md#reproduction-and-maintenance)
for local screenshots and test instructions.

Run the benchmark independently after compilation.

```sh
java -cp target/classes quest.benchmark.Benchmarks
```

## Documentation

- [Architecture and transaction lifecycle](docs/architecture.md)
- [Algorithms, worked examples and complexity](docs/algorithms.md)
- [State vectors, QUBO and QAOA](docs/quantum-simulation.md)
- [Benchmark protocol and observed results](docs/benchmarking.md)
- [Source guide and statistical model](docs/codebase-guide.md)
- [Demonstration](docs/demonstration.md)
- [Contribution guidelines](CONTRIBUTING.md)
- [Release guide](docs/release.md) and [changelog](CHANGELOG.md)

## Limits and licensing

State is volatile. Reset or exit discards the simulation. A snapshot has
at most 20 transactions. The simulator allows 16 qubits, and QAOA uses
at most 10 qubits, four layers and 8,192 shots. Only exhaustive search
certifies optimality. Simulation runs on a classical processor. The
synthetic classifier has no demonstrated real-world fraud-detection
reliability. Desktop verification covers Linux x86-64.

No software licence has been selected for QUEST.
