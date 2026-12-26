package quest;

import static org.junit.jupiter.api.Assertions.*;

import org.junit.jupiter.api.Test;

import quest.quantum.State;

import java.util.Random;

class StateTest {
    static final double EPS = 1e-12;

    @Test
    void bell() {
        var s = new State(2, 0);
        s.h(0);
        s.cnot(0, 1);
        assertEquals(.5, s.probability(0), EPS);
        assertEquals(.5, s.probability(3), EPS);
        assertEquals(0, s.probability(1));
        var rng = new Random(91);
        int ones = 0;
        for (int i = 0; i < 10000; i++) {
            int sample = s.sample(rng);
            assertTrue(sample == 0 || sample == 3);
            if (sample == 3) ones++;
        }
        assertEquals(5000, ones, 200);
        s.cnot(0, 1);
        s.h(0);
        assertEquals(1, s.probability(0), EPS);
    }

    @Test
    void phases() {
        var s = new State(1, 0);
        s.x(0);
        s.z(0);
        assertEquals(-1, s.real(1));
        s.rz(0, Math.PI);
        assertEquals(-1, s.imaginary(1), EPS);
        s.rx(0, Math.PI);
        assertEquals(-1, s.real(0), EPS);
        s.rz(0, Math.PI);
        assertEquals(1, s.imaginary(0), EPS);
        s.h(0);
        assertEquals(Math.sqrt(.5), s.imaginary(1), EPS);
    }

    @Test
    void unitary() {
        var s = new State(8, 135);
        var rng = new Random(32);
        for (int i = 0; i < 100; i++) {
            s.rx(i % 8, rng.nextDouble());
            s.rz(i % 8, rng.nextDouble());
            s.h(i % 8);
            s.cnot(i % 8, (i + 1) % 8);
            assertEquals(1, s.normSquared(), EPS);
        }
        s.normalise();
        assertEquals(1, s.normSquared(), EPS);
    }

    @Test
    void bounds() {
        assertThrows(IllegalArgumentException.class, () -> new State(17, 0));
        assertThrows(IndexOutOfBoundsException.class, () -> new State(1, 2));
        var s = new State(1, 0);
        assertThrows(IllegalArgumentException.class, () -> s.cnot(0, 0));
        assertThrows(IndexOutOfBoundsException.class, () -> s.h(-1));
        assertThrows(IllegalArgumentException.class, () -> s.rx(0, Double.NaN));
    }
}
