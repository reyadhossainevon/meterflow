package com.meterflow.catalogue;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.Size;
import java.time.Instant;
import java.util.List;

/**
 * Request payload to create a new pricing version for an existing plan.
 */
public record CreatePricingVersionRequest(
        @NotBlank
        @Size(min = 3, max = 3)
        String currency,

        Instant effectiveFrom,

        @NotEmpty
        @Valid
        List<CreatePlanChargeRequest> charges
) {
}
