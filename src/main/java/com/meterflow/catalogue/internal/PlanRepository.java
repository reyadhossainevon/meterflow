package com.meterflow.catalogue.internal;

import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;

interface PlanRepository extends JpaRepository<PlanEntity, Long> {

    boolean existsByCode(String code);

    Optional<PlanEntity> findByCode(String code);

    List<PlanEntity> findAllByOrderByCreatedAtAsc();
}
