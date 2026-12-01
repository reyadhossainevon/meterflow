package com.meterflow.catalogue;

import java.time.Instant;
import java.util.List;

/**
 * Public representation of a billing plan and its pricing versions.
 */
public record PlanDto(
        Long id,
        String code,
        String name,
        String description,
        BillingInterval billingInterval,
        PlanStatus status,
        Instant createdAt,
        Instant updatedAt,
        List<PricingVersionDto> versions
) {
}
