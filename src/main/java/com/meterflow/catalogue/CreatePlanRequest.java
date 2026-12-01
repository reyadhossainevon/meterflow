package com.meterflow.catalogue;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

/**
 * Request payload to create a new catalogue plan in DRAFT status.
 */
public record CreatePlanRequest(
        @NotBlank
        @Size(max = 64)
        @Pattern(regexp = "^[a-z0-9][a-z0-9_-]*$", message = "code must be lowercase alphanumeric with '-' or '_'")
        String code,

        @NotBlank
        @Size(max = 120)
        String name,

        @Size(max = 500)
        String description,

        @NotNull
        BillingInterval billingInterval
) {
}
