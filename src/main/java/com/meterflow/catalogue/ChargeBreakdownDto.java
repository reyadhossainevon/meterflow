package com.meterflow.catalogue;

import com.meterflow.common.Money;

/**
 * Line-item breakdown for a calculated charge.
 */
public record ChargeBreakdownDto(
        String chargeCode,
        String metricCode,
        PricingModel pricingModel,
        long rawUsage,
        long includedUnits,
        long billableUnits,
        Money subtotal
) {
}
