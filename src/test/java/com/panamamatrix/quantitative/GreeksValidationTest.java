package com.panamamatrix.quantitative;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;

class GreeksValidationTest {

    private static final float RATE = 0.03f;
    private static final float VOLATILITY = 0.2f;
    private static final float MATURITY = 1.5f;
    private static final double TOLERANCE = 1.0e-4;

    @Test
    void vectorizedCallGreeksMatchBlackScholesReferenceAcrossTail() {
        int count = 19;
        float[] spots = new float[count];
        float[] strikes = new float[count];
        float[] delta = new float[count];
        float[] gamma = new float[count];
        float[] vega = new float[count];
        float[] theta = new float[count];

        for (int i = 0; i < count; i++) {
            spots[i] = 85.0f + i * 1.75f;
            strikes[i] = 92.0f + (i % 7) * 2.25f;
        }

        VectorizedBlackScholesGreeks.calculateCallGreeks(
                spots, strikes, RATE, VOLATILITY, MATURITY,
                delta, gamma, vega, theta);

        for (int i = 0; i < count; i++) {
            double[] expected = referenceCallGreeks(spots[i], strikes[i]);
            assertEquals(expected[0], delta[i], TOLERANCE, "Delta at " + i);
            assertEquals(expected[1], gamma[i], TOLERANCE, "Gamma at " + i);
            assertEquals(expected[2], vega[i], TOLERANCE, "Vega at " + i);
            assertEquals(expected[3], theta[i], TOLERANCE, "Theta at " + i);
        }
    }

    private static double[] referenceCallGreeks(double spot, double strike) {
        double sqrtTime = Math.sqrt(MATURITY);
        double sigmaRootTime = VOLATILITY * sqrtTime;
        double d1 = (Math.log(spot / strike)
                + (RATE + 0.5 * VOLATILITY * VOLATILITY) * MATURITY)
                / sigmaRootTime;
        double d2 = d1 - sigmaRootTime;
        double density = Math.exp(-0.5 * d1 * d1) / Math.sqrt(2.0 * Math.PI);
        double delta = normalCdf(d1);
        double gamma = density / (spot * sigmaRootTime);
        double vega = spot * density * sqrtTime;
        double theta = -spot * density * VOLATILITY / (2.0 * sqrtTime)
                - RATE * strike * Math.exp(-RATE * MATURITY) * normalCdf(d2);
        return new double[]{delta, gamma, vega, theta};
    }

    private static double normalCdf(double value) {
        double absolute = Math.abs(value);
        double t = 1.0 / (1.0 + 0.2316419 * absolute);
        double polynomial = t * (0.319381530 + t * (-0.356563782
                + t * (1.781477937 + t * (-1.821255978 + t * 1.330274429))));
        double positiveCdf = 1.0
                - Math.exp(-0.5 * absolute * absolute) / Math.sqrt(2.0 * Math.PI)
                * polynomial;
        return value >= 0.0 ? positiveCdf : 1.0 - positiveCdf;
    }
}
