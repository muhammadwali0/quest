# Changelog

## 1.1.0 — 26 December 2026

### Windows distribution — 27 December 2026

- Added a per-user Windows x64 installer and SHA-256 file to the existing
  release. The installer bundles Java 27 and JavaFX. Application sources
  and the original release tag are unchanged.
- Verified installation, the running application window, the bundled JVM
  and uninstallation on Windows Server 2025. The desktop smoke test uses
  an undecorated stage to compare scene sizes across platforms.

### Added

- Circuit Playground with editable basis inputs, six gates, four presets,
  complex amplitudes and reproducible measurement histograms.
- Step, play, pause, rewind and speed controls for hash probes, queue links,
  heap adjustments, AVL rotations and graph traversal.
- Manual synthetic transfers with exact amount parsing and a three-transfer
  example where the greedy scheduler misses the optimum.
- Larger hit and miss studies, two hash occupancies, timing dispersion
  and three-seed QAOA comparisons on identical graphs.
- Keyboard shortcuts, compact navigation, adaptive vector drawings and a
  Linux x86-64 packaging workflow with an extracted-window check.

### Fixed

- Keep the qubit map in sync with the selected prefix. Invalidate obsolete
  results on configuration or ledger changes. Interrupt work on navigation.
- Reject stale settlement snapshots even if a reset recreates the same
  transfers. Keep the settlement candidate independent of basis inspection.
- Prevent clipping of longer navigation labels with wider system fonts.

### Verification and documentation

- Expanded to 45 headless tests and a separate JavaFX desktop run covering
  1366×768, 1920×1080 and compact navigation.
- Documented the weighted matching equivalence, measurement boundaries,
  observed results, circuit conventions and manual release fallback.

## 1.0.0 — 26 December 2026

Initial release of the offline synthetic transaction engine.

- Process seeded transfers through a linked queue, validate minor-unit
  balances, reject duplicate IDs and index terminal records chronologically.
- Inspect probing, tombstones, heap extraction, AVL balance, account
  conflicts and breadth-first or depth-first traversal.
- Compare a deterministic greedy batch with the exact independent-set
  optimum and a feasible sampled QAOA selection.
- Train a two-feature logistic regression on synthetic activity and
  inspect held-out confusion counts and metrics.
- Simulate complex amplitudes, six quantum gates, diagonal cost evolution,
  parameter search and seeded measurement.
- Run local workloads with warm-up and median timing. Inspect all five
  JavaFX views or run the console benchmark.
- Verify the core with JUnit and the graphical workflow on a virtual
  display using JDK 27.
