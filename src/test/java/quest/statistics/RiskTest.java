package quest.statistics;

import static org.junit.jupiter.api.Assertions.*;

import org.junit.jupiter.api.Test;

import java.util.Random;

class RiskTest {
    @Test
    void trainingStatistics() {
        var model = new RiskModel(19);
        var random = new Random(19);
        double sum = 0, squares = 0;
        for (int i = 0; i < 1600; i++) {
            double value = model.normalise(0, random.nextInt(1, 100001));
            random.nextInt(8);
            random.nextGaussian();
            sum += value;
            squares += value * value;
        }
        assertEquals(0, sum / 1600, 1e-10);
        assertEquals(1, squares / 1600, 1e-10);
    }

    @Test
    void holdout() {
        assertEquals(.5, RiskModel.sigmoid(0));
        assertEquals(0, RiskModel.sigmoid(-1000));
        assertEquals(1, RiskModel.sigmoid(1000));
        var model = new RiskModel(27);
        var metrics = model.metrics();
        assertEquals(metrics, new RiskModel(27).metrics());
        assertEquals(400, metrics.tp() + metrics.tn() + metrics.fp() + metrics.fn());
        assertTrue(metrics.accuracy() > .85 && metrics.precision() > .75 && metrics.recall() > .75);
        assertTrue(model.probability(100, 0) < .5);
        assertTrue(model.probability(99000, 5) > .5);
        assertTrue(model.probability(Long.MAX_VALUE, 0) <= 1);
    }
}
