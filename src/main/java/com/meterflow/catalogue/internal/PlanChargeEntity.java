package com.meterflow.catalogue.internal;

import com.meterflow.catalogue.PricingModel;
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
import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;

@Entity
@Table(
        name = "plan_charges",
        uniqueConstraints = @UniqueConstraint(
                name = "uk_plan_charge_version_code",
                columnNames = {"pricing_version_id", "charge_code"}
        )
)
class PlanChargeEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "pricing_version_id", nullable = false)
    private PricingVersionEntity pricingVersion;

    @Column(name = "charge_code", nullable = false, length = 64)
    private String chargeCode;

    @Column(name = "display_name", nullable = false, length = 120)
    private String displayName;

    @Column(name = "metric_code", length = 64)
    private String metricCode;

    @Enumerated(EnumType.STRING)
    @Column(name = "pricing_model", nullable = false, length = 24)
    private PricingModel pricingModel;

    @Column(name = "included_units", nullable = false)
    private long includedUnits;

    @Column(name = "unit_price", precision = 19, scale = 6)
    private BigDecimal unitPrice;

    @OneToMany(mappedBy = "planCharge", cascade = CascadeType.ALL, orphanRemoval = true)
    @OrderBy("minUnits ASC")
    private List<PriceTierEntity> tiers = new ArrayList<>();

    protected PlanChargeEntity() {
    }

    PlanChargeEntity(
            String chargeCode,
            String displayName,
            String metricCode,
            PricingModel pricingModel,
            long includedUnits,
            BigDecimal unitPrice
    ) {
        this.chargeCode = chargeCode;
        this.displayName = displayName;
        this.metricCode = metricCode;
        this.pricingModel = pricingModel;
        this.includedUnits = includedUnits;
        this.unitPrice = unitPrice;
    }

    void setPricingVersion(PricingVersionEntity pricingVersion) {
        this.pricingVersion = pricingVersion;
    }

    void addTier(PriceTierEntity tier) {
        tier.setPlanCharge(this);
        this.tiers.add(tier);
    }

    Long getId() {
        return id;
    }

    String getChargeCode() {
        return chargeCode;
    }

    String getDisplayName() {
        return displayName;
    }

    String getMetricCode() {
        return metricCode;
    }

    PricingModel getPricingModel() {
        return pricingModel;
    }

    long getIncludedUnits() {
        return includedUnits;
    }

    BigDecimal getUnitPrice() {
        return unitPrice;
    }

    List<PriceTierEntity> getTiers() {
        return tiers;
    }
}
