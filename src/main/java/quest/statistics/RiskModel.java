package quest.statistics;

import java.util.Random;

public final class RiskModel {
    public record Metrics(int tp, int fp, int tn, int fn) {
        public double accuracy() {
            return (tp + tn) / (double) (tp + fp + tn + fn);
        }

        public double precision() {
            return tp / (double) Math.max(1, tp + fp);
        }

        public double recall() {
            return tp / (double) Math.max(1, tp + fn);
        }
    }

    private record Sample(int cents, int frequency, boolean anomalous) {}

    private final double[] weights = new double[3];
    private final double[] mean = new double[2], scale = new double[2];
    private final Metrics metrics;

    public RiskModel(long seed) {
        var random = new Random(seed);
        var train = new Sample[1600];
        for (int i = 0; i < train.length; i++) {
            Sample s = sample(random);
            train[i] = s;
            mean[0] += s.cents;
            mean[1] += s.frequency;
        }
        for (int i = 0; i < 2; i++) mean[i] /= train.length;
        for (Sample s : train) {
            scale[0] += Math.pow(s.cents - mean[0], 2);
            scale[1] += Math.pow(s.frequency - mean[1], 2);
        }
        for (int i = 0; i < 2; i++) scale[i] = Math.sqrt(scale[i] / train.length);
        for (int epoch = 0; epoch < 250; epoch++) {
            double[] gradient = new double[3];
            for (Sample s : train) {
                double error = probability(s.cents, s.frequency) - (s.anomalous ? 1 : 0);
                gradient[0] += error;
                gradient[1] += error * normalise(0, s.cents);
                gradient[2] += error * normalise(1, s.frequency);
            }
            for (int i = 0; i < 3; i++) weights[i] -= 0.35 * gradient[i] / train.length;
        }
        int tp = 0, fp = 0, tn = 0, fn = 0;
        for (int i = 0; i < 400; i++) {
            Sample s = sample(random);
            if (probability(s.cents, s.frequency) >= 0.5) {
                if (s.anomalous) tp++;
                else fp++;
            } else if (s.anomalous) fn++;
            else tn++;
        }
        metrics = new Metrics(tp, fp, tn, fn);
    }

    private static Sample sample(Random random) {
        int cents = random.nextInt(1, 100001);
        int frequency = random.nextInt(8);
        return new Sample(
                cents, frequency, cents + 5500 * frequency + random.nextGaussian() * 6000 > 88000);
    }

    public Metrics metrics() {
        return metrics;
    }

    public static double sigmoid(double x) {
        return 1 / (1 + Math.exp(-x));
    }

    double normalise(int feature, double value) {
        return (value - mean[feature]) / scale[feature];
    }

    public double probability(long cents, int frequency) {
        return sigmoid(
                weights[0]
                        + weights[1] * normalise(0, cents)
                        + weights[2] * normalise(1, frequency));
    }
}
