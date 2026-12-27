# Five-minute demonstration

Launch QUEST from the Windows Start menu or the Linux application image.
For a source build, use JDK 27 and run `mvn javafx:run`.
Select **Reset** in Command Centre to start again. Leave all seeds and
experiment controls at their defaults. Times vary by machine. Ctrl+1
through Ctrl+5 switch between the five views in navigation order.

1. **Queue and review, 45 seconds.** Reset queues T1–T8 from ledger seed
   51. Select T6, then **Process queue**. The FIFO empties and the pending
   count becomes eight. T6 transfers 941.03 synthetic units and is the only
   flagged transfer. Inspect its probability and the separate holdout metrics.
2. **Structures, 45 seconds.** In Structure Explorer choose **Restore
   examples**. Enter 36. Insert, search and delete it in the hash table.
   Use **Rewind** and **Step** to follow probes 7 → 8 → 9 → 10. Reinsert
   36 to reuse the tombstone. Dequeue the linked head, extract the heap
   maximum and inspect the AVL tree. **Play** and **Pause** control the
   recording. The speed slider goes from 0.5× to 3×. These examples
   leave the settlement workload intact.
3. **Locks and scheduling, 60 seconds.** In Network Visualiser select T3.
   Choose **BFS**, rewind and step to T2. The remaining queue contains
   T4, T5 and T7. **DFS** shows the recursive path. Greedy selects
   T1, T3 and T8 for 25. Click **Exact**. Of 256 masks the optimum scores
   31 with T1, T2, T7 and T8. The greedy ratio is 80.65% before rounding.
   Leave the batch pending.
4. **Circuit, 75 seconds.** In Quantum Laboratory choose eight qubits,
   depth two, 512 shots and search seed 27. Run QAOA. Inspect the 96-trial
   trace, angles, probability bars and sampled counts. Changing a parameter
   clears the comparison. Enter 00000110 in
   the state inspector. T2 and T3 share AC-100, so this state conflicts.
   Inspect 11000011 for the exact selection. In the verified run that mask
   appeared six times and 275 shots were invalid. The inspected state and
   the best feasible sampled candidate are separate. Switch to **Circuit
   Playground**, choose **Bell** and **Sample 512**. Only 00 and 11 have
   nonzero probability. Return to **Settlement Optimisation**.
5. **Commit, 30 seconds.** Scroll to the comparison and select **Settle
   sampled batch**. Return to Command Centre. Four transfers are settled
   and four remain pending. AC-111 now has 4,441.34 and AC-106 has
   5,558.66. The total is still 60,000.00. Use **Last batch** in the
   network view to inspect completed vertices.
6. **Performance, 45 seconds.** Run Benchmark Laboratory with five
   repetitions and seed 27. Read the units on each table. These independent
   workloads do not reuse the demonstration ledger. Compare the 10-qubit
   mean QAOA ratio of 91.11% for search seeds 27–29 with the exact
   reference. In **Index study**, compare misses at 50% and 80% load.
   Use **Timings** to switch between the median and dispersion measures.

## Optional experiments

- **Manual transfer.** Reset, select **New transfer** and keep AC-100 and
  AC-101. Enter 25.99 and priority 100. Choose **Queue transfer**, then
  **Process queue** and **Settle greedy**. T9 settles and the balances
  become 4,974.01 and 5,025.99. An invalid amount keeps the form open.
- **Greedy example.** In **New transfer** select **Replace session with
  greedy example** and confirm **Start example**. This clears balances
  and history and opens a fresh synthetic ledger. Process the three
  transfers. In Network Visualiser greedy scores 9, while **Exact**
  selects T2 and T3 for 12. Reset restores the eight-transfer scenario.
- **Circuit editor.** Choose two wires, append H on q0, change target to
  q1 and control to q0, then append CNOT. Execute and sample. The
  [circuit guide](quantum-simulation.md#circuit-playground) explains the
  result, undo behaviour, rotation inputs and the GHZ example.

The command line smoke test in [the guide](codebase-guide.md) covers
the same navigation and settlement path on a graphical display.
