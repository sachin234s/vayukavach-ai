package com.vayukavach.domain;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.time.Instant;

@Entity
@Table(name = "households")
public class Household {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "household_code", nullable = false, unique = true, length = 64)
    private String householdCode;

    @Column(name = "family_name", nullable = false, length = 120)
    private String familyName;

    @Column(name = "city_key", nullable = false, length = 32)
    private String cityKey = "DELHI";

    @Column(name = "home_grid_id", nullable = false, length = 32)
    private String homeGridId;

    @Column(name = "location_tracking_enabled", nullable = false)
    private boolean locationTrackingEnabled = true;

    @Column(name = "pm25_saved_total_ug", nullable = false)
    private double pm25SavedTotalUg = 0.0;

    @Column(name = "co2_saved_total_g", nullable = false)
    private double co2SavedTotalG = 0.0;

    @Column(name = "created_at", nullable = false)
    private Instant createdAt = Instant.now();

    public Long getId() { return id; }
    public String getHouseholdCode() { return householdCode; }
    public void setHouseholdCode(String householdCode) { this.householdCode = householdCode; }
    public String getFamilyName() { return familyName; }
    public void setFamilyName(String familyName) { this.familyName = familyName; }
    public String getCityKey() { return cityKey; }
    public void setCityKey(String cityKey) { this.cityKey = cityKey; }
    public String getHomeGridId() { return homeGridId; }
    public void setHomeGridId(String homeGridId) { this.homeGridId = homeGridId; }
    public boolean isLocationTrackingEnabled() { return locationTrackingEnabled; }
    public void setLocationTrackingEnabled(boolean locationTrackingEnabled) { this.locationTrackingEnabled = locationTrackingEnabled; }
    public double getPm25SavedTotalUg() { return pm25SavedTotalUg; }
    public void setPm25SavedTotalUg(double pm25SavedTotalUg) { this.pm25SavedTotalUg = pm25SavedTotalUg; }
    public double getCo2SavedTotalG() { return co2SavedTotalG; }
    public void setCo2SavedTotalG(double co2SavedTotalG) { this.co2SavedTotalG = co2SavedTotalG; }
    public Instant getCreatedAt() { return createdAt; }
}
