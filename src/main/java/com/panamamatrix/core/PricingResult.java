package com.panamamatrix.core;

/**
 * Represents the result returned by a pricing model.
 */
public class PricingResult {

    private final String modelName;
    private final double calculatedPrice;
    private final boolean successful;
    private final String message;

    public PricingResult(
            String modelName,
            double calculatedPrice,
            boolean successful,
            String message) {

        this.modelName = modelName;
        this.calculatedPrice = calculatedPrice;
        this.successful = successful;
        this.message = message;
    }

    public String getModelName() {
        return modelName;
    }

    public double getCalculatedPrice() {
        return calculatedPrice;
    }

    public boolean isSuccessful() {
        return successful;
    }

    public String getMessage() {
        return message;
    }
}