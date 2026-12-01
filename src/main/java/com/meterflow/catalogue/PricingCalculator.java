package com.meterflow.catalogue;

import com.meterflow.common.DomainValidationException;
import com.meterflow.common.Money;
import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import org.springframework.stereotype.Component;

/**
 * Stateless BigDecimal pricing engine supporting FLAT, PER_UNIT, TIERED_GRADUATED, and TIERED_VOLUME.
 */
@Component
public class PricingCalculator {

    /**
     * Validates a charge definition and its tier structure before persistence or calculation.
     */
    public void validateChargeDefinition(
            PricingModel model,
            String metricCode,
            long includedUnits,
            BigDecimal unitPrice,
            List<PriceTierDto> tiers
    ) {
        Objects.requireNonNull(model, "pricingModel must not be null");
        if (includedUnits < 0) {
            throw new DomainValidationException("includedUnits must be >= 0");
        }
        List<PriceTierDto> safeTiers = tiers == null ? List.of() : tiers;

        switch (model) {
            case FLAT -> {
                if (unitPrice == null || unitPrice.compareTo(BigDecimal.ZERO) < 0) {
                    throw new DomainValidationException("FLAT charge requires non-negative unitPrice");
                }
                if (!safeTiers.isEmpty()) {
                    throw new DomainValidationException("FLAT charge must not define tiers");
                }
            }
            case PER_UNIT -> {
                if (metricCode == null || metricCode.isBlank()) {
                    throw new DomainValidationException("PER_UNIT charge requires metricCode");
                }
                if (unitPrice == null || unitPrice.compareTo(BigDecimal.ZERO) < 0) {
                    throw new DomainValidationException("PER_UNIT charge requires non-negative unitPrice");
                }
                if (!safeTiers.isEmpty()) {
                    throw new DomainValidationException("PER_UNIT charge must not define tiers");
                }
            }
            case TIERED_GRADUATED, TIERED_VOLUME -> {
                if (metricCode == null || metricCode.isBlank()) {
                    throw new DomainValidationException(model + " charge requires metricCode");
                }
                validateTiers(safeTiers);
            }
        }
    }

    /**
     * Calculates a full price quote for all charges in a pricing version.
     */
    public PriceQuoteDto calculateVersion(
            String planCode,
            PricingVersionDto version,
            Map<String, Long> usageByMetric
    ) {
        Objects.requireNonNull(planCode, "planCode must not be null");
        Objects.requireNonNull(version, "version must not be null");
        Map<String, Long> usageMap = usageByMetric == null ? Map.of() : usageByMetric;

        for (Map.Entry<String, Long> entry : usageMap.entrySet()) {
            if (entry.getValue() == null || entry.getValue() < 0) {
                throw new DomainValidationException(
                        "Usage for metric '" + entry.getKey() + "' must be non-negative");
            }
        }

        List<ChargeBreakdownDto> breakdowns = new ArrayList<>(version.charges().size());
        Money total = Money.zero(version.currency());

        for (PlanChargeDto charge : version.charges()) {
            long rawUsage = charge.metricCode() == null || charge.metricCode().isBlank()
                    ? 0L
                    : usageMap.getOrDefault(charge.metricCode(), 0L);
            ChargeBreakdownDto breakdown = calculateCharge(charge, version.currency(), rawUsage);
            breakdowns.add(breakdown);
            total = total.add(breakdown.subtotal());
        }

        return new PriceQuoteDto(
                planCode,
                version.versionNumber(),
                version.currency(),
                List.copyOf(breakdowns),
                total
        );
    }

    /**
     * Calculates a single charge subtotal using full BigDecimal precision and HALF_UP currency rounding.
     */
    public ChargeBreakdownDto calculateCharge(PlanChargeDto charge, String currency, long rawUsage) {
        Objects.requireNonNull(charge, "charge must not be null");
        if (rawUsage < 0) {
            throw new DomainValidationException("rawUsage must be >= 0");
        }

        validateChargeDefinition(
                charge.pricingModel(),
                charge.metricCode(),
                charge.includedUnits(),
                charge.unitPrice(),
                charge.tiers()
        );

        long included = charge.includedUnits();
        long billableUnits = charge.pricingModel() == PricingModel.FLAT
                ? 0L
                : Math.max(0L, rawUsage - included);

        BigDecimal rawAmount = switch (charge.pricingModel()) {
            case FLAT -> charge.unitPrice();
            case PER_UNIT -> charge.unitPrice().multiply(BigDecimal.valueOf(billableUnits));
            case TIERED_GRADUATED -> calculateGraduated(charge.tiers(), billableUnits);
            case TIERED_VOLUME -> calculateVolume(charge.tiers(), billableUnits);
        };

        Money subtotal = Money.of(rawAmount, currency);
        return new ChargeBreakdownDto(
                charge.chargeCode(),
                charge.metricCode(),
                charge.pricingModel(),
                rawUsage,
                included,
                billableUnits,
                subtotal
        );
    }

    private BigDecimal calculateGraduated(List<PriceTierDto> tiers, long billableUnits) {
        if (billableUnits == 0L) {
            return BigDecimal.ZERO;
        }
        List<PriceTierDto> sorted = sortTiers(tiers);
        BigDecimal total = BigDecimal.ZERO;
        for (PriceTierDto tier : sorted) {
            if (billableUnits < tier.minUnits()) {
                break;
            }
            long upper = tier.maxUnits() == null
                    ? billableUnits
                    : Math.min(billableUnits, tier.maxUnits());
            long unitsInTier = upper - tier.minUnits() + 1L;
            total = total.add(tier.unitPrice().multiply(BigDecimal.valueOf(unitsInTier)));
        }
        return total;
    }

    private BigDecimal calculateVolume(List<PriceTierDto> tiers, long billableUnits) {
        if (billableUnits == 0L) {
            return BigDecimal.ZERO;
        }
        List<PriceTierDto> sorted = sortTiers(tiers);
        for (PriceTierDto tier : sorted) {
            boolean fitsLower = billableUnits >= tier.minUnits();
            boolean fitsUpper = tier.maxUnits() == null || billableUnits <= tier.maxUnits();
            if (fitsLower && fitsUpper) {
                return tier.unitPrice().multiply(BigDecimal.valueOf(billableUnits));
            }
        }
        throw new DomainValidationException("No matching tier found for billable units: " + billableUnits);
    }

    private void validateTiers(List<PriceTierDto> tiers) {
        if (tiers.isEmpty()) {
            throw new DomainValidationException("Tiered charge requires at least one tier");
        }
        List<PriceTierDto> sorted = sortTiers(tiers);
        long expectedMin = 1L;
        for (int i = 0; i < sorted.size(); i++) {
            PriceTierDto tier = sorted.get(i);
            if (tier.unitPrice() == null || tier.unitPrice().compareTo(BigDecimal.ZERO) < 0) {
                throw new DomainValidationException("Tier unitPrice must be non-negative");
            }
            if (tier.minUnits() != expectedMin) {
                throw new DomainValidationException(
                        "Tiers must be contiguous starting at 1; expected minUnits=" + expectedMin
                                + " but got " + tier.minUnits());
            }
            boolean isLast = (i == sorted.size() - 1);
            if (isLast) {
                if (tier.maxUnits() != null && tier.maxUnits() < tier.minUnits()) {
                    throw new DomainValidationException("Tier maxUnits must be >= minUnits");
                }
                if (tier.maxUnits() != null) {
                    throw new DomainValidationException("Final tier must have maxUnits=null (unbounded)");
                }
            } else {
                if (tier.maxUnits() == null || tier.maxUnits() < tier.minUnits()) {
                    throw new DomainValidationException(
                            "Non-final tiers must define maxUnits >= minUnits");
                }
                expectedMin = tier.maxUnits() + 1L;
            }
        }
    }

    private List<PriceTierDto> sortTiers(List<PriceTierDto> tiers) {
        return tiers.stream()
                .sorted(Comparator.comparingLong(PriceTierDto::minUnits))
                .toList();
    }
}
