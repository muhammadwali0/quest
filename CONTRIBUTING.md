# Contributing to QUEST

Install JDK 27 and Maven 3.9 or later. Confirm the active runtime with
`mvn -v`. Run `mvn clean verify` from the repository root.

Branch from current main using feat/, fix/, test/, docs/ or chore/ and a
short hyphenated name. Keep each Conventional Commit focused, for example
`fix: validate receiver capacity before settlement`.

Use explicit Java, synthetic inputs and fixed seeds. Cover boundary cases,
preserve ledger invariants and document changes to mathematical conventions.
Keep computation independent of JavaFX. Open a pull request describing the
reason, measured impact and verification. Inspect the diff, wait for checks
and merge with a merge commit. Delete the merged branch.

For graphical changes, run [DesktopSmoke](docs/codebase-guide.md#reproduction-and-maintenance)
and inspect all affected views at laptop and desktop sizes. Use
[the release guide](docs/release.md) for packaging checks.
