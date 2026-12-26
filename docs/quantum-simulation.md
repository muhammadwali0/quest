# Circuit simulation and settlement

## State convention

For n qubits there are 2ⁿ basis states. An n-qubit pure state is a vector
of complex numbers αₓ = aₓ + i bₓ with Σₓ |αₓ|² = 1. The array index x is
the unsigned representation of a basis bitstring. Wire q0 is the least
significant bit, printed on the right. In settlement mode a set bit selects the
transfer at that position in the graph snapshot. The graph preserves queue order.

`State` stores the two components in parallel double arrays. A basis
constructor assigns one real amplitude of 1. A gate on wire j pairs the
indices i and i + 2ʲ for which bit j of i is zero. Each update saves the old
components needed by its partner. Different pairs are disjoint.

| Gate | Action on pair (a,b) of complex amplitudes |
| --- | --- |
| H | (a+b, a−b) / √2 |
| X | (b,a) |
| Z | (a,−b) |
| CNOT | Swap only when the distinct control bit is set |
| RX(θ) | (ca−isb, cb−isa) for c = cos(θ/2), s = sin(θ/2) |
| RZ(θ) | (a exp(−iθ/2), b exp(iθ/2)) |

All angles are radians. The gate tests check unit norm before any explicit
normalisation. QAOA fails when the final squared norm differs from one by
more than 10⁻⁹. It does not renormalise away gate errors.

Applying H on q0 to |00⟩, then CNOT from q0 to q1, produces
(|00⟩ + |11⟩)/√2. This state is entangled. Neither qubit alone has a
definite outcome, but their measured values agree. `sample` draws from
the cumulative squared magnitudes without modifying the vector. Repeated
draws represent independent preparations and measurements. A shot count
can differ from its expected value.

## Circuit Playground

Choose one to four wires. Each wire count starts a new circuit in the zero
basis state. Click an input ket to flip that initial bit and run the current
sequence. Change **Target** to cycle the destination. For CNOT choose a
different **Control** wire. RX and RZ read the angle field when appended.
Hover over a rotation to inspect the angle stored with that gate.

The editor holds up to twelve gates. Adding a gate or undoing one clears
the previous output. **Execute** constructs a fresh state and applies the
steps from left to right. **Reset circuit** clears the steps and prepares
the selected input again. Changing a target or the angle field alone has
no effect on a stored step.

| Example | Operations in time order | Ideal probabilities |
| --- | --- | --- |
| Superposition | H on q0 | 0 and 1 each ½ |
| Bell | H on q0, CNOT q0 → q1 | 00 and 11 each ½ |
| Interference | H, Z, H on q0 | 1 with certainty |
| GHZ | Bell steps, then CNOT q1 → q2 | 000 and 111 each ½ |

For interference the first H produces (1,1)/√2. Z changes the second
sign. The final H gives ((1−1)/2, (1+1)/2) = (0,1). The probability
bars before the last H cannot reveal the relative sign. The amplitude
column can.

**Sample 512** adds independent draws to the histogram. Each execution
resets the generator to seed 27. Two clicks without edits advance one
stream to 1,024 shots. The exact amplitudes and probabilities stay fixed.
Destructive measurement would project the state onto one outcome and
subsequent measurements of that state would repeat it. The playground
models repeated preparation and readout instead. In the verified first
Bell sample, 251 shots gave 00 and 261 gave 11.

## Cost Hamiltonian

For each undirected conflict edge (i,j) counted once, maximise

```text
C(x) = Σᵢ wᵢ xᵢ − P Σ₍ᵢ,ⱼ₎ xᵢ xⱼ       P = 1 + maxᵢ wᵢ
```

This is a maximisation QUBO. For an upper triangular matrix, put wᵢ on
the diagonal and −P above the diagonal on edges. In a symmetric matrix
each mirrored entry would need −P/2. Removing any selected vertex incident
to k ≥ 1 violated edges changes the score by kP − wᵢ > 0. Thus every global
maximum is feasible. A positive score alone does not prove feasibility.

The diagonal Hamiltonian H_C has eigenvalue C(x) on |x⟩. Equivalently,
substitute the projector (I − Zᵢ)/2 for xᵢ. The simulator applies the
diagonal directly. Clearing the lowest set bit of x gives a smaller index
whose score has already been calculated. Adding that vertex earns its
weight and incurs P for each neighbour still present.

For weights 9, 6, 6 and edges (0,1), (0,2), P = 10. State 011 scores
5 with a violation. State 110 scores 12 without violations. The cost layer
multiplies their amplitudes by exp(−5iγ) and exp(−12iγ), respectively.
This changes phases alone. The mixer converts relative phases to changes
in measurement probabilities.

## Variational search

1. Prepare |0…0⟩ and apply H on every wire.
2. For each of p layers apply exp(−iγ H_C), then exp(−iβ Σ Xᵢ).
   The mixer terms commute, so each wire receives RX(2β).
3. Evaluate Σₓ C(x)|αₓ|² over the entire vector. This is the penalised
   expectation including invalid states. It is distinct from the best
   feasible sampled priority.
4. Trial zero uses zero angles. Trials 1–47 draw γ in [−π,π) and β in
   [0,π). Trials 48–95 perturb the best angles with Gaussian noise,
   scaling standard deviations by (96−trial)/96 and dividing the γ
   deviation by P. Wrap γ modulo 2π and β modulo π. The latter changes
   at most a global phase. The chart plots the running maximum.
5. Rebuild the best circuit. Use the same seeded random stream for shots.
   Count every readout. Retain the first highest-scoring feasible sample.
   No feasible sample yields an absent candidate. The zero mask is feasible
   but cannot trigger settlement. The ledger checks the original snapshot
   and its locks again, including when the experiment uses a prefix.

The selected ratio is priority / optimum and the absolute gap is optimum
minus priority. Feasibility is the observed fraction of valid shots.
Optimal probability sums the **vector probabilities** of all feasible masks
with the exact optimal score. Exact search supplies this reference only
after the problem is defined. The parameter search never uses it.

## Bounds and interpretation

The state payload is 16 × 2ⁿ bytes before object headers. The simulator
accepts 1–16 wires (at most 1 MiB of amplitude payload). Settlement optimisation uses
1–10 wires, 1–4 layers and at most 8,192 shots. Scores, counts, result
records and temporary allocations use additional memory. Time for R
trials and S linear-scan shots is O((Rpn + S)2ⁿ), with O(2ⁿ) vector
storage. These ideal, noiseless simulations run on a classical processor.
The laboratory reports local simulation time after diagonal construction.
The [benchmark comparison](benchmarking.md) includes that construction.
Neither timing measures physical gate execution or establishes a quantum
speedup. See the [matching interpretation](algorithms.md#why-the-same-problem-is-a-matching)
for a polynomial alternative to mask enumeration.
