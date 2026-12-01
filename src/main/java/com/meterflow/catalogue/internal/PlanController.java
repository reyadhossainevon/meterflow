package com.meterflow.catalogue.internal;

import com.meterflow.catalogue.CatalogueService;
import com.meterflow.catalogue.CreatePlanRequest;
import com.meterflow.catalogue.CreatePricingVersionRequest;
import com.meterflow.catalogue.PlanDto;
import com.meterflow.catalogue.PriceCalculationRequest;
import com.meterflow.catalogue.PriceQuoteDto;
import com.meterflow.catalogue.PricingVersionDto;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import java.util.List;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/plans")
@Tag(name = "Catalogue & Pricing", description = "Plan management, immutable pricing versions, and price quoting")
class PlanController {

    private final CatalogueService catalogueService;

    PlanController(CatalogueService catalogueService) {
        this.catalogueService = catalogueService;
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    @Operation(summary = "Create a plan in DRAFT status")
    PlanDto createPlan(@Valid @RequestBody CreatePlanRequest request) {
        return catalogueService.createPlan(request);
    }

    @GetMapping
    @Operation(summary = "List all plans and their pricing versions")
    List<PlanDto> listPlans() {
        return catalogueService.listPlans();
    }

    @GetMapping("/{code}")
    @Operation(summary = "Get a plan by code")
    PlanDto getPlan(@PathVariable String code) {
        return catalogueService.getPlan(code);
    }

    @PostMapping("/{code}/activate")
    @Operation(summary = "Activate a plan that has a published pricing version")
    PlanDto activatePlan(@PathVariable String code) {
        return catalogueService.activatePlan(code);
    }

    @PostMapping("/{code}/archive")
    @Operation(summary = "Archive a plan")
    PlanDto archivePlan(@PathVariable String code) {
        return catalogueService.archivePlan(code);
    }

    @PostMapping("/{code}/versions")
    @ResponseStatus(HttpStatus.CREATED)
    @Operation(summary = "Create a new DRAFT pricing version for a plan")
    PricingVersionDto createPricingVersion(
            @PathVariable String code,
            @Valid @RequestBody CreatePricingVersionRequest request
    ) {
        return catalogueService.createPricingVersion(code, request);
    }

    @PostMapping("/{code}/versions/{versionNumber}/publish")
    @Operation(summary = "Publish a pricing version, locking it as immutable")
    PricingVersionDto publishPricingVersion(
            @PathVariable String code,
            @PathVariable int versionNumber
    ) {
        return catalogueService.publishPricingVersion(code, versionNumber);
    }

    @GetMapping("/{code}/versions/{versionNumber}")
    @Operation(summary = "Get a specific pricing version")
    PricingVersionDto getPricingVersion(
            @PathVariable String code,
            @PathVariable int versionNumber
    ) {
        return catalogueService.getPricingVersion(code, versionNumber);
    }

    @PostMapping("/{code}/quote")
    @Operation(summary = "Calculate a usage-based price quote for a plan")
    PriceQuoteDto quotePrice(
            @PathVariable String code,
            @Valid @RequestBody PriceCalculationRequest request
    ) {
        return catalogueService.quotePrice(code, request.versionNumber(), request.usageByMetric());
    }
}
