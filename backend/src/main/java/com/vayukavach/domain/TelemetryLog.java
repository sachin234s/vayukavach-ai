package com.vayukavach.domain;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.time.Instant;

@Entity
@Table(name = "telemetry_logs")
public class TelemetryLog {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "household_id", nullable = false)
    private Long householdId;

    @Column(name = "grid_id", nullable = false, length = 32)
    private String gridId;

    @Column(name = "fuzzed_lat", nullable = false)
    private double fuzzedLat;

    @Column(name = "fuzzed_lon", nullable = false)
    private double fuzzedLon;

    @Column(name = "city_key", nullable = false, length = 32)
    private String cityKey;

    @Column(nullable = false)
    private int aqi;

    @Column(nullable = false)
    private double pm25;

    @Column(name = "grap_stage", nullable = false, length = 32)
    private String grapStage;

    @Column(name = "recorded_at", nullable = false)
    private Instant recordedAt = Instant.now();

    public Long getId() { return id; }
    public Long getHouseholdId() { return householdId; }
    public void setHouseholdId(Long householdId) { this.householdId = householdId; }
    public String getGridId() { return gridId; }
    public void setGridId(String gridId) { this.gridId = gridId; }
    public double getFuzzedLat() { return fuzzedLat; }
    public void setFuzzedLat(double fuzzedLat) { this.fuzzedLat = fuzzedLat; }
    public double getFuzzedLon() { return fuzzedLon; }
    public void setFuzzedLon(double fuzzedLon) { this.fuzzedLon = fuzzedLon; }
    public String getCityKey() { return cityKey; }
    public void setCityKey(String cityKey) { this.cityKey = cityKey; }
    public int getAqi() { return aqi; }
    public void setAqi(int aqi) { this.aqi = aqi; }
    public double getPm25() { return pm25; }
    public void setPm25(double pm25) { this.pm25 = pm25; }
    public String getGrapStage() { return grapStage; }
    public void setGrapStage(String grapStage) { this.grapStage = grapStage; }
    public Instant getRecordedAt() { return recordedAt; }
}
