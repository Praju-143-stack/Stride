package com.virtualrun.platform.community.dto;

import com.virtualrun.platform.community.CommunityActivity;
import java.math.BigDecimal;
import java.time.LocalDate;

public record CommunityActivityResponse(
        Long id,
        Long categoryId,
        String categoryCode,
        String categoryName,
        String title,
        String description,
        LocalDate activityDate,
        String startTime,
        String location,
        String waterBodyName,
        String meetingPoint,
        String safetyInstructions,
        String organizerName,
        String organizerContact,
        String imageUrl,
        Integer maxCapacity,
        long registeredCount,
        long availableSlots,
        Double latitude,
        Double longitude,
        Double distanceFromUserKm,
        String status,
        boolean featured,
        Integer totalTreesPlanted,
        BigDecimal totalWasteCollectedKg,
        String cleanupSummary
) {
    public static CommunityActivityResponse from(
            CommunityActivity activity,
            long registeredCount,
            Double distanceFromUserKm
    ) {
        String imageUrl = activity.getImagePath() != null && !activity.getImagePath().isBlank()
                ? (activity.getImagePath().startsWith("assets/") || activity.getImagePath().startsWith("/")
                        ? activity.getImagePath()
                        : "/api/files/activities/" + activity.getImagePath())
                : null;
        long available = Math.max(0L, activity.getMaxCapacity() - registeredCount);
        return new CommunityActivityResponse(
                activity.getId(),
                activity.getCategory().getId(),
                activity.getCategory().getCode(),
                activity.getCategory().getName(),
                activity.getTitle(),
                activity.getDescription(),
                activity.getActivityDate(),
                activity.getStartTime(),
                activity.getLocation(),
                activity.getWaterBodyName(),
                activity.getMeetingPoint(),
                activity.getSafetyInstructions(),
                activity.getOrganizerName(),
                activity.getOrganizerContact(),
                imageUrl,
                activity.getMaxCapacity(),
                registeredCount,
                available,
                activity.getLatitude(),
                activity.getLongitude(),
                distanceFromUserKm,
                activity.getStatus().name(),
                activity.isFeatured(),
                activity.getTotalTreesPlanted(),
                activity.getTotalWasteCollectedKg(),
                activity.getCleanupSummary()
        );
    }
}
