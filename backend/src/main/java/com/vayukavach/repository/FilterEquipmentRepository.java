package com.vayukavach.repository;

import com.vayukavach.domain.FilterEquipment;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface FilterEquipmentRepository extends JpaRepository<FilterEquipment, Long> {
    List<FilterEquipment> findByHouseholdIdOrderByIdAsc(Long householdId);
    void deleteByHouseholdId(Long householdId);
}
