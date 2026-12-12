package com.panamamatrix.core;

/**
 * Defines the contract for the PanamaMatrix pricing engine.
 */
public interface PricingEngine {

    PricingResult execute(PricingRequest request);
}