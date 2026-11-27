package com.vayukavach.domain;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.time.Instant;

@Entity
@Table(name = "action_recommendations")
public class ActionRecommendation {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "household_id", nullable = false)
    private Long householdId;

    @Column(name = "member_id")
    private Long memberId;

    @Column(name = "persona_type", nullable = false, length = 32)
    private String personaType;

    @Column(name = "title_en", nullable = false, length = 200)
    private String titleEn;

    @Column(name = "title_hi", nullable = false, length = 240)
    private String titleHi;

    @Column(name = "description_en", nullable = false, length = 600)
    private String descriptionEn;

    @Column(name = "description_hi", nullable = false, length = 700)
    private String descriptionHi;

    @Column(nullable = false, length = 48)
    private String category;

    @Column(nullable = false)
    private int priority = 1;

    @Column(nullable = false, length = 24)
    private String status = "PENDING"; // PENDING, COMPLETED, DISMISSED

    @Column(name = "estimated_pm25_saved_ug", nullable = false)
    private double estimatedPm25SavedUg = 18.0;

    @Column(name = "estimated_co2_saved_g", nullable = false)
    private double estimatedCo2SavedG = 120.0;

    @Column(name = "grap_stage", nullable = false, length = 32)
    private String grapStage = "STAGE_III";

    @Column(name = "trigger_reason", nullable = false, length = 160)
    private String triggerReason;

    @Column(name = "created_at", nullable = false)
    private Instant createdAt = Instant.now();

    @Column(name = "completed_at")
    private Instant completedAt;

    public Long getId() { return id; }
    public Long getHouseholdId() { return householdId; }
    public void setHouseholdId(Long householdId) { this.householdId = householdId; }
    public Long getMemberId() { return memberId; }
    public void setMemberId(Long memberId) { this.memberId = memberId; }
    public String getPersonaType() { return personaType; }
    public void setPersonaType(String personaType) { this.personaType = personaType; }
    public String getTitleEn() { return titleEn; }
    public void setTitleEn(String titleEn) { this.titleEn = titleEn; }
    public String getTitleHi() { return titleHi; }
    public void setTitleHi(String titleHi) { this.titleHi = titleHi; }
    public String getDescriptionEn() { return descriptionEn; }
    public void setDescriptionEn(String descriptionEn) { this.descriptionEn = descriptionEn; }
    public String getDescriptionHi() { return descriptionHi; }
    public void setDescriptionHi(String descriptionHi) { this.descriptionHi = descriptionHi; }
    public String getCategory() { return category; }
    public void setCategory(String category) { this.category = category; }
    public int getPriority() { return priority; }
    public void setPriority(int priority) { this.priority = priority; }
    public String getStatus() { return status; }
    public void setStatus(String status) { this.status = status; }
    public double getEstimatedPm25SavedUg() { return estimatedPm25SavedUg; }
    public void setEstimatedPm25SavedUg(double estimatedPm25SavedUg) { this.estimatedPm25SavedUg = estimatedPm25SavedUg; }
    public double getEstimatedCo2SavedG() { return estimatedCo2SavedG; }
    public void setEstimatedCo2SavedG(double estimatedCo2SavedG) { this.estimatedCo2SavedG = estimatedCo2SavedG; }
    public String getGrapStage() { return grapStage; }
    public void setGrapStage(String grapStage) { this.grapStage = grapStage; }
    public String getTriggerReason() { return triggerReason; }
    public void setTriggerReason(String triggerReason) { this.triggerReason = triggerReason; }
    public Instant getCreatedAt() { return createdAt; }
    public Instant getCompletedAt() { return completedAt; }
    public void setCompletedAt(Instant completedAt) { this.completedAt = completedAt; }
}
