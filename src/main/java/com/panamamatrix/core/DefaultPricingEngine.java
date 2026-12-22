package com.panamamatrix.core;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * Default implementation of the PanamaMatrix pricing engine.
 */
public class DefaultPricingEngine implements PricingEngine {

    private final Map<String, PricingModel> pricingModels;

    public DefaultPricingEngine(List<PricingModel> models) {

        if (models == null) {
            throw new IllegalArgumentException(
                    "Pricing models cannot be null."
            );
        }

        this.pricingModels = new HashMap<>();

        for (PricingModel model : models) {

            if (model == null || model.getModelName() == null
                    || model.getModelName().trim().isEmpty()) {
                throw new IllegalArgumentException(
                        "Pricing model and its name cannot be null or empty."
                );
            }

            if (pricingModels.containsKey(model.getModelName())) {
                throw new IllegalArgumentException(
                        "Duplicate pricing model: " + model.getModelName()
                );
            }

            pricingModels.put(model.getModelName(), model);
        }
    }

    @Override
    public PricingResult execute(PricingRequest request) {

        if (request == null) {
            throw new IllegalArgumentException(
                    "Pricing request cannot be null."
            );
        }

        PricingModel model =
                pricingModels.get(request.getModelName());

        if (model == null) {
            throw new IllegalArgumentException(
                    "Unknown pricing model: " + request.getModelName()
            );
        }

        PricingResult result = model.calculate(request);

        if (result == null) {
            throw new IllegalStateException(
                    "Pricing model returned a null result."
            );
        }

        return result;
    }
}