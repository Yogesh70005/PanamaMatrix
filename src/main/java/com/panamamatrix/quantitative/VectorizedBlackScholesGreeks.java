package com.panamamatrix.quantitative;

import jdk.incubator.vector.FloatVector;
import jdk.incubator.vector.VectorSpecies;

public final class VectorizedBlackScholesGreeks {

    private static final VectorSpecies<Float> SPECIES = FloatVector.SPECIES_256;
    private static final double SQRT_TWO_PI = Math.sqrt(2.0 * Math.PI);

    private VectorizedBlackScholesGreeks() {
    }

    public static void calculateCallGreeks(
            float[] spots,
            float[] strikes,
            float rate,
            float volatility,
            float timeToMaturity,
            float[] delta,
            float[] gamma,
            float[] vega,
            float[] theta) {
        validateInputs(spots, strikes, rate, volatility, timeToMaturity,
                delta, gamma, vega, theta);

        int vectorBound = SPECIES.loopBound(spots.length);
        float[] cdfD1 = new float[SPECIES.length()];
        float[] cdfD2 = new float[SPECIES.length()];
        float[] pdfD1 = new float[SPECIES.length()];
        double sqrtTime = Math.sqrt(timeToMaturity);
        double volatilityRootTime = volatility * sqrtTime;
        double discount = Math.exp(-rate * timeToMaturity);

        for (int i = 0; i < vectorBound; i += SPECIES.length()) {
            for (int lane = 0; lane < SPECIES.length(); lane++) {
                double spot = spots[i + lane];
                double strike = strikes[i + lane];
                double d1 = (Math.log(spot / strike)
                        + (rate + 0.5 * volatility * volatility) * timeToMaturity)
                        / volatilityRootTime;
                double d2 = d1 - volatilityRootTime;
                cdfD1[lane] = (float) normalCdf(d1);
                cdfD2[lane] = (float) normalCdf(d2);
                pdfD1[lane] = (float) normalPdf(d1);
            }

            FloatVector spotVector = FloatVector.fromArray(SPECIES, spots, i);
            FloatVector strikeVector = FloatVector.fromArray(SPECIES, strikes, i);
            FloatVector density = FloatVector.fromArray(SPECIES, pdfD1, 0);
            FloatVector cdfFirst = FloatVector.fromArray(SPECIES, cdfD1, 0);
            FloatVector cdfSecond = FloatVector.fromArray(SPECIES, cdfD2, 0);

            cdfFirst.intoArray(delta, i);
            density.div(spotVector.mul((float) volatilityRootTime))
                    .intoArray(gamma, i);
            spotVector.mul(density).mul((float) sqrtTime).intoArray(vega, i);
            spotVector.mul(density).mul(-volatility)
                    .div((float) (2.0 * sqrtTime))
                    .sub(strikeVector.mul(rate * (float) discount).mul(cdfSecond))
                    .intoArray(theta, i);
        }

        for (int i = vectorBound; i < spots.length; i++) {
            calculateScalar(spots[i], strikes[i], rate, volatility,
                    timeToMaturity, delta, gamma, vega, theta, i);
        }
    }

    private static void calculateScalar(
            float spot,
            float strike,
            float rate,
            float volatility,
            float timeToMaturity,
            float[] delta,
            float[] gamma,
            float[] vega,
            float[] theta,
            int index) {
        double sqrtTime = Math.sqrt(timeToMaturity);
        double volatilityRootTime = volatility * sqrtTime;
        double d1 = (Math.log(spot / strike)
                + (rate + 0.5 * volatility * volatility) * timeToMaturity)
                / volatilityRootTime;
        double d2 = d1 - volatilityRootTime;
        double density = normalPdf(d1);

        delta[index] = (float) normalCdf(d1);
        gamma[index] = (float) (density / (spot * volatilityRootTime));
        vega[index] = (float) (spot * density * sqrtTime);
        theta[index] = (float) (-spot * density * volatility / (2.0 * sqrtTime)
                - rate * strike * Math.exp(-rate * timeToMaturity) * normalCdf(d2));
    }

    private static void validateInputs(
            float[] spots,
            float[] strikes,
            float rate,
            float volatility,
            float timeToMaturity,
            float[] delta,
            float[] gamma,
            float[] vega,
            float[] theta) {
        if (spots == null || strikes == null || delta == null || gamma == null
                || vega == null || theta == null) {
            throw new IllegalArgumentException("Greek input and output arrays cannot be null");
        }
        int length = spots.length;
        if (strikes.length != length || delta.length != length || gamma.length != length
                || vega.length != length || theta.length != length) {
            throw new IllegalArgumentException("All Greek arrays must have matching lengths");
        }
        if (!Float.isFinite(rate) || !Float.isFinite(volatility)
                || !Float.isFinite(timeToMaturity) || volatility <= 0.0f
                || timeToMaturity <= 0.0f) {
            throw new IllegalArgumentException(
                    "Rate must be finite and volatility and maturity must be positive finite values");
        }
        for (int i = 0; i < length; i++) {
            if (!Float.isFinite(spots[i]) || !Float.isFinite(strikes[i])
                    || spots[i] <= 0.0f || strikes[i] <= 0.0f) {
                throw new IllegalArgumentException(
                        "Spot and strike prices must be positive finite values");
            }
        }
    }

    private static double normalPdf(double value) {
        return Math.exp(-0.5 * value * value) / SQRT_TWO_PI;
    }

    private static double normalCdf(double value) {
        double absolute = Math.abs(value);
        double t = 1.0 / (1.0 + 0.2316419 * absolute);
        double polynomial = t * (0.319381530 + t * (-0.356563782
                + t * (1.781477937 + t * (-1.821255978 + t * 1.330274429))));
        double positiveCdf = 1.0 - normalPdf(absolute) * polynomial;
        return value >= 0.0 ? positiveCdf : 1.0 - positiveCdf;
    }
}
