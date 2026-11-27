package com.vayukavach.repository;

import com.vayukavach.domain.WellnessCheckin;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface WellnessCheckinRepository extends JpaRepository<WellnessCheckin, Long> {
    List<WellnessCheckin> findTop10ByHouseholdIdOrderByCreatedAtDesc(Long householdId);
    void deleteByHouseholdId(Long householdId);
}
