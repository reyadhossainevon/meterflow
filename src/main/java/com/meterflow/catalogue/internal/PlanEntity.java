package com.meterflow.catalogue.internal;

import com.meterflow.catalogue.BillingInterval;
import com.meterflow.catalogue.PlanStatus;
import com.meterflow.common.DomainConflictException;
import jakarta.persistence.CascadeType;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.OneToMany;
import jakarta.persistence.OrderBy;
import jakarta.persistence.PrePersist;
import jakarta.persistence.PreUpdate;
import jakarta.persistence.Table;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;

@Entity
@Table(name = "plans")
class PlanEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, unique = true, length = 64)
    private String code;

    @Column(nullable = false, length = 120)
    private String name;

    @Column(length = 500)
    private String description;

    @Enumerated(EnumType.STRING)
    @Column(name = "billing_interval", nullable = false, length = 24)
    private BillingInterval billingInterval;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 24)
    private PlanStatus status = PlanStatus.DRAFT;

    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt;

    @Column(name = "updated_at", nullable = false)
    private Instant updatedAt;

    @OneToMany(mappedBy = "plan", cascade = CascadeType.ALL, orphanRemoval = true)
    @OrderBy("versionNumber ASC")
    private List<PricingVersionEntity> versions = new ArrayList<>();

    protected PlanEntity() {
    }

    PlanEntity(String code, String name, String description, BillingInterval billingInterval) {
        this.code = code;
        this.name = name;
        this.description = description;
        this.billingInterval = billingInterval;
        this.status = PlanStatus.DRAFT;
    }

    @PrePersist
    void onCreate() {
        Instant now = Instant.now();
        this.createdAt = now;
        this.updatedAt = now;
    }

    @PreUpdate
    void onUpdate() {
        this.updatedAt = Instant.now();
    }

    void addVersion(PricingVersionEntity version) {
        if (this.status == PlanStatus.ARCHIVED) {
            throw new DomainConflictException("Cannot add pricing version to archived plan: " + code);
        }
        version.setPlan(this);
        this.versions.add(version);
    }

    void activate() {
        if (this.status == PlanStatus.ARCHIVED) {
            throw new DomainConflictException("Cannot activate archived plan: " + code);
        }
        boolean hasPublishedVersion = versions.stream()
                .anyMatch(v -> v.getStatus() == com.meterflow.catalogue.PricingVersionStatus.PUBLISHED);
        if (!hasPublishedVersion) {
            throw new DomainConflictException(
                    "Plan '" + code + "' requires at least one PUBLISHED pricing version before activation");
        }
        this.status = PlanStatus.ACTIVE;
    }

    void archive() {
        this.status = PlanStatus.ARCHIVED;
    }

    Long getId() {
        return id;
    }

    String getCode() {
        return code;
    }

    String getName() {
        return name;
    }

    String getDescription() {
        return description;
    }

    BillingInterval getBillingInterval() {
        return billingInterval;
    }

    PlanStatus getStatus() {
        return status;
    }

    Instant getCreatedAt() {
        return createdAt;
    }

    Instant getUpdatedAt() {
        return updatedAt;
    }

    List<PricingVersionEntity> getVersions() {
        return versions;
    }
}
