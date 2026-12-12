package com.panamamatrix.core;

/**
 * Defines the contract for all quantitative pricing models.
 */
public interface PricingModel {

    String getModelName();

    PricingResult calculate(PricingRequest request);
}