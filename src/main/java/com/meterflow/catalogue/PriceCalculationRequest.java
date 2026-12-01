package com.meterflow.catalogue;

import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;
import java.util.Map;

/**
 * Request payload to calculate a usage-based price quote against a plan pricing version.
 */
public record PriceCalculationRequest(
        Integer versionNumber,

        @NotNull
        Map<String, @NotNull @Min(0) Long> usageByMetric
) {
}
