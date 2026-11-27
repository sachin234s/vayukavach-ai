package com.vayukavach.repository;

import com.vayukavach.domain.TelemetryLog;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface TelemetryLogRepository extends JpaRepository<TelemetryLog, Long> {
    List<TelemetryLog> findTop15ByHouseholdIdOrderByRecordedAtDesc(Long householdId);
    void deleteByHouseholdId(Long householdId);
}
