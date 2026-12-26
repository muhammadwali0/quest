# Algorithms and invariants

## Account lookup

`Index` maps a string to floorMod(hashCode, capacity). This handles negative
hash codes. A key comparison uses string equality, so collisions cannot alias
accounts. The probe moves one slot at a time and wraps at capacity.

Three slot states matter. A never-used slot ends a miss. A live slot may
match the key. A tombstone is a reusable position that cannot end a search.
Insertion records the first vacancy while continuing to check for a duplicate.
After at most one complete circuit the operation must stop. Null values are
forbidden, so a missing lookup unambiguously returns null. The collision
counter sums circular displacement from the home slot on successful insertion.
A trace callback records the hash, home slot, occupied slots, wrap-around
and the first reusable position. A duplicate found after a tombstone
still prevents insertion.

```text
capacity 3       slot 0     slot 1     slot 2
insert A,D,G       D          G          A     all hash to 2
delete A           D          G          ×
find G             2 → 0 → 1                   crosses the tombstone
insert J           D          G          J     reuses 2 after checking 0,1
```

The ledger fixes capacity at 31 for twelve generated accounts. No automatic
resizing occurs. A full live table refuses a new key.

## Incoming FIFO and priority heap

`Line` owns a front node, a rear node and a size. Appending to an empty
queue sets both ends. Removing its only item clears both. Empty peek and
dequeue return null. A visit follows next pointers without consuming data.

`MaxHeap` stores occupied entries in a contiguous prefix. The parent of i
is floor((i−1)/2) for i > 0. Children are 2i+1 and 2i+2. Insert moves
smaller parents down to open a position. Extraction removes the root, holds
the final entry aside, then moves the larger child up until that entry fits.
The scheduler compares priority first, then favours the smaller transfer ID.
The explorer uses ordinary integer order. Appending 8 to [7, 3, 6, 1]
compares it with 3, then 7. The final array is [8, 7, 6, 1, 3].
Extraction moves 3 to the root, compares 7 with 6 and then 3 with 7.
The sift ends above 1, restoring the original array.

```text
          9                7
        /   \    pop     /   \
       7     6   ───→   3     6
      /
     3
```

## Chronological indexing

`Avl` assigns height zero to a missing child and one to a leaf. A node's
balance is left height minus right height. Recompute heights while returning
from insertion. At +2 rotate right, first rotating the left child left if
it leans right. At −2 use the mirrored operations. Update the former root
before its replacement. Equal comparison keys fail without changing size.

```text
insert 30, 10, 20          left at 10          right at 30
        30                     30                    20
       /                      /                     /  \
     10                      20                   10    30
       \                    /
        20                10
```

The ledger indexes terminal transfers by timestamp then ID. Equal timestamps
are legal. A separate ID index rejects replay even before review. In-order
traversal produces chronological history. A bounded right-first traversal
returns the newest k records. The append-only history has no deletion path.

## Conflicts

The graph is a bit-packed adjacency matrix. Each row is an int. Bit j of
row i indicates a shared endpoint with j. Test each unordered pair once
and set both directions. The diagonal stays clear. This works for debits,
credits, reverse transfers and two transfers sharing both accounts.

BFS marks a vertex when enqueuing it. DFS marks before recursing. Each
scans neighbour indices in ascending order and stops at the end of the
starting component. For edges 0–1, 0–2 and 1–3, BFS from 0 visits
0,1,2,3 while DFS visits 0,1,3,2. An isolated vertex visits only itself.
The optional BFS snapshots after expansion are [1,2], [2,3], [3], [].
DFS snapshots at entry are [0], [0,1], [0,1,3], [0,2]. The last path
shows the return from 3 and 1 before descending to 2.

A selection is valid if it contains no bits outside the graph and each
selected row has empty intersection with the remaining selection. Selection
zero is mathematically independent. Settlement requires a nonempty batch.

## Maximum-weight independent sets

```text
          T2 (B → C, 6)
           |
          T1 (A → B, 9) ─── T3 (A → D, 6)
```

Greedy extracts T1, then defers T2 and T3. It returns a maximal independent
set with weight 9. Exact enumeration checks all eight masks and selects
110, weight 12. The approximation ratio is 9/12 and the absolute gap is 3.
For an empty graph the ratio is defined as 1. Exact ties retain the first
mask in numeric order. Greedy counts edges from each deferred candidate
to selections already accepted at that instant. Exact counts infeasible
masks instead. These two counters measure different quantities.

## Why the same problem is a matching

Take a fixed snapshot of valid pending transfers. Build an undirected
account multigraph with one vertex per account and one distinct edge per
transfer. Preserve the direction on the transfer for accounting. Direction
plays no part in locking. A debit and a credit at the same account still
conflict. Self-transfers have already failed review.

The conflict graph is the simple [line graph](https://networkx.org/documentation/stable/reference/generated/networkx.generators.line.line_graph.html)
of that multigraph. Two distinct transfer vertices are adjacent exactly
when their account edges share at least one endpoint. Parallel or reversed
payments remain separate vertices with a single conflict between them.

```text
account edges      C ──6── B ──9── A ──6── D
                     T2      T1      T3

conflict vertices     T2 ─── T1 ─── T3
matching              T2             T3       weight 12
```

Every independent set therefore selects pairwise endpoint-disjoint edges,
which form a matching. The converse follows from the same adjacency rule.
Transfer priorities become edge weights and the two objective sums agree.
Maximising weight can select fewer edges than maximising cardinality.

General maximum-weight matching admits polynomial-time blossom algorithms.
One [primal-dual implementation](https://networkx.org/documentation/stable/reference/algorithms/generated/networkx.algorithms.matching.max_weight_matching.html)
takes O(a³) time for a simple graph of a accounts. For a single snapshot
one can retain a heaviest edge per parallel class, mapping it back to a
specific transfer afterwards. A matching can use at most one such edge.

QUEST enumerates masks up to 20 vertices because this gives an auditable
reference, deterministic tie-breaking and a direct comparison with every
quantum basis configuration. Exponential cost is a property of the chosen
reference algorithm and state-vector simulation. The endpoint-only
scheduling problem itself has a polynomial solution. The equivalence
concerns one batch and makes no claim about optimising a sequence of
settlements with changing balances.

## Costs

Let n be the number of items, m the slot capacity and k the requested
output count. String operations assume short identifiers.

| Operation | Time | Storage |
| --- | --- | --- |
| Probing | Expected O(1) at low load, worst O(m) | O(m) table |
| FIFO enqueue, peek, dequeue | O(1) | O(n) nodes, O(1) per operation |
| Heap peek, update | O(1), O(log n) | O(capacity) array |
| AVL find, insert | O(log n) | O(n) tree, O(log n) insertion stack |
| AVL traversal, latest k | O(n), O(log n + k) | O(log n) stack plus output |
| Graph construction | O(n²) | n integer rows for n ≤ 20 |
| Adjacency, independent set | O(1), O(number selected) | O(1) extra |
| BFS, DFS | O(n²) worst | O(n) queue or recursion |
| Greedy on constructed graph | O(n log n) | O(n) heap |
| Exact on constructed graph | O(n 2ⁿ) worst | O(1) extra |
| Batch settlement | O(n² + n log h) for h terminal records, bounded account table | O(n) temporary plus history |

These bounds exclude optional recordings. In the explorer, a step retains
one complete small drawing. With f steps on n elements this costs O(fn)
visual elements. AVL horizontal placement also searches the in-order list
for each node, bounded here by 15 keys. Saving every BFS frontier or DFS
path can use O(n²) space. Ordinary solvers run without these listeners.

The graph bounds make intersection a single word operation. A general
bit matrix needs Θ(n²) bits. For large sparse workloads a neighbour list
would use O(n + edges) storage and allow linear traversal in that size.
QUEST deliberately caps snapshots at 20 vertices and QAOA at ten.
See [the circuit notes](quantum-simulation.md) for exponential state costs.
