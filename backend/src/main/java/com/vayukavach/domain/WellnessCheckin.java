package com.vayukavach.domain;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.time.Instant;

@Entity
@Table(name = "wellness_checkins")
public class WellnessCheckin {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "household_id", nullable = false)
    private Long householdId;

    @Column(name = "member_id")
    private Long memberId;

    @Column(nullable = false, length = 32)
    private String mood; // FRESH, MILD_IRRITATION, BREATHLESS

    @Column(length = 300)
    private String notes;

    @Column(name = "aqi_at_checkin", nullable = false)
    private int aqiAtCheckin;

    @Column(name = "created_at", nullable = false)
    private Instant createdAt = Instant.now();

    public Long getId() { return id; }
    public Long getHouseholdId() { return householdId; }
    public void setHouseholdId(Long householdId) { this.householdId = householdId; }
    public Long getMemberId() { return memberId; }
    public void setMemberId(Long memberId) { this.memberId = memberId; }
    public String getMood() { return mood; }
    public void setMood(String mood) { this.mood = mood; }
    public String getNotes() { return notes; }
    public void setNotes(String notes) { this.notes = notes; }
    public int getAqiAtCheckin() { return aqiAtCheckin; }
    public void setAqiAtCheckin(int aqiAtCheckin) { this.aqiAtCheckin = aqiAtCheckin; }
    public Instant getCreatedAt() { return createdAt; }
}
