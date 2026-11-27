package com.vayukavach.domain;

import com.vayukavach.security.AesGcmAttributeConverter;
import jakarta.persistence.Column;
import jakarta.persistence.Convert;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

@Entity
@Table(name = "family_members")
public class FamilyMember {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "household_id", nullable = false)
    private Long householdId;

    @Column(name = "persona_type", nullable = false, length = 32)
    private String personaType; // SENIOR, ADULT, KID

    @Column(name = "anonymized_code", nullable = false, length = 64)
    private String anonymizedCode;

    @Column(name = "display_name", nullable = false, length = 120)
    private String displayName;

    @Column(nullable = false)
    private int age;

    @Convert(converter = AesGcmAttributeConverter.class)
    @Column(name = "encrypted_health_conditions", length = 1024)
    private String healthConditions;

    @Column(name = "sensitivity_multiplier", nullable = false)
    private double sensitivityMultiplier = 1.0;

    @Column(name = "ui_preferences_json", nullable = false, length = 2000)
    private String uiPreferencesJson = "{\"seniorMode\":false,\"lang\":\"en\",\"activeTab\":\"live\",\"commuteKm\":10,\"compactMap\":false}";

    public Long getId() { return id; }
    public Long getHouseholdId() { return householdId; }
    public void setHouseholdId(Long householdId) { this.householdId = householdId; }
    public String getPersonaType() { return personaType; }
    public void setPersonaType(String personaType) { this.personaType = personaType; }
    public String getAnonymizedCode() { return anonymizedCode; }
    public void setAnonymizedCode(String anonymizedCode) { this.anonymizedCode = anonymizedCode; }
    public String getDisplayName() { return displayName; }
    public void setDisplayName(String displayName) { this.displayName = displayName; }
    public int getAge() { return age; }
    public void setAge(int age) { this.age = age; }
    public String getHealthConditions() { return healthConditions; }
    public void setHealthConditions(String healthConditions) { this.healthConditions = healthConditions; }
    public double getSensitivityMultiplier() { return sensitivityMultiplier; }
    public void setSensitivityMultiplier(double sensitivityMultiplier) { this.sensitivityMultiplier = sensitivityMultiplier; }
    public String getUiPreferencesJson() { return uiPreferencesJson; }
    public void setUiPreferencesJson(String uiPreferencesJson) { this.uiPreferencesJson = uiPreferencesJson; }
}
