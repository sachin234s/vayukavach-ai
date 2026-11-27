package com.vayukavach.dto;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

/**
 * Authentication and privacy settings DTOs.
 */
public final class AuthDtos {

    private AuthDtos() {}

    public record AuthRequest(
            @Email @NotBlank String email,
            @NotBlank @Size(min = 6) String password,
            String displayName,
            String familyName,
            String cityKey
    ) {}

    public record AuthResponse(
            String token,
            String email,
            String displayName,
            Long householdId,
            String familyName,
            String cityKey
    ) {}

    public record PrivacySettingsRequest(
            boolean locationTrackingEnabled
    ) {}
}
