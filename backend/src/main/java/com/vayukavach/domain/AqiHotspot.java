package com.vayukavach.domain;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.time.Instant;

@Entity
@Table(name = "aqi_hotspots")
public class AqiHotspot {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "city_key", nullable = false, length = 32)
    private String cityKey;

    @Column(name = "station_name", nullable = false, length = 160)
    private String stationName;

    @Column(name = "grid_id", nullable = false, length = 32)
    private String gridId;

    @Column(nullable = false)
    private double lat;

    @Column(nullable = false)
    private double lon;

    @Column(nullable = false)
    private int aqi;

    @Column(nullable = false)
    private double pm25;

    @Column(nullable = false)
    private double pm10;

    @Column(nullable = false)
    private double no2;

    @Column(nullable = false)
    private double so2;

    @Column(nullable = false)
    private double co;

    @Column(nullable = false)
    private double o3;

    @Column(name = "dominant_trigger", nullable = false, length = 120)
    private String dominantTrigger;

    @Column(name = "is_hazard_pin", nullable = false)
    private boolean isHazardPin = false;

    @Column(name = "expires_at")
    private Instant expiresAt;

    @Column(name = "created_at", nullable = false)
    private Instant createdAt = Instant.now();

    public Long getId() { return id; }
    public String getCityKey() { return cityKey; }
    public void setCityKey(String cityKey) { this.cityKey = cityKey; }
    public String getStationName() { return stationName; }
    public void setStationName(String stationName) { this.stationName = stationName; }
    public String getGridId() { return gridId; }
    public void setGridId(String gridId) { this.gridId = gridId; }
    public double getLat() { return lat; }
    public void setLat(double lat) { this.lat = lat; }
    public double getLon() { return lon; }
    public void setLon(double lon) { this.lon = lon; }
    public int getAqi() { return aqi; }
    public void setAqi(int aqi) { this.aqi = aqi; }
    public double getPm25() { return pm25; }
    public void setPm25(double pm25) { this.pm25 = pm25; }
    public double getPm10() { return pm10; }
    public void setPm10(double pm10) { this.pm10 = pm10; }
    public double getNo2() { return no2; }
    public void setNo2(double no2) { this.no2 = no2; }
    public double getSo2() { return so2; }
    public void setSo2(double so2) { this.so2 = so2; }
    public double getCo() { return co; }
    public void setCo(double co) { this.co = co; }
    public double getO3() { return o3; }
    public void setO3(double o3) { this.o3 = o3; }
    public String getDominantTrigger() { return dominantTrigger; }
    public void setDominantTrigger(String dominantTrigger) { this.dominantTrigger = dominantTrigger; }
    public boolean isHazardPin() { return isHazardPin; }
    public void setHazardPin(boolean hazardPin) { isHazardPin = hazardPin; }
    public Instant getExpiresAt() { return expiresAt; }
    public void setExpiresAt(Instant expiresAt) { this.expiresAt = expiresAt; }
    public Instant getCreatedAt() { return createdAt; }
}
