package com.meterflow.catalogue;

import jakarta.validation.Valid;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import java.math.BigDecimal;
import java.util.List;

/**
 * Charge definition inside a pricing version.
 */
public record CreatePlanChargeRequest(
        @NotBlank
        @Size(max = 64)
        String chargeCode,

        @NotBlank
        @Size(max = 120)
        String displayName,

        @Size(max = 64)
        String metricCode,

        @NotNull
        PricingModel pricingModel,

        @Min(0)
        long includedUnits,

        @DecimalMin("0.0")
        @Digits(integer = 13, fraction = 6)
        BigDecimal unitPrice,

        @Valid
        List<CreatePriceTierRequest> tiers
) {
}
