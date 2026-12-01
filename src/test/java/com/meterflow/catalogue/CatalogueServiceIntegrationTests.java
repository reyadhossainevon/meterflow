package com.meterflow.catalogue;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.meterflow.common.DomainConflictException;
import com.meterflow.common.Money;
import java.math.BigDecimal;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.transaction.annotation.Transactional;

@SpringBootTest
@Transactional
class CatalogueServiceIntegrationTests {

    @Autowired
    private CatalogueService catalogueService;

    @Test
    void enforcesImmutablePricingVersionsAndHistoricalQuoting() {
        PlanDto created = catalogueService.createPlan(new CreatePlanRequest(
                "pro-monthly", "Pro Monthly", "Usage + base plan", BillingInterval.MONTHLY));
        assertThat(created.status()).isEqualTo(PlanStatus.DRAFT);

        assertThatThrownBy(() -> catalogueService.activatePlan("pro-monthly"))
                .isInstanceOf(DomainConflictException.class);

        PricingVersionDto v1 = catalogueService.createPricingVersion(
                "pro-monthly",
                new CreatePricingVersionRequest(
                        "USD",
                        null,
                        List.of(
                                new CreatePlanChargeRequest(
                                        "base", "Base Fee", null,
                                        PricingModel.FLAT, 0L, new BigDecimal("20.00"), List.of()),
                                new CreatePlanChargeRequest(
                                        "api", "API Calls", "api_calls",
                                        PricingModel.PER_UNIT, 1_000L, new BigDecimal("0.01"), List.of())
                        )
                )
        );
        assertThat(v1.versionNumber()).isEqualTo(1);
        assertThat(v1.status()).isEqualTo(PricingVersionStatus.DRAFT);

        PricingVersionDto publishedV1 = catalogueService.publishPricingVersion("pro-monthly", 1);
        assertThat(publishedV1.status()).isEqualTo(PricingVersionStatus.PUBLISHED);
        assertThat(publishedV1.publishedAt()).isNotNull();

        assertThatThrownBy(() -> catalogueService.publishPricingVersion("pro-monthly", 1))
                .isInstanceOf(DomainConflictException.class);

        PlanDto activePlan = catalogueService.activatePlan("pro-monthly");
        assertThat(activePlan.status()).isEqualTo(PlanStatus.ACTIVE);

        PricingVersionDto v2 = catalogueService.createPricingVersion(
                "pro-monthly",
                new CreatePricingVersionRequest(
                        "USD",
                        null,
                        List.of(
                                new CreatePlanChargeRequest(
                                        "base", "Base Fee", null,
                                        PricingModel.FLAT, 0L, new BigDecimal("25.00"), List.of()),
                                new CreatePlanChargeRequest(
                                        "api", "API Calls", "api_calls",
                                        PricingModel.TIERED_VOLUME, 1_000L, null,
                                        List.of(
                                                new CreatePriceTierRequest(1L, 1_000L, new BigDecimal("0.02")),
                                                new CreatePriceTierRequest(1_001L, null, new BigDecimal("0.01"))
                                        ))
                        )
                )
        );
        assertThat(v2.versionNumber()).isEqualTo(2);

        PricingVersionDto publishedV2 = catalogueService.publishPricingVersion("pro-monthly", 2);
        assertThat(publishedV2.status()).isEqualTo(PricingVersionStatus.PUBLISHED);
        assertThat(catalogueService.getPricingVersion("pro-monthly", 1).status())
                .isEqualTo(PricingVersionStatus.RETIRED);

        // Historical quote on v1 remains intact: 20.00 + (500 * 0.01) = 25.00
        PriceQuoteDto quoteV1 = catalogueService.quotePrice(
                "pro-monthly", 1, Map.of("api_calls", 1_500L));
        assertThat(quoteV1.total()).isEqualTo(Money.of(new BigDecimal("25.00"), "USD"));

        // Active quote uses v2: 25.00 + (500 * 0.02) = 35.00
        PriceQuoteDto quoteActive = catalogueService.quotePrice(
                "pro-monthly", null, Map.of("api_calls", 1_500L));
        assertThat(quoteActive.versionNumber()).isEqualTo(2);
        assertThat(quoteActive.total()).isEqualTo(Money.of(new BigDecimal("35.00"), "USD"));
    }
}
