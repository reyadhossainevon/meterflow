package com.meterflow.catalogue;

import java.util.List;
import java.util.Map;

/**
 * Public entry point for managing catalogue plans, immutable pricing versions, and price quotes.
 */
public interface CatalogueService {

    PlanDto createPlan(CreatePlanRequest request);

    PlanDto getPlan(String planCode);

    List<PlanDto> listPlans();

    PlanDto activatePlan(String planCode);

    PlanDto archivePlan(String planCode);

    PricingVersionDto createPricingVersion(String planCode, CreatePricingVersionRequest request);

    PricingVersionDto publishPricingVersion(String planCode, int versionNumber);

    PricingVersionDto getPricingVersion(String planCode, int versionNumber);

    PricingVersionDto getActivePricingVersion(String planCode);

    PriceQuoteDto quotePrice(String planCode, Integer versionNumber, Map<String, Long> usageByMetric);
}
