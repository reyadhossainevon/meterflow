package com.meterflow.catalogue;

import com.meterflow.common.Money;
import java.util.List;

/**
 * Computed price quote across all charges of a plan pricing version.
 */
public record PriceQuoteDto(
        String planCode,
        int versionNumber,
        String currency,
        List<ChargeBreakdownDto> charges,
        Money total
) {
}
