package com.meterflow.catalogue.internal;

import com.meterflow.catalogue.PricingVersionStatus;
import com.meterflow.common.DomainConflictException;
import jakarta.persistence.CascadeType;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.OneToMany;
import jakarta.persistence.OrderBy;
import jakarta.persistence.Table;
import jakarta.persistence.UniqueConstraint;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;

@Entity
@Table(
        name = "pricing_versions",
        uniqueConstraints = @UniqueConstraint(
                name = "uk_pricing_version_plan_number",
                columnNames = {"plan_id", "version_number"}
        )
)
class PricingVersionEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "plan_id", nullable = false)
    private PlanEntity plan;

    @Column(name = "version_number", nullable = false)
    private int versionNumber;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 24)
    private PricingVersionStatus status = PricingVersionStatus.DRAFT;

    @Column(nullable = false, length = 3)
    private String currency;

    @Column(name = "effective_from")
    private Instant effectiveFrom;

    @Column(name = "published_at")
    private Instant publishedAt;

    @OneToMany(mappedBy = "pricingVersion", cascade = CascadeType.ALL, orphanRemoval = true)
    @OrderBy("id ASC")
    private List<PlanChargeEntity> charges = new ArrayList<>();

    protected PricingVersionEntity() {
    }

    PricingVersionEntity(int versionNumber, String currency, Instant effectiveFrom) {
        this.versionNumber = versionNumber;
        this.currency = currency;
        this.effectiveFrom = effectiveFrom;
        this.status = PricingVersionStatus.DRAFT;
    }

    void setPlan(PlanEntity plan) {
        this.plan = plan;
    }

    void addCharge(PlanChargeEntity charge) {
        ensureDraft();
        charge.setPricingVersion(this);
        this.charges.add(charge);
    }

    void publish(Instant now) {
        ensureDraft();
        this.status = PricingVersionStatus.PUBLISHED;
        this.publishedAt = now;
        if (this.effectiveFrom == null) {
            this.effectiveFrom = now;
        }
    }

    void retire() {
        if (this.status != PricingVersionStatus.PUBLISHED) {
            throw new DomainConflictException("Only PUBLISHED pricing versions can be retired");
        }
        this.status = PricingVersionStatus.RETIRED;
    }

    private void ensureDraft() {
        if (this.status != PricingVersionStatus.DRAFT) {
            throw new DomainConflictException(
                    "Pricing version v" + versionNumber + " is immutable (status=" + status + ")");
        }
    }

    Long getId() {
        return id;
    }

    PlanEntity getPlan() {
        return plan;
    }

    int getVersionNumber() {
        return versionNumber;
    }

    PricingVersionStatus getStatus() {
        return status;
    }

    String getCurrency() {
        return currency;
    }

    Instant getEffectiveFrom() {
        return effectiveFrom;
    }

    Instant getPublishedAt() {
        return publishedAt;
    }

    List<PlanChargeEntity> getCharges() {
        return charges;
    }
}
