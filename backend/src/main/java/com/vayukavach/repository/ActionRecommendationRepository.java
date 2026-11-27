package com.vayukavach.repository;

import com.vayukavach.domain.ActionRecommendation;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface ActionRecommendationRepository extends JpaRepository<ActionRecommendation, Long> {
    List<ActionRecommendation> findByHouseholdIdOrderByPriorityAscCreatedAtDesc(Long householdId);
    List<ActionRecommendation> findByHouseholdIdAndStatusOrderByPriorityAsc(Long householdId, String status);
    void deleteByHouseholdId(Long householdId);
}
