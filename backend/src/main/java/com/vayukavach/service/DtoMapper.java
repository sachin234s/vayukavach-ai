package com.vayukavach.service;

import com.vayukavach.domain.ActionRecommendation;
import com.vayukavach.domain.AqiHotspot;
import com.vayukavach.domain.FilterEquipment;
import com.vayukavach.domain.WellnessCheckin;
import com.vayukavach.dto.HouseholdDtos.ActionDto;
import com.vayukavach.dto.HouseholdDtos.FilterEquipmentDto;
import com.vayukavach.dto.HouseholdDtos.WellnessCheckinDto;
import com.vayukavach.dto.TelemetryDtos.HotspotDto;
import org.springframework.stereotype.Component;

/**
 * Pure domain-to-DTO conversions and plain-text sanitization helpers shared across services.
 */
@Component
public class DtoMapper {

    /**
     * Maps a persistent air-quality action recommendation into its API DTO.
     */
    public ActionDto toActionDto(ActionRecommendation action) {
        return new ActionDto(
                action.getId(),
                action.getPersonaType(),
                action.getTitleEn(),
                action.getTitleHi(),
                action.getDescriptionEn(),
                action.getDescriptionHi(),
                action.getCategory(),
                action.getPriority(),
                action.getStatus(),
                action.getEstimatedPm25SavedUg(),
                action.getEstimatedCo2SavedG(),
                action.getGrapStage(),
                action.getTriggerReason()
        );
    }

    /**
     * Maps an active or community-pinned AQI hotspot to its API DTO.
     */
    public HotspotDto toHotspotDto(AqiHotspot hotspot) {
        return new HotspotDto(
                hotspot.getId(),
                hotspot.getCityKey(),
                hotspot.getStationName(),
                hotspot.getGridId(),
                hotspot.getLat(),
                hotspot.getLon(),
                hotspot.getAqi(),
                hotspot.getPm25(),
                hotspot.getPm10(),
                hotspot.getDominantTrigger(),
                hotspot.isHazardPin(),
                hotspot.getExpiresAt()
        );
    }

    /**
     * Maps filter/mask usage equipment into a DTO with bounded remaining-life percentage.
     */
    public FilterEquipmentDto toFilterDto(FilterEquipment equipment) {
        double used = round1(equipment.getUsedHours());
        double ratio = equipment.getUsedHours() / Math.max(1, equipment.getTotalCapacityHours());
        double remainingPercent = Math.max(0.0, Math.round((1.0 - ratio) * 1000.0) / 10.0);
        return new FilterEquipmentDto(
                equipment.getId(),
                equipment.getEquipmentType(),
                equipment.getLabel(),
                equipment.getTotalCapacityHours(),
                used,
                remainingPercent
        );
    }

    /**
     * Maps a wellness check-in entity into its API DTO.
     */
    public WellnessCheckinDto toCheckinDto(WellnessCheckin checkin) {
        return new WellnessCheckinDto(
                checkin.getId(),
                checkin.getMemberId(),
                checkin.getMood(),
                checkin.getNotes(),
                checkin.getAqiAtCheckin(),
                checkin.getCreatedAt()
        );
    }

    /**
     * Strips HTML angle brackets and control whitespace from user-supplied text.
     */
    public String sanitizePlainText(String raw) {
        if (raw == null) {
            return "";
        }
        return raw.replace("<", "").replace(">", "").replaceAll("[\\r\\n\\t]+", " ").trim();
    }

    /**
     * Rounds a floating-point metric to one decimal place.
     */
    public double round1(double value) {
        return Math.round(value * 10.0) / 10.0;
    }
}
