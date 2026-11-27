package com.vayukavach.repository;

import com.vayukavach.domain.FamilyMember;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface FamilyMemberRepository extends JpaRepository<FamilyMember, Long> {
    List<FamilyMember> findByHouseholdIdOrderByIdAsc(Long householdId);
    void deleteByHouseholdId(Long householdId);
}
