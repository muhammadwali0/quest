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

![Three-qubit GHZ preparation, amplitudes and sampled measurements](assets/screens/playground.png)

## What's new in 1.1.0

- Build a circuit on up to four wires, run the Bell, GHZ, superposition
  and interference examples, and compare exact probabilities with repeated
  [measurements](docs/quantum-simulation.md#circuit-playground).
- Step through actual probing, queue, heap and AVL operations. Follow the
  [BFS queue](assets/screens/traversal.png) or DFS path on the lock graph.
- Queue a [custom synthetic transfer](assets/screens/transfer.png) or try
  the three-transfer example where greedy scores 9 and exact scores 12.
- Inspect [lookup distributions](assets/screens/indices.png) at two load
  factors, and compare three QAOA search seeds on each fixed graph.

## Run

Download the [Windows x64 installer](https://github.com/muhammadwali0/quest/releases/download/v1.1.0/QUEST-1.1.0-windows-x64.exe)
or the [Linux x86-64 archive](https://github.com/muhammadwali0/quest/releases/download/v1.1.0/QUEST-1.1.0-linux-x64.tar.gz).
Both include Java 27 and JavaFX. The packages are unsigned. See the
[release guide](docs/release.md) for checksums and launch instructions.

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
Use Ctrl+1 through Ctrl+5 for direct navigation.

## Workspace

| View | What to inspect |
| --- | --- |
| [Command Centre](assets/screens/command.png) | Manual and generated transfers, FIFO review, anomaly scores, balances and settlement |
| [Structure Explorer](assets/screens/explorer.png) | Step, rewind and play recorded probes, queue links, heap movements and AVL rotations |
| [Network Visualiser](assets/screens/network.png) | Shared endpoints, animated traversal, greedy and exact masks, previous settlement |
| [Quantum Laboratory](assets/screens/quantum.png) | Circuit Playground and Settlement Optimisation with a [detailed comparison](assets/screens/comparison.png) |
| [Benchmark Laboratory](assets/screens/benchmark.png) | Multi-seed results, hit and miss queries, dispersion and [solver timings](assets/screens/timings.png) |

![Settlement circuit, angle search and measurement inspector](assets/screens/quantum-wide.png)

## Design

The ledger indexes accounts with linear probing, queues incoming transfers
in linked nodes and stores terminal records in chronological AVL order.
A logistic regression trained on synthetic data assigns an advisory score.
Each pair of transactions sharing an endpoint forms an edge. The heap
scheduler, exhaustive search and state-vector QAOA use the same vertex
order and masks. JavaFX workers isolate expensive experiments from
interactive settlement. Under these endpoint locks, independent batches
correspond to [weighted matchings](docs/algorithms.md#why-the-same-problem-is-a-matching).
Enumeration gives a transparent reference for small graphs. Polynomial
matching algorithms exist for this model.

## Verification

`mvn clean verify` runs the 45-test headless JUnit suite. GitHub Actions also runs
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
at most 20 transactions. The editor allows 1–4 qubits and 12 gates. The
state vector supports up to 16 qubits. QAOA uses
at most 10 qubits, four layers and 8,192 shots. Of the included solvers,
only enumeration certifies optimality. Simulation runs on a classical
processor. The synthetic classifier has no demonstrated real-world
fraud-detection reliability. Desktop checks cover Linux x86-64 and a
Windows Server 2025 x64 runner.

No software licence has been selected for QUEST.
