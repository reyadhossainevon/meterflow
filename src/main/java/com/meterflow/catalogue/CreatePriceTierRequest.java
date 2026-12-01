package com.meterflow.catalogue;

import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;
import java.math.BigDecimal;

/**
 * Tier bracket specification for tiered pricing models.
 */
public record CreatePriceTierRequest(
        @Min(1)
        long minUnits,

        @Min(1)
        Long maxUnits,

        @NotNull
        @DecimalMin("0.0")
        @Digits(integer = 13, fraction = 6)
        BigDecimal unitPrice
) {
}
