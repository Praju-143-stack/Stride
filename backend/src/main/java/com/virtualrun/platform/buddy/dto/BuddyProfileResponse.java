package com.virtualrun.platform.buddy.dto;

import com.virtualrun.platform.buddy.BuddyProfile;
import java.math.BigDecimal;
import java.time.LocalDateTime;

/**
 * Public/Buddy-safe profile view. Never contains home address, email, phone, or live GPS coordinates.
 */
public record BuddyProfileResponse(
        Long id,
        Long userId,
        String displayName,
        String photoUrl,
        String cityArea,
        String preferredDistance,
        String paceRangeLabel,
        BigDecimal minPaceMinKm,
        BigDecimal maxPaceMinKm,
        String experienceLevel,
        String preferredTime,
        String preferredDays,
        String bio,
        boolean visible,
        boolean restricted,
        String connectionStatus,
        Long pendingRequestId,
        LocalDateTime updatedAt
) {
    public static BuddyProfileResponse from(BuddyProfile profile, String connectionStatus, Long pendingRequestId) {
        return new BuddyProfileResponse(
                profile.getId(),
                profile.getUser().getId(),
                profile.getDisplayName(),
                profile.getPhotoUrl(),
                profile.getCityArea(),
                profile.getPreferredDistance(),
                profile.getPaceRangeLabel(),
                profile.getMinPaceMinKm(),
                profile.getMaxPaceMinKm(),
                profile.getExperienceLevel(),
                profile.getPreferredTime(),
                profile.getPreferredDays(),
                profile.getBio(),
                profile.isVisible(),
                profile.getUser().isRestricted(),
                connectionStatus,
                pendingRequestId,
                profile.getUpdatedAt()
        );
    }
}
