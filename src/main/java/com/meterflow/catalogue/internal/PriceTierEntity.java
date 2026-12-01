package com.meterflow.catalogue.internal;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import java.math.BigDecimal;

@Entity
@Table(name = "price_tiers")
class PriceTierEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "plan_charge_id", nullable = false)
    private PlanChargeEntity planCharge;

    @Column(name = "min_units", nullable = false)
    private long minUnits;

    @Column(name = "max_units")
    private Long maxUnits;

    @Column(name = "unit_price", nullable = false, precision = 19, scale = 6)
    private BigDecimal unitPrice;

    protected PriceTierEntity() {
    }

    PriceTierEntity(long minUnits, Long maxUnits, BigDecimal unitPrice) {
        this.minUnits = minUnits;
        this.maxUnits = maxUnits;
        this.unitPrice = unitPrice;
    }

    void setPlanCharge(PlanChargeEntity planCharge) {
        this.planCharge = planCharge;
    }

    Long getId() {
        return id;
    }

    long getMinUnits() {
        return minUnits;
    }

    Long getMaxUnits() {
        return maxUnits;
    }

    BigDecimal getUnitPrice() {
        return unitPrice;
    }
}
