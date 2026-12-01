package com.meterflow.catalogue;

import java.math.BigDecimal;

/**
 * Public tier definition for tiered pricing charges.
 */
public record PriceTierDto(
        Long id,
        long minUnits,
        Long maxUnits,
        BigDecimal unitPrice
) {
}
