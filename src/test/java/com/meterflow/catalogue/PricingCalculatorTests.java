package com.meterflow.catalogue;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.meterflow.common.DomainValidationException;
import com.meterflow.common.Money;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.Test;

class PricingCalculatorTests {

    private final PricingCalculator calculator = new PricingCalculator();

    @Test
    void flatChargeBillsFixedFeeRegardlessOfUsageAndRoundsHalfUp() {
        PlanChargeDto charge = new PlanChargeDto(
                1L, "base-fee", "Base Platform Fee", null,
                PricingModel.FLAT, 0L, new BigDecimal("29.995"), List.of()
        );

        ChargeBreakdownDto breakdown = calculator.calculateCharge(charge, "USD", 0L);

        assertThat(breakdown.billableUnits()).isZero();
        assertThat(breakdown.subtotal()).isEqualTo(Money.of(new BigDecimal("30.00"), "USD"));
    }

    @Test
    void perUnitChargeDeductsIncludedUnitsAndRoundsHalfUp() {
        PlanChargeDto charge = new PlanChargeDto(
                2L, "api-calls", "API Requests", "api_calls",
                PricingModel.PER_UNIT, 1_000L, new BigDecimal("0.0025"), List.of()
        );

        ChargeBreakdownDto withinQuota = calculator.calculateCharge(charge, "USD", 1_000L);
        assertThat(withinQuota.billableUnits()).isZero();
        assertThat(withinQuota.subtotal()).isEqualTo(Money.zero("USD"));

        // 1,003 - 1,000 = 3 billable units; 3 * 0.0025 = 0.0075 -> 0.01 USD (HALF_UP)
        ChargeBreakdownDto overage = calculator.calculateCharge(charge, "USD", 1_003L);
        assertThat(overage.billableUnits()).isEqualTo(3L);
        assertThat(overage.subtotal()).isEqualTo(Money.of(new BigDecimal("0.01"), "USD"));

        // 1,002 - 1,000 = 2 billable units; 2 * 0.0025 = 0.0050 -> 0.01 USD (HALF_UP)
        ChargeBreakdownDto exactHalf = calculator.calculateCharge(charge, "USD", 1_002L);
        assertThat(exactHalf.subtotal()).isEqualTo(Money.of(new BigDecimal("0.01"), "USD"));
    }

    @Test
    void tieredGraduatedAppliesProgressiveBracketsAfterIncludedUnits() {
        PlanChargeDto charge = new PlanChargeDto(
                3L, "events", "Metered Events", "events",
                PricingModel.TIERED_GRADUATED, 500L, null,
                List.of(
                        new PriceTierDto(1L, 1L, 1_000L, new BigDecimal("0.0100")),
                        new PriceTierDto(2L, 1_001L, 5_000L, new BigDecimal("0.0050")),
                        new PriceTierDto(3L, 5_001L, null, new BigDecimal("0.0020"))
                )
        );

        // 6,000 raw - 500 included = 5,500 billable:
        // Tier 1: 1,000 * 0.0100 = 10.0000
        // Tier 2: 4,000 * 0.0050 = 20.0000
        // Tier 3:   500 * 0.0020 =  1.0000
        // Total = 31.00 USD
        ChargeBreakdownDto breakdown = calculator.calculateCharge(charge, "USD", 6_000L);

        assertThat(breakdown.rawUsage()).isEqualTo(6_000L);
        assertThat(breakdown.includedUnits()).isEqualTo(500L);
        assertThat(breakdown.billableUnits()).isEqualTo(5_500L);
        assertThat(breakdown.subtotal()).isEqualTo(Money.of(new BigDecimal("31.00"), "USD"));
    }

    @Test
    void tieredGraduatedRoundsOnceAfterSummingTiers() {
        PlanChargeDto charge = new PlanChargeDto(
                4L, "tokens", "AI Tokens", "tokens",
                PricingModel.TIERED_GRADUATED, 0L, null,
                List.of(
                        new PriceTierDto(1L, 1L, 1L, new BigDecimal("0.004")),
                        new PriceTierDto(2L, 2L, null, new BigDecimal("0.004"))
                )
        );

        // 0.004 + 0.004 = 0.008 -> rounds once to 0.01 (not 0.00 + 0.00 = 0.00)
        ChargeBreakdownDto breakdown = calculator.calculateCharge(charge, "USD", 2L);
        assertThat(breakdown.subtotal()).isEqualTo(Money.of(new BigDecimal("0.01"), "USD"));
    }

    @Test
    void tieredVolumePricesAllBillableUnitsAtMatchedBracketRate() {
        PlanChargeDto charge = new PlanChargeDto(
                5L, "storage-gb", "Storage GB", "storage_gb",
                PricingModel.TIERED_VOLUME, 100L, null,
                List.of(
                        new PriceTierDto(1L, 1L, 1_000L, new BigDecimal("0.1000")),
                        new PriceTierDto(2L, 1_001L, 5_000L, new BigDecimal("0.0750")),
                        new PriceTierDto(3L, 5_001L, null, new BigDecimal("0.0500"))
                )
        );

        // 2,600 raw - 100 included = 2,500 billable -> matches Tier 2 (0.0750)
        // 2,500 * 0.0750 = 187.50 USD
        ChargeBreakdownDto tier2 = calculator.calculateCharge(charge, "USD", 2_600L);
        assertThat(tier2.billableUnits()).isEqualTo(2_500L);
        assertThat(tier2.subtotal()).isEqualTo(Money.of(new BigDecimal("187.50"), "USD"));

        // Exact upper boundary of Tier 1: 1,100 raw - 100 included = 1,000 * 0.1000 = 100.00
        ChargeBreakdownDto tier1Boundary = calculator.calculateCharge(charge, "USD", 1_100L);
        assertThat(tier1Boundary.subtotal()).isEqualTo(Money.of(new BigDecimal("100.00"), "USD"));
    }

    @Test
    void calculateVersionAggregatesMultiChargeQuoteInBigDecimal() {
        PricingVersionDto version = new PricingVersionDto(
                10L, 1, PricingVersionStatus.PUBLISHED, "BDT",
                Instant.now(), Instant.now(),
                List.of(
                        new PlanChargeDto(1L, "platform", "Platform", null,
                                PricingModel.FLAT, 0L, new BigDecimal("1500.00"), List.of()),
                        new PlanChargeDto(2L, "sms", "SMS", "sms_sent",
                                PricingModel.PER_UNIT, 100L, new BigDecimal("0.45"), List.of())
                )
        );

        PriceQuoteDto quote = calculator.calculateVersion(
                "growth", version, Map.of("sms_sent", 250L));

        // 1500.00 + (150 * 0.45 = 67.50) = 1567.50 BDT
        assertThat(quote.currency()).isEqualTo("BDT");
        assertThat(quote.charges()).hasSize(2);
        assertThat(quote.total()).isEqualTo(Money.of(new BigDecimal("1567.50"), "BDT"));
    }

    @Test
    void rejectsInvalidUsageAndNonContiguousTiers() {
        PlanChargeDto perUnit = new PlanChargeDto(
                1L, "calls", "Calls", "calls",
                PricingModel.PER_UNIT, 0L, BigDecimal.ONE, List.of()
        );
        assertThatThrownBy(() -> calculator.calculateCharge(perUnit, "USD", -1L))
                .isInstanceOf(DomainValidationException.class);

        List<PriceTierDto> gappedTiers = List.of(
                new PriceTierDto(1L, 1L, 100L, new BigDecimal("0.10")),
                new PriceTierDto(2L, 102L, null, new BigDecimal("0.05"))
        );
        assertThatThrownBy(() -> calculator.validateChargeDefinition(
                PricingModel.TIERED_GRADUATED, "calls", 0L, null, gappedTiers))
                .isInstanceOf(DomainValidationException.class);
    }
}
