package com.meterflow.catalogue;

import java.math.BigDecimal;
import java.util.List;

/**
 * Public charge component belonging to a pricing version.
 */
public record PlanChargeDto(
        Long id,
        String chargeCode,
        String displayName,
        String metricCode,
        PricingModel pricingModel,
        long includedUnits,
        BigDecimal unitPrice,
        List<PriceTierDto> tiers
) {
}
