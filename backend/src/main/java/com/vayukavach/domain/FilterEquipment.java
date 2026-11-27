package com.vayukavach.domain;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.time.Instant;

@Entity
@Table(name = "filter_equipment")
public class FilterEquipment {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "household_id", nullable = false)
    private Long householdId;

    @Column(name = "equipment_type", nullable = false, length = 32)
    private String equipmentType; // N95_MASK, HEPA_PURIFIER

    @Column(nullable = false, length = 120)
    private String label;

    @Column(name = "total_capacity_hours", nullable = false)
    private int totalCapacityHours;

    @Column(name = "used_hours", nullable = false)
    private double usedHours = 0.0;

    @Column(name = "last_replaced_at", nullable = false)
    private Instant lastReplacedAt = Instant.now();

    public Long getId() { return id; }
    public Long getHouseholdId() { return householdId; }
    public void setHouseholdId(Long householdId) { this.householdId = householdId; }
    public String getEquipmentType() { return equipmentType; }
    public void setEquipmentType(String equipmentType) { this.equipmentType = equipmentType; }
    public String getLabel() { return label; }
    public void setLabel(String label) { this.label = label; }
    public int getTotalCapacityHours() { return totalCapacityHours; }
    public void setTotalCapacityHours(int totalCapacityHours) { this.totalCapacityHours = totalCapacityHours; }
    public double getUsedHours() { return usedHours; }
    public void setUsedHours(double usedHours) { this.usedHours = usedHours; }
    public Instant getLastReplacedAt() { return lastReplacedAt; }
    public void setLastReplacedAt(Instant lastReplacedAt) { this.lastReplacedAt = lastReplacedAt; }
}
