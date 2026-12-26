# Benchmark protocol

## Reproduce

Use JDK 27 and run the following in the repository root.

```sh
mvn clean verify
java -cp target/classes quest.benchmark.Benchmarks
```

The console entry point uses seed 27 and five measured runs. The Benchmark
Laboratory has the same defaults and supports alternative seeds and odd
repeat counts. The measurements below are from the console. Screenshots
represent separate interactive executions. [Raw console output](benchmark-output.txt)
is retained for comparison.

## Measured example

26 December 2026, revision 167e647. Linux 7.3.10-6-omarchy x86-64,
Intel Core i7-8665U, eight logical CPUs, approximately 15.4 GiB RAM,
Arch Linux OpenJDK 27.0.1.1. This was a shared desktop, with no CPU
pinning or fixed clock. The JVM used its default runtime options.

| Requests | Hash ns/lookup | AVL ns/lookup | Array ns/pair | Linked ns/pair | Ledger requests/s |
| ---: | ---: | ---: | ---: | ---: | ---: |
| 16 | 2,847.06 | 19,258.38 | 3,191.31 | 3,307.06 | 2,370 |
| 64 | 864.17 | 8,216.06 | 2,417.02 | 2,362.42 | 7,379 |
| 256 | 1,159.79 | 5,354.70 | 1,159.41 | 1,114.61 | 18,482 |
| 1,024 | 777.94 | 3,677.95 | 1,149.91 | 1,105.52 | 43,521 |

| Vertices | Greedy µs | Exact µs | QAOA µs | Greedy / optimum | Sampled / optimum | Vector bytes |
| ---: | ---: | ---: | ---: | ---: | ---: | ---: |
| 4 | 67.681 | 66.098 | 5,248.141 | 100% | 100% | 256 |
| 6 | 40.324 | 110.636 | 10,005.753 | 100% | 100% | 1,024 |
| 8 | 19.708 | 172.251 | 19,749.345 | 100% | 89.66% | 4,096 |
| 10 | 22.051 | 523.137 | 73,001.786 | 100% | 73.33% | 16,384 |

Here the probing index was faster for successful lookup at every size.
FIFO timings were close and the ordering changed. Greedy happened to
find an optimum on each seed-27 prefix. The seed-51 demo provides a
counterexample. The simulator took longer than exhaustive enumeration
at all four sizes. A single collection of tiny graphs cannot predict
quality on other distributions or larger instances.

## Measurement boundaries

- Each operation has two unreported warm-ups, then a median of the
  measured elapsed times from System.nanoTime. Results feed a volatile
  checksum after each timed section. No explicit collection is requested.
- For n = 16, 64, 256 and 1,024, regenerate the same seeded prefix.
  Build both indices outside the timer. Use the same shuffled successful
  string keys, one lookup per request, with hash capacity 2n+1. Include
  loop and result consumption costs. There are no unsuccessful lookups.
- One FIFO trial constructs a queue, appends n existing transfers, then
  drains it. Divide elapsed time by n to report enqueue/dequeue pairs.
  ArrayDeque is presized. Its reference array has contiguous slots.
  Line allocates a node per entry and traverses pointers. The transfer
  objects are separate in both cases. No cache misses are measured.
- Ledger timing includes constructing a ledger, opening accounts, queuing,
  review, scoring, repeated greedy batches every eight requests, terminal
  indexing and a final history read. Workload generation and model fitting
  are outside the timer. Throughput counts submissions including rejections.
  The Command Centre separately reports mean review latency and reciprocal
  rate for the latest action. These two rates have different boundaries.
- Schedulers receive the same first log₂(n) transfers in a prebuilt graph.
  The benchmark times complete solver calls externally. QAOA includes
  cost construction, 96 trials, depth two, final evolution and 512
  measurements. The interactive solver's own timer begins inside run,
  after construction. No display rendering is timed. If no feasible shot
  occurs, the ratio is missing. Vector payload is 16 × 2ᵠ bytes for the
  real and imaginary arrays. It excludes object headers, other arrays,
  sampled records, JVM heap reservations and transient allocations.

## Limitations

Two warm-ups separate initial execution from reporting but cannot ensure
steady state. JIT compilation may continue across sizes. Class loading,
allocation, garbage collection, CPU frequency, background work, timer
granularity, scheduling and hardware affect the results. Fixed trial order
also favours later runs when code has warmed up. For stronger comparisons,
repeat in fresh JVMs with multiple seeds, collect dispersion and control
machine load. The simulation measures classical software only.
