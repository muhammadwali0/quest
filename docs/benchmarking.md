# Benchmark protocol

## Reproduce the measurement

With JDK 27 and Maven in the repository root, run

```sh
mvn clean verify
java -cp target/classes quest.benchmark.Benchmarks
```

The console uses five measured runs, two warm-ups per operation and base
seed 27. Benchmark Laboratory starts with those settings. Its Overview,
Timings and Index study pages share one completed report. Changing the
controls prepares the next run. The results header retains the settings
used for the current report. Cancel discards an unfinished report.

The [raw console output](benchmark-output.txt) was collected on 26 December
2026 at revision `b0b828e`, on Arch Linux 7.3.10-6-omarchy x86-64 with an
Intel Core i7-8665U, eight logical CPUs, approximately 15.4 GiB RAM and
OpenJDK 27.0.1.1. The JVM used its default runtime options. This was a
shared desktop with no CPU pinning or fixed clock. Screenshots show
separate runs.

## Processing

Each row uses a new prefix from the same generator. Median times are
nanoseconds per successful lookup or enqueue/dequeue pair. Throughput is
10⁹ divided by median ledger nanoseconds per input request.

| Requests | Hash hit | AVL hit | Array pair | Linked pair | Ledger requests/s |
| ---: | ---: | ---: | ---: | ---: | ---: |
| 16 | 2,220.81 | 12,136.44 | 1,702.69 | 3,589.00 | 3,714 |
| 64 | 963.30 | 14,985.31 | 2,839.98 | 2,770.81 | 8,694 |
| 256 | 678.34 | 3,303.97 | 806.56 | 781.05 | 35,352 |
| 1,024 | 481.92 | 4,104.97 | 715.66 | 770.97 | 61,462 |

- The small lookup workload shuffles the same existing T-prefixed IDs for
  both structures. Setup is outside the timer. Hash capacity is 2n + 1.
- The FIFO trial allocates a presized ArrayDeque or a linked Line, adds n
  existing transfers and drains them. The array holds contiguous reference
  slots. The list allocates a node per item. Both refer to separate transfer
  objects. Locality and allocation are plausible influences. No cache miss
  or allocation counters were collected.
- Ledger timing starts from a fresh ledger with twelve accounts, includes
  queueing, validation, scoring and repeated greedy settlement after every
  eight requests, and finishes by reading the history size. It includes
  rejected requests. Transaction generation and model training are outside
  the timer. The Command Centre rate measures only review, a different
  interval.

## Independent lookup study

Build fresh indices for 4,096 and 16,384 keys at 50% and 80% hash
occupancy. Each seed generates random hexadecimal prefixes and unique
even suffixes. Odd suffixes guarantee misses. Hits use distinct string
objects with equal contents. The two structures receive identical shuffled
queries. Each timed pass counts the matches. A check outside the timer
verifies both match counts. Construction, shuffling and checking are
excluded. The AVL tree has no hash load factor.

The table reports nanoseconds per query across 15 timed pass averages
for each combination, five per seed for seeds 27, 28 and 29. SD is the
population standard deviation. The application offers all four statistics
for both structures.

| Keys | Load | Query | Hash median | Min | Max | SD | AVL median | Min | Max | SD |
| ---: | ---: | --- | ---: | ---: | ---: | ---: | ---: | ---: | ---: | ---: |
| 4,096 | 50% | Hit | 385.96 | 214.12 | 665.47 | 131.40 | 1,217.72 | 1,011.32 | 1,607.95 | 170.74 |
| 4,096 | 50% | Miss | 264.86 | 256.53 | 315.57 | 21.11 | 1,327.95 | 1,070.80 | 1,471.37 | 99.27 |
| 4,096 | 80% | Hit | 343.85 | 304.54 | 368.91 | 21.89 | 1,011.38 | 892.75 | 1,179.50 | 95.48 |
| 4,096 | 80% | Miss | 992.72 | 711.05 | 1,446.07 | 270.73 | 1,194.42 | 1,111.54 | 1,450.20 | 89.39 |
| 16,384 | 50% | Hit | 322.48 | 230.41 | 543.64 | 76.85 | 1,676.65 | 1,273.98 | 2,229.95 | 274.28 |
| 16,384 | 50% | Miss | 372.95 | 263.73 | 508.22 | 74.43 | 2,273.88 | 1,621.94 | 3,018.38 | 406.80 |
| 16,384 | 80% | Hit | 423.00 | 364.64 | 572.28 | 56.71 | 1,491.77 | 1,277.96 | 1,729.66 | 139.02 |
| 16,384 | 80% | Miss | 1,123.41 | 889.64 | 1,228.76 | 90.98 | 1,942.92 | 1,841.74 | 2,156.17 | 91.70 |

At 16,384 keys the median miss cost for linear probing rose from
372.95 ns to 1,123.41 ns as occupancy increased. The same
run also shows timing variation between repeated AVL workloads with
identical inputs. Load affects only the hash table. The lookup sizes
never enter the exponential solvers.

## Scheduler comparison

For each row, all solvers share the same graph of the first q transfers
from seed 27. The timer excludes building that common graph. It includes
the full solver call, including heap construction for greedy and diagonal
construction, parameter search, sampling and per-state reporting for
simulated QAOA. Greedy and exact have five timed solves. QAOA times pool
five solves at each of three search seeds. Median times below are µs.

| Vertices | Greedy | Exact | QAOA | Greedy ratio | Vector payload in bytes |
| ---: | ---: | ---: | ---: | ---: | ---: |
| 4 | 46.459 | 55.482 | 4,251.993 | 100.00% | 256 |
| 6 | 47.341 | 96.979 | 4,654.090 | 100.00% | 1,024 |
| 8 | 15.220 | 113.667 | 17,439.629 | 100.00% | 4,096 |
| 10 | 13.058 | 555.026 | 66,432.790 | 100.00% | 16,384 |

QAOA uses depth two, 96 angle trials and 512 shots per seed. Each seed
is deterministic, so quality gives one vote to each distinct seed,
independent of timing repetitions. The score is the highest feasible
sampled priority for that seed. The mean and best use only runs with a
feasible shot. The ratio is mean / optimum and the gap is optimum − mean.
With no valid runs the score statistics are unavailable. Feasibility
counts valid shots out of all 1,536. Optimal mass averages the summed
state-vector probabilities of all optimal masks across the three seeds.

| Vertices | Exact | Valid runs | Mean | Best | Ratio | Gap | Feasible shots | Optimal mass |
| ---: | ---: | ---: | ---: | ---: | ---: | ---: | ---: | ---: |
| 4 | 22 | 3/3 | 22.00 | 22 | 100.00% | 0.00 | 93.55% | 46.97% |
| 6 | 28 | 3/3 | 28.00 | 28 | 100.00% | 0.00 | 86.85% | 23.93% |
| 8 | 29 | 3/3 | 28.00 | 29 | 96.55% | 1.00 | 83.72% | 1.17% |
| 10 | 30 | 3/3 | 27.33 | 30 | 91.11% | 2.67 | 32.36% | 1.79% |

Greedy reached the optimum on every seed-27 prefix. The seed-51 demo
and [three-transfer example](algorithms.md#maximum-weight-independent-sets)
show why that result cannot be generalised. At ten vertices a QAOA run
reached 30 while the mean was 27.33. Simulation took longer than enumeration
in every row. These measurements concern the local classical simulator.

## Interpretation and limits

- System.nanoTime brackets each operation. Its result is consumed through
  a volatile checksum after timing. Two warm-ups precede each series.
  Choose an odd repeat count from 1 to 15. Minimum, maximum, median and
  population SD describe observed pass averages. A single observation has
  zero spread by construction.
- Fixed execution order, JIT compilation, garbage collection, CPU frequency,
  other processes, OS scheduling and hardware affect the numbers. The
  smallest workloads are particularly sensitive to loop and timer costs.
  These descriptive measurements provide no confidence interval.
- The vector payload is an estimate of `16 × 2^q` bytes for the real and
  imaginary double arrays alone. It excludes headers, counts, costs,
  result objects and transient vectors. QUEST does not measure JVM heap
  usage or process resident memory.
- The four prefixes overlap. Repeating a search on one graph measures
  seed sensitivity on that graph. It provides no estimate of performance
  on unseen graph families or physical quantum hardware.
