package quest.quantum;

import java.util.*;
import java.util.random.RandomGenerator;

public final class State {
    public static final int MAX_QUBITS = 16;
    private final int qubits;
    private final double[] real, imag;

    public State(int qubits, int basis) {
        if (qubits < 1 || qubits > MAX_QUBITS)
            throw new IllegalArgumentException("Expected 1–16 qubits");
        this.qubits = qubits;
        real = new double[1 << qubits];
        imag = new double[real.length];
        real[Objects.checkIndex(basis, real.length)] = 1;
    }

    public int size() {
        return real.length;
    }

    public double real(int i) {
        return real[i];
    }

    public double imaginary(int i) {
        return imag[i];
    }

    public double probability(int i) {
        return real[i] * real[i] + imag[i] * imag[i];
    }

    public double normSquared() {
        double total = 0;
        for (int i = 0; i < size(); i++) total += probability(i);
        return total;
    }

    public void normalise() {
        double norm = Math.sqrt(normSquared());
        if (!(norm > 0 && Double.isFinite(norm))) throw new IllegalStateException("Invalid norm");
        for (int i = 0; i < size(); i++) {
            real[i] /= norm;
            imag[i] /= norm;
        }
    }

    private int bit(int q) {
        return 1 << Objects.checkIndex(q, qubits);
    }

    private static void checkAngle(double angle) {
        if (!Double.isFinite(angle)) throw new IllegalArgumentException("Non-finite phase");
    }

    public void h(int q) {
        int b = bit(q);
        double scale = Math.sqrt(.5);
        for (int i = 0; i < size(); i++)
            if ((i & b) == 0) {
                int j = i | b;
                double r = real[i], a = imag[i];
                real[i] = (r + real[j]) * scale;
                imag[i] = (a + imag[j]) * scale;
                real[j] = (r - real[j]) * scale;
                imag[j] = (a - imag[j]) * scale;
            }
    }

    public void x(int q) {
        flip(0, bit(q));
    }

    public void cnot(int control, int target) {
        if (control == target) throw new IllegalArgumentException("Identical wires");
        flip(bit(control), bit(target));
    }

    private void flip(int control, int target) {
        for (int i = 0; i < size(); i++)
            if ((i & (target | control)) == control) {
                int j = i | target;
                double r = real[i], a = imag[i];
                real[i] = real[j];
                imag[i] = imag[j];
                real[j] = r;
                imag[j] = a;
            }
    }

    public void z(int q) {
        int b = bit(q);
        for (int i = 0; i < size(); i++)
            if ((i & b) != 0) {
                real[i] = -real[i];
                imag[i] = -imag[i];
            }
    }

    public void rx(int q, double angle) {
        checkAngle(angle);
        int b = bit(q);
        double c = Math.cos(angle / 2), s = Math.sin(angle / 2);
        for (int i = 0; i < size(); i++)
            if ((i & b) == 0) {
                int j = i | b;
                double r = real[i], a = imag[i];
                real[i] = c * r + s * imag[j];
                imag[i] = c * a - s * real[j];
                real[j] = c * real[j] + s * a;
                imag[j] = c * imag[j] - s * r;
            }
    }

    public void rz(int q, double angle) {
        checkAngle(angle);
        int b = bit(q);
        for (int i = 0; i < size(); i++) phase(i, (i & b) == 0 ? -angle / 2 : angle / 2);
    }

    void phase(int i, double angle) {
        double c = Math.cos(angle), s = Math.sin(angle);
        double r = real[i];
        real[i] = c * r - s * imag[i];
        imag[i] = s * r + c * imag[i];
    }

    public int sample(RandomGenerator random) {
        double draw = random.nextDouble();
        int last = 0;
        for (int i = 0; i < size(); i++) {
            double mass = probability(i);
            if (mass > 0) last = i;
            draw -= mass;
            if (draw < 0) return i;
        }
        return last;
    }
}
