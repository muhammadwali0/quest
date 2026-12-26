package quest.quantum;

import static org.junit.jupiter.api.Assertions.*;

import static quest.quantum.Circuit.Gate.*;

import org.junit.jupiter.api.Test;

import java.util.*;

class CircuitTest {
    @Test
    void correlatedExamples() {
        for (String name : List.of("Bell", "GHZ")) {
            var circuit = Circuit.example(name);
            var state = circuit.execute();
            int end = state.size() - 1;
            assertEquals(.5, state.probability(0), 1e-12);
            assertEquals(.5, state.probability(end), 1e-12);
            var rng = new Random(27);
            int high = 0;
            for (int i = 0; i < 4096; i++) {
                int shot = state.sample(rng);
                assertTrue(shot == 0 || shot == end);
                if (shot == end) high++;
            }
            assertEquals(2048, high, 150);
            assertEquals(1, state.normSquared(), 1e-12);
            assertEquals(.5, state.probability(0), 1e-12);
        }
    }

    @Test
    void inputAndGateOrder() {
        var c = new Circuit(2, 0);
        c.flipInput(1);
        c.append(X, 0, 0, 0);
        c.append(RZ, 1, 0, Math.PI);
        assertEquals(1, c.execute().imaginary(3), 1e-12);
        c.append(RX, 0, 0, Math.PI);
        assertEquals(1, c.execute().real(2), 1e-12);
        c.undo();
        assertEquals(2, c.steps().size());
        c.reset();
        assertTrue(c.steps().isEmpty());
        assertEquals(1, c.execute().probability(2));
        assertEquals(1, Circuit.example("Interference").execute().probability(1), 1e-12);
        assertEquals(.5, Circuit.example("Superposition").execute().probability(0), 1e-12);
    }

    @Test
    void safeEdits() {
        var c = new Circuit(1, 0);
        assertThrows(IllegalArgumentException.class, () -> c.append(CNOT, 0, 0, 0));
        assertThrows(IllegalArgumentException.class, () -> c.append(RZ, 0, 0, Double.NaN));
        assertThrows(IllegalArgumentException.class, () -> new Circuit(5, 0));
        for (int i = 0; i < 12; i++) c.append(H, 0, 0, 0);
        assertThrows(IllegalStateException.class, () -> c.append(H, 0, 0, 0));
        assertEquals(1, c.execute().probability(0), 1e-12);
    }
}
