package com.meterflow.catalogue.internal;

import com.meterflow.catalogue.PricingVersionStatus;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

interface PricingVersionRepository extends JpaRepository<PricingVersionEntity, Long> {

    @Query("select coalesce(max(v.versionNumber), 0) from PricingVersionEntity v where v.plan.id = :planId")
    int findMaxVersionNumberByPlanId(@Param("planId") Long planId);

    Optional<PricingVersionEntity> findByPlanCodeAndVersionNumber(String planCode, int versionNumber);

    Optional<PricingVersionEntity> findFirstByPlanCodeAndStatusOrderByVersionNumberDesc(
            String planCode, PricingVersionStatus status);
}
