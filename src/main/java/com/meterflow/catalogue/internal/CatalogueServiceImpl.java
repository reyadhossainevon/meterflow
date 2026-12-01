package com.meterflow.catalogue.internal;

import com.meterflow.catalogue.CatalogueService;
import com.meterflow.catalogue.CreatePlanChargeRequest;
import com.meterflow.catalogue.CreatePlanRequest;
import com.meterflow.catalogue.CreatePriceTierRequest;
import com.meterflow.catalogue.CreatePricingVersionRequest;
import com.meterflow.catalogue.PlanChargeDto;
import com.meterflow.catalogue.PlanDto;
import com.meterflow.catalogue.PriceQuoteDto;
import com.meterflow.catalogue.PriceTierDto;
import com.meterflow.catalogue.PricingCalculator;
import com.meterflow.catalogue.PricingVersionDto;
import com.meterflow.catalogue.PricingVersionStatus;
import com.meterflow.common.DomainConflictException;
import com.meterflow.common.DomainValidationException;
import com.meterflow.common.Money;
import com.meterflow.common.ResourceNotFoundException;
import java.time.Instant;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@Transactional
class CatalogueServiceImpl implements CatalogueService {

    private final PlanRepository planRepository;
    private final PricingVersionRepository pricingVersionRepository;
    private final PricingCalculator pricingCalculator;

    CatalogueServiceImpl(
            PlanRepository planRepository,
            PricingVersionRepository pricingVersionRepository,
            PricingCalculator pricingCalculator
    ) {
        this.planRepository = planRepository;
        this.pricingVersionRepository = pricingVersionRepository;
        this.pricingCalculator = pricingCalculator;
    }

    @Override
    public PlanDto createPlan(CreatePlanRequest request) {
        String normalizedCode = normalizeCode(request.code());
        if (planRepository.existsByCode(normalizedCode)) {
            throw new DomainConflictException("Plan already exists with code: " + normalizedCode);
        }
        PlanEntity plan = new PlanEntity(
                normalizedCode,
                request.name().trim(),
                request.description() == null ? null : request.description().trim(),
                request.billingInterval()
        );
        return toPlanDto(planRepository.save(plan));
    }

    @Override
    @Transactional(readOnly = true)
    public PlanDto getPlan(String planCode) {
        return toPlanDto(findPlanOrThrow(planCode));
    }

    @Override
    @Transactional(readOnly = true)
    public List<PlanDto> listPlans() {
        return planRepository.findAllByOrderByCreatedAtAsc().stream()
                .map(this::toPlanDto)
                .toList();
    }

    @Override
    public PlanDto activatePlan(String planCode) {
        PlanEntity plan = findPlanOrThrow(planCode);
        plan.activate();
        return toPlanDto(planRepository.save(plan));
    }

    @Override
    public PlanDto archivePlan(String planCode) {
        PlanEntity plan = findPlanOrThrow(planCode);
        plan.archive();
        return toPlanDto(planRepository.save(plan));
    }

    @Override
    public PricingVersionDto createPricingVersion(String planCode, CreatePricingVersionRequest request) {
        PlanEntity plan = findPlanOrThrow(planCode);
        String normalizedCurrency = Money.zero(request.currency()).currency();
        int nextVersionNumber = pricingVersionRepository.findMaxVersionNumberByPlanId(plan.getId()) + 1;

        PricingVersionEntity version = new PricingVersionEntity(
                nextVersionNumber,
                normalizedCurrency,
                request.effectiveFrom()
        );

        Set<String> seenChargeCodes = new HashSet<>();
        for (CreatePlanChargeRequest chargeReq : request.charges()) {
            String chargeCode = chargeReq.chargeCode().trim();
            if (!seenChargeCodes.add(chargeCode)) {
                throw new DomainValidationException("Duplicate chargeCode in pricing version: " + chargeCode);
            }
            List<CreatePriceTierRequest> tierReqs = chargeReq.tiers() == null ? List.of() : chargeReq.tiers();
            List<PriceTierDto> tierDtos = tierReqs.stream()
                    .map(t -> new PriceTierDto(null, t.minUnits(), t.maxUnits(), t.unitPrice()))
                    .toList();

            pricingCalculator.validateChargeDefinition(
                    chargeReq.pricingModel(),
                    chargeReq.metricCode(),
                    chargeReq.includedUnits(),
                    chargeReq.unitPrice(),
                    tierDtos
            );

            PlanChargeEntity charge = new PlanChargeEntity(
                    chargeCode,
                    chargeReq.displayName().trim(),
                    chargeReq.metricCode() == null || chargeReq.metricCode().isBlank()
                            ? null
                            : chargeReq.metricCode().trim(),
                    chargeReq.pricingModel(),
                    chargeReq.includedUnits(),
                    chargeReq.unitPrice()
            );
            for (CreatePriceTierRequest tierReq : tierReqs) {
                charge.addTier(new PriceTierEntity(tierReq.minUnits(), tierReq.maxUnits(), tierReq.unitPrice()));
            }
            version.addCharge(charge);
        }

        plan.addVersion(version);
        planRepository.saveAndFlush(plan);
        return toVersionDto(version);
    }

    @Override
    public PricingVersionDto publishPricingVersion(String planCode, int versionNumber) {
        String normalizedCode = normalizeCode(planCode);
        PricingVersionEntity version = pricingVersionRepository
                .findByPlanCodeAndVersionNumber(normalizedCode, versionNumber)
                .orElseThrow(() -> new ResourceNotFoundException(
                        "Pricing version v" + versionNumber + " not found for plan: " + normalizedCode));

        if (version.getStatus() != PricingVersionStatus.DRAFT) {
            throw new DomainConflictException(
                    "Pricing version v" + versionNumber + " is immutable (status=" + version.getStatus() + ")");
        }

        pricingVersionRepository
                .findFirstByPlanCodeAndStatusOrderByVersionNumberDesc(
                        normalizedCode, PricingVersionStatus.PUBLISHED)
                .ifPresent(PricingVersionEntity::retire);

        version.publish(Instant.now());
        return toVersionDto(pricingVersionRepository.save(version));
    }

    @Override
    @Transactional(readOnly = true)
    public PricingVersionDto getPricingVersion(String planCode, int versionNumber) {
        String normalizedCode = normalizeCode(planCode);
        PricingVersionEntity version = pricingVersionRepository
                .findByPlanCodeAndVersionNumber(normalizedCode, versionNumber)
                .orElseThrow(() -> new ResourceNotFoundException(
                        "Pricing version v" + versionNumber + " not found for plan: " + normalizedCode));
        return toVersionDto(version);
    }

    @Override
    @Transactional(readOnly = true)
    public PricingVersionDto getActivePricingVersion(String planCode) {
        String normalizedCode = normalizeCode(planCode);
        PricingVersionEntity version = pricingVersionRepository
                .findFirstByPlanCodeAndStatusOrderByVersionNumberDesc(
                        normalizedCode, PricingVersionStatus.PUBLISHED)
                .orElseThrow(() -> new ResourceNotFoundException(
                        "No PUBLISHED pricing version found for plan: " + normalizedCode));
        return toVersionDto(version);
    }

    @Override
    @Transactional(readOnly = true)
    public PriceQuoteDto quotePrice(String planCode, Integer versionNumber, Map<String, Long> usageByMetric) {
        PricingVersionDto version = versionNumber == null
                ? getActivePricingVersion(planCode)
                : getPricingVersion(planCode, versionNumber);
        return pricingCalculator.calculateVersion(normalizeCode(planCode), version, usageByMetric);
    }

    private PlanEntity findPlanOrThrow(String planCode) {
        String normalizedCode = normalizeCode(planCode);
        return planRepository.findByCode(normalizedCode)
                .orElseThrow(() -> new ResourceNotFoundException("Plan not found: " + normalizedCode));
    }

    private String normalizeCode(String code) {
        return code == null ? "" : code.trim().toLowerCase(Locale.ROOT);
    }

    private PlanDto toPlanDto(PlanEntity plan) {
        return new PlanDto(
                plan.getId(),
                plan.getCode(),
                plan.getName(),
                plan.getDescription(),
                plan.getBillingInterval(),
                plan.getStatus(),
                plan.getCreatedAt(),
                plan.getUpdatedAt(),
                plan.getVersions().stream().map(this::toVersionDto).toList()
        );
    }

    private PricingVersionDto toVersionDto(PricingVersionEntity version) {
        return new PricingVersionDto(
                version.getId(),
                version.getVersionNumber(),
                version.getStatus(),
                version.getCurrency(),
                version.getEffectiveFrom(),
                version.getPublishedAt(),
                version.getCharges().stream().map(this::toChargeDto).toList()
        );
    }

    private PlanChargeDto toChargeDto(PlanChargeEntity charge) {
        return new PlanChargeDto(
                charge.getId(),
                charge.getChargeCode(),
                charge.getDisplayName(),
                charge.getMetricCode(),
                charge.getPricingModel(),
                charge.getIncludedUnits(),
                charge.getUnitPrice(),
                charge.getTiers().stream().map(this::toTierDto).toList()
        );
    }

    private PriceTierDto toTierDto(PriceTierEntity tier) {
        return new PriceTierDto(
                tier.getId(),
                tier.getMinUnits(),
                tier.getMaxUnits(),
                tier.getUnitPrice()
        );
    }
}
