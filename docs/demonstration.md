# Five-minute demonstration

Use JDK 27. Run `mvn javafx:run` or launch the Linux application image.
Select **Reset** in Command Centre to start again. Leave all seeds and
experiment controls at their defaults. Times vary by machine.

1. **Queue and review, 45 seconds.** Reset queues T1–T8 from ledger seed
   51. Select T6, then **Process queue**. The FIFO empties and the pending
   count becomes eight. T6 transfers 941.03 synthetic units and is the only
   flagged transfer. Inspect its probability and the separate holdout metrics.
2. **Structures, 45 seconds.** In Structure Explorer choose **Restore
   examples**. Enter 36. Insert, search and delete it in the hash table.
   Follow probes 7 → 8 → 9 → 10. The deletion leaves a tombstone.
   Dequeue the linked head, extract the maximum and inspect the AVL tree.
   These isolated edits leave the settlement workload intact.
3. **Locks and scheduling, 60 seconds.** In Network Visualiser select T3.
   Inspect its shared accounts and compare BFS with DFS. Greedy selects
   T1, T3 and T8 for 25. Click **Exact**. Of 256 masks the optimum scores
   31 with T1, T2, T7 and T8. The greedy ratio is 80.65% before rounding.
   Leave the batch pending.
4. **Circuit, 75 seconds.** In Quantum Laboratory choose eight qubits,
   depth two, 512 shots and search seed 27. Run QAOA. Inspect the 96-trial
   trace, angles, probability bars and sampled counts. Enter 00000110 in
   the state inspector. T2 and T3 share AC-100, so this state conflicts.
   Inspect 11000011 for the exact selection. In the verified run that mask
   appeared six times and 275 shots were invalid. The inspected state and
   the best feasible sampled candidate are separate.
5. **Commit, 30 seconds.** Scroll to the comparison and select **Settle
   sampled batch**. Return to Command Centre. Four transfers are settled
   and four remain pending. AC-111 now has 4,441.34 and AC-106 has
   5,558.66. The total is still 60,000.00. Use **Last batch** in the
   network view to inspect completed vertices.
6. **Performance, 45 seconds.** Run Benchmark Laboratory with five
   repetitions and seed 27. Read the units on each table. These independent
   workloads do not reuse the demonstration ledger. Compare the 10-qubit
   simulated score ratio with the exact reference.

The command line smoke test in [the guide](codebase-guide.md) covers
the same navigation and settlement path on a graphical display.
