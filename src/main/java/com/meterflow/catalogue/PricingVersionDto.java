package com.meterflow.catalogue;

import java.time.Instant;
import java.util.List;

/**
 * Immutable snapshot of a plan's pricing version.
 */
public record PricingVersionDto(
        Long id,
        int versionNumber,
        PricingVersionStatus status,
        String currency,
        Instant effectiveFrom,
        Instant publishedAt,
        List<PlanChargeDto> charges
) {
}
